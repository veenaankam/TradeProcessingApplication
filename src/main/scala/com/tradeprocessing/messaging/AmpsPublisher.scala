
package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig
import com.tradeprocessing.input.ConsoleTradeInput
import com.tradeprocessing.model.Trade
import com.tradeprocessing.repository.TradeRepository
import com.tradeprocessing.serialization.JsonSupport

import scala.util.control.NonFatal

object AmpsPublisher {

  // Five fields representing one trade.
  type TradeDetails = (String, Int, BigDecimal, String, String)

  // Publish multiple trades using one AMPS connection.
  def publishTrades(
                     trades: List[TradeDetails]
                   ): List[Either[String, String]] = {

    // Nothing to publish.
    if (trades.isEmpty) {
      return Nil
    }

    try {
      val client = new Client("TradePublisher")

      try {

        // Connect to AMPS only once.
        val connectionResult: Either[String, Unit] =
          try {
            client.connect(AmpsConfig.connectionUri)
            client.logon()

            println("Publisher connected successfully!")
            Right(())

          } catch {
            case NonFatal(exception) =>
              Left("Unable to connect to AMPS: " + exception.getMessage)
          }

        connectionResult match {

          // If connection fails, none of the trades can be published.
          case Left(error) =>
            List.fill(trades.size)(Left(error))

            // Process each trade separately.
          case Right(_) =>
            trades.map { details =>
              publishOneTrade(client, details)
            }
        }

      } finally {
        // Always attempt to close the client.
        try {
          client.close()
        } catch {
          case NonFatal(exception) =>
            println("Warning: Error while closing AMPS client: " +
              exception.getMessage)
        }
      }

    } catch {
      case NonFatal(exception) =>
        List.fill(trades.size)(
          Left("Unable to initialize AMPS publisher: " +
            exception.getMessage)
        )
    }
  }

  // Generate an ID, create JSON, and publish one trade.
  private def publishOneTrade(
                               client: Client,
                               details: TradeDetails
                             ): Either[String, String] = {

    try {
      val (symbol, quantity, price, side, status) = details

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

          client.publish(AmpsConfig.inputTopic, tradeJson)

          println("Trade published successfully!")
          println(tradeJson)

          Right(tradeId)

        case Left(error) =>
          Left("Unable to generate Trade ID: " + error)
      }

    } catch {
      case NonFatal(exception) =>
        Left("Unable to publish trade: " + exception.getMessage)
    }
  }

  // Compatibility method for existing single-trade callers.
  def publishTrade(
                    symbol: String,
                    quantity: Int,
                    price: BigDecimal,
                    side: String,
                    status: String
                  ): Either[String, String] = {

    publishTrades(List((symbol, quantity, price, side, status))).head
  }

  // Standalone testing entry point.
  def main(args: Array[String]): Unit = {

    val details = ConsoleTradeInput.readTradeDetails()

    publishTrades(List(details)).foreach {
      case Right(tradeId) =>
        println(s"Trade $tradeId submitted to AMPS.")

      case Left(error) =>
        println(error)
    }
  }
}
