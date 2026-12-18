
package com.tradeprocessing.input

import com.tradeprocessing.messaging.CsvAmpsRuntime

object CsvTradeProcessingApp {

  def main(args: Array[String]): Unit = {

    val filePath = "trades_100k_performance.csv"

    val publishBatchSize = 5000

    println("========== CSV TRADE PROCESSING ==========")
    println(s"Input file         : $filePath")
    println(s"Publisher batch    : $publishBatchSize")

    CsvAmpsRuntime.start(
      filePath,
      publishBatchSize
    )

    println("========== PROCESSING FINISHED ==========")
  }
}
