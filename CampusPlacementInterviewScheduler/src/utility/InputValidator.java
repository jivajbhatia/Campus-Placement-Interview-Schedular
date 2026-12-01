package utility;

import exception.InvalidInputException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Scanner;
import java.util.regex.Pattern;

/**
 * Console input helper and validator using Scanner and Wrapper classes.
 * Prevents NumberFormatException or invalid dates from crashing the menu UI.
 */
public class InputValidator {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[0-9+\\- ]{7,15}$");

    private InputValidator() {
    }

    public static String readNonEmptyString(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("  [Error] Input cannot be empty. Please try again.");
        }
    }

    public static String readOptionalString(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public static int readInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String raw = scanner.nextLine().trim();
            try {
                return Integer.parseInt(raw);
            } catch (NumberFormatException e) {
                System.out.println("  [Error] Please enter a valid integer number.");
            }
        }
    }

    public static int readIntInRange(Scanner scanner, String prompt, int min, int max) {
        while (true) {
            int value = readInt(scanner, prompt);
            if (value >= min && value <= max) {
                return value;
            }
            System.out.printf("  [Error] Enter a number between %d and %d.%n", min, max);
        }
    }

    public static double readDoubleInRange(Scanner scanner, String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt);
            String raw = scanner.nextLine().trim();
            try {
                double value = Double.parseDouble(raw);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.printf("  [Error] Value must be between %.2f and %.2f.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  [Error] Please enter a valid decimal number.");
            }
        }
    }

    public static boolean readYesNo(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String ans = scanner.nextLine().trim().toLowerCase();
            if (ans.equals("y") || ans.equals("yes")) {
                return true;
            }
            if (ans.equals("n") || ans.equals("no")) {
                return false;
            }
            System.out.println("  [Error] Please enter 'y' or 'n'.");
        }
    }

    public static String readEmail(Scanner scanner, String prompt) {
        while (true) {
            String email = readNonEmptyString(scanner, prompt);
            if (EMAIL_PATTERN.matcher(email).matches()) {
                return email;
            }
            System.out.println("  [Error] Invalid email format (example: name@domain.com).");
        }
    }

    public static String readPhone(Scanner scanner, String prompt) {
        while (true) {
            String phone = readNonEmptyString(scanner, prompt);
            if (PHONE_PATTERN.matcher(phone).matches()) {
                return phone;
            }
            System.out.println("  [Error] Invalid phone number (7 to 15 digits).");
        }
    }

    public static LocalDate readDate(Scanner scanner, String prompt) {
        while (true) {
            String raw = readNonEmptyString(scanner, prompt + " (YYYY-MM-DD): ");
            try {
                return LocalDate.parse(raw);
            } catch (DateTimeParseException e) {
                System.out.println("  [Error] Invalid date format. Use YYYY-MM-DD (example: 2026-12-10).");
            }
        }
    }

    public static LocalTime readTime(Scanner scanner, String prompt) {
        while (true) {
            String raw = readNonEmptyString(scanner, prompt + " (HH:MM, 24-hour): ");
            try {
                return LocalTime.parse(raw);
            } catch (DateTimeParseException e) {
                System.out.println("  [Error] Invalid time format. Use HH:MM (example: 14:30).");
            }
        }
    }

    public static void validateEmail(String email) throws InvalidInputException {
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new InvalidInputException("Invalid email address: " + email);
        }
    }

    public static void validateCgpa(double cgpa) throws InvalidInputException {
        if (cgpa < 0.0 || cgpa > 10.0) {
            throw new InvalidInputException("CGPA must be between 0.00 and 10.00.");
        }
    }
}
