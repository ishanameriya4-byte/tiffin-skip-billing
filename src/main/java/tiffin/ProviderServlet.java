package tiffin;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The provider's page: daily meal count, customers and monthly bills. */
@WebServlet("/provider")
public class ProviderServlet extends HttpServlet {
    public record Row(User customer, boolean active, boolean skipping, BillingRules.Bill bill) { }

    private final UserDao users = new UserDao();
    private final SkipDao skips = new SkipDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            LocalDate date;
            try {
                date = Web.date(request.getParameter("date"), Web.now().toLocalDate());
            } catch (IllegalArgumentException error) {
                date = Web.now().toLocalDate();
            }
            YearMonth month = Web.month(request.getParameter("month"));
            List<Row> rows = new ArrayList<>();
            int meals = 0;
            int total = 0;
            for (User customer : users.customers()) {
                Set<LocalDate> skipped = skips.datesFor(customer.id());
                Row row = new Row(customer, customer.isActiveOn(date), skipped.contains(date),
                        BillingRules.monthlyBill(customer, month, skipped, Web.now()));
                rows.add(row);
                meals += row.active() && !row.skipping() ? 1 : 0;
                total += row.bill().amount();
            }
            request.setAttribute("rows", rows);
            request.setAttribute("date", date);
            request.setAttribute("month", month);
            request.setAttribute("meals", meals);
            request.setAttribute("total", total);
            Web.show(request, response, "provider");
        } catch (SQLException error) {
            throw new ServletException(error);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        LocalDate today = Web.now().toLocalDate();
        try {
            if ("stop".equals(request.getParameter("action"))) {
                users.stopCustomer(Web.number(request, "id", "Customer", 1, Integer.MAX_VALUE), today);
                Web.message(request, "Meals stop after today.");
            } else {
                String email = Web.email(request);
                if (users.findByEmail(email) != null) {
                    throw new IllegalArgumentException("An account with this email already exists.");
                }
                // After the cut-off, today's meal is final, so a new customer would pay for a meal they never got
                LocalDate firstDay = BillingRules.firstOpenDay(Web.now());
                LocalDate start = Web.date(request.getParameter("start"), firstDay);
                if (start.isBefore(firstDay)) {
                    throw new IllegalArgumentException(start.equals(today)
                            ? "Today's cut-off time has passed. The first meal can be tomorrow."
                            : "The first meal can't be in the past.");
                }
                if (start.isAfter(today.plusDays(BillingRules.MAX_START_DAYS_AHEAD))) {
                    throw new IllegalArgumentException("The first meal must be within a year.");
                }
                users.addCustomer(Web.text(request, "name", "Name"), email, Web.newPassword(request),
                        Web.number(request, "price", "Price", 1, 1000), start);
                Web.message(request, "Customer added.");
            }
        } catch (IllegalArgumentException error) {
            Web.message(request, error.getMessage());
        } catch (SQLException error) {
            throw new ServletException(error);
        }
        response.sendRedirect("/provider");
    }
}
