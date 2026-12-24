import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Builds the receipt text and saves it to a .txt file (Stage 5). */
public final class ReceiptWriter {
    private ReceiptWriter() { }

    public static String build(String id, String name, String email, Show show, List<BasketItem> items) {
        String line = "=".repeat(46), thin = "-".repeat(46);
        StringBuilder sb = new StringBuilder();
        sb.append(line).append("\n  LONDON MUSICAL TICKETS - RECEIPT\n").append(line).append('\n');
        sb.append(String.format("Receipt no : %s%n", id));
        sb.append(String.format("Issued     : %s%n", LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.UK))));
        sb.append(String.format("Customer   : %s%n", name));
        sb.append(String.format("Email      : %s%n", email)).append(thin).append('\n');
        sb.append(String.format("Musical    : %s%n", show.getMusical().getTitle()));
        sb.append(String.format("Venue      : %s%n", show.getMusical().getVenue()));
        sb.append(String.format("Show       : %s%n", show)).append(thin).append('\n');
        sb.append(String.format("%-8s%-12s%10s%n", "Seat", "Type", "Price"));
        double total = 0;
        for (BasketItem i : items) {
            sb.append(String.format("%-8s%-12s%10s%n", i.seat(), i.type(), "\u00a3" + String.format(Locale.UK, "%.2f", i.price())));
            total += i.price();
        }
        sb.append(thin).append('\n');
        sb.append(String.format("Number of tickets : %d%n", items.size()));
        sb.append(String.format(Locale.UK, "TOTAL PRICE       : \u00a3%.2f%n", total)).append(line).append('\n');
        sb.append("Thank you. Please bring this receipt to the theatre.\n");
        return sb.toString();
    }

    public static Path write(Path dir, String id, String text) throws IOException {
        Files.createDirectories(dir);
        Path p = dir.resolve("receipt_" + id + ".txt");
        Files.writeString(p, text, StandardCharsets.UTF_8);
        return p;
    }
}
