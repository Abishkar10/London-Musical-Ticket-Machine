import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** One performance of a musical, with its own set of booked seats. */
public class Show {
    public static final DateTimeFormatter DISPLAY =
            DateTimeFormatter.ofPattern("EEE dd MMM yyyy, HH:mm", Locale.UK);

    private final Musical musical;
    private final LocalDateTime dateTime;
    private final Set<String> booked = new HashSet<>();

    public Show(Musical musical, LocalDateTime dateTime) { this.musical = musical; this.dateTime = dateTime; }

    public Musical getMusical() { return musical; }
    public LocalDateTime getDateTime() { return dateTime; }
    public boolean isBooked(String seat) { return booked.contains(seat); }
    public void book(String seat) { booked.add(seat); }
    public int seatsLeft() { return DataStore.ROWS.length() * DataStore.SEATS_PER_ROW - booked.size(); }
    public String key() { return musical.getTitle() + "|" + dateTime; }

    @Override public String toString() { return dateTime.format(DISPLAY); }
}
