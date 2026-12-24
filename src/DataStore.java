import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Loads musicals from CSV, generates one month of shows, and saves bookings/receipts (Stage 5). */
public class DataStore {
    public static final String ROWS = "ABCDE";
    public static final int SEATS_PER_ROW = 10;
    public static final int DAYS_AHEAD = 30;

    private final List<Musical> musicals = new ArrayList<>();
    private final Map<Musical, List<Show>> shows = new LinkedHashMap<>();
    private final Map<String, Show> showsByKey = new HashMap<>();
    private final Path bookingsFile, receiptDir;

    public DataStore(Path musicalsCsv, Path bookingsCsv, Path receiptDir, LocalDate today) throws IOException {
        this.bookingsFile = bookingsCsv;
        this.receiptDir = receiptDir;
        loadMusicals(musicalsCsv);
        generateShows(today);
        loadBookings();
    }

    public List<Musical> getMusicals() { return musicals; }
    public List<Show> getShows(Musical m) { return shows.get(m); }

    private void loadMusicals(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int n = 1; n < lines.size(); n++) {
            String l = lines.get(n).trim();
            if (l.isEmpty()) continue;
            String[] p = l.split(",", -1);
            if (p.length != 7) throw new IOException("Line " + (n + 1) + " of " + file + " should have 7 fields");
            try {
                List<LocalTime> times = new ArrayList<>();
                for (String t : p[5].split("\\|")) times.add(LocalTime.parse(t.trim()));
                DayOfWeek closed = p[6].trim().equalsIgnoreCase("NONE") ? null : DayOfWeek.valueOf(p[6].trim().toUpperCase());
                musicals.add(new Musical(p[0].trim(), p[1].trim(), p[2].trim(), Integer.parseInt(p[3].trim()),
                        Double.parseDouble(p[4].trim()), times, closed));
            } catch (RuntimeException e) {
                throw new IOException("Bad data on line " + (n + 1) + " of " + file + ": " + e.getMessage());
            }
        }
        if (musicals.isEmpty()) throw new IOException("No musicals found in " + file);
    }

    private void generateShows(LocalDate today) {
        for (Musical m : musicals) {
            List<Show> list = new ArrayList<>();
            for (int d = 1; d <= DAYS_AHEAD; d++) {
                LocalDate date = today.plusDays(d);
                if (date.getDayOfWeek() == m.getClosedDay()) continue;
                for (LocalTime t : m.getTimes()) {
                    Show s = new Show(m, LocalDateTime.of(date, t));
                    list.add(s);
                    showsByKey.put(s.key(), s);
                }
            }
            shows.put(m, list);
        }
    }

    /** Re-applies seats booked in earlier sessions. Format: id,title,dateTime,seat,type,price */
    private void loadBookings() throws IOException {
        if (!Files.exists(bookingsFile)) return;
        for (String l : Files.readAllLines(bookingsFile, StandardCharsets.UTF_8)) {
            String[] p = l.split(",");
            if (p.length < 6) continue;
            Show s = showsByKey.get(p[1] + "|" + p[2]);
            if (s != null) s.book(p[3]);
        }
    }

    /** Saves the booking and its receipt; returns the receipt path. */
    public synchronized Path saveBooking(Show show, String name, String email, List<BasketItem> items) throws IOException {
        for (BasketItem i : items)
            if (show.isBooked(i.seat())) throw new IOException("Seat " + i.seat() + " has just been booked by someone else.");
        String id = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
        StringBuilder rows = new StringBuilder();
        for (BasketItem i : items)
            rows.append(String.format(Locale.UK, "%s,%s,%s,%s,%s,%.2f%n", id, show.getMusical().getTitle(),
                    show.getDateTime(), i.seat(), i.type(), i.price()));
        Files.writeString(bookingsFile, rows.toString(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        for (BasketItem i : items) show.book(i.seat());
        return ReceiptWriter.write(receiptDir, id, ReceiptWriter.build(id, name, email, show, items));
    }
}
