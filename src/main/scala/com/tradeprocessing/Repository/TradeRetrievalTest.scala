package com.tradeprocessing.repository

object TradeRetrievalTest {

  def main(args: Array[String]): Unit = {

    println("Retrieving trades from SQL Server...")

    TradeRepository.getAllTrades() match {

      case Right(trades) =>

        if (trades.isEmpty) {
          println("No trades found in the database.")
        } else {
          println(s"Total trades retrieved: ${trades.size}")

          trades.foreach { trade =>
            println("--------------------------------")
            println(s"Trade ID : ${trade.tradeId}")
            println(s"Symbol   : ${trade.symbol}")
            println(s"Quantity : ${trade.quantity}")
            println(s"Price    : ${trade.price}")
            println(s"Side     : ${trade.side}")
            println(s"Status   : ${trade.status}")
          }

          println("--------------------------------")
        }

      case Left(errorMessage) =>
        println("Retrieval failed: " + errorMessage)
    }
  }
}