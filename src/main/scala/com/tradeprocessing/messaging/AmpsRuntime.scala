
package com.tradeprocessing.messaging

import scala.concurrent.{ExecutionContext, Future, Promise, Await}
import scala.concurrent.duration._
import java.util.concurrent.Executors
import scala.util.{Success, Failure}
import scala.util.control.NonFatal

object AmpsRuntime {

  // Two threads run the blocking subscribers.
  // Additional threads handle Future coordination and callbacks.
  private val executorService =
    Executors.newFixedThreadPool(4)

  private implicit val executionContext: ExecutionContext =
    ExecutionContext.fromExecutorService(executorService)

  def start(): Unit = {

    println("\nStarting AMPS subscribers...")

    val tradeSubscriberReady = Promise[Unit]()
    val responseSubscriberReady = Promise[Unit]()

    try {

      // Start the trade subscriber.
      val tradeSubscriberFuture = Future {
        AmpsSubscriber.start(tradeSubscriberReady)
      }

      // Start the response subscriber.
      val responseSubscriberFuture = Future {
        AmpsResponseSubscriber.start(responseSubscriberReady)
      }

      // Wait until both subscribers are ready.
      val bothReady = for {
        _ <- tradeSubscriberReady.future
        _ <- responseSubscriberReady.future
      } yield ()

      // A failure before readiness is propagated through its Promise.
      Await.result(bothReady, 30.seconds)

      println("\nBoth AMPS subscribers are ready!")

      // Monitor the trade subscriber.
      tradeSubscriberFuture.onComplete {
        case Success(_) =>
          println("Trade subscriber has stopped.")

        case Failure(exception) =>
          println(
            "Trade subscriber terminated unexpectedly: " +
              exception.getMessage
          )
      }

      // Monitor the response subscriber.
      responseSubscriberFuture.onComplete {
        case Success(_) =>
          println("Response subscriber has stopped.")

        case Failure(exception) =>
          println(
            "Response subscriber terminated unexpectedly: " +
              exception.getMessage
          )
      }

    } catch {
      case NonFatal(exception) =>

        println(
          "AMPS subscriber startup failed: " +
            exception.getMessage
        )

        executorService.shutdownNow()

        throw exception
    }
  }
}
