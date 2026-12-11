package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig

object AmpsConnectionTest {

  def main(args: Array[String]): Unit = {

    val client = new Client(AmpsConfig.clientName)

    try {
      println("Connecting to AMPS...")

      client.connect(AmpsConfig.connectionUri)

      println("Successfully connected to AMPS!")
      println(s"Connection URI: ${AmpsConfig.connectionUri}")

    } finally {
      client.close()
      println("AMPS client closed.")
    }
  }
}