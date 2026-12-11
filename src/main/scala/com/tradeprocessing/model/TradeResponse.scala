
package com.tradeprocessing.model

object ProcessingStatus {
  val SUCCESS = "SUCCESS"
  val REJECTED = "REJECTED"
  val DUPLICATE = "DUPLICATE"
  val FAILED = "FAILED"
}

case class TradeResponse(
                          tradeId: String,
                          status: String,
                          message: String
                        )
