
package com.tradeprocessing.config

import scala.util.Using

object DatabaseConnectionTest {

  def main(args: Array[String]): Unit = {

    println("Connecting to SQL Server...")

    Using.resource(DatabaseConfig.getConnection()) { connection =>

      println("Database connection successful!")
      println(s"Database: ${connection.getCatalog}")
      println(s"Connection valid: ${connection.isValid(5)}")

    }
  }
}


