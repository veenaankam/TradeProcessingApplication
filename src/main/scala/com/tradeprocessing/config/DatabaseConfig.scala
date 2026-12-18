
package com.tradeprocessing.config

import java.sql.{Connection, DriverManager}

object DatabaseConfig {

  private val connectionUrl =
    "jdbc:sqlserver://localhost;" +
      "instanceName=SQLEXPRESS;" +
      "databaseName=TradeProcessingDb;" +
      "integratedSecurity=true;" +
      "encrypt=true;" +
      "trustServerCertificate=true;" +
      "useBulkCopyForBatchInsert=true;" +
      "bulkCopyForBatchInsertBatchSize=500;"

  def getConnection(): Connection = {
    DriverManager.getConnection(connectionUrl)
  }
}
