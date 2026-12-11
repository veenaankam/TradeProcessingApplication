
package com.tradeprocessing.service

import com.tradeprocessing.model.{Trade, TradeResponse, ProcessingStatus}
import com.tradeprocessing.validation.TradeValidator
import com.tradeprocessing.repository.TradeRepository
import com.tradeprocessing.model.TradeSearchCriteria

object TradeService {


  def processTradeDetails(
                           symbol: String,
                           quantity: Int,
                           price: BigDecimal,
                           side: String,
                           status: String
                         ): TradeResponse = {

    TradeRepository.generateTradeId() match {

      case Right(tradeId) =>

        val trade = Trade(
          tradeId = tradeId,
          symbol = symbol,
          quantity = quantity,
          price = price,
          side = side,
          status = status
        )

        processTrade(trade)

      case Left(errorMessage) =>

        TradeResponse(
          tradeId = "UNKNOWN",
          status = ProcessingStatus.FAILED,
          message = errorMessage
        )
    }
  }


  def processTrade(trade: Trade): TradeResponse = {

    TradeValidator.validate(trade) match {

      case Right(validTrade) =>

        TradeRepository.insertTrade(validTrade) match {

          case Right(_) =>
            TradeResponse(
              tradeId = validTrade.tradeId,
              status = ProcessingStatus.SUCCESS,
              message = "Trade successfully inserted into database"
            )

          case Left(errorMessage) =>
            val isDuplicate = errorMessage.startsWith("Duplicate trade ID:")

            TradeResponse(
              tradeId = validTrade.tradeId,
              status =
                if (isDuplicate) ProcessingStatus.DUPLICATE
                else ProcessingStatus.FAILED,
              message = errorMessage
            )
        }

      case Left(errorMessage) =>
        TradeResponse(
          tradeId = Option(trade)
            .flatMap(t => Option(t.tradeId))
            .getOrElse("UNKNOWN"),
          status = ProcessingStatus.REJECTED,
          message = errorMessage
        )
    }
  }


  def getAllTrades(): Either[String, List[Trade]] = {
    TradeRepository.getAllTrades()
  }

  def searchTrades(
                    criteria: TradeSearchCriteria
                  ): Either[String, List[Trade]] = {
    TradeRepository.searchTrades(criteria)
  }

}
