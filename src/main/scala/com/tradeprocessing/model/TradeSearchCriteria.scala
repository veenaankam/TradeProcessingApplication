
package com.tradeprocessing.model

case class TradeSearchCriteria(
                                id: Option[Long] = None,
                                tradeId: Option[String] = None,
                                symbol: Option[String] = None,
                                quantity: Option[Int] = None,
                                side: Option[String] = None,
                                status: Option[String] = None
                              )
