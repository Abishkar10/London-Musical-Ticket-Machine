/** Ticket categories with a price multiplier applied to the adult price. */
public enum TicketType {
    ADULT("Adult", 1.0), SENIOR("Senior", 0.8), STUDENT("Student", 0.7);

    private final String label;
    private final double factor;

    TicketType(String label, double factor) { this.label = label; this.factor = factor; }

    public double price(double adultPrice) { return Math.round(adultPrice * factor * 100) / 100.0; }

    @Override public String toString() { return label; }
}
