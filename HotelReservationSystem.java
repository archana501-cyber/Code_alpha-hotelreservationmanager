import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;

public class HotelReservationSystem {

    private static final Scanner scanner = new Scanner(System.in);
    private static final DatabaseManager db = new DatabaseManager();

    // =========================
    // ROOM CLASS
    // =========================
    static class Room {
        private int roomNumber;
        private String category;
        private double price;

        public Room(int roomNumber, String category, double price) {
            this.roomNumber = roomNumber;
            this.category = category;
            this.price = price;
        }

        public int getRoomNumber() {
            return roomNumber;
        }

        public String getCategory() {
            return category;
        }

        public double getPrice() {
            return price;
        }
    }

    // =========================
    // RESERVATION CLASS
    // =========================
    static class Reservation {
        private int id;
        private String customerName;
        private String phone;
        private int roomNumber;
        private String category;
        private String checkIn;
        private String checkOut;
        private double totalAmount;
        private String status;

        public Reservation(
                int id,
                String customerName,
                String phone,
                int roomNumber,
                String category,
                String checkIn,
                String checkOut,
                double totalAmount,
                String status) {

            this.id = id;
            this.customerName = customerName;
            this.phone = phone;
            this.roomNumber = roomNumber;
            this.category = category;
            this.checkIn = checkIn;
            this.checkOut = checkOut;
            this.totalAmount = totalAmount;
            this.status = status;
        }

        public void display() {
            System.out.println("\n========== BOOKING DETAILS ==========");
            System.out.println("Booking ID     : " + id);
            System.out.println("Customer Name  : " + customerName);
            System.out.println("Phone          : " + phone);
            System.out.println("Room Number    : " + roomNumber);
            System.out.println("Room Category  : " + category);
            System.out.println("Check-in       : " + checkIn);
            System.out.println("Check-out      : " + checkOut);
            System.out.printf("Total Amount   : %.2f%n", totalAmount);
            System.out.println("Status         : " + status);
            System.out.println("======================================");
        }
    }

    // =========================
    // PAYMENT CLASS
    // =========================
    static class Payment {

        public static boolean processPayment(double amount) {

            System.out.println("\n========== PAYMENT ==========");
            System.out.printf("Amount to pay: %.2f%n", amount);

            System.out.println("1. Card");
            System.out.println("2. UPI");
            System.out.println("3. Cash");

            System.out.print("Choose payment method: ");
            int method = scanner.nextInt();
            scanner.nextLine();

            if (method < 1 || method > 3) {
                System.out.println("Invalid payment method.");
                return false;
            }

            System.out.println("Processing payment...");

            // Payment simulation
            System.out.println("Payment successful!");

            return true;
        }
    }

    // =========================
    // DATABASE MANAGER CLASS
    // =========================
    static class DatabaseManager {

        private static final String URL = "jdbc:sqlite:hotel.db";

        public DatabaseManager() {
            createTables();
            insertRooms();
        }

        // Connect to database
        private Connection connect() throws SQLException {
            return DriverManager.getConnection(URL);
        }

        // Create database tables
        private void createTables() {

            String roomTable = """
                    CREATE TABLE IF NOT EXISTS rooms (
                        room_number INTEGER PRIMARY KEY,
                        category TEXT NOT NULL,
                        price REAL NOT NULL
                    )
                    """;

            String reservationTable = """
                    CREATE TABLE IF NOT EXISTS reservations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        customer_name TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        room_number INTEGER NOT NULL,
                        category TEXT NOT NULL,
                        check_in TEXT NOT NULL,
                        check_out TEXT NOT NULL,
                        total_amount REAL NOT NULL,
                        status TEXT NOT NULL
                    )
                    """;

            try (Connection conn = connect();
                 Statement stmt = conn.createStatement()) {

                stmt.execute(roomTable);
                stmt.execute(reservationTable);

            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }

        // Add default rooms
        private void insertRooms() {

            String sql = """
                    INSERT OR IGNORE INTO rooms
                    (room_number, category, price)
                    VALUES (?, ?, ?)
                    """;

            try (Connection conn = connect();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                // Standard rooms
                addRoom(ps, 101, "Standard", 1000);
                addRoom(ps, 102, "Standard", 1000);
                addRoom(ps, 103, "Standard", 1000);

                // Deluxe rooms
                addRoom(ps, 201, "Deluxe", 2000);
                addRoom(ps, 202, "Deluxe", 2000);
                addRoom(ps, 203, "Deluxe", 2000);

                // Suite rooms
                addRoom(ps, 301, "Suite", 3500);
                addRoom(ps, 302, "Suite", 3500);
                addRoom(ps, 303, "Suite", 3500);

            } catch (SQLException e) {
                System.out.println("Error adding rooms: " + e.getMessage());
            }
        }

        private void addRoom(
                PreparedStatement ps,
                int number,
                String category,
                double price) throws SQLException {

            ps.setInt(1, number);
            ps.setString(2, category);
            ps.setDouble(3, price);
            ps.executeUpdate();
        }

        // Search available rooms
        public void searchRooms(
                String category,
                String checkIn,
                String checkOut) {

            String sql = """
                    SELECT r.room_number, r.category, r.price
                    FROM rooms r
                    WHERE r.category = ?
                    AND r.room_number NOT IN (
                        SELECT room_number
                        FROM reservations
                        WHERE status = 'CONFIRMED'
                        AND NOT (
                            check_out <= ?
                            OR check_in >= ?
                        )
                    )
                    ORDER BY r.room_number
                    """;

            try (Connection conn = connect();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setString(1, category);
                ps.setString(2, checkIn);
                ps.setString(3, checkOut);

                ResultSet rs = ps.executeQuery();

                boolean found = false;

                System.out.println("\n========== AVAILABLE ROOMS ==========");

                while (rs.next()) {

                    found = true;

                    System.out.printf(
                            "Room: %d | Category: %s | Price/Night: %.2f%n",
                            rs.getInt("room_number"),
                            rs.getString("category"),
                            rs.getDouble("price"));
                }

                if (!found) {
                    System.out.println("No rooms available.");
                }

                System.out.println("======================================");

            } catch (SQLException e) {
                System.out.println("Search error: " + e.getMessage());
            }
        }

        // Get room information
        public Room getRoom(int roomNumber) {

            String sql =
                    "SELECT room_number, category, price FROM rooms WHERE room_number = ?";

            try (Connection conn = connect();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, roomNumber);

                ResultSet rs = ps.executeQuery();

                if (rs.next()) {
                    return new Room(
                            rs.getInt("room_number"),
                            rs.getString("category"),
                            rs.getDouble("price"));
                }

            } catch (SQLException e) {
                System.out.println("Error finding room: " + e.getMessage());
            }

            return null;
        }

        // Check room availability
        public boolean isRoomAvailable(
                int roomNumber,
                String checkIn,
                String checkOut) {

            String sql = """
                    SELECT COUNT(*) AS count
                    FROM reservations
                    WHERE room_number = ?
                    AND status = 'CONFIRMED'
                    AND NOT (
                        check_out <= ?
                        OR check_in >= ?
                    )
                    """;

            try (Connection conn = connect();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, roomNumber);
                ps.setString(2, checkIn);
                ps.setString(3, checkOut);

                ResultSet rs = ps.executeQuery();

                if (rs.next()) {
                    return rs.getInt("count") == 0;
                }

            } catch (SQLException e) {
                System.out.println("Availability error: " + e.getMessage());
            }

            return false;
        }

        // Create reservation
        public int createReservation(
                String name,
                String phone,
                int roomNumber,
                String category,
                String checkIn,
                String checkOut,
                double total) {

            String sql = """
                    INSERT INTO reservations
                    (customer_name, phone, room_number, category,
                     check_in, check_out, total_amount, status)
                    VALUES (?, ?, ?, ?, ?, ?, ?, 'CONFIRMED')
                    """;

            try (Connection conn = connect();
                 PreparedStatement ps = conn.prepareStatement(
                         sql,
                         Statement.RETURN_GENERATED_KEYS)) {

                ps.setString(1, name);
                ps.setString(2, phone);
                ps.setInt(3, roomNumber);
                ps.setString(4, category);
                ps.setString(5, checkIn);
                ps.setString(6, checkOut);
                ps.setDouble(7, total);

                ps.executeUpdate();

                ResultSet keys = ps.getGeneratedKeys();

                if (keys.next()) {
                    return keys.getInt(1);
                }

            } catch (SQLException e) {
                System.out.println("Booking error: " + e.getMessage());
            }

            return -1;
        }

        // Cancel reservation
        public boolean cancelReservation(int bookingId) {

            String sql = """
                    UPDATE reservations
                    SET status = 'CANCELLED'
                    WHERE id = ?
                    AND status = 'CONFIRMED'
                    """;

            try (Connection conn = connect();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, bookingId);

                int rows = ps.executeUpdate();

                return rows > 0;

            } catch (SQLException e) {
                System.out.println("Cancellation error: " + e.getMessage());
            }

            return false;
        }

        // Find reservation
        public Reservation getReservation(int bookingId) {

            String sql = """
                    SELECT *
                    FROM reservations
                    WHERE id = ?
                    """;

            try (Connection conn = connect();
                 PreparedStatement ps = conn.prepareStatement(sql)) {

                ps.setInt(1, bookingId);

                ResultSet rs = ps.executeQuery();

                if (rs.next()) {

                    return new Reservation(
                            rs.getInt("id"),
                            rs.getString("customer_name"),
                            rs.getString("phone"),
                            rs.getInt("room_number"),
                            rs.getString("category"),
                            rs.getString("check_in"),
                            rs.getString("check_out"),
                            rs.getDouble("total_amount"),
                            rs.getString("status"));
                }

            } catch (SQLException e) {
                System.out.println("Booking lookup error: " + e.getMessage());
            }

            return null;
        }

        // Display all bookings
        public void displayAllBookings() {

            String sql = "SELECT * FROM reservations ORDER BY id";

            try (Connection conn = connect();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {

                boolean found = false;

                System.out.println("\n========== ALL BOOKINGS ==========");

                while (rs.next()) {

                    found = true;

                    System.out.printf(
                            "ID: %d | Name: %s | Room: %d | Category: %s | "
                                    + "Check-in: %s | Check-out: %s | Amount: %.2f | Status: %s%n",
                            rs.getInt("id"),
                            rs.getString("customer_name"),
                            rs.getInt("room_number"),
                            rs.getString("category"),
                            rs.getString("check_in"),
                            rs.getString("check_out"),
                            rs.getDouble("total_amount"),
                            rs.getString("status"));
                }

                if (!found) {
                    System.out.println("No bookings found.");
                }

                System.out.println("===================================");

            } catch (SQLException e) {
                System.out.println("Error displaying bookings: "
                        + e.getMessage());
            }
        }
    }

    // =========================
    // MAIN MENU
    // =========================
    public static void main(String[] args) {

        int choice;

        do {

            System.out.println();
            System.out.println("==========================================");
            System.out.println("       HOTEL RESERVATION SYSTEM");
            System.out.println("==========================================");
            System.out.println("1. Search Available Rooms");
            System.out.println("2. Make Reservation");
            System.out.println("3. Cancel Reservation");
            System.out.println("4. View Booking Details");
            System.out.println("5. View All Bookings");
            System.out.println("6. Exit");
            System.out.println("==========================================");

            System.out.print("Enter your choice: ");
            choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {

                case 1:
                    searchRooms();
                    break;

                case 2:
                    makeReservation();
                    break;

                case 3:
                    cancelReservation();
                    break;

                case 4:
                    viewBooking();
                    break;

                case 5:
                    db.displayAllBookings();
                    break;

                case 6:
                    System.out.println("Thank you for using the Hotel Reservation System!");
                    break;

                default:
                    System.out.println("Invalid choice!");
            }

        } while (choice != 6);

        scanner.close();
    }

    // =========================
    // SEARCH ROOMS
    // =========================
    private static void searchRooms() {

        System.out.println("\nRoom Categories:");
        System.out.println("1. Standard - Rs.1000/night");
        System.out.println("2. Deluxe   - Rs.2000/night");
        System.out.println("3. Suite    - Rs.3500/night");

        System.out.print("Enter category: ");
        String category = scanner.nextLine();

        if (!isValidCategory(category)) {
            System.out.println("Invalid category.");
            return;
        }

        System.out.print("Enter check-in date (YYYY-MM-DD): ");
        String checkIn = scanner.nextLine();

        System.out.print("Enter check-out date (YYYY-MM-DD): ");
        String checkOut = scanner.nextLine();

        if (!validDates(checkIn, checkOut)) {
            return;
        }

        db.searchRooms(category, checkIn, checkOut);
    }

    // =========================
    // MAKE RESERVATION
    // =========================
    private static void makeReservation() {

        System.out.print("Enter customer name: ");
        String name = scanner.nextLine();

        System.out.print("Enter phone number: ");
        String phone = scanner.nextLine();

        System.out.println("\nRoom Categories:");
        System.out.println("Standard - Rs.1000/night");
        System.out.println("Deluxe   - Rs.2000/night");
        System.out.println("Suite    - Rs.3500/night");

        System.out.print("Enter category: ");
        String category = scanner.nextLine();

        if (!isValidCategory(category)) {
            System.out.println("Invalid category.");
            return;
        }

        System.out.print("Enter check-in date (YYYY-MM-DD): ");
        String checkIn = scanner.nextLine();

        System.out.print("Enter check-out date (YYYY-MM-DD): ");
        String checkOut = scanner.nextLine();

        if (!validDates(checkIn, checkOut)) {
            return;
        }

        db.searchRooms(category, checkIn, checkOut);

        System.out.print("Enter room number to book: ");
        int roomNumber = scanner.nextInt();
        scanner.nextLine();

        Room room = db.getRoom(roomNumber);

        if (room == null) {
            System.out.println("Room does not exist.");
            return;
        }

        if (!room.getCategory().equalsIgnoreCase(category)) {
            System.out.println("Room does not belong to the selected category.");
            return;
        }

        if (!db.isRoomAvailable(roomNumber, checkIn, checkOut)) {
            System.out.println("Sorry, this room is already booked for those dates.");
            return;
        }

        LocalDate start = LocalDate.parse(checkIn);
        LocalDate end = LocalDate.parse(checkOut);

        long nights = ChronoUnit.DAYS.between(start, end);

        double total = nights * room.getPrice();

        System.out.println("\n========== RESERVATION ==========");
        System.out.println("Customer : " + name);
        System.out.println("Room     : " + roomNumber);
        System.out.println("Category : " + room.getCategory());
        System.out.println("Nights   : " + nights);
        System.out.printf("Total    : Rs. %.2f%n", total);

        System.out.print("Confirm booking? (Y/N): ");
        String confirm = scanner.nextLine();

        if (!confirm.equalsIgnoreCase("Y")) {
            System.out.println("Booking cancelled.");
            return;
        }

        boolean paymentSuccessful = Payment.processPayment(total);

        if (!paymentSuccessful) {
            System.out.println("Payment failed. Booking not created.");
            return;
        }

        int bookingId = db.createReservation(
                name,
                phone,
                roomNumber,
                room.getCategory(),
                checkIn,
                checkOut,
                total);

        if (bookingId != -1) {

            System.out.println("\nBOOKING SUCCESSFUL!");
            System.out.println("Your Booking ID is: " + bookingId);

        } else {

            System.out.println("Could not create booking.");
        }
    }

    // =========================
    // CANCEL RESERVATION
    // =========================
    private static void cancelReservation() {

        System.out.print("Enter booking ID: ");
        int bookingId = scanner.nextInt();
        scanner.nextLine();

        Reservation reservation = db.getReservation(bookingId);

        if (reservation == null) {
            System.out.println("Booking not found.");
            return;
        }

        reservation.display();

        if (db.cancelReservation(bookingId)) {

            System.out.println("Booking cancelled successfully.");
            System.out.println("Payment refund simulated.");

        } else {

            System.out.println("Booking could not be cancelled.");
        }
    }

    // =========================
    // VIEW BOOKING
    // =========================
    private static void viewBooking() {

        System.out.print("Enter booking ID: ");
        int bookingId = scanner.nextInt();
        scanner.nextLine();

        Reservation reservation = db.getReservation(bookingId);

        if (reservation == null) {
            System.out.println("Booking not found.");
        } else {
            reservation.display();
        }
    }

    // =========================
    // VALIDATE CATEGORY
    // =========================
    private static boolean isValidCategory(String category) {

        return category.equalsIgnoreCase("Standard")
                || category.equalsIgnoreCase("Deluxe")
                || category.equalsIgnoreCase("Suite");
    }

    // =========================
    // VALIDATE DATES
    // =========================
    private static boolean validDates(
            String checkIn,
            String checkOut) {

        try {

            LocalDate start = LocalDate.parse(checkIn);
            LocalDate end = LocalDate.parse(checkOut);

            if (!end.isAfter(start)) {
                System.out.println(
                        "Check-out date must be after check-in date.");
                return false;
            }

            return true;

        } catch (Exception e) {

            System.out.println(
                    "Invalid date format. Use YYYY-MM-DD.");

            return false;
        }
    }
}