
package com.tradeprocessing.input

import scala.io.StdIn
import scala.util.Try

object ConsoleTradeInput {

  private def readText(prompt: String): String = {
    print(prompt)
    Option(StdIn.readLine()).getOrElse("")
  }

  private def readTradeId(): String = {
    var tradeId = ""

    while (tradeId.trim.isEmpty) {
      tradeId = readText("Trade ID: ").trim

      if (tradeId.isEmpty) {
        println("Trade ID cannot be empty. Please enter a valid Trade ID.")
      }
    }

    tradeId
  }

  private def readQuantity(): Int = {
    var quantity: Option[Int] = None

    while (quantity.isEmpty) {
      val input = readText("Quantity: ")
      val parsed: Try[Int] = Try(input.trim.toInt)

      parsed match {
        case scala.util.Success(value) if value > 0 =>
          quantity = Some(value)

        case _ =>
          println("Invalid quantity. Enter a whole number greater than zero.")
      }
    }

    quantity.get
  }

  private def readPrice(): BigDecimal = {
    var price: Option[BigDecimal] = None

    while (price.isEmpty) {
      val input = readText("Price: ")
      val parsed: Try[BigDecimal] = Try(BigDecimal(input.trim))

      parsed match {
        case scala.util.Success(value) if value > 0 =>
          price = Some(value)

        case _ =>
          println("Invalid price. Enter a number greater than zero.")
      }
    }

    price.get
  }

  def readTradeDetails():
  (String, String, Int, BigDecimal, String, String) = {

    println("\n===== ENTER TRADE DETAILS =====")

    val tradeId = readTradeId()
    val symbol = readText("Symbol: ")
    val quantity = readQuantity()
    val price = readPrice()
    val side = readText("Side (BUY/SELL): ")
    val status = readText("Status (NEW): ")

    (
      tradeId,
      symbol,
      quantity,
      price,
      side,
      if (status.trim.isEmpty) "NEW" else status
    )
  }
}
