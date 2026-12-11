package com.tradeprocessing

import com.tradeprocessing.model.Trade
import com.tradeprocessing.serialization.JsonSupport

object JsonTest {

  def main(args: Array[String]): Unit = {

    // 1. Create a Scala Trade object
    val trade = Trade(
      tradeId = "TRD10001",
      symbol = "AAPL",
      quantity = 100,
      price = BigDecimal("185.50"),
      side = "BUY",
      status = "NEW"
    )

    // 2. Convert Scala object into JSON
    val json = JsonSupport.toJson(trade)

    println("JSON Output:")
    println(json)

    // 3. Convert JSON back into a Scala object
    val convertedTrade = JsonSupport.fromJson(json)

    println("\nConverted Scala Object:")
    println(convertedTrade)
  }
}