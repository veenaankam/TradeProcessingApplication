
package com.tradeprocessing.repository

import com.tradeprocessing.config.DatabaseConfig
import com.tradeprocessing.model.{Trade, TradeSearchCriteria}

import java.sql.{Connection, PreparedStatement, SQLException, Savepoint}
import scala.collection.mutable
import scala.util.Using
import scala.util.control.NonFatal

object TradeRepository {

  private val BatchSize = 500
  private val LookupChunkSize = 1000

  private val insertSql =
    """
      |INSERT INTO dbo.Trades
      |(TradeId, Symbol, Quantity, Price, Side, Status)
      |VALUES (?, ?, ?, ?, ?, ?)
      |""".stripMargin

  // Generate a Trade ID using the SQL Server sequence.
  def generateTradeId(): Either[String, String] = {
    val sql = "SELECT NEXT VALUE FOR dbo.TradeIdSequence"

    try {
      Using.resource(DatabaseConfig.getConnection()) { connection =>
        Using.resource(connection.prepareStatement(sql)) { statement =>
          Using.resource(statement.executeQuery()) { resultSet =>
            if (resultSet.next()) {
              val number = resultSet.getLong(1)
              Right(f"TRD-$number%04d")
            } else {
              Left("Unable to generate Trade ID")
            }
          }
        }
      }
    } catch {
      case exception: SQLException =>
        Left("Trade ID generation failed: " + exception.getMessage)
    }
  }

  private def setParameters(
                             statement: PreparedStatement,
                             trade: Trade
                           ): Unit = {
    statement.setString(1, trade.tradeId.trim)
    statement.setString(2, trade.symbol.trim)
    statement.setInt(3, trade.quantity)
    statement.setBigDecimal(4, trade.price.bigDecimal)
    statement.setString(5, trade.side.trim.toUpperCase)
    statement.setString(6, trade.status.trim.toUpperCase)
  }

  private def isDuplicate(exception: SQLException): Boolean = {
    var current: SQLException = exception

    while (current != null) {
      if (current.getErrorCode == 2627 ||
        current.getErrorCode == 2601) {
        return true
      }

      current = current.getNextException
    }

    false
  }

  // Insert one trade.
  def insertTrade(trade: Trade): Either[String, Unit] = {
    try {
      Using.resource(DatabaseConfig.getConnection()) { connection =>
        Using.resource(connection.prepareStatement(insertSql)) { statement =>
          setParameters(statement, trade)
          statement.executeUpdate()
        }
      }

      Right(())
    } catch {
      case exception: SQLException if isDuplicate(exception) =>
        Left("Duplicate trade ID: " + trade.tradeId)

      case exception: SQLException =>
        Left("Database error: " + exception.getMessage)

      case NonFatal(exception) =>
        Left("Database error: " + exception.getMessage)
    }
  }

  // Find IDs already present in SQL Server.
  // Each lookup stays below SQL Server's 2,100 parameter limit.
  private def findExistingTradeIds(
                                    connection: Connection,
                                    tradeIds: List[String]
                                  ): Set[String] = {

    val existing = mutable.Set.empty[String]

    tradeIds.distinct.grouped(LookupChunkSize).foreach { ids =>
      val placeholders = ids.map(_ => "?").mkString(",")
      val sql =
        s"SELECT TradeId FROM dbo.Trades WHERE TradeId IN ($placeholders)"

      Using.resource(connection.prepareStatement(sql)) { statement =>
        ids.zipWithIndex.foreach {
          case (id, index) =>
            statement.setString(index + 1, id)
        }

        Using.resource(statement.executeQuery()) { resultSet =>
          while (resultSet.next()) {
            val id = resultSet.getString(1)
            if (id != null) {
              existing += id.trim.toUpperCase
            }
          }
        }
      }
    }

    existing.toSet
  }

  // Execute a batch. If a duplicate appears because of a concurrent insert,
  // split only that failed batch to identify the conflicting trade.
  private def executeBatchWithRecovery(
                                        connection: Connection,
                                        statement: PreparedStatement,
                                        entries: List[(Int, Trade)],
                                        results: Array[Option[Either[String, String]]]
                                      ): Unit = {

    if (entries.isEmpty) return

    val savepoint: Savepoint = connection.setSavepoint()

    try {
      statement.clearBatch()

      entries.foreach {
        case (_, trade) =>
          setParameters(statement, trade)
          statement.addBatch()
      }

      val counts = statement.executeBatch()

      if (counts.length != entries.length ||
        counts.exists(count => count == java.sql.Statement.EXECUTE_FAILED ||
          count == 0)) {
        throw new SQLException("Incomplete or unsuccessful JDBC batch result")
      }

      entries.foreach {
        case (index, trade) =>
          results(index) = Some(Right(trade.tradeId))
      }

    } catch {
      case exception: SQLException =>
        connection.rollback(savepoint)

        if (isDuplicate(exception)) {
          if (entries.size == 1) {
            val (index, trade) = entries.head
            results(index) = Some(
              Left("Duplicate trade ID: " + trade.tradeId)
            )
          } else {
            val midpoint = entries.size / 2

            executeBatchWithRecovery(
              connection,
              statement,
              entries.take(midpoint),
              results
            )

            executeBatchWithRecovery(
              connection,
              statement,
              entries.drop(midpoint),
              results
            )
          }
        } else {
          entries.foreach {
            case (index, trade) =>
              results(index) = Some(
                Left(
                  "Database insert failed for " +
                    trade.tradeId + ": " + exception.getMessage
                )
              )
          }
        }

    }
  }

  // Insert multiple trades using duplicate-safe JDBC batches.
  // Exactly one result is returned for every input trade.
  def insertTradesBatch(
                         trades: List[Trade]
                       ): List[Either[String, String]] = {

    if (trades.isEmpty) return List.empty

    val results =
      Array.fill[Option[Either[String, String]]](trades.size)(None)

    try {
      Using.resource(DatabaseConfig.getConnection()) { connection =>

        connection.setAutoCommit(false)

        try {
          // STEP 1: Identify repeated IDs inside the incoming batch.
          val seen = mutable.Set.empty[String]

          val uniqueEntries = trades.zipWithIndex.filter {
            case (trade, index) =>
              val key = trade.tradeId.trim.toUpperCase

              if (key.isEmpty) {
                results(index) = Some(Left("Trade ID cannot be empty"))
                false
              } else if (seen.contains(key)) {
                results(index) =
                  Some(Left("Duplicate trade ID in input: " + trade.tradeId))
                false
              } else {
                seen += key
                true
              }
          }.map {
            case (trade, index) => (index, trade)
          }

          // STEP 2: Check IDs already stored in the database.
          val existingIds = findExistingTradeIds(
            connection,
            uniqueEntries.map(_._2.tradeId.trim)
          )

          val newEntries = uniqueEntries.filter {
            case (index, trade) =>
              if (existingIds.contains(trade.tradeId.trim.toUpperCase)) {
                results(index) =
                  Some(Left("Duplicate trade ID: " + trade.tradeId))
                false
              } else {
                true
              }
          }

          // STEP 3: Insert only new trades in batches.
          Using.resource(connection.prepareStatement(insertSql)) { statement =>
            newEntries.grouped(BatchSize).foreach { batch =>
              executeBatchWithRecovery(
                connection,
                statement,
                batch,
                results
              )
            }
          }

          // STEP 4: Commit all successful inserts.
          connection.commit()

        } catch {
          case NonFatal(exception) =>
            try connection.rollback()
            catch {
              case rollbackException: SQLException =>
                exception.addSuppressed(rollbackException)
            }

            throw exception
        }
      }

      results.zipWithIndex.map {
        case (Some(result), _) => result
        case (None, index) =>
          Left("No database result for trade at position " + index)
      }.toList

    } catch {
      case NonFatal(exception) =>
        trades.map { trade =>
          Left(
            "Database batch processing failed for " +
              trade.tradeId + ": " + exception.getMessage
          )
        }
    }
  }

  // Retrieve all trades.
  def getAllTrades(): Either[String, List[Trade]] = {
    val sql =
      """
        |SELECT Id, TradeId, Symbol, Quantity, Price, Side, Status
        |FROM dbo.Trades
        |ORDER BY Id
        |""".stripMargin

    try {
      Using.resource(DatabaseConfig.getConnection()) { connection =>
        Using.resource(connection.prepareStatement(sql)) { statement =>
          Using.resource(statement.executeQuery()) { resultSet =>
            val trades = List.newBuilder[Trade]

            while (resultSet.next()) {
              trades += Trade(
                tradeId = resultSet.getString("TradeId"),
                symbol = resultSet.getString("Symbol"),
                quantity = resultSet.getInt("Quantity"),
                price = BigDecimal(resultSet.getBigDecimal("Price")),
                side = resultSet.getString("Side"),
                status = resultSet.getString("Status"),
                id = Some(resultSet.getLong("Id"))
              )
            }

            Right(trades.result())
          }
        }
      }
    } catch {
      case NonFatal(exception) =>
        Left("Failed to retrieve trades: " + exception.getMessage)
    }
  }

  // Search trades using one or more search criteria.
  def searchTrades(
                    criteria: TradeSearchCriteria
                  ): Either[String, List[Trade]] = {

    val conditions = List(
      criteria.id.map(_ => "Id = ?"),
      criteria.tradeId.map(_ => "TradeId = ?"),
      criteria.symbol.map(_ => "Symbol = ?"),
      criteria.quantity.map(_ => "Quantity = ?"),
      criteria.side.map(_ => "Side = ?"),
      criteria.status.map(_ => "Status = ?")
    ).flatten

    val sql =
      "SELECT Id, TradeId, Symbol, Quantity, Price, Side, Status " +
        "FROM dbo.Trades " +
        (if (conditions.nonEmpty)
          "WHERE " + conditions.mkString(" AND ")
        else "") +
        " ORDER BY Id"

    try {
      Using.resource(DatabaseConfig.getConnection()) { connection =>
        Using.resource(connection.prepareStatement(sql)) { statement =>

          var parameterIndex = 1

          criteria.id.foreach { value =>
            statement.setLong(parameterIndex, value)
            parameterIndex += 1
          }

          criteria.tradeId.foreach { value =>
            statement.setString(parameterIndex, value.trim)
            parameterIndex += 1
          }

          criteria.symbol.foreach { value =>
            statement.setString(parameterIndex, value.trim)
            parameterIndex += 1
          }

          criteria.quantity.foreach { value =>
            statement.setInt(parameterIndex, value)
            parameterIndex += 1
          }

          criteria.side.foreach { value =>
            statement.setString(parameterIndex, value.trim.toUpperCase)
            parameterIndex += 1
          }

          criteria.status.foreach { value =>
            statement.setString(parameterIndex, value.trim.toUpperCase)
            parameterIndex += 1
          }

          Using.resource(statement.executeQuery()) { resultSet =>
            val trades = List.newBuilder[Trade]

            while (resultSet.next()) {
              trades += Trade(
                tradeId = resultSet.getString("TradeId"),
                symbol = resultSet.getString("Symbol"),
                quantity = resultSet.getInt("Quantity"),
                price = BigDecimal(resultSet.getBigDecimal("Price")),
                side = resultSet.getString("Side"),
                status = resultSet.getString("Status"),
                id = Some(resultSet.getLong("Id"))
              )
            }

            Right(trades.result())
          }
        }
      }
    } catch {
      case NonFatal(exception) =>
        Left("Trade search failed: " + exception.getMessage)
    }
  }
}
