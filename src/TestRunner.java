import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/** Console white-box tests (Stage 4). Run: java -cp out TestRunner */
public class TestRunner {
    static int pass = 0, fail = 0;

    static void check(String id, String what, Object expected, Object actual) {
        boolean ok = Objects.equals(expected, actual);
        if (ok) pass++; else fail++;
        System.out.printf("%-5s %-52s expected=%-8s actual=%-8s %s%n", id, what, expected, actual, ok ? "PASS" : "FAIL");
    }

    public static void main(String[] a) throws Exception {
        System.out.println("--- Seat validation ---");
        check("V1", "Valid seat A1", true, Validator.isValidSeat("A1"));
        check("V2", "Valid seat E10 (upper boundary)", true, Validator.isValidSeat("E10"));
        check("V3", "Invalid row F5", false, Validator.isValidSeat("F5"));
        check("V4", "Invalid number 0 (A0)", false, Validator.isValidSeat("A0"));
        check("V5", "Invalid number 11 (A11)", false, Validator.isValidSeat("A11"));
        check("V6", "Text instead of seat ('four')", false, Validator.isValidSeat("four"));
        check("V7", "Empty string", false, Validator.isValidSeat(""));
        check("V8", "Lower-case 'b7' (GUI upper-cases first)", false, Validator.isValidSeat("b7"));
        System.out.println("--- Name and email validation ---");
        check("N1", "Valid name 'Abishkar Shah'", true, Validator.isValidName("Abishkar Shah"));
        check("N2", "Valid name with apostrophe O'Neil", true, Validator.isValidName("O'Neil"));
        check("N3", "Name with digits 'John3'", false, Validator.isValidName("John3"));
        check("N4", "Single letter name 'A'", false, Validator.isValidName("A"));
        check("N5", "Empty name", false, Validator.isValidName(""));
        check("E1", "Valid email a@b.co.uk", true, Validator.isValidEmail("a@b.co.uk"));
        check("E2", "Email without @", false, Validator.isValidEmail("ab.com"));
        check("E3", "Email without domain dot", false, Validator.isValidEmail("a@b"));
        System.out.println("--- Pricing ---");
        check("P1", "Adult 55.00", 55.00, TicketType.ADULT.price(55.00));
        check("P2", "Senior 55.00 (80%)", 44.00, TicketType.SENIOR.price(55.00));
        check("P3", "Student 55.00 (70%)", 38.50, TicketType.STUDENT.price(55.00));
        check("P4", "Student 42.00 rounds to 2dp", 29.40, TicketType.STUDENT.price(42.00));
        System.out.println("--- Data loading, booking and receipt ---");
        Path tmp = Files.createTempDirectory("mt");
        DataStore ds = new DataStore(Path.of("data/musicals.csv"), tmp.resolve("b.csv"), tmp.resolve("r"), LocalDate.of(2026, 11, 22));
        check("D1", "12 musicals loaded from CSV", 12, ds.getMusicals().size());
        Musical lion = ds.getMusicals().get(0);
        List<Show> shows = ds.getShows(lion);
        check("D2", "Lion King (closed Mondays): 25 days x 2 shows", 50, shows.size());
        check("D3", "All shows within 30 days", true,
                shows.stream().allMatch(s -> s.getDateTime().toLocalDate().isBefore(LocalDate.of(2026, 11, 22).plusDays(31))));
        Show s = shows.get(0);
        check("D4", "New show has 50 seats free", 50, s.seatsLeft());
        List<BasketItem> items = List.of(new BasketItem("A1", TicketType.ADULT, 55.0),
                new BasketItem("A2", TicketType.SENIOR, 44.0), new BasketItem("A3", TicketType.STUDENT, 38.5));
        Path receipt = ds.saveBooking(s, "Test User", "t@u.com", items);
        check("D5", "Receipt file created", true, Files.exists(receipt));
        String txt = Files.readString(receipt);
        check("D6", "Receipt shows correct total", true, txt.contains("\u00a3137.50"));
        check("D7", "Receipt lists 3 tickets", true, txt.contains("Number of tickets : 3"));
        check("D8", "Seats left drops to 47", 47, s.seatsLeft());
        boolean rejected = false;
        try { ds.saveBooking(s, "Test User", "t@u.com", List.of(new BasketItem("A1", TicketType.ADULT, 55.0))); }
        catch (java.io.IOException e) { rejected = true; }
        check("D9", "Double booking of A1 rejected", true, rejected);
        DataStore reload = new DataStore(Path.of("data/musicals.csv"), tmp.resolve("b.csv"), tmp.resolve("r"), LocalDate.of(2026, 11, 22));
        check("D10", "Booked seats persist after restart", 47, reload.getShows(reload.getMusicals().get(0)).get(0).seatsLeft());
        System.out.println(receipt.getFileName() + " contents:\n" + txt);
        System.out.printf("%nTotal: %d passed, %d failed%n", pass, fail);
    }
}
