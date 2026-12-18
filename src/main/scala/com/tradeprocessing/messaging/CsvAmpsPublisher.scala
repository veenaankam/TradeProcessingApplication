
package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig
import com.tradeprocessing.input.CsvTradeReader
import com.tradeprocessing.model.Trade
import com.tradeprocessing.serialization.JsonSupport

import scala.util.control.NonFatal
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object CsvAmpsPublisher {

  private val CompletionMessage =
    """{"_control":"CSV_COMPLETE"}"""

  private val TimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

  private def publishBatch(
                            client: Client,
                            trades: List[Trade]
                          ): Long = {

    var published = 0L

    trades.foreach { trade =>
      try {
        val json = JsonSupport.toJson(trade)
        client.publish(AmpsConfig.csvInputTopic, json)
        published += 1
      } catch {
        case NonFatal(exception) =>
          throw new RuntimeException(
            s"Failed to publish trade ${trade.tradeId}: ${exception.getMessage}",
            exception
          )
      }
    }

    published
  }

  def publishCsv(filePath: String, batchSize: Int): Unit = {

    require(filePath != null && filePath.trim.nonEmpty,
      "CSV file path cannot be empty")

    require(batchSize > 0,
      "Publisher batch size must be positive")

    val client = new Client("CsvTradePublisher")
    val startTime = LocalDateTime.now()
    val startNanos = System.nanoTime()

    var totalRowsRead = 0L
    var totalParsed = 0L
    var totalPublished = 0L
    var totalParseFailures = 0L
    var totalBatches = 0L

    def elapsedTime: String = {
      val seconds = (System.nanoTime() - startNanos) / 1000000000L
      val hours = seconds / 3600
      val minutes = (seconds % 3600) / 60
      val remainingSeconds = seconds % 60

      f"$hours%02d:$minutes%02d:$remainingSeconds%02d"
    }

    try {
      println("\n========== CSV PUBLISHER STARTING ==========")
      println(s"Started at : ${startTime.format(TimeFormatter)}")
      println(s"Input file : $filePath")
      println(s"Batch size : $batchSize")

      client.connect(AmpsConfig.connectionUri)
      client.logon()

      println("CSV publisher connected successfully.")

      CsvTradeReader.readBatches(filePath, batchSize) { batch =>

        totalBatches += 1
        totalRowsRead += batch.size

        val validTrades = batch.collect {
          case Right(trade) => trade
        }

        totalParsed += validTrades.size
        totalParseFailures += batch.count(_.isLeft)

        totalPublished += publishBatch(client, validTrades)

        println(
          s"[PUBLISH PROGRESS] Batch: $totalBatches | " +
            s"Read: $totalRowsRead | " +
            s"Parsed: $totalParsed | " +
            s"Published: $totalPublished | " +
            s"Parse errors: $totalParseFailures | " +
            s"Elapsed: ${elapsedTime}"
        )
      }

      // This marker is sent only after the reader and all publishes finish.
      client.publish(
        AmpsConfig.csvInputTopic,
        CompletionMessage
      )

      println("\nCSV completion message published.")

      println("\n========== CSV PUBLISH SUMMARY ==========")
      println(s"Total batches       : $totalBatches")
      println(s"Total rows read     : $totalRowsRead")
      println(s"Successfully parsed : $totalParsed")
      println(s"Successfully sent   : $totalPublished")
      println(s"CSV parse failures  : $totalParseFailures")
      println(s"Elapsed time        : ${elapsedTime}")
      println("=========================================")

    } catch {
      case NonFatal(exception) =>
        println("\nCSV publisher failed: " + exception.getMessage)
        throw exception

    } finally {
      try {
        client.close()
        println("CSV publisher disconnected.")
      } catch {
        case NonFatal(exception) =>
          println("Warning while closing publisher: " + exception.getMessage)
      }
    }
  }
}
