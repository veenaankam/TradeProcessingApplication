
package com.tradeprocessing.messaging

import com.crankuptheamps.client.Client
import com.tradeprocessing.config.AmpsConfig
import com.tradeprocessing.input.ConsoleTradeInput
import com.tradeprocessing.model.Trade
import com.tradeprocessing.serialization.JsonSupport

import scala.util.control.NonFatal

object AmpsPublisher {

  // Six fields representing one trade, including the user-provided Trade ID.
  type TradeDetails = (String, String, Int, BigDecimal, String, String)

  // Publish multiple trades using one AMPS connection.
  def publishTrades(
                     trades: List[TradeDetails]
                   ): List[Either[String, String]] = {

    if (trades.isEmpty) {
      return Nil
    }

    try {
      val client = new Client("TradePublisher")

      try {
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
          case Left(error) =>
            List.fill(trades.size)(Left(error))

          case Right(_) =>
            trades.map { details =>
              publishOneTrade(client, details)
            }
        }

      } finally {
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

  // Create JSON and publish one trade.
  private def publishOneTrade(
                               client: Client,
                               details: TradeDetails
                             ): Either[String, String] = {

    try {
      val (tradeId, symbol, quantity, price, side, status) = details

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

    } catch {
      case NonFatal(exception) =>
        Left("Unable to publish trade: " + exception.getMessage)
    }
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
