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
import java.util.Set;

/** The customer's page: skip meals and see the bill. */
@WebServlet("/meals")
public class MealsServlet extends HttpServlet {
    private final SkipDao skips = new SkipDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        User customer = (User) request.getAttribute("user");
        try {
            Set<LocalDate> skipped = skips.datesFor(customer.id());
            YearMonth month = Web.month(request.getParameter("month"));
            request.setAttribute("skipped", skipped);
            request.setAttribute("month", month);
            request.setAttribute("bill", BillingRules.monthlyBill(customer, month, skipped, Web.now()));
            Web.show(request, response, "meals");
        } catch (SQLException error) {
            throw new ServletException(error);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        User customer = (User) request.getAttribute("user");
        try {
            LocalDate date = Web.date(request.getParameter("date"), null);
            // Checked here again, because a page can stay open past the cut-off time
            if (date == null || !customer.isActiveOn(date) || !BillingRules.canChange(date, Web.now())) {
                throw new IllegalArgumentException("This meal can't be changed any more.");
            }
            if ("undo".equals(request.getParameter("action"))) {
                skips.undo(customer.id(), date);
                Web.message(request, "Your meal is back on.");
            } else {
                skips.skip(customer.id(), date);
                Web.message(request, "Meal skipped. You won't be charged for it.");
            }
        } catch (IllegalArgumentException error) {
            Web.message(request, error.getMessage());
        } catch (SQLException error) {
            throw new ServletException(error);
        }
        response.sendRedirect("/meals");
    }
}
