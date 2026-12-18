
package com.tradeprocessing

import com.tradeprocessing.input.ConsoleTradeInput
import com.tradeprocessing.input.ConsoleSearchInput
import com.tradeprocessing.controller.TradeController
import com.tradeprocessing.model.Trade
import com.tradeprocessing.messaging.AmpsRuntime
import com.tradeprocessing.messaging.AmpsPublisher
import com.tradeprocessing.messaging.CsvAmpsRuntime

import scala.io.StdIn
import scala.util.Try

object TradeProcessingApp {

  def main(args: Array[String]): Unit = {

    // Start the regular AMPS subscribers for console operations.
    AmpsRuntime.start()

    var running = true

    println("======================================")
    println("       TRADE PROCESSING SYSTEM")
    println("======================================")

    while (running) {

      println("\n========== MAIN MENU ==========")
      println("1. Insert One Trade")
      println("2. Insert Multiple Trades")
      println("3. Retrieve All Trades")
      println("4. Search Trades")
      println("5. Insert and Retrieve")
      println("6. Process CSV File (100,000 Trades)")
      println("7. Exit")
      println("===============================")

      print("Choose an option: ")

      StdIn.readLine() match {

        case "1" =>
          insertTrade()

        case "2" =>
          insertMultipleTrades()

        case "3" =>
          retrieveAllTrades()

        case "4" =>
          searchTrades()

        case "5" =>
          insertAndRetrieve()

        case "6" =>
          processCsvFile()

        case "7" =>
          running = false
          println("Exiting Trade Processing System...")

        case _ =>
          println("Invalid choice. Please select 1 to 7.")
      }
    }

    println("Application closed.")
  }

  // Insert one trade.
  private def insertTrade(): Unit = {

    val details = ConsoleTradeInput.readTradeDetails()

    publishTradeDetails(List(details))
  }

  // Insert multiple trades.
  private def insertMultipleTrades(): Unit = {

    readTradeCount() match {

      case Some(count) =>

        println(s"\nYou will now enter details for $count trades.")

        val trades = List.tabulate(count) { index =>

          println(s"\n========== TRADE ${index + 1} ==========")

          ConsoleTradeInput.readTradeDetails()
        }

        publishTradeDetails(trades)

      case None =>
        println("Trade insertion cancelled.")
    }
  }

  // Read and validate the number of trades.
  private def readTradeCount(): Option[Int] = {

    var count: Option[Int] = None
    var inputEnded = false

    while (count.isEmpty && !inputEnded) {

      print("How many trades do you want to insert? ")

      Option(StdIn.readLine()) match {

        case Some(input) =>

          Try(input.trim.toInt).toOption.filter(_ > 0) match {

            case Some(value) =>
              count = Some(value)

            case None =>
              println("Invalid count. Enter a whole number greater than zero.")
          }

        case None =>
          inputEnded = true
      }
    }

    count
  }

  // Common method used by single and multiple insertion.
  private def publishTradeDetails(
                                   trades: List[AmpsPublisher.TradeDetails]
                                 ): Unit = {

    val results = AmpsPublisher.publishTrades(trades)

    println("\n========== PUBLISH RESULTS ==========")

    results.zipWithIndex.foreach {

      case (Right(tradeId), index) =>
        println(s"Trade ${index + 1}: $tradeId successfully submitted to AMPS.")

      case (Left(error), index) =>
        println(s"Trade ${index + 1} failed: $error")
    }

    val successful = results.count(_.isRight)
    val failed = results.count(_.isLeft)

    println("-------------------------------------")
    println(s"Total trades     : ${results.size}")
    println(s"Successfully sent: $successful")
    println(s"Failed           : $failed")
    println("=====================================")
  }

  // Retrieve all trades.
  private def retrieveAllTrades(): Unit = {

    TradeController.handleGetAllTrades() match {

      case Right(trades) =>
        displayTrades(trades)

      case Left(error) =>
        println("Retrieval failed: " + error)
    }
  }

  // Search trades using entered criteria.
  private def searchTrades(): Unit = {

    val criteria = ConsoleSearchInput.readSearchCriteria()

    TradeController.handleSearchTrades(criteria) match {

      case Right(trades) =>
        displayTrades(trades)

      case Left(error) =>
        println("Search failed: " + error)
    }
  }

  // Insert one trade and then retrieve trades.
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

  // Process the 100,000-record CSV file.
  private def processCsvFile(): Unit = {

    val filePath = "trades_100k.csv"
    val publishBatchSize = 5000

    println("\n========== CSV TRADE PROCESSING ==========")
    println(s"Input file      : $filePath")
    println(s"Publisher batch : $publishBatchSize")

    try {
      CsvAmpsRuntime.start(
        filePath,
        publishBatchSize
      )

      println("\nCSV processing completed.")
    } catch {
      case exception: Exception =>
        println("CSV processing failed: " + exception.getMessage)
        exception.printStackTrace()
    }

    println("==========================================")
  }

  // Display retrieved trades, including the database-generated ID.
  private def displayTrades(trades: List[Trade]): Unit = {

    if (trades.isEmpty) {

      println("\nNo matching trades found.")

    } else {

      println(s"\nTotal trades found: ${trades.size}")

      trades.foreach { trade =>

        println("--------------------------------------")
        println(s"Database ID : ${trade.id.getOrElse("Not assigned")}")
        println(s"Trade ID    : ${trade.tradeId}")
        println(s"Symbol      : ${trade.symbol}")
        println(s"Quantity    : ${trade.quantity}")
        println(s"Price       : ${trade.price}")
        println(s"Side        : ${trade.side}")
        println(s"Status      : ${trade.status}")
      }

      println("--------------------------------------")
    }
  }
}
