# Checkers Stocktaking Application (Java Client-Server & MySQL)

A Java TCP socket client-server application built to digitise warehouse product stocktaking. Store terminals connect to a central server over TCP sockets to submit product intake entries (`Name`, `Type`, and `Price`), which are validated and persisted to a MySQL database via JDBC using parameterized queries.

## Key Features

* **TCP Client-Server Communication:** Streams product records and status acknowledgements over `ServerSocket` and `Socket` (port `8000`) using `ObjectOutputStream` and `ObjectInputStream`.
* **Relational Database Persistence:** Connects to MySQL (`checkersproducts`) via JDBC and inserts stock records safely with `PreparedStatement` to prevent SQL injection.
* **Client & Server Validation:** Validates non-empty product names/categories and positive numeric prices on both the client console and server layer before executing database writes.
* **Graceful Shutdown & Resource Management:** Supports typing `stop` to terminate both client and server loops cleanly, using `try-with-resources` to prevent socket or JDBC connection leaks.

## Tech Stack

* **Language:** Java (JDK 11+)
* **Networking:** Java Standard Sockets (`java.net.Socket`, `java.net.ServerSocket`, Object Streams)
* **Database:** MySQL & JDBC (`java.sql.Connection`, `PreparedStatement`)

## Project Structure

```text
Checkers_StockTakingApp/
├── Client.java      # Interactive console client for entering and validating stock items
├── Server.java      # TCP socket server handling client requests and MySQL persistence
└── README.md
```

## Database Setup

Before running the server, create the MySQL database and `products` table:

```sql
CREATE DATABASE IF NOT EXISTS checkersproducts;
USE checkersproducts;

CREATE TABLE IF NOT EXISTS products (
    prodId INT AUTO_INCREMENT PRIMARY KEY,
    prodName VARCHAR(100) NOT NULL,
    prodType VARCHAR(60) NOT NULL,
    prodPrice DECIMAL(10, 2) NOT NULL
);
```

*(Optional)* Configure custom database credentials via environment variables if your local MySQL setup differs from default `root` with an empty password:
* `CHECKERS_DB_URL` (default: `jdbc:mysql://localhost:3306/checkersproducts?useSSL=false&serverTimezone=UTC`)
* `CHECKERS_DB_USER` (default: `root`)
* `CHECKERS_DB_PASSWORD` (default: `""`)

## How to Run

1. **Ensure MySQL is running** and the `checkersproducts` database is created.
2. **Compile both classes** (include the MySQL Connector/J `.jar` on your classpath):
   ```bash
   javac -cp ".;mysql-connector-j.jar" Server.java Client.java
   ```
3. **Start the server** in your first terminal:
   ```bash
   java -cp ".;mysql-connector-j.jar" Server
   ```
4. **Start the client** in a second terminal:
   ```bash
   java Client
   ```

## Sample Output

**Server Terminal:**
```text
Server starting on port 8000...
Client connected from: 127.0.0.1
Received -> Name: 'Clover Full Cream Milk 2L' | Type: 'Dairy' | Price: R36.99
Database updated: Product saved successfully.
Shutdown signal received. Server stopping...
```

**Client Terminal:**
```text
=== Welcome to Checkers Stocktaking App ===
Type 'stop' as the product name to exit.

Enter Product Name: Clover Full Cream Milk 2L
Enter Product Type: Dairy
Enter Product Price (ZAR): 36.99
Server says: Product 'Clover Full Cream Milk 2L' has been added to the database.

Enter Product Name: stop
Exiting Checkers Stocktaking App. Goodbye!
```
