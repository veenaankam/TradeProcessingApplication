
package com.tradeprocessing.input

import com.tradeprocessing.model.TradeSearchCriteria
import scala.io.StdIn
import scala.util.Try

object ConsoleSearchInput {

  private def readOptionalText(prompt: String): Option[String] = {
    print(prompt)
    Option(StdIn.readLine())
      .map(_.trim)
      .filter(_.nonEmpty)
  }

  private def readOptionalId(): Option[Long] = {
    var id: Option[Long] = None
    var completed = false

    while (!completed) {
      val input = readOptionalText(
        "Database ID (press Enter to skip): "
      )

      input match {
        case None =>
          completed = true

        case Some(value) =>
          Try(value.toLong) match {
            case scala.util.Success(number) if number > 0 =>
              id = Some(number)
              completed = true

            case _ =>
              println("Enter a valid positive database ID.")
          }
      }
    }

    id
  }

  private def readOptionalQuantity(): Option[Int] = {
    var quantity: Option[Int] = None
    var completed = false

    while (!completed) {
      val input = readOptionalText(
        "Quantity (press Enter to skip): "
      )

      input match {
        case None =>
          completed = true

        case Some(value) =>
          Try(value.toInt) match {
            case scala.util.Success(number) if number > 0 =>
              quantity = Some(number)
              completed = true

            case _ =>
              println("Enter a valid positive whole number.")
          }
      }
    }

    quantity
  }

  def readSearchCriteria(): TradeSearchCriteria = {

    println("\n========== TRADE SEARCH ==========")
    println("Enter the fields you want to search.")
    println("Press Enter to skip any field.\n")

    val id = readOptionalId()
    val tradeId = readOptionalText("Trade ID: ")
    val symbol = readOptionalText("Symbol: ")
    val quantity = readOptionalQuantity()
    val side = readOptionalText("Side (BUY/SELL): ")
    val status = readOptionalText("Status (NEW): ")

    TradeSearchCriteria(
      id = id,
      tradeId = tradeId,
      symbol = symbol,
      quantity = quantity,
      side = side,
      status = status
    )
  }
}
