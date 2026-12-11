
package com.tradeprocessing

import com.tradeprocessing.input.ConsoleTradeInput
import com.tradeprocessing.input.ConsoleSearchInput
import com.tradeprocessing.controller.TradeController
import com.tradeprocessing.model.{Trade, TradeResponse, ProcessingStatus}
import scala.io.StdIn
import com.tradeprocessing.messaging.AmpsRuntime
import com.tradeprocessing.messaging.AmpsPublisher

object TradeProcessingApp {

  def main(args: Array[String]): Unit = {
    AmpsRuntime.start()
    var running = true

    println("======================================")
    println("       TRADE PROCESSING SYSTEM")
    println("======================================")

    while (running) {

      println("\n========== MAIN MENU ==========")
      println("1. Insert Trade")
      println("2. Retrieve All Trades")
      println("3. Search Trades")
      println("4. Insert and Retrieve")
      println("5. Exit")
      println("===============================")

      print("Choose an option: ")

      StdIn.readLine() match {

        case "1" =>
          insertTrade()

        case "2" =>
          retrieveAllTrades()

        case "3" =>
          searchTrades()

        case "4" =>
          insertAndRetrieve()

        case "5" =>
          running = false
          println("Exiting Trade Processing System...")

        case _ =>
          println("Invalid choice. Please select 1 to 5.")
      }
    }

    println("Application closed.")
  }

  private def insertTrade(): Unit = {

    val (symbol, quantity, price, side, status) =
      ConsoleTradeInput.readTradeDetails()

    AmpsPublisher.publishTrade(
      symbol, quantity, price, side, status
    ) match {

      case Right(tradeId) =>
        println(s"\nTrade $tradeId successfully submitted to AMPS.")

      case Left(error) =>
        println("\nTrade submission failed: " + error)
    }
  }
  private def retrieveAllTrades(): Unit = {

    TradeController.handleGetAllTrades() match {
      case Right(trades) =>
        displayTrades(trades)

      case Left(error) =>
        println("Retrieval failed: " + error)
    }
  }

  private def searchTrades(): Unit = {

    val criteria =
      ConsoleSearchInput.readSearchCriteria()

    TradeController.handleSearchTrades(criteria) match {
      case Right(trades) =>
        displayTrades(trades)

      case Left(error) =>
        println("Search failed: " + error)
    }
  }

  private def insertAndRetrieve(): Unit = {

    insertTrade()

    println("\nWhat would you like to retrieve?")
    println("1. All trades")
    println("2. Specific trades")

    print("Choose an option: ")

    StdIn.readLine() match {
      case "1" =>
        retrieveAllTrades()

      case "2" =>
        searchTrades()

      case _ =>
        println("Invalid choice. Returning to main menu.")
    }
  }

  private def displayResponse(response: TradeResponse): Unit = {

    println("\n========== INSERT RESULT ==========")
    println(s"Trade ID : ${response.tradeId}")
    println(s"Status   : ${response.status}")
    println(s"Message  : ${response.message}")
    println("===================================")
  }

  private def displayTrades(trades: List[Trade]): Unit = {

    if (trades.isEmpty) {
      println("\nNo matching trades found.")
    } else {

      println(s"\nTotal trades found: ${trades.size}")

      trades.foreach { trade =>
        println("--------------------------------------")
        println(s"Trade ID : ${trade.tradeId}")
        println(s"Symbol   : ${trade.symbol}")
        println(s"Quantity : ${trade.quantity}")
        println(s"Price    : ${trade.price}")
        println(s"Side     : ${trade.side}")
        println(s"Status   : ${trade.status}")
      }

      println("--------------------------------------")
    }
  }
}
