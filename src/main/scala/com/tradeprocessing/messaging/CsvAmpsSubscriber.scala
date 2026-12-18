
package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig
import com.tradeprocessing.model.{ProcessingStatus, Trade, TradeResponse}
import com.tradeprocessing.serialization.JsonSupport
import com.tradeprocessing.service.TradeService

import scala.collection.mutable.ArrayBuffer
import scala.concurrent.Promise
import scala.util.control.NonFatal
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.{ArrayBlockingQueue, CountDownLatch, TimeUnit}
import java.util.concurrent.atomic.{AtomicLong, AtomicReference}

object CsvAmpsSubscriber {

  private val BatchSize = 5000
  private val ResponseQueueCapacity = 10000
  private val StopMessage = "__CSV_RESPONSE_PUBLISHER_STOP__"

  private val CompletionMessage =
    """{"_control":"CSV_COMPLETE"}"""

  private val AbortMessage =
    """{"_control":"CSV_ABORT"}"""

  private val TimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

  def start(ready: Promise[Unit]): Unit = {

    val inputClient = new Client("CsvTradeSubscriber")
    val responseClient = new Client("CsvResponsePublisher")

    val responseQueue =
      new ArrayBlockingQueue[String](ResponseQueueCapacity)

    val publisherReady = new CountDownLatch(1)
    val publisherFailure = new AtomicReference[Throwable](null)

    val publishedResponses = new AtomicLong(0)
    val responsePublishFailures = new AtomicLong(0)

    val publisherThread = new Thread(
      new Runnable {
        override def run(): Unit = {
          try {
            responseClient.connect(AmpsConfig.connectionUri)
            responseClient.logon()

            println("[RESPONSE WORKER] Connected to AMPS.")
            publisherReady.countDown()

            var running = true

            while (running) {
              val json = responseQueue.take()

              if (json == StopMessage) {
                running = false
              } else {
                responseClient.publish(AmpsConfig.outputTopic, json)

                val count = publishedResponses.incrementAndGet()

                if (count % 1000 == 0) {
                  println(
                    s"[RESPONSE WORKER] Published: $count"
                  )
                }
              }
            }

          } catch {
            case NonFatal(exception) =>
              responsePublishFailures.incrementAndGet()
              publisherFailure.compareAndSet(null, exception)

              println(
                "[RESPONSE WORKER ERROR] " +
                  exception.getMessage
              )

              publisherReady.countDown()

          } finally {
            try {
              responseClient.close()
            } catch {
              case NonFatal(exception) =>
                println(
                  "[RESPONSE WORKER] Close warning: " +
                    exception.getMessage
                )
            }

            println("[RESPONSE WORKER] Stopped.")
          }
        }
      },
      "csv-response-publisher"
    )

    val tradeBuffer = ArrayBuffer.empty[Trade]

    val startTime = LocalDateTime.now()
    val startNanos = System.nanoTime()

    var totalReceived = 0L
    var totalMalformed = 0L
    var totalBatches = 0L
    var totalProcessed = 0L

    var totalSuccessful = 0L
    var totalRejected = 0L
    var totalDuplicates = 0L
    var totalFailed = 0L
    var totalDatabaseNanos = 0L

    var summaryPrinted = false
    var publisherStopped = false

    def elapsedTime: String = {
      val seconds =
        (System.nanoTime() - startNanos) / 1000000000L

      val hours = seconds / 3600
      val minutes = (seconds % 3600) / 60
      val remainingSeconds = seconds % 60

      f"$hours%02d:$minutes%02d:$remainingSeconds%02d"
    }

    def checkPublisher(): Unit = {
      val failure = publisherFailure.get()

      if (failure != null) {
        throw new IllegalStateException(
          "Response publisher failed: " + failure.getMessage,
          failure
        )
      }
    }

    def enqueueResponse(json: String): Unit = {
      var enqueued = false

      while (!enqueued) {
        checkPublisher()

        enqueued =
          responseQueue.offer(json, 1, TimeUnit.SECONDS)
      }
    }

    def enqueueResponses(
                          responses: List[TradeResponse]
                        ): Unit = {

      println(
        s"[RESPONSE QUEUE] Adding ${responses.size} responses."
      )

      responses.foreach { response =>
        val json = JsonSupport.responseToJson(response)
        enqueueResponse(json)
      }

      println(
        s"[RESPONSE QUEUE] Added ${responses.size} responses."
      )
    }

    def stopPublisher(): Unit = {
      if (!publisherStopped) {
        publisherStopped = true

        if (publisherThread.isAlive) {
          if (publisherFailure.get() == null) {
            enqueueResponse(StopMessage)
          }

          publisherThread.join()
        }

        checkPublisher()

        println(
          s"[RESPONSE QUEUE COMPLETE] " +
            s"Published: ${publishedResponses.get()} | " +
            s"Publish errors: ${responsePublishFailures.get()}"
        )
      }
    }

    def printSummary(): Unit = {
      if (!summaryPrinted) {

        val finishTime = LocalDateTime.now()

        println("\n========== CSV SUBSCRIBER SUMMARY ==========")
        println(s"Started at              : ${startTime.format(TimeFormatter)}")
        println(s"Finished at             : ${finishTime.format(TimeFormatter)}")
        println(s"Elapsed time            : $elapsedTime")

        val databaseSeconds = totalDatabaseNanos / 1000000000.0
        println(f"Database processing time: $databaseSeconds%.2f seconds")

        println("--------------------------------------------")
        println(s"Messages received       : $totalReceived")
        println(s"Malformed messages      : $totalMalformed")
        println(s"Database batches        : $totalBatches")
        println(s"Trades processed        : $totalProcessed")
        println("--------------------------------------------")
        println(s"Successfully inserted   : $totalSuccessful")
        println(s"Rejected                : $totalRejected")
        println(s"Duplicates              : $totalDuplicates")
        println(s"Failed                  : $totalFailed")
        println(s"Responses published     : ${publishedResponses.get()}")
        println(s"Response publish errors : ${responsePublishFailures.get()}")
        println("============================================")

        summaryPrinted = true
      }
    }

    def processBatch(): Unit = {

      if (tradeBuffer.nonEmpty) {

        val trades = tradeBuffer.toList
        val batchNumber = totalBatches + 1

        println(
          s"\n[DATABASE START] Batch: $batchNumber | " +
            s"Trades: ${trades.size} | " +
            s"Total received: $totalReceived"
        )

        val dbStartNanos = System.nanoTime()

        val responses =
          TradeService.processTradesBatch(trades)
        responses
          .filter(_.status == ProcessingStatus.FAILED)
          .take(3)
          .foreach { response =>
            println(
              s"[DATABASE FAILURE DETAIL] ${response.tradeId}: ${response.message}"
            )
          }

        val dbSeconds =
          (System.nanoTime() - dbStartNanos) / 1000000000.0
        totalDatabaseNanos += System.nanoTime() - dbStartNanos

        if (responses.size != trades.size) {
          throw new IllegalStateException(
            s"Expected ${trades.size} responses " +
              s"but received ${responses.size}"
          )
        }

        totalBatches += 1
        totalProcessed += responses.size

        totalSuccessful += responses.count(_.status == "SUCCESS")
        totalRejected += responses.count(_.status == "REJECTED")
        totalDuplicates += responses.count(_.status == "DUPLICATE")
        totalFailed += responses.count(_.status == "FAILED")

        tradeBuffer.clear()

        println(
          f"[DATABASE COMPLETE] Batch: $batchNumber | " +
            f"Processed: ${responses.size} | " +
            f"Time: $dbSeconds%.2f seconds"
        )

        println(
          s"[DATABASE COUNTS] Inserted: $totalSuccessful | " +
            s"Rejected: $totalRejected | " +
            s"Duplicates: $totalDuplicates | " +
            s"Failed: $totalFailed"
        )

        // Queue responses instead of publishing them on the
        // CSV subscriber thread.
        enqueueResponses(responses)
      }
    }

    try {

      println("\n========== CSV SUBSCRIBER STARTING ==========")

      // Start the independent response publisher.
      publisherThread.start()

      if (!publisherReady.await(30, TimeUnit.SECONDS)) {
        checkPublisher()

        throw new IllegalStateException(
          "Response publisher did not connect within 30 seconds."
        )
      }

      checkPublisher()

      // Connect the independent CSV input subscriber.
      inputClient.connect(AmpsConfig.connectionUri)
      inputClient.logon()

      println("[CSV SUBSCRIBER] Connected successfully.")

      val messageStream =
        inputClient.subscribe(AmpsConfig.csvInputTopic)

      ready.trySuccess(())

      println("[CSV SUBSCRIBER] Listening for trades...")

      try {

        var completed = false
        var aborted = false

        while (!completed && !aborted && messageStream.hasNext()) {

          checkPublisher()

          val message = messageStream.next()

          if (message != null) {

            val payload = message.getData()

            if (payload == CompletionMessage) {

              println(
                "\n[CSV CONTROL] Completion message received."
              )

              processBatch()
              completed = true

            } else if (payload == AbortMessage) {

              println(
                "\n[CSV CONTROL] Abort message received."
              )

              processBatch()
              aborted = true

            } else {

              totalReceived += 1

              try {
                val trade: Trade =
                  JsonSupport.fromJson(payload)

                tradeBuffer += trade

              } catch {
                case NonFatal(exception) =>
                  totalMalformed += 1

                  println(
                    s"[MALFORMED MESSAGE] ${exception.getMessage}"
                  )
              }

              if (totalReceived % 1000 == 0) {
                println(
                  s"[CSV RECEIVE PROGRESS] " +
                    s"Received: $totalReceived | " +
                    s"Buffered: ${tradeBuffer.size} | " +
                    s"Elapsed: $elapsedTime"
                )
              }

              if (tradeBuffer.size >= BatchSize) {
                processBatch()
              }
            }
          }
        }

        if (aborted) {
          throw new IllegalStateException(
            "CSV processing was aborted by the publisher."
          )
        }

        if (!completed) {
          throw new IllegalStateException(
            "CSV subscriber stopped before receiving CSV_COMPLETE."
          )
        }

      } finally {
      println(
        "[CSV SUBSCRIBER] Finished reading the stream. " +
          "The input client will be closed after the summary."
      )
    }

      println("\n[CSV SUBSCRIBER] Finished receiving messages.")

      // Wait until every queued response has been published.
      stopPublisher()

      printSummary()

    } catch {

      case NonFatal(exception) =>

        ready.tryFailure(exception)

        println(
          "\n[CSV SUBSCRIBER ERROR] " + exception.getMessage
        )

        throw exception

    } finally {

      try {
        if (publisherThread.isAlive) {
          stopPublisher()
        }
      } catch {
        case NonFatal(exception) =>
          println(
            "[RESPONSE SHUTDOWN ERROR] " + exception.getMessage
          )
      }

      printSummary()

      try {
        inputClient.close()
        println("[CSV SUBSCRIBER] Input client closed.")
      } catch {
        case NonFatal(exception) =>
          println(
            "[CSV SUBSCRIBER] Close warning: " +
              exception.getMessage
          )
      }
    }
  }

  def main(args: Array[String]): Unit = {
    start(Promise[Unit]())
  }
}
