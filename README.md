# Trade Processing Application

A Scala-based trade processing application integrating **AMPS (Advanced Message Processing System)** and **Microsoft SQL Server** to process financial trade data, exchange messages, persist records, and retrieve processed information.

## 1. Project Overview

The Trade Processing Application is a backend application developed using Scala 2.13.18.

The main objective of this project is to understand and implement a real-world backend processing workflow involving:

- CSV file ingestion.
- Trade data parsing and validation.
- JSON serialization and deserialization using Jackson.
- Message-based communication using AMPS.
- Database integration using JDBC.
- Trade persistence in Microsoft SQL Server.
- Retrieval of previously stored trade records.
- Processing-time measurement and execution summaries.

Instead of directly connecting every component to one another, the application uses a structured architecture with separate responsibilities for input handling, messaging, validation, business logic, database operations, and application control.

## 2. Technologies Used

| Technology | Version / Details | Purpose |
|---|---|---|
| Scala | 2.13.18 | Main programming language |
| Java | JDK 21 | Runtime environment |
| Gradle | 8.14.3 | Build and dependency management |
| IntelliJ IDEA | Community Edition | Development environment |
| AMPS | 5.3.5 | Message-based communication |
| AMPS Java Client | 5.3.5.11 | Connecting Scala application to AMPS |
| Microsoft SQL Server | SQL Server Express | Relational database |
| JDBC | SQL Server JDBC driver | Database connectivity |
| Jackson | 2.18.3 | JSON processing |
| Git | 2.45.1 | Version control |
| GitHub | Remote repository | Source code management |

## 3. Project Architecture

The application follows a layered architecture inspired by MVC (Model-View-Controller), with additional layers for messaging, validation, input processing, and database access.

### High-level architecture

```text
                 CSV INPUT FILE
                       |
                       v
                CsvTradeReader
                       |
                       v
               CSV Parsing
                       |
                       v
              Trade Data Creation
                       |
                       v
                 Validation
                       |
                       v
                JSON Processing
                       |
                       v
                 AMPS Messaging
                       |
                       v
                Trade Processing
                       |
                       v
               Repository Layer
                       |
                       v
                JDBC Connection
                       |
                       v
                SQL SERVER
                       |
                       v
               Data Retrieval
                       |
                       v
               Application Output
```

The messaging workflow also supports communication through separate AMPS topics:

- `trades.input`
- `trades.output`

The input and output subscribers are responsible for receiving messages from their respective topics.

## 4. Project Structure

The project is organized into separate packages to maintain separation of concerns.

```text
TradeProcessingApplication/
│
├── src/
│   ├── main/
│   │   └── scala/
│   │       └── com/
│   │           └── tradeprocessing/
│   │               │
│   │               ├── input/
│   │               │   └── CsvTradeReader.scala
│   │               │
│   │               ├── model/
│   │               │   └── Trade.scala
│   │               │
│   │               ├── validation/
│   │               │
│   │               ├── messaging/
│   │               │
│   │               ├── repository/
│   │               │
│   │               ├── service/
│   │               │
│   │               ├── controller/
│   │               │
│   │               └── TradeProcessingApp.scala
│   │
│   └── test/
│       └── scala/
│
├── libs/
│   └── amps_client.jar
│
├── build.gradle
├── settings.gradle
├── gradle.properties
├── gradlew
├── gradlew.bat
├── .gitignore
└── README.md
```

*Note: This is the documented logical structure. The exact source filenames and additional classes should match the final repository.*

### Package Responsibilities

**1. input**

Responsible for accepting external trade data.

`CsvTradeReader.scala` reads CSV files and handles input-related operations such as:

- Reading CSV files.
- Checking the expected CSV header.
- Extracting individual records.
- Converting CSV rows into trade-related data.
- Handling malformed or invalid input.

**2. model**

Contains the application's domain models.

The `Trade` case class represents an individual trade.

A trade contains information such as:

- Trade ID
- Symbol
- Quantity
- Price
- Side
- Status
- Optional database ID

Scala case classes provide convenient data representation and immutable objects by default.

**3. validation**

Responsible for checking whether incoming trade information satisfies the application's business rules.

Validation should prevent invalid trade data from reaching the database.

**4. messaging**

Handles communication with the AMPS messaging server.

Responsibilities include:

- Connecting to AMPS.
- Creating AMPS clients.
- Publishing messages.
- Subscribing to topics.
- Receiving incoming trade messages.
- Handling message processing and communication errors.

**5. repository**

Responsible for database operations.

The repository layer communicates with SQL Server using JDBC.

Its responsibilities include:

- Establishing database connections.
- Executing SQL statements.
- Inserting trade records.
- Retrieving trade records.
- Handling database-related exceptions.

**6. service**

Contains business logic and coordinates application operations.

It connects the processing, validation, messaging, and repository layers.

**7. controller**

Acts as an entry point for coordinating application operations.

It helps keep application control separate from business logic and database implementation.

**8. TradeProcessingApp**

The main application entry point.

It initializes the application, starts the AMPS subscribers, and coordinates the application's execution workflow.

## 5. CSV Input Processing

The application supports CSV-based trade input.

Instead of manually creating every trade record, the application reads trade information from a CSV file.

Example CSV structure:

```csv
tradeId,symbol,quantity,price,side,status
TRD001,AAPL,100,150.50,BUY,NEW
TRD002,GOOGL,50,175.25,SELL,NEW
TRD003,MSFT,200,420.00,BUY,NEW
```

### CSV Processing Steps

1. The application receives the CSV file path.
2. `CsvTradeReader` opens the file.
3. The reader checks the expected column headers.
4. It reads the records from the file.
5. Each row is interpreted as trade information.
6. The input data is converted into the application's trade representation.
7. Invalid or malformed input is handled rather than blindly accepted.

The CSV reader uses Scala's `Source` and `Using` utilities for file handling.

This helps ensure that file resources are closed appropriately.

## 6. Trade Processing

The `Trade` model represents the business information associated with an individual trade.

A trade contains:

```scala
case class Trade(
  tradeId: String,
  symbol: String,
  quantity: Int,
  price: BigDecimal,
  side: String,
  status: String,
  id: Option[Long] = None
)
```

### Trade Information

| Field | Description |
|---|---|
| tradeId | Unique trade reference |
| symbol | Financial instrument symbol |
| quantity | Number of units traded |
| price | Price per unit |
| side | BUY or SELL |
| status | Current trade status |
| id | Optional database-generated identifier |

The application uses `BigDecimal` for financial price values to avoid the precision issues associated with floating-point calculations.

Trade processing should preserve the original trade values unless a specific business rule requires a transformation.

## 7. JSON Processing Using Jackson

JSON is used as a structured representation of trade information during messaging.

The project includes Jackson dependencies:

- `jackson-databind`
- `jackson-module-scala_2.13`

Jackson provides serialization and deserialization functionality.

**Serialization:**

Converting a Scala trade object into JSON.

```text
Trade Object
     |
     v
JSON Serialization
     |
     v
JSON Message
```

**Deserialization:**

Converting an incoming JSON message into a Scala trade object.

```text
JSON Message
     |
     v
JSON Deserialization
     |
     v
Trade Object
```

This allows the application to exchange structured trade data through AMPS.

Malformed JSON should be handled as an input-processing error rather than terminating the entire application.

## 8. AMPS Messaging Integration

AMPS (Advanced Message Processing System) is used as the messaging middleware.

It allows different application components to communicate through topics without requiring every component to communicate directly.

### AMPS Server Configuration

| Configuration | Value |
|---|---|
| AMPS Version | 5.3.5.167 |
| Messaging Port | 9007 |
| WebSocket Port | 9008 |
| Admin Port | 8085 |

### Messaging Topics

**Input topic: `trades.input`**

Used for incoming trade messages.

**Output topic: `trades.output`**

Used for output messages and processed trade information.

### AMPS Workflow

1. The application establishes a connection to the AMPS server.
2. AMPS clients connect and log on.
3. Subscribers subscribe to the required topics.
4. Messages are published to the relevant topic.
5. Subscribers receive messages.
6. The application processes received messages.
7. Processed information can be communicated through the output topic.

The application starts its AMPS subscribers during initialization.

AMPS allows messaging responsibilities to be separated from the database and business logic layers.

## 9. SQL Server Database Integration

Microsoft SQL Server is used for persistent storage of trade records.

The application connects to SQL Server through JDBC.

### Database Configuration

The development environment uses SQL Server Express.

The database connection was configured using:

| Setting | Value |
|---|---|
| Server | `.\SQLEXPRESS` |
| Authentication | Windows Authentication |
| Database | Project-configured database |
| Connection | JDBC |

Windows Authentication is used in the local development environment rather than storing SQL Server credentials directly in the application.

### Database Operations

The repository layer is responsible for interacting with SQL Server.

The main operations include:

- Creating database connections.
- Inserting trade information.
- Executing database queries.
- Retrieving stored trade records.
- Managing SQL exceptions.

The database stores trade information so that records remain available after the application has finished processing the input file.

### Database-Generated IDs

The trade model supports an optional database ID:

```scala
id: Option[Long] = None
```

This allows the application to distinguish between trade information received from the input and identifiers associated with database records.

## 10. Data Retrieval

Apart from inserting trade records, the application also supports retrieving previously stored information.

This allows users to inspect the records already persisted in SQL Server.

Retrieval operations are handled separately from CSV ingestion and database insertion.

This separation is important because inserting records and retrieving records have different performance characteristics.

For large datasets, retrieval performance depends on SQL query design, indexing, result-set handling, and the amount of data returned.

## 11. Performance Monitoring

The application includes execution-time measurement to understand how long database processing takes.

This is particularly important when processing large CSV files.

The application tracks database processing duration using nanosecond measurements and converts the result into seconds for display.

Example:

```scala
val databaseSeconds =
  totalDatabaseNanos / 1000000000.0
```

The processing summary can display the database processing duration after the operation completes.

This helps identify potential performance bottlenecks and evaluate the time required for large data insertions.

## 12. Application Execution Flow

The overall workflow can be understood in the following sequence:

1. Start the AMPS server.
2. Start SQL Server.
3. Launch the Scala application.
4. Initialize the AMPS clients.
5. Connect to the AMPS server.
6. Start the required subscribers.
7. Provide the CSV input.
8. Read and parse trade records.
9. Validate incoming trade information.
10. Convert trade information into the required messaging representation.
11. Exchange messages through AMPS.
12. Process trade information.
13. Persist the required records in SQL Server.
14. Display processing results and execution duration.
15. Allow the user to perform further application operations, including retrieving stored records.

## 13. Environment Setup

### Prerequisites

Install the following:

- JDK 21
- Scala 2.13.18
- Gradle 8.14.3
- IntelliJ IDEA Community Edition
- AMPS 5.3.5
- Microsoft SQL Server Express
- Git

Verify the installations:

```bash
java -version
javac -version
scala -version
scalac -version
gradle --version
git --version
```

### Clone the Repository

```bash
git clone <YOUR_GITHUB_REPOSITORY_URL>
```

Navigate into the project:

```bash
cd TradeProcessingApplication
```

### Configure AMPS

1. Install and extract the AMPS server.
2. Configure the AMPS server.
3. Verify the configuration.
4. Start the AMPS server.
5. Ensure the messaging port is available.
6. Configure the AMPS Java client JAR in the project.

### Configure SQL Server

1. Install SQL Server Express.
2. Ensure the SQL Server instance is running.
3. Configure Windows Authentication.
4. Create or configure the project database.
5. Create the required trade table.
6. Verify the JDBC connection settings.

### Build the Project

On Windows PowerShell:

```powershell
.\gradlew.bat clean build
```

### Run the Application

```powershell
.\gradlew.bat run
```

The application should compile, initialize its components, and start its messaging workflow.

## 14. Gradle Dependencies

The project uses Gradle to manage Scala and third-party dependencies.

The Scala and Jackson dependencies include:

```groovy
implementation 'org.scala-lang:scala-library:2.13.18'

implementation 'com.fasterxml.jackson.core:jackson-databind:2.18.3'

implementation 'com.fasterxml.jackson.module:jackson-module-scala_2.13:2.18.3'
```

The AMPS Java client is included as a project dependency.

The SQL Server JDBC driver is also required for database connectivity.

## 15. Design Principles

The project follows several important backend development principles.

**Separation of Concerns**

Each package has a specific responsibility. CSV reading, messaging, validation, business logic, and database operations are not all placed in one class.

**Layered Architecture**

The application is divided into layers to make the code easier to understand, test, and maintain.

**Reusability**

Common operations are separated into reusable components rather than repeatedly implementing the same logic.

**Resource Management**

File and database resources should be managed safely to avoid unnecessary resource consumption.

**Error Handling**

Invalid input, malformed JSON, messaging failures, and database errors should be handled at the appropriate layer.

**Performance Awareness**

Execution time is measured to understand how the application behaves when processing larger datasets.

## 16. Future Improvements

Potential improvements include:

- More comprehensive unit and integration tests.
- Improved batch database insertion for large CSV files.
- Database indexing and optimized retrieval queries.
- Configurable application properties.
- Improved retry and reconnection handling for AMPS.
- Structured logging instead of relying only on console output.
- More comprehensive error and failure reporting.
- Application-level encryption and decryption if required by the project specification.
- Improved monitoring and performance reporting.

## 17. Learning Outcomes

This project provides practical experience with:

- Scala application development.
- Scala case classes and collections.
- Gradle build management.
- Layered backend architecture.
- MVC design principles.
- CSV file processing.
- JSON serialization and deserialization.
- AMPS messaging concepts.
- Publisher and subscriber communication.
- JDBC database connectivity.
- Microsoft SQL Server integration.
- Database insertion and retrieval.
- Resource management.
- Error handling.
- Performance measurement.
- Git and GitHub workflows.

## 18. Conclusion

The Trade Processing Application demonstrates how a Scala backend application can integrate file-based input, message-driven communication, and relational database persistence.

It brings together multiple technologies to implement a structured trade-processing workflow.

The project was developed incrementally, beginning with environment configuration and project initialization, followed by application architecture, messaging integration, input processing, and database operations.

The overall objective is to build a maintainable backend application while understanding how each component works and how the components communicate with one another.