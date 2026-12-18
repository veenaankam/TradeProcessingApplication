
package com.tradeprocessing.service

import com.tradeprocessing.model.{
  Trade,
  TradeResponse,
  ProcessingStatus,
  TradeSearchCriteria
}
import com.tradeprocessing.validation.TradeValidator
import com.tradeprocessing.repository.TradeRepository

import scala.util.control.NonFatal

object TradeService {

  private def tradeIdOf(trade: Trade): String =
    Option(trade)
      .flatMap(t => Option(t.tradeId))
      .map(_.trim)
      .filter(_.nonEmpty)
      .getOrElse("UNKNOWN")

  private def databaseResponse(
                                trade: Trade,
                                result: Either[String, String]
                              ): TradeResponse = {

    result match {
      case Right(tradeId) =>
        TradeResponse(
          tradeId = tradeId,
          status = ProcessingStatus.SUCCESS,
          message = "Trade successfully inserted into database"
        )

      case Left(errorMessage)
        if errorMessage.startsWith("Duplicate trade ID:") ||
          errorMessage.startsWith("Duplicate trade ID in input:") =>
        TradeResponse(
          tradeId = tradeIdOf(trade),
          status = ProcessingStatus.DUPLICATE,
          message = errorMessage
        )

      case Left(errorMessage) =>
        TradeResponse(
          tradeId = tradeIdOf(trade),
          status = ProcessingStatus.FAILED,
          message = errorMessage
        )
    }
  }

  // Process one trade.
  def processTrade(trade: Trade): TradeResponse = {

    try {
      TradeValidator.validate(trade) match {

        case Right(validTrade) =>
          TradeRepository.insertTrade(validTrade) match {
            case Right(_) =>
              TradeResponse(
                tradeId = tradeIdOf(validTrade),
                status = ProcessingStatus.SUCCESS,
                message = "Trade successfully inserted into database"
              )

            case Left(errorMessage)
              if errorMessage.startsWith("Duplicate trade ID:") =>
              TradeResponse(
                tradeId = tradeIdOf(validTrade),
                status = ProcessingStatus.DUPLICATE,
                message = errorMessage
              )

            case Left(errorMessage) =>
              TradeResponse(
                tradeId = tradeIdOf(validTrade),
                status = ProcessingStatus.FAILED,
                message = errorMessage
              )
          }

        case Left(errorMessage) =>
          TradeResponse(
            tradeId = tradeIdOf(trade),
            status = ProcessingStatus.REJECTED,
            message = errorMessage
          )
      }

    } catch {
      case NonFatal(exception) =>
        TradeResponse(
          tradeId = tradeIdOf(trade),
          status = ProcessingStatus.FAILED,
          message = "Trade processing failed: " + exception.getMessage
        )
    }
  }

  // Validate all trades, batch-insert valid ones, and return
  // exactly one response for every original input trade.
  def processTradesBatch(
                          trades: List[Trade]
                        ): List[TradeResponse] = {

    if (trades.isEmpty) return List.empty

    try {
      val validationResults =
        trades.map(trade => TradeValidator.validate(trade))

      val validTrades =
        validationResults.collect {
          case Right(validTrade) => validTrade
        }

      val databaseResults =
        if (validTrades.nonEmpty)
          TradeRepository.insertTradesBatch(validTrades)
        else
          List.empty

      val databaseIterator = databaseResults.iterator

      (trades zip validationResults).map {
        case (originalTrade, Left(errorMessage)) =>
          TradeResponse(
            tradeId = tradeIdOf(originalTrade),
            status = ProcessingStatus.REJECTED,
            message = errorMessage
          )

        case (_, Right(validTrade)) =>
          databaseIterator.nextOption() match {
            case Some(result) =>
              databaseResponse(validTrade, result)

            case None =>
              TradeResponse(
                tradeId = tradeIdOf(validTrade),
                status = ProcessingStatus.FAILED,
                message = "No database result returned for this trade"
              )
          }
      }

    } catch {
      case NonFatal(exception) =>
        trades.map { trade =>
          TradeResponse(
            tradeId = tradeIdOf(trade),
            status = ProcessingStatus.FAILED,
            message = "Batch processing failed: " + exception.getMessage
          )
        }
    }
  }

  // Retrieve all trades (existing functionality).
  def getAllTrades(): Either[String, List[Trade]] =
    TradeRepository.getAllTrades()

  // Retrieve trades page by page.
  def getTradesPage(
                     pageNumber: Int,
                     pageSize: Int
                   ): Either[String, (List[Trade], Long)] =
    TradeRepository.getTradesPage(pageNumber, pageSize)

  // Search trades (existing functionality).
  def searchTrades(
                    criteria: TradeSearchCriteria
                  ): Either[String, List[Trade]] =
    TradeRepository.searchTrades(criteria)
}
