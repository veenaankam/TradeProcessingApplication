
package com.tradeprocessing.serialization

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.scala.DefaultScalaModule
import com.tradeprocessing.model.{Trade, TradeResponse}

object JsonSupport {

  // Create and configure the Jackson ObjectMapper.
  private val mapper = new ObjectMapper()

  mapper.registerModule(DefaultScalaModule)

  // Convert Trade object into JSON.
  def toJson(trade: Trade): String = {
    mapper.writeValueAsString(trade)
  }

  // Convert TradeResponse object into JSON.
  def toJson(response: TradeResponse): String = {
    mapper.writeValueAsString(response)
  }

  // Convert JSON into Trade object.
  def fromJson(json: String): Trade = {

    if (json == null || json.trim.isEmpty) {
      throw new IllegalArgumentException("Trade JSON cannot be empty")
    }

    mapper.readValue(json, classOf[Trade])
  }

  // Retained for compatibility with existing callers.
  def responseToJson(response: TradeResponse): String = {
    toJson(response)
  }
}
