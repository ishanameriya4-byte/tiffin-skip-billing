package tiffin;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.UUID;

/** Runs before every page: checks form tokens, login and role. */
@WebFilter("/*")
public class SecurityFilter extends HttpFilter {
    private final UserDao users = new UserDao();

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String path = request.getServletPath();
        if (path.startsWith("/static/")) {
            chain.doFilter(request, response);
            return;
        }
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        if (session.getAttribute("csrf") == null) {
            session.setAttribute("csrf", UUID.randomUUID().toString());
        }
        // The token proves that the form came from our own page
        if (request.getMethod().equals("POST") && !session.getAttribute("csrf").equals(request.getParameter("csrf"))) {
            response.sendError(403, "This form has expired. Go back and refresh the page.");
            return;
        }
        try {
            boolean ready = users.providerExists();
            if (path.equals("/setup") || path.equals("/login")) {
                if (path.equals("/setup") == ready) {
                    response.sendRedirect(ready ? "/login" : "/setup");
                } else {
                    chain.doFilter(request, response);
                }
                return;
            }
            Integer userId = (Integer) session.getAttribute("userId");
            User user = userId == null ? null : users.findById(userId);
            if (user == null) {
                response.sendRedirect(ready ? "/login" : "/setup");
                return;
            }
            String home = user.isProvider() ? "/provider" : "/meals";
            if (!path.equals(home) && !path.equals("/logout")) {
                if (path.equals("/") || path.isEmpty()) {
                    response.sendRedirect(home);
                } else {
                    response.sendError(404);
                }
                return;
            }
            request.setAttribute("user", user);
            chain.doFilter(request, response);
        } catch (SQLException error) {
            throw new ServletException(error);
        }
    }
}
