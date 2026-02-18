import java.sql.*;
import java.util.Scanner;

public class RedBullVendingMachine {
    private static final String DB_URL = "jdbc:mysql://127.0.0.1:3306/vending_machine";
    // For this small test project we'll hardcode the test DB user/password you created.
    // Replace these values if you change the DB user later.
    private static final String DB_USER = "vending_user";
    private static final String DB_PASSWORD = "StrongPasswordHere";

    private static Connection connection;
    private static Scanner scanner = new Scanner(System.in);
    private static double storedMoney = 0.0; // Stored money in the machine

    public static void main(String[] args) {
        try {
            // Explicitly load driver for diagnostics (modern drivers auto-register).
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException cnfe) {
                System.err.println("MySQL JDBC driver not found on classpath. Make sure lib/mysql-connector JAR is present.");
            }

            // Use env-configured user/password (set VENDING_DB_USER and VENDING_DB_PASSWORD),
            // fall back to defaults defined above.
            String dbUser = DB_USER;
            String dbPassword = DB_PASSWORD;
            System.out.println("Connecting to DB as user: " + dbUser + (dbPassword.isEmpty() ? " (no password)" : " (password provided)"));

            connection = DriverManager.getConnection(DB_URL, dbUser, dbPassword);
            System.out.println("Welcome to the Red Bull Vending Machine!");

            while (true) {
                System.out.println("\n--- Customer Menu ---");
                System.out.println("1. View Products");
                System.out.println("2. Buy Product");
                System.out.println("3. Admin Login");
                System.out.println("4. Exit");
                System.out.print("Choose an option: ");
                int choice = scanner.nextInt();
                scanner.nextLine(); // Consume newline

                switch (choice) {
                    case 1:
                        viewProducts();
                        break;
                    case 2:
                        buyProduct();
                        break;
                    case 3:
                        adminLogin();
                        break;
                    case 4:
                        System.out.println("Thank you for using Red Bull Vending Machine!");
                        return;
                    default:
                        System.out.println("Invalid option. Try again.");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            try {
                if (connection != null) connection.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // Customer: View all products
    private static void viewProducts() {
        try {
            String query = "SELECT * FROM products";
            PreparedStatement stmt = connection.prepareStatement(query);
            ResultSet rs = stmt.executeQuery();

            System.out.println("\n--- Available Products ---");
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                double price = rs.getDouble("price");
                int stock = rs.getInt("stock");
                System.out.println(id + ". " + name + " - $" + price + " (Stock: " + stock + ")");
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Customer: Buy a product
    private static void buyProduct() {
        viewProducts();
        System.out.print("Enter product ID to buy: ");
        int productId = scanner.nextInt();
        System.out.print("Enter amount of money: $");
        double money = scanner.nextDouble();

        try {
            String query = "SELECT * FROM products WHERE id = ?";
            PreparedStatement stmt = connection.prepareStatement(query);
            stmt.setInt(1, productId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String name = rs.getString("name");
                double price = rs.getDouble("price");
                int stock = rs.getInt("stock");

                if (stock == 0) {
                    System.out.println("Sorry, " + name + " is out of stock.");
                } else if (money < price) {
                    System.out.println("Insufficient funds. Price is $" + price);
                } else {
                    double change = money - price;
                    storedMoney += price;

                    // Update stock
                    String updateQuery = "UPDATE products SET stock = stock - 1 WHERE id = ?";
                    PreparedStatement updateStmt = connection.prepareStatement(updateQuery);
                    updateStmt.setInt(1, productId);
                    updateStmt.executeUpdate();
                    updateStmt.close();

                    System.out.println("You bought " + name + ". Change: $" + change);
                }
            } else {
                System.out.println("Product not found.");
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Admin Login
    private static void adminLogin() {
        System.out.print("Enter username: ");
        String username = scanner.nextLine();
        System.out.print("Enter password: ");
        String password = scanner.nextLine();

        try {
            String query = "SELECT * FROM admins WHERE username = ? AND password = ?";
            PreparedStatement stmt = connection.prepareStatement(query);
            stmt.setString(1, username);
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                System.out.println("Admin login successful!");
                adminMenu();
            } else {
                System.out.println("Invalid credentials.");
            }
            rs.close();
            stmt.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Admin settings
    private static void adminMenu() {
        while (true) {
            System.out.println("\n--- Admin Menu ---");
            System.out.println("1. Add Product");
            System.out.println("2. View Products");
            System.out.println("3. Edit Product");
            System.out.println("4. Delete Product");
            System.out.println("5. Collect Money");
            System.out.println("6. Register New Admin");
            System.out.println("7. Logout");
            System.out.print("Choose an option: ");
            int choice = scanner.nextInt();
            scanner.nextLine(); // Consume newline

            switch (choice) {
                case 1:
                    addProduct();
                    break;
                case 2:
                    viewProducts();
                    break;
                case 3:
                    editProduct();
                    break;
                case 4:
                    deleteProduct();
                    break;
                case 5:
                    collectMoney();
                    break;
                case 6:
                    registerAdmin();
                    break;
                case 7:
                    return;
                default:
                    System.out.println("Invalid option. Try again.");
            }
        }
    }

    // Add products
    private static void addProduct() {
        System.out.print("Enter product name: ");
        String name = scanner.nextLine();
        System.out.print("Enter price: $");
        double price = scanner.nextDouble();
        System.out.print("Enter stock: ");
        int stock = scanner.nextInt();

        try {
            String query = "INSERT INTO products (name, price, stock) VALUES (?, ?, ?)";
            PreparedStatement stmt = connection.prepareStatement(query);
            stmt.setString(1, name);
            stmt.setDouble(2, price);
            stmt.setInt(3, stock);
            stmt.executeUpdate();
            stmt.close();
            System.out.println("Product added successfully!");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Edit product
    private static void editProduct() {
        viewProducts();
        System.out.print("Enter product ID to edit: ");
        int id = scanner.nextInt();
        scanner.nextLine(); // Consume newline
        System.out.print("Enter new name: ");
        String name = scanner.nextLine();
        System.out.print("Enter new price: $");
        double price = scanner.nextDouble();
        System.out.print("Enter new stock: ");
        int stock = scanner.nextInt();

        try {
            String query = "UPDATE products SET name = ?, price = ?, stock = ? WHERE id = ?";
            PreparedStatement stmt = connection.prepareStatement(query);
            stmt.setString(1, name);
            stmt.setDouble(2, price);
            stmt.setInt(3, stock);
            stmt.setInt(4, id);
            stmt.executeUpdate();
            stmt.close();
            System.out.println("Product updated successfully!");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Admin: Delete Product
    private static void deleteProduct() {
        viewProducts();
        System.out.print("Enter product ID to delete: ");
        int id = scanner.nextInt();

        try {
            String query = "DELETE FROM products WHERE id = ?";
            PreparedStatement stmt = connection.prepareStatement(query);
            stmt.setInt(1, id);
            stmt.executeUpdate();
            stmt.close();
            System.out.println("Product deleted successfully!");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    //Collect Money
    private static void collectMoney() {
        System.out.println("Collected $" + storedMoney + " from the machine.");
        storedMoney = 0.0;
    }

    // Admin: Register New Admin
    private static void registerAdmin() {
        System.out.print("Enter new username: ");
        String username = scanner.nextLine();
        System.out.print("Enter new password: ");
        String password = scanner.nextLine();

        try {
            String query = "INSERT INTO admins (username, password) VALUES (?, ?)";
            PreparedStatement stmt = connection.prepareStatement(query);
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.executeUpdate();
            stmt.close();
            System.out.println("New admin registered successfully!");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}