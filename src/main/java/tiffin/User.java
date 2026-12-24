package tiffin;

import java.time.LocalDate;

/** The provider or a customer. Price and dates are used only for customers. */
public record User(int id, String name, String email, String passwordHash, String role,
                   int mealPrice, LocalDate startDate, LocalDate endDate) {

    public boolean isProvider() {
        return role.equals("PROVIDER");
    }

    public boolean isActiveOn(LocalDate date) {
        return !isProvider() && !date.isBefore(startDate) && (endDate == null || !date.isAfter(endDate));
    }
}
