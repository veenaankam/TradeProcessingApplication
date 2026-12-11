
package com.tradeprocessing.config

import java.sql.{Connection, DriverManager}

object DatabaseConfig {

  private val connectionUrl =
    "jdbc:sqlserver://localhost;instanceName=SQLEXPRESS;" +
      "databaseName=TradeProcessingDb;" +
      "integratedSecurity=true;" +
      "encrypt=true;" +
      "trustServerCertificate=true"

  def getConnection(): Connection = {
    DriverManager.getConnection(connectionUrl)
  }
}
