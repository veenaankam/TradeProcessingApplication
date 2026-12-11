
package com.tradeprocessing.messaging

import scala.concurrent.{ExecutionContext, Future, Promise, Await}
import scala.concurrent.duration._
import java.util.concurrent.Executors

object AmpsRuntime {

  private val executionContext =
    ExecutionContext.fromExecutorService(
      Executors.newFixedThreadPool(2)
    )

  def start(): Unit = {

    println("\nStarting AMPS subscribers...")

    // Create readiness promises
    val tradeSubscriberReady = Promise[Unit]()
    val responseSubscriberReady = Promise[Unit]()

    // Start trade subscriber in background
    Future {
      AmpsSubscriber.start(tradeSubscriberReady)
    }(executionContext)

    // Start response subscriber in background
    Future {
      AmpsResponseSubscriber.start(responseSubscriberReady)
    }(executionContext)

    // Wait until both subscribers are ready
    try {

      Await.result(
        tradeSubscriberReady.future,
        30.seconds
      )

      Await.result(
        responseSubscriberReady.future,
        30.seconds
      )

      println("\nBoth AMPS subscribers are ready!")

    } catch {
      case exception: Exception =>
        println("AMPS subscriber startup failed: " + exception.getMessage)
        throw exception
    }
  }
}
