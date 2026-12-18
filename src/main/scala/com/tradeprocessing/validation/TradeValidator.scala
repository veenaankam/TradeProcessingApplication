
package com.tradeprocessing.validation

import com.tradeprocessing.model.Trade

object TradeValidator {

  def validate(trade: Trade): Either[String, Trade] = {

    if (trade == null) {
      Left("Trade data cannot be null")

    } else if (Option(trade.tradeId).forall(_.trim.isEmpty)) {
      Left("Trade ID cannot be empty")

    } else if (Option(trade.symbol).forall(_.trim.isEmpty)) {
      Left("Symbol cannot be empty")

    } else if (trade.quantity <= 0) {
      Left("Quantity must be greater than zero")

    } else if (trade.price <= 0) {
      Left("Price must be greater than zero")

    } else if (!Option(trade.side)
      .exists(side => Set("BUY", "SELL").contains(side.trim.toUpperCase))) {
      Left("Side must be BUY or SELL")

    } else if (!Option(trade.status)
      .exists(_.trim.equalsIgnoreCase("NEW"))) {
      Left("Status must be NEW")

    } else {
      Right(
        trade.copy(
          tradeId = trade.tradeId.trim,
          symbol = trade.symbol.trim.toUpperCase,
          side = trade.side.trim.toUpperCase,
          status = trade.status.trim.toUpperCase
        )
      )
    }
  }
}
