package tiffin;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/** Small helpers shared by the servlets and JSP pages. */
public class Web {
    /** Indian time wherever the server runs. Tests replace this with a fixed clock. */
    public static Clock clock = Clock.system(ZoneId.of("Asia/Kolkata"));

    public static LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    public static void show(HttpServletRequest request, HttpServletResponse response, String page)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/" + page + ".jsp").forward(request, response);
    }

    /** Saves a message that the next page shows once. */
    public static void message(HttpServletRequest request, String text) {
        request.getSession().setAttribute("message", text);
    }

    public static String text(HttpServletRequest request, String field, String label) {
        String value = request.getParameter(field);
        value = value == null ? "" : value.trim();
        if (value.isEmpty() || value.length() > 100) {
            throw new IllegalArgumentException(label + " is required and can have at most 100 characters.");
        }
        return value;
    }

    public static String email(HttpServletRequest request) {
        String value = text(request, "email", "Email").toLowerCase();
        if (!value.matches("[^@\\s]+@[^@\\s]+")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return value;
    }

    public static String newPassword(HttpServletRequest request) {
        String value = request.getParameter("password");
        if (value == null || value.length() < 8 || value.length() > 100) {
            throw new IllegalArgumentException("The password must have 8 to 100 characters.");
        }
        return value;
    }

    public static int number(HttpServletRequest request, String field, String label, int min, int max) {
        try {
            int value = Integer.parseInt(text(request, field, label));
            if (value >= min && value <= max) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // the message below covers this too
        }
        throw new IllegalArgumentException(label + " must be a whole number from " + min + " to " + max + ".");
    }

    public static LocalDate date(String value, LocalDate fallback) {
        try {
            return value == null || value.isBlank() ? fallback : LocalDate.parse(value);
        } catch (DateTimeParseException error) {
            throw new IllegalArgumentException("Enter a valid date.");
        }
    }

    public static YearMonth month(String value) {
        try {
            return value == null || value.isBlank() ? YearMonth.from(now()) : YearMonth.parse(value);
        } catch (DateTimeParseException error) {
            return YearMonth.from(now());
        }
    }

    /** Makes user text safe to show inside HTML. */
    public static String escape(Object value) {
        return String.valueOf(value).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
