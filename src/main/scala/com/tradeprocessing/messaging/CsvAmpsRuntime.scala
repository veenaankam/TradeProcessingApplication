
package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig

import scala.concurrent.{Await, ExecutionContext, Future, Promise}
import scala.concurrent.duration._
import scala.util.control.NonFatal

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object CsvAmpsRuntime {

  private implicit val executionContext: ExecutionContext =
    ExecutionContext.global

  private val TimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

  private val AbortMessage =
    """{"_control":"CSV_ABORT"}"""

  private def sendAbortMessage(): Unit = {

    val client = new Client("CsvAbortPublisher")

    try {
      client.connect(AmpsConfig.connectionUri)
      client.logon()

      client.publish(
        AmpsConfig.csvInputTopic,
        AbortMessage
      )

      println("CSV_ABORT message published.")

    } finally {
      try {
        client.close()
      } catch {
        case NonFatal(exception) =>
          println("Warning closing abort publisher: " + exception.getMessage)
      }
    }
  }

  def start(filePath: String, publishBatchSize: Int): Unit = {

    require(filePath != null && filePath.trim.nonEmpty,
      "CSV file path cannot be empty")

    require(publishBatchSize > 0,
      "Publisher batch size must be greater than zero")

    val startTime = LocalDateTime.now()
    val startNanos = System.nanoTime()

    val subscriberReady = Promise[Unit]()

    def elapsedTime: String = {
      val seconds = (System.nanoTime() - startNanos) / 1000000000L
      val hours = seconds / 3600
      val minutes = (seconds % 3600) / 60
      val remainingSeconds = seconds % 60

      f"$hours%02d:$minutes%02d:$remainingSeconds%02d"
    }

    println("\n==========================================")
    println("       CSV TRADE PROCESSING STARTED")
    println("==========================================")
    println(s"Input file      : $filePath")
    println(s"Publisher batch : $publishBatchSize")
    println(s"Started at      : ${startTime.format(TimeFormatter)}")
    println("==========================================")

    val subscriberFuture: Future[Unit] = Future {
      CsvAmpsSubscriber.start(subscriberReady)
    }

    try {
      Await.result(subscriberReady.future, 30.seconds)

      println("\nCSV subscriber is ready.")
      println("Starting CSV publisher...")

      CsvAmpsPublisher.publishCsv(filePath, publishBatchSize)

      println("\nCSV publisher finished.")
      println("Waiting for database processing to finish...")

      Await.result(subscriberFuture, Duration.Inf)

      val finishTime = LocalDateTime.now()

      println("\n==========================================")
      println("       CSV PROCESSING COMPLETED")
      println("==========================================")
      println(s"Started at  : ${startTime.format(TimeFormatter)}")
      println(s"Finished at : ${finishTime.format(TimeFormatter)}")
      println(s"Total time  : $elapsedTime")
      println("Status      : SUCCESS")
      println("==========================================")

    } catch {
      case NonFatal(exception) =>

        println("\nCSV PROCESSING FAILED: " + exception.getMessage)

        // Attempt to release the subscriber if publishing failed.
        try {
          sendAbortMessage()
        } catch {
          case NonFatal(abortException) =>
            println(
              "Could not send CSV_ABORT: " + abortException.getMessage
            )
        }

        // Do not wait forever if AMPS cannot deliver the abort message.
        try {
          Await.ready(subscriberFuture, 30.seconds)
        } catch {
          case NonFatal(waitException) =>
            println(
              "Subscriber did not stop within 30 seconds: " +
                waitException.getMessage
            )
        }

        throw exception
    }
  }
}
