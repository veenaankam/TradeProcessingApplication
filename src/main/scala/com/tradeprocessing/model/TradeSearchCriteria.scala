
package com.tradeprocessing.model

case class TradeSearchCriteria(
                                tradeId: Option[String] = None,
                                symbol: Option[String] = None,
                                quantity: Option[Int] = None,
                                side: Option[String] = None,
                                status: Option[String] = None
                              )
