
package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig

import scala.concurrent.Promise
import scala.util.control.NonFatal

object AmpsResponseSubscriber {

  def start(ready: Promise[Unit]): Unit = {

    val client = new Client("TradeResponseSubscriber")

    var totalResponses = 0L

    try {

      println("Connecting to AMPS...")

      client.connect(AmpsConfig.connectionUri)
      client.logon()

      println("Connected successfully!")

      println(
        s"Subscribing to: ${AmpsConfig.outputTopic}"
      )

      val messageStream =
        client.subscribe(AmpsConfig.outputTopic)

      ready.trySuccess(())

      println("Response subscriber is listening...\n")

      try {

        while (messageStream.hasNext()) {

          val message = messageStream.next()

          // AMPS may return null when no message arrives
          // during the current stream read.
          if (message != null) {

            totalResponses += 1

            // Avoid printing every response.
            // Print progress after every 1,000 responses.
            if (totalResponses % 1000 == 0) {

              println(
                s"[AMPS RESPONSE PROGRESS] " +
                  s"Total responses received: $totalResponses"
              )
            }
          }
        }

      } finally {
        messageStream.close()
      }

    } catch {

      case NonFatal(exception) =>

        ready.tryFailure(exception)

        println(
          "Response subscriber error: " +
            exception.getMessage
        )

        exception.printStackTrace()

        throw exception

    } finally {

      try {

        client.close()

        println(
          s"Response subscriber closed. " +
            s"Total responses received: $totalResponses"
        )

      } catch {

        case NonFatal(exception) =>
          println(
            "Warning while closing response subscriber: " +
              exception.getMessage
          )
      }
    }
  }

  def main(args: Array[String]): Unit = {
    start(Promise[Unit]())
  }
}
