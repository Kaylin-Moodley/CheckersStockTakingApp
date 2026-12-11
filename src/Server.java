/*
 * Filename: Server.java
 * Author: Kaylin Moodley
 * Description: TCP socket server for the Checkers Stocktaking Application.
 *              Receives product intake records from a connected client, validates
 *              values, and persists records into a MySQL database via JDBC.
 */

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class Server {

    private static final int SERVER_PORT = 8000;
    private static final String EXIT_COMMAND = "stop";

    // Database configuration with environment variable support and local XAMPP/WAMP defaults
    private static final String DB_URL = System.getenv().getOrDefault(
            "CHECKERS_DB_URL", "jdbc:mysql://localhost:3306/checkersproducts?useSSL=false&serverTimezone=UTC");
    private static final String DB_USER = System.getenv().getOrDefault("CHECKERS_DB_USER", "root");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("CHECKERS_DB_PASSWORD", "");

    private static final String INSERT_PRODUCT_SQL =
            "INSERT INTO products (prodName, prodType, prodPrice) VALUES (?, ?, ?)";

    /**
     * Establishes a standard JDBC connection to the MySQL checkersproducts database.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    public void runServer() {
        System.out.println("Server starting on port " + SERVER_PORT + "...");

        // Try-with-resources guarantees ServerSocket, client Socket, and streams close on exit
        try (
            ServerSocket serverSocket = new ServerSocket(SERVER_PORT);
            Socket clientSocket = serverSocket.accept();
            ObjectOutputStream output = new ObjectOutputStream(clientSocket.getOutputStream());
            ObjectInputStream input = new ObjectInputStream(clientSocket.getInputStream())
        ) {
            output.flush();
            System.out.println("Client connected from: " + clientSocket.getInetAddress().getHostAddress());

            while (true) {
                // Read incoming product payload in the exact order sent by Client
                String prodName = (String) input.readObject();
                String prodType = (String) input.readObject();
                double prodPrice = (Double) input.readObject();

                // Check for graceful shutdown command
                if (EXIT_COMMAND.equalsIgnoreCase(prodName) || EXIT_COMMAND.equalsIgnoreCase(prodType)) {
                    System.out.println("Shutdown signal received. Server stopping...");
                    break;
                }

                System.out.printf("Received -> Name: '%s' | Type: '%s' | Price: R%.2f%n",
                        prodName, prodType, prodPrice);

                // Validate server-side business rules before hitting the database
                if (prodName == null || prodName.isBlank() || prodType == null || prodType.isBlank() || prodPrice <= 0) {
                    output.writeObject("Server says: Invalid product data rejected.");
                    output.flush();
                    continue;
                }

                // Persist product record and send feedback back to the client
                String dbResult = saveProductToDatabase(prodName.trim(), prodType.trim(), prodPrice);
                output.writeObject(dbResult);
                output.flush();
            }

        } catch (EOFException eof) {
            System.out.println("Client disconnected unexpectedly.");
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    /**
     * Inserts a validated product into the MySQL products table using a parameterized query.
     */
    private String saveProductToDatabase(String prodName, String prodType, double prodPrice) {
        try (
            Connection conn = getConnection();
            PreparedStatement ps = conn.prepareStatement(INSERT_PRODUCT_SQL)
        ) {
            ps.setString(1, prodName);
            ps.setString(2, prodType);
            ps.setDouble(3, prodPrice);

            int rowsInserted = ps.executeUpdate();
            if (rowsInserted > 0) {
                System.out.println("Database updated: Product saved successfully.");
                return "Server says: Product '" + prodName + "' has been added to the database.";
            }
            return "Server says: Error adding product to database.";

        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            return "Server says: Database error - could not save product.";
        }
    }

    public static void main(String[] args) {
        new Server().runServer();
    }
}
