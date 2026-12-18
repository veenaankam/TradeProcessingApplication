
package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig
import com.tradeprocessing.serialization.JsonSupport
import com.tradeprocessing.model.Trade
import com.tradeprocessing.service.TradeService

import scala.concurrent.Promise
import scala.util.control.NonFatal

object AmpsSubscriber {

  def start(ready: Promise[Unit]): Unit = {

    val client = new Client(AmpsConfig.clientName)

    try {
      println("Connecting to AMPS...")

      client.connect(AmpsConfig.connectionUri)
      client.logon()

      println("Connected to AMPS successfully!")
      println(s"Subscribing to topic: ${AmpsConfig.inputTopic}")

      val messageStream = client.subscribe(AmpsConfig.inputTopic)

      // Signal that the subscriber is ready.
      ready.trySuccess(())

      println("Subscriber is listening for messages...")
      println("Waiting for incoming trades...\n")

      try {
        while (messageStream.hasNext()) {

          val message = messageStream.next()

          // AMPS may return null when the stream read times out.
          if (message == null) {
            println("No message received yet. Continuing to listen...")
          } else {

            println("========== MESSAGE RECEIVED ==========")
            println(s"Topic   : ${message.getTopic()}")
            println(s"Payload : ${message.getData()}")
            println("======================================")

            try {
              val trade: Trade =
                JsonSupport.fromJson(message.getData())

              println(s"Converted Trade: $trade")

              val response = TradeService.processTrade(trade)

              println("\n========== PROCESSING RESULT ==========")
              println(s"Trade ID : ${response.tradeId}")
              println(s"Status   : ${response.status}")
              println(s"Message  : ${response.message}")
              println("======================================")

              val responseJson =
                JsonSupport.responseToJson(response)

              client.publish(AmpsConfig.outputTopic, responseJson)

              println("Processing response published to AMPS:")
              println(responseJson)

            } catch {
              case NonFatal(exception) =>
                println(
                  "Error processing incoming message: " +
                    exception.getMessage
                )
                exception.printStackTrace()
            }
          }
        }
      } finally {
        messageStream.close()
      }

    } catch {
      case NonFatal(exception) =>
        ready.tryFailure(exception)

        println("Subscriber error: " + exception.getMessage)
        exception.printStackTrace()

        // Allow AmpsRuntime to detect subscriber failure.
        throw exception

    } finally {
      try {
        client.close()
        println("AMPS subscriber client closed.")
      } catch {
        case NonFatal(exception) =>
          println(
            "Warning while closing AMPS subscriber: " +
              exception.getMessage
          )
      }
    }
  }

  def main(args: Array[String]): Unit = {
    start(Promise[Unit]())
  }
}
