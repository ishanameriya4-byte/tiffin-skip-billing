package tiffin;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Set;

/** The rules for skipping meals and working out bills. No database or web code here. */
public class BillingRules {
    /** A meal can be skipped until this time on the same day. */
    public static final LocalTime CUT_OFF = LocalTime.of(8, 0);
    public static final int MAX_DAYS_AHEAD = 30;
    public static final int MAX_START_DAYS_AHEAD = 365;

    public record Bill(int mealsServed, int mealsSkipped, int amount) { }

    public static boolean canChange(LocalDate mealDate, LocalDateTime now) {
        return now.isBefore(mealDate.atTime(CUT_OFF))
                && !mealDate.isAfter(now.toLocalDate().plusDays(MAX_DAYS_AHEAD));
    }

    /** The first day a new customer can get a meal: today, or tomorrow once the cut-off has passed. */
    public static LocalDate firstOpenDay(LocalDateTime now) {
        return lastFinalDay(now).plusDays(1);
    }

    /** The last day whose meal is final. Today counts only after the cut-off time. */
    public static LocalDate lastFinalDay(LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        return now.toLocalTime().isBefore(CUT_OFF) ? today.minusDays(1) : today;
    }

    /** Bill for one month: every final day the customer was active, except skipped days. */
    public static Bill monthlyBill(User customer, YearMonth month, Set<LocalDate> skippedDates, LocalDateTime now) {
        int served = 0;
        int skipped = 0;
        LocalDate lastFinalDay = lastFinalDay(now);
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.atDay(day);
            if (date.isAfter(lastFinalDay)) {
                break;
            }
            if (!customer.isActiveOn(date)) {
                continue;
            }
            if (skippedDates.contains(date)) {
                skipped++;
            } else {
                served++;
            }
        }
        return new Bill(served, skipped, served * customer.mealPrice());
    }
}
