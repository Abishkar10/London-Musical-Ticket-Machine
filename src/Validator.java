/** Input validation helpers (Stage 4). */
public final class Validator {
    private Validator() { }

    /** Seat code: row letter A-E followed by number 1-10, e.g. B7. */
    public static boolean isValidSeat(String s) {
        return s != null && s.matches("[A-E](10|[1-9])");
    }

    /** Customer name: 2-50 letters, spaces, hyphens or apostrophes, starting with a letter. */
    public static boolean isValidName(String s) {
        return s != null && s.matches("\\p{L}[\\p{L} '\\-]{1,49}");
    }

    public static boolean isValidEmail(String s) {
        return s != null && s.matches("[\\w.+\\-]+@[\\w\\-]+(\\.[\\w\\-]+)+");
    }
}
