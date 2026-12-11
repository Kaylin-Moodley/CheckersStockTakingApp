/*
 * Filename: Client.java
 * Author: Kaylin Moodley
 * Description: TCP socket client for the Checkers Stocktaking Application.
 *              Collects product intake details from the console, validates inputs,
 *              sends them to the server, and displays database persistence feedback.
 */

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Scanner;

public class Client {

    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 8000;
    private static final String EXIT_COMMAND = "stop";

    public void runClient() {
        // Try-with-resources ensures the socket, streams, and scanner close cleanly on exit
        try (
            Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
            ObjectOutputStream output = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream input = new ObjectInputStream(socket.getInputStream());
            Scanner scanner = new Scanner(System.in)
        ) {
            output.flush(); // Flush stream header immediately so the server's ObjectInputStream doesn't block
            System.out.println("=== Welcome to Checkers Stocktaking App ===");
            System.out.println("Type '" + EXIT_COMMAND + "' as the product name to exit.\n");

            while (true) {
                // 1. Read product name and check for exit command immediately
                System.out.print("Enter Product Name: ");
                String prodName = scanner.nextLine().trim();

                if (prodName.equalsIgnoreCase(EXIT_COMMAND)) {
                    sendShutdownSignal(output);
                    System.out.println("Exiting Checkers Stocktaking App. Goodbye!");
                    break;
                }

                if (prodName.isEmpty()) {
                    System.out.println("Error: Product name cannot be empty.\n");
                    continue;
                }

                // 2. Read and validate product type/category
                System.out.print("Enter Product Type: ");
                String prodType = scanner.nextLine().trim();

                if (prodType.equalsIgnoreCase(EXIT_COMMAND)) {
                    sendShutdownSignal(output);
                    System.out.println("Exiting Checkers Stocktaking App. Goodbye!");
                    break;
                }

                if (prodType.isEmpty()) {
                    System.out.println("Error: Product type cannot be empty.\n");
                    continue;
                }

                // 3. Read and validate product price safely (handles comma or dot decimals)
                Double prodPrice = promptForValidPrice(scanner);
                if (prodPrice == null) {
                    continue;
                }

                // 4. Send validated product fields to the server
                output.writeObject(prodName);
                output.writeObject(prodType);
                output.writeObject(prodPrice);
                output.flush();

                // 5. Read and display confirmation message from the server
                String serverResponse = (String) input.readObject();
                System.out.println(serverResponse + "\n");
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Client communication error: " + e.getMessage());
        }
    }

    /**
     * Prompts the user for a numeric price > 0 without crashing on invalid text input.
     */
    private Double promptForValidPrice(Scanner scanner) {
        System.out.print("Enter Product Price (ZAR): ");
        String rawPrice = scanner.nextLine().trim().replace(',', '.');
        try {
            double price = Double.parseDouble(rawPrice);
            if (price <= 0) {
                System.out.println("Error: Product price must be greater than 0.\n");
                return null;
            }
            return price;
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid price format. Please enter a numeric value.\n");
            return null;
        }
    }

    /**
     * Sends a stop payload matching the server's expected 3-object protocol before closing.
     */
    private void sendShutdownSignal(ObjectOutputStream output) throws IOException {
        output.writeObject(EXIT_COMMAND);
        output.writeObject(EXIT_COMMAND);
        output.writeObject(0.0);
        output.flush();
    }

    public static void main(String[] args) {
        new Client().runClient();
    }
}
