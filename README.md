# BankSystem

A Java-based banking simulation with a PostgreSQL database, a local web interface and a command-line interface. Designed for learning and demonstrating how banking operations, object-oriented programming and relational database transactions work together.

![Java](https://img.shields.io/badge/Java-17-orange)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-blue)
![Maven](https://img.shields.io/badge/Maven-Build-red)

## Features

- Create bank accounts with unique account numbers.
- View accounts and balances in AZN.
- Deposit and withdraw money.
- Transfer money between accounts.
- View the latest 20 transactions for a selected account.
- Reject invalid amounts, duplicate accounts and unsuccessful balance operations.
- Use either the local web interface or the terminal.

## Technologies

| Technology | Purpose |
| --- | --- |
| Java 17 | Business logic and object-oriented programming |
| PostgreSQL | Persistent account and transaction storage |
| JDBC 42.7.8 | Database connectivity |
| Maven | Build and dependency management |
| Java HttpServer | Local HTTP server |
| HTML and CSS | Web interface |

## Architecture

```text
Browser / CLI
      |
WebMain / Main
      |
BankService
      |
Account + Database (JDBC)
      |
PostgreSQL
```

Monetary amounts are stored as integer qəpik values instead of floating-point numbers. Database operations use prepared statements, row-level locks (SELECT FOR UPDATE), commit and rollback to maintain consistency when updating balances and recording transactions.

## Project structure

```text
BankSystem/
├── pom.xml
├── sql/
│   └── 01_schema.sql
└── src/main/
    ├── java/bank/
    │   ├── Account.java      # Account model and balance logic
    │   ├── BankService.java  # Banking operations and SQL
    │   ├── Database.java     # JDBC connection
    │   ├── Main.java         # Command-line interface
    │   ├── WebMain.java      # Local HTTP server
    │   └── BankPage.java     # HTML rendering
    └── resources/web/
        └── style.css
```

## Getting started

Requirements: JDK 17 or later, Maven and PostgreSQL.

### 1. Clone the repository

```bash
git clone https://github.com/NamatNaghiyev/BankSystem.git
cd BankSystem
```

### 2. Initialize PostgreSQL

Create a database named `bank_db` using pgAdmin or psql. Execute `sql/01_schema.sql` inside that database.

```bash
psql -U postgres -d bank_db -f sql/01_schema.sql
```

The script creates the `bank.accounts` and `bank.transactions` tables, constraints and indexes.

### 3. Configure the connection

In Windows CMD, set the environment variables:

```cmd
set "BANK_DB_URL=jdbc:postgresql://localhost:5432/bank_db"
set "BANK_DB_USER=postgres"
set "BANK_DB_PASSWORD=YOUR_PASSWORD"
```

Replace YOUR_PASSWORD with your local PostgreSQL password. Never commit real credentials.

### 4. Run the web application

```cmd
mvn compile exec:java -Dexec.mainClass=bank.WebMain
```

Open http://127.0.0.1:8080/ in your browser. The optional BANK_WEB_PORT variable changes the port.

### 5. Run the console application instead

```cmd
mvn compile exec:java -Dexec.mainClass=bank.Main
```

You can also import the pom.xml into IntelliJ IDEA and run either main class with the environment variables configured.

## Example workflow

1. Create two test accounts.
2. Deposit 100 AZN into the first account.
3. Transfer 30 AZN to the second account.
4. Verify the balances are 70 AZN and 30 AZN.
5. Inspect transaction history and test an insufficient-funds withdrawal.

## Learning objectives

This project demonstrates OOP, JDBC, SQL constraints, transaction management, backend business logic, HTTP request handling and the integration of a web interface with a relational database.

## Limitations

This is an educational simulation, not a production banking platform. The web server is local-only and does not implement user authentication or role-based authorization. Do not use real customer information or financial transactions.

## Author

Developed by [NamatNaghiyev](https://github.com/NamatNaghiyev).
