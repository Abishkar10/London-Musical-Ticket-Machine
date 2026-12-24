import java.time.*;
import java.util.*;

/** A musical and the weekly pattern on which it is performed. */
public class Musical {
    private final String title, venue, genre;
    private final int duration;
    private final double adultPrice;
    private final List<LocalTime> times;
    private final DayOfWeek closedDay; // null if performed every day

    public Musical(String title, String venue, String genre, int duration,
                   double adultPrice, List<LocalTime> times, DayOfWeek closedDay) {
        this.title = title; this.venue = venue; this.genre = genre;
        this.duration = duration; this.adultPrice = adultPrice;
        this.times = times; this.closedDay = closedDay;
    }

    public String getTitle() { return title; }
    public String getVenue() { return venue; }
    public String getGenre() { return genre; }
    public int getDuration() { return duration; }
    public double getAdultPrice() { return adultPrice; }
    public List<LocalTime> getTimes() { return times; }
    public DayOfWeek getClosedDay() { return closedDay; }

    @Override public String toString() { return title; }
}
