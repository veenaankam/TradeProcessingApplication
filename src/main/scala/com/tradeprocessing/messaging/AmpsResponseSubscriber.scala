
package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig
import scala.concurrent.Promise

object AmpsResponseSubscriber {

  def start(ready: Promise[Unit]): Unit = {

    val client = new Client("TradeResponseSubscriber")

    try {
      println("Connecting to AMPS...")

      client.connect(AmpsConfig.connectionUri)
      client.logon()

      println("Connected successfully!")

      println(s"Subscribing to: ${AmpsConfig.outputTopic}")

      val messageStream = client.subscribe(AmpsConfig.outputTopic)

      // Signal that the response subscriber is ready
      ready.trySuccess(())

      println("Waiting for processing responses...\n")

      try {
        while (messageStream.hasNext()) {

          val message = messageStream.next()

          println("========== RESPONSE RECEIVED ==========")
          println(s"Topic   : ${message.getTopic()}")
          println(s"Payload : ${message.getData()}")
          println("======================================")
        }
      } finally {
        messageStream.close()
      }

    } catch {
      case exception: Exception =>
        ready.tryFailure(exception)
        println("Response subscriber error: " + exception.getMessage)
        exception.printStackTrace()

    } finally {
      client.close()
      println("Response subscriber client closed.")
    }
  }

  def main(args: Array[String]): Unit = {
    start(Promise[Unit]())
  }
}
