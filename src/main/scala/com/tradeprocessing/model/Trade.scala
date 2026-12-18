
package com.tradeprocessing.model

case class Trade(
                  tradeId: String,
                  symbol: String,
                  quantity: Int,
                  price: BigDecimal,
                  side: String,
                  status: String,
                  id: Option[Long] = None
                )
