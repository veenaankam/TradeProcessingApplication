 Trade Processing Application

A Scala-based trade processing application built using Gradle, designed to explore backend application development, structured data handling, and messaging integration using AMPS.

 Project Overview

The Trade Processing Application is a backend development project focused on processing trade-related data using Scala.

The project follows a layered architecture to maintain separation of concerns, improve maintainability, and make individual components easier to test.

Technology Stack

| Technology | Version / Details |
|---|---|
| Java (JDK) | 21 |
| Scala | 2.13.18 |
| Gradle | 8.14.3 |
| Jackson | 2.18.3 |
| AMPS | 5.3.5 |
| IDE | IntelliJ IDEA Community Edition |

Project Architecture

The application is organized into logical packages:

```text
com.tradeprocessing
│
├── model
├── validation
├── repository
├── service
├── messaging
└── controller
```

Package Responsibilities

- **model:** Contains domain models and data structures representing trades and processing results.
- **validation:** Handles input validation and business-related validation rules.
- **repository:** Responsible for data access and persistence-related operations.
- **service:** Contains business logic and coordinates application operations.
- **messaging:** Handles AMPS messaging integration.
- **controller:** Coordinates incoming requests and application workflows.

Application Workflow

The application follows a layered processing workflow:

```text
        Start Application
               |
               v
          Controller
               |
               v
           Validation
               |
               v
          Service Layer
               |
               v
       Repository / AMPS
           Messaging
               |
               v
       Processing Result
```

Workflow Description

1. Application Start: The application starts through its Scala main entry point.
2. Controller: Receives and coordinates incoming trade requests.
3. Validation: Validates incoming trade data before processing.
4. Service Layer: Executes the trade processing business logic.
5. Repository / AMPS Messaging: Handles data access and messaging operations as required.
6. Processing Result: Produces the appropriate trade processing response.

How to Run the Application

Prerequisites

Ensure the following are installed:

- JDK 21
- Scala 2.13.18
- Gradle 8.14.3
- IntelliJ IDEA Community Edition
- AMPS Server (if required by the application)

Steps

1. Start the AMPS server if the application requires AMPS connectivity.
2. Clone the repository:

```bash
git clone https://github.com/veenaankam/TradeProcessingApplication.git
```

3. Navigate to the project directory:

```bash
cd TradeProcessingApplication
```

4. Open the project in IntelliJ IDEA.
5. Allow Gradle to synchronize and download the required dependencies.
6. Open the Scala file containing the `main` method.
7. Click the green **Run** button next to the main method.
8. Check the Run console for application output.

Build the Project

To compile the project and execute configured tests, run:

Windows:

```bash
gradlew.bat build
```

Linux / macOS:

```bash
./gradlew build
```

Dependencies

The project uses the following major dependencies:

- Scala Standard Library
- Jackson Databind
- Jackson Scala Module
- AMPS Java Client
