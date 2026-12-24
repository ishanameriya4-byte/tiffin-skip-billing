package tiffin;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/** First-time setup, login and logout. */
@WebServlet({"/setup", "/login", "/logout"})
public class AccountServlet extends HttpServlet {
    private final UserDao users = new UserDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        if (request.getServletPath().equals("/logout")) {
            response.sendError(405); // logging out needs the form button
            return;
        }
        Web.show(request, response, request.getServletPath().substring(1));
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            switch (request.getServletPath()) {
                case "/setup" -> {
                    users.addProvider(Web.text(request, "name", "Name"), Web.email(request), Web.newPassword(request));
                    Web.message(request, "Account created. Please log in.");
                    response.sendRedirect("/login");
                }
                case "/login" -> login(request, response);
                default -> {
                    request.getSession().invalidate();
                    response.sendRedirect("/login");
                }
            }
        } catch (IllegalArgumentException error) {
            Web.message(request, error.getMessage());
            response.sendRedirect(request.getServletPath());
        } catch (SQLException error) {
            throw new ServletException(error);
        }
    }

    private void login(HttpServletRequest request, HttpServletResponse response) throws SQLException, IOException {
        User user = users.findByEmail(Web.email(request));
        String password = request.getParameter("password");
        if (user == null || password == null || password.length() > 100 || !Passwords.matches(password, user.passwordHash())) {
            throw new IllegalArgumentException("Wrong email or password.");
        }
        request.changeSessionId(); // a session ID known before login stops working
        request.getSession().setAttribute("userId", user.id());
        response.sendRedirect("/");
    }
}
