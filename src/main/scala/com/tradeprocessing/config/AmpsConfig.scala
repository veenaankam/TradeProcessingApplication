package com.tradeprocessing.config

object AmpsConfig {

  val connectionUri = "tcp://localhost:9007/amps/json"

  val inputTopic = "trades.input"
  val csvInputTopic = "trades.csv.input"

  val outputTopic = "trades.output"

  val clientName = "TradeProcessingClient"
}