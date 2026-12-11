
package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig
import com.tradeprocessing.input.ConsoleTradeInput
import com.tradeprocessing.model.Trade
import com.tradeprocessing.repository.TradeRepository
import com.tradeprocessing.serialization.JsonSupport
import scala.util.control.NonFatal

object AmpsPublisher {

  // Reusable publishing method for the main application
  def publishTrade(
                    symbol: String,
                    quantity: Int,
                    price: BigDecimal,
                    side: String,
                    status: String
                  ): Either[String, String] = {

    TradeRepository.generateTradeId() match {

      case Right(tradeId) =>

        val trade = Trade(
          tradeId = tradeId,
          symbol = symbol,
          quantity = quantity,
          price = price,
          side = side,
          status = status
        )

        val tradeJson = JsonSupport.toJson(trade)
        val client = new Client("TradePublisher")

        try {
          client.connect(AmpsConfig.connectionUri)
          client.logon()

          println("Publisher connected successfully!")

          client.publish(AmpsConfig.inputTopic, tradeJson)

          println("Trade published successfully!")
          println(tradeJson)

          Right(tradeId)

        } catch {
          case NonFatal(exception) =>
            Left("Unable to publish trade: " + exception.getMessage)

        } finally {
          client.close()
        }

      case Left(error) =>
        Left("Unable to generate Trade ID: " + error)
    }
  }

  // Standalone testing entry point
  def main(args: Array[String]): Unit = {

    val (symbol, quantity, price, side, status) =
      ConsoleTradeInput.readTradeDetails()

    publishTrade(symbol, quantity, price, side, status) match {

      case Right(tradeId) =>
        println(s"Trade $tradeId submitted to AMPS.")

      case Left(error) =>
        println(error)
    }
  }
}
