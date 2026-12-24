package tiffin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BillingRulesTest {
    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final LocalDateTime FEB = LocalDateTime.of(2027, 2, 10, 12, 0);

    private static User customer(String start, String end) {
        return new User(1, "Asha", "a@example.com", "", "CUSTOMER", 80,
                LocalDate.parse(start), end == null ? null : LocalDate.parse(end));
    }

    @Test
    void mealCanBeChangedOnlyBeforeCutOff() {
        LocalDate day = LocalDate.of(2027, 1, 10);
        assertTrue(BillingRules.canChange(day, day.atTime(7, 59)));
        assertFalse(BillingRules.canChange(day, day.atTime(8, 0)));
        assertFalse(BillingRules.canChange(day.minusDays(1), day.atTime(7, 0)));
        assertTrue(BillingRules.canChange(day.plusDays(30), day.atTime(12, 0)));
        assertFalse(BillingRules.canChange(day.plusDays(31), day.atTime(12, 0)));
    }

    @Test
    void fullMonthMinusSkippedMeals() {
        Set<LocalDate> skipped = Set.of(JAN.atDay(3), JAN.atDay(4), LocalDate.of(2027, 2, 1));
        assertEquals(new BillingRules.Bill(29, 2, 2320), BillingRules.monthlyBill(customer("2026-12-01", null), JAN, skipped, FEB));
    }

    @Test
    void onlyActiveDaysAreBilled() {
        Set<LocalDate> skipped = Set.of(JAN.atDay(5)); // before the first meal
        assertEquals(new BillingRules.Bill(11, 0, 880),
                BillingRules.monthlyBill(customer("2027-01-10", "2027-01-20"), JAN, skipped, FEB));
    }

    @Test
    void todayCountsOnlyAfterCutOff() {
        User customer = customer("2027-01-01", null);
        assertEquals(9, BillingRules.monthlyBill(customer, JAN, Set.of(), LocalDateTime.of(2027, 1, 10, 7, 59)).mealsServed());
        assertEquals(10, BillingRules.monthlyBill(customer, JAN, Set.of(), LocalDateTime.of(2027, 1, 10, 8, 0)).mealsServed());
    }

    @Test
    void futureMonthCostsNothing() {
        assertEquals(new BillingRules.Bill(0, 0, 0),
                BillingRules.monthlyBill(customer("2027-01-01", null), YearMonth.of(2027, 3), Set.of(), FEB));
    }
}
