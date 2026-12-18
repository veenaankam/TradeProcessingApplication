
package com.tradeprocessing.input

import com.tradeprocessing.validation.TradeValidator

object CsvReaderCheck {

  def main(args: Array[String]): Unit = {

    val filePath = "trades_100k_performance.csv"
    val batchSize = 5000

    var totalRows = 0
    var parsedRows = 0
    var parsingErrors = 0
    var validTrades = 0
    var rejectedTrades = 0
    var totalBatches = 0

    CsvTradeReader.readBatches(filePath, batchSize) { batch =>

      totalBatches += 1
      totalRows += batch.size

      batch.foreach {

        case Right(trade) =>
          parsedRows += 1

          TradeValidator.validate(trade) match {
            case Right(_) =>
              validTrades += 1

            case Left(error) =>
              rejectedTrades += 1
          }

        case Left(error) =>
          parsingErrors += 1
          println(error)
      }

      println(s"Batch $totalBatches completed")
    }

    println("\n========== VALIDATION SUMMARY ==========")
    println(s"Total rows          : $totalRows")
    println(s"Successfully parsed : $parsedRows")
    println(s"Parsing errors      : $parsingErrors")
    println(s"Business valid      : $validTrades")
    println(s"Business rejected   : $rejectedTrades")
    println(s"Total batches       : $totalBatches")
    println("========================================")
  }
}
