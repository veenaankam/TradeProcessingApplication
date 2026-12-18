
package com.tradeprocessing.input

import com.tradeprocessing.model.Trade

import scala.io.Source
import scala.util.{Try, Using}

object CsvTradeReader {

  private val expectedHeader =
    List("tradeId", "symbol", "quantity", "price", "side", "status")

  def readBatches(
                   filePath: String,
                   batchSize: Int
                 )(processBatch: List[Either[String, Trade]] => Unit): Unit = {

    require(batchSize > 0, "Batch size must be greater than zero")
    if (batchSize <= 0) {
      throw new IllegalArgumentException(
        "Batch size must be greater than zero"
      )
    }
    Using.resource(Source.fromFile(filePath, "UTF-8")) { source =>

      val lines = source.getLines()

      if (!lines.hasNext) {
        throw new IllegalArgumentException("CSV file is empty")
      }

      val header = lines.next().stripPrefix("\uFEFF")

      if (header.split(",", -1).toList != expectedHeader) {
        throw new IllegalArgumentException(
          "Invalid CSV header. Expected: " + expectedHeader.mkString(",")
        )
      }

      // Data rows start at line number 2 because line 1 is the header.
      lines.zipWithIndex
        .map { case (line, index) =>
          parseLine(line, index + 2)
        }
        .grouped(batchSize)
        .foreach(batch => processBatch(batch.toList))
    }
  }

  private def parseLine(
                         line: String,
                         rowNumber: Int
                       ): Either[String, Trade] = {

    val fields = line.split(",", -1).map(_.trim)

    if (fields.length != 6) {
      Left(s"Row $rowNumber: Expected 6 columns, found ${fields.length}")
    } else {

      val quantity =
        Try(fields(2).toInt).toEither.left.map { _ =>
          s"Row $rowNumber: Invalid quantity '${fields(2)}'"
        }

      val price =
        Try(BigDecimal(fields(3))).toEither.left.map { _ =>
          s"Row $rowNumber: Invalid price '${fields(3)}'"
        }

      for {
        parsedQuantity <- quantity
        parsedPrice <- price
      } yield Trade(
        tradeId = fields(0),
        symbol = fields(1),
        quantity = parsedQuantity,
        price = parsedPrice,
        side = fields(4),
        status = fields(5)
      )
    }
  }
}
