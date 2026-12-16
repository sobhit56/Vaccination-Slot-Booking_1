
import java.io.*;
import java.util.HashMap;
import java.util.Scanner;

public class VaccinationSlotBooking {

    private static final int CAPACITY = 3;
    private static final int MIN_AGE = 18;
    private static final String FILE_NAME = "bookings.txt";

    // Circular Queue
    private static final String[] queue = new String[CAPACITY];

    private static int front = 0;
    private static int rear = -1;
    private static int count = 0;

    // HashMap for booking lookup
    private static final HashMap<String, Booking> bookingMap =
            new HashMap<>();

    // First booking ID
    private static int nextIdNumber = 101;

    // Booking class
    static class Booking {

        String id;
        String name;
        int age;
        String status;

        Booking(String id, String name, int age, String status) {
            this.id = id;
            this.name = name;
            this.age = age;
            this.status = status;
        }
    }

    // Main method
    public static void main(String[] args) {

        loadFromFile();

        Scanner scanner = new Scanner(System.in);

        boolean running = true;

        System.out.println("=== Vaccination Slot Booking System ===");

        while (running) {

            printMenu();

            String input = scanner.nextLine().trim();

            int choice;

            try {
                choice = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid option. Enter a number from 1 to 5.");
                continue;
            }

            switch (choice) {

                case 1:
                    bookSlot(scanner);
                    break;

                case 2:
                    vaccinateNext();
                    break;

                case 3:
                    viewQueue();
                    break;

                case 4:
                    lookupBooking(scanner);
                    break;

                case 5:

                    if (saveToFile()) {
                        System.out.println("Bookings saved successfully.");
                        System.out.println("Exiting application...");
                        running = false;
                    }

                    break;

                default:
                    System.out.println("Invalid option. Choose between 1 and 5.");
            }
        }

        scanner.close();
    }

    // Display menu
    private static void printMenu() {

        System.out.println("\n1. Book slot");
        System.out.println("2. Vaccinate next");
        System.out.println("3. View queue");
        System.out.println("4. Lookup booking");
        System.out.println("5. Exit");

        System.out.print("Enter your choice: ");
    }

    // Book vaccination slot
    private static void bookSlot(Scanner scanner) {

        System.out.print("Name: ");
        String name = scanner.nextLine().trim();

        if (name.isEmpty()) {
            System.out.println("Invalid name. Booking not done.");
            return;
        }

        System.out.print("Age: ");
        String ageInput = scanner.nextLine().trim();

        int age;

        try {
            age = Integer.parseInt(ageInput);
        } catch (NumberFormatException e) {
            System.out.println("Invalid age. Booking not done.");
            return;
        }

        if (age < MIN_AGE) {
            System.out.println("Invalid age. Booking not done.");
            return;
        }

        if (count == CAPACITY) {
            System.out.println("Slots full. Please try the next session.");
            return;
        }

        // Generate booking ID
        String id = "V" + nextIdNumber++;

        Booking booking = new Booking(
                id, name, age, "BOOKED"
        );

        // Insert into circular queue
        rear = (rear + 1) % CAPACITY;

        queue[rear] = id;

        count++;

        // Store in HashMap
        bookingMap.put(id, booking);

        System.out.println(
                "Slot booked. ID: " + id +
                " | " + name +
                " | Position: " + count
        );
    }

    // Vaccinate next person
    private static void vaccinateNext() {

        if (count == 0) {
            System.out.println("No bookings in the queue.");
            return;
        }

        // Get first person
        String id = queue[front];

        Booking booking = bookingMap.get(id);

        // Remove from queue
        queue[front] = null;

        front = (front + 1) % CAPACITY;

        count--;

        // Update status
        if (booking != null) {

            booking.status = "VACCINATED";

            System.out.println(
                    booking.name + " vaccinated. Slot freed."
            );
        }
    }

    // Display waiting queue
    private static void viewQueue() {

        if (count == 0) {
            System.out.println("Queue is empty.");
            return;
        }

        System.out.println("\n--- Current Vaccination Queue ---");

        for (int i = 0; i < count; i++) {

            int index = (front + i) % CAPACITY;

            String id = queue[index];

            Booking booking = bookingMap.get(id);

            if (booking != null) {

                System.out.println(
                        (i + 1) + ". " +
                        id + " | " +
                        booking.name
                );
            }
        }
    }

    // Search booking using HashMap
    private static void lookupBooking(Scanner scanner) {

        System.out.print("Enter Booking ID: ");

        String id = scanner.nextLine().trim().toUpperCase();

        Booking booking = bookingMap.get(id);

        if (booking == null) {

            System.out.println("Booking not found for ID: " + id);

            return;
        }

        System.out.println(
                "ID: " + booking.id +
                " | Name: " + booking.name +
                " | Age: " + booking.age +
                " | Status: " + booking.status
        );
    }

    // Load bookings from file
    private static void loadFromFile() {

        File file = new File(FILE_NAME);

        if (!file.exists()) {
            return;
        }

        int invalidRecords = 0;
        int excessBookings = 0;

        try (BufferedReader reader =
                     new BufferedReader(new FileReader(file))) {

            String line;

            while ((line = reader.readLine()) != null) {

                line = line.trim();

                if (line.isEmpty()) {
                    continue;
                }

                // Restore next booking ID
                if (line.startsWith("NEXT_ID=")) {

                    try {

                        int savedId = Integer.parseInt(
                                line.substring(8).trim()
                        );

                        if (savedId > nextIdNumber) {
                            nextIdNumber = savedId;
                        }

                    } catch (NumberFormatException e) {
                        invalidRecords++;
                    }

                    continue;
                }

                // Read booking record
                String[] parts = line.split(",", 4);

                if (parts.length != 4) {
                    invalidRecords++;
                    continue;
                }

                String status = parts[0].trim();
                String id = parts[1].trim().toUpperCase();
                String name = parts[2].trim();

                int age;

                try {
                    age = Integer.parseInt(parts[3].trim());
                } catch (NumberFormatException e) {
                    invalidRecords++;
                    continue;
                }

                // Validate record
                if (!status.equals("BOOKED") &&
                    !status.equals("VACCINATED")) {

                    invalidRecords++;
                    continue;
                }

                if (!id.matches("V[0-9]+") ||
                    name.isEmpty() ||
                    age < MIN_AGE ||
                    bookingMap.containsKey(id)) {

                    invalidRecords++;
                    continue;
                }

                // Restore booking
                Booking booking = new Booking(
                        id, name, age, status
                );

                if (status.equals("BOOKED") && count == CAPACITY) {

                    excessBookings++;
                    continue;
                }

                bookingMap.put(id, booking);

                // Restore active queue
                if (status.equals("BOOKED")) {

                    rear = (rear + 1) % CAPACITY;

                    queue[rear] = id;

                    count++;
                }

                // Update next ID
                int number = Integer.parseInt(id.substring(1));

                if (number >= nextIdNumber) {
                    nextIdNumber = number + 1;
                }
            }

            System.out.println("Previous bookings loaded successfully.");

            if (invalidRecords > 0) {
                System.out.println(
                        "Invalid records skipped: " + invalidRecords
                );
            }

            if (excessBookings > 0) {
                System.out.println(
                        "Excess active bookings skipped: " + excessBookings
                );
            }

        } catch (IOException e) {

            System.out.println(
                    "Error loading file: " + e.getMessage()
            );
        }
    }

    // Save bookings to file
    private static boolean saveToFile() {

        try (BufferedWriter writer =
                     new BufferedWriter(new FileWriter(FILE_NAME))) {

            // Save next ID
            writer.write("NEXT_ID=" + nextIdNumber);

            writer.newLine();

            // Save active bookings in FIFO order
            for (int i = 0; i < count; i++) {

                int index = (front + i) % CAPACITY;

                String id = queue[index];

                Booking booking = bookingMap.get(id);

                if (booking != null) {

                    writer.write(
                            booking.status + "," +
                            booking.id + "," +
                            sanitize(booking.name) + "," +
                            booking.age
                    );

                    writer.newLine();
                }
            }

            // Save vaccinated bookings
            for (Booking booking : bookingMap.values()) {

                if (booking.status.equals("VACCINATED")) {

                    writer.write(
                            booking.status + "," +
                            booking.id + "," +
                            sanitize(booking.name) + "," +
                            booking.age
                    );

                    writer.newLine();
                }
            }

            return true;

        } catch (IOException e) {

            System.out.println(
                    "Error saving bookings: " + e.getMessage()
            );

            return false;
        }
    }

    // Remove commas and newlines from names
    private static String sanitize(String value) {

        return value.replace(",", " ")
                    .replace("\r", " ")
                    .replace("\n", " ");
    }
}
