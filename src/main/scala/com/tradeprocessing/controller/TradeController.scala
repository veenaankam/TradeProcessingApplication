
package com.tradeprocessing.controller

import com.tradeprocessing.service.TradeService
import com.tradeprocessing.model.TradeSearchCriteria
import com.tradeprocessing.model.Trade

object TradeController {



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
