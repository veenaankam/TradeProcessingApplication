
package com.tradeprocessing.controller

import com.tradeprocessing.model.TradeResponse
import com.tradeprocessing.service.TradeService
import com.tradeprocessing.model.TradeSearchCriteria
import com.tradeprocessing.model.Trade

object TradeController {

  def handleTradeDetails(
                          symbol: String,
                          quantity: Int,
                          price: BigDecimal,
                          side: String,
                          status: String
                        ): TradeResponse = {

    println("\nProcessing trade for symbol: " + symbol)

    val response = TradeService.processTradeDetails(
      symbol,
      quantity,
      price,
      side,
      status
    )

    println("Trade ID: " + response.tradeId)
    println("Processing status: " + response.status)
    println("Message: " + response.message)

    response
  }


  def handleGetAllTrades(): Either[String, List[Trade]] = {
    println("\nRetrieving all trades from database...")

    TradeService.getAllTrades()
  }

  def handleSearchTrades(
                          criteria: TradeSearchCriteria
                        ): Either[String, List[Trade]] = {

    println("\nSearching trades based on your criteria...")

    TradeService.searchTrades(criteria)
  }

}
