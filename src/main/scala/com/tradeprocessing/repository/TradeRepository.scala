
package com.tradeprocessing.repository

import com.tradeprocessing.config.DatabaseConfig
import com.tradeprocessing.model.Trade

import java.sql.SQLException
import scala.util.Using

object TradeRepository {


  def generateTradeId(): Either[String, String] = {

    val sql = "SELECT NEXT VALUE FOR dbo.TradeIdSequence"

    try {

      Using.resource(DatabaseConfig.getConnection()) { connection =>

        Using.resource(connection.prepareStatement(sql)) { statement =>

          Using.resource(statement.executeQuery()) { resultSet =>

            if (resultSet.next()) {
              val number = resultSet.getInt(1)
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


  def createAndInsertTrade(
                            symbol: String,
                            quantity: Int,
                            price: BigDecimal,
                            side: String,
                            status: String
                          ): Either[String, Trade] = {

    generateTradeId() match {

      case Right(tradeId) =>

        val trade = Trade(
          tradeId = tradeId,
          symbol = symbol,
          quantity = quantity,
          price = price,
          side = side,
          status = status
        )

        insertTrade(trade) match {

          case Right(_) =>
            Right(trade)

          case Left(error) =>
            Left(error)
        }

      case Left(error) =>
        Left(error)
    }
  }



  def insertTrade(trade: Trade): Either[String, Unit] = {

    val sql =
      """
        |INSERT INTO Trades
        |(TradeId, Symbol, Quantity, Price, Side, Status)
        |VALUES (?, ?, ?, ?, ?, ?)
        |""".stripMargin

    try {

      Using.resource(DatabaseConfig.getConnection()) { connection =>

        Using.resource(connection.prepareStatement(sql)) { statement =>

          statement.setString(1, trade.tradeId)
          statement.setString(2, trade.symbol)
          statement.setInt(3, trade.quantity)
          statement.setBigDecimal(4, trade.price.bigDecimal)
          statement.setString(5, trade.side.trim.toUpperCase)
          statement.setString(6, trade.status.trim.toUpperCase)

          statement.executeUpdate()
        }
      }

      Right(())

    } catch {

      case exception: SQLException
        if exception.getErrorCode == 2627 ||
          exception.getErrorCode == 2601 =>
        Left("Duplicate trade ID: " + trade.tradeId)

      case exception: SQLException =>
        Left("Database error: " + exception.getMessage)
    }
  }


  def getAllTrades(): Either[String, List[Trade]] = {

    val sql =
      """
        |SELECT TradeId, Symbol, Quantity, Price, Side, Status
        |FROM dbo.Trades
        |ORDER BY TradeId
        |""".stripMargin

    try {
      Using.resource(DatabaseConfig.getConnection()) { connection =>

        Using.resource(connection.prepareStatement(sql)) { statement =>

          Using.resource(statement.executeQuery()) { resultSet =>

            val trades = List.newBuilder[Trade]

            while (resultSet.next()) {

              val trade = Trade(
                tradeId = resultSet.getString("TradeId"),
                symbol = resultSet.getString("Symbol"),
                quantity = resultSet.getInt("Quantity"),
                price = BigDecimal(resultSet.getBigDecimal("Price")),
                side = resultSet.getString("Side"),
                status = resultSet.getString("Status")
              )

              trades += trade
            }

            Right(trades.result())
          }
        }
      }

    } catch {
      case exception: SQLException =>
        Left("Failed to retrieve trades: " + exception.getMessage)
    }
  }


  def searchTrades(
                    criteria: com.tradeprocessing.model.TradeSearchCriteria
                  ): Either[String, List[Trade]] = {

    val conditions = List(
      criteria.tradeId.map(_ => "TradeId = ?"),
      criteria.symbol.map(_ => "Symbol = ?"),
      criteria.quantity.map(_ => "Quantity = ?"),
      criteria.side.map(_ => "Side = ?"),
      criteria.status.map(_ => "Status = ?")
    ).flatten

    val sql =
      "SELECT TradeId, Symbol, Quantity, Price, Side, Status " +
        "FROM dbo.Trades " +
        (if (conditions.nonEmpty)
          "WHERE " + conditions.mkString(" AND ")
        else "") +
        " ORDER BY TradeId"

    try {
      Using.resource(DatabaseConfig.getConnection()) { connection =>

        Using.resource(connection.prepareStatement(sql)) { statement =>

          var parameterIndex = 1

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
                status = resultSet.getString("Status")
              )
            }

            Right(trades.result())
          }
        }
      }

    } catch {
      case exception: SQLException =>
        Left("Trade search failed: " + exception.getMessage)
    }
  }


}
