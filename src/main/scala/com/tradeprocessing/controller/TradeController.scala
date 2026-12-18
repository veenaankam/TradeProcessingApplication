
package com.tradeprocessing.controller

import com.tradeprocessing.service.TradeService
import com.tradeprocessing.model.{Trade, TradeSearchCriteria}

object TradeController {

  // Retrieve all trades (existing functionality).
  def handleGetAllTrades(): Either[String, List[Trade]] = {

    println("\nRetrieving all trades from database...")

    TradeService.getAllTrades()
  }

  // Retrieve trades page by page.
  def handleGetTradesPage(
                           pageNumber: Int,
                           pageSize: Int
                         ): Either[String, (List[Trade], Long)] = {

    println(
      s"\nRetrieving page $pageNumber ($pageSize records per page)..."
    )

    TradeService.getTradesPage(pageNumber, pageSize)
  }

  // Search trades using entered criteria (existing functionality).
  def handleSearchTrades(
                          criteria: TradeSearchCriteria
                        ): Either[String, List[Trade]] = {

    println("\nSearching trades based on your criteria...")

    TradeService.searchTrades(criteria)
  }
}
