package tiffin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the users table. */
public class UserDao {
    public void addProvider(String name, String email, String password) throws SQLException {
        add(name, email, password, "PROVIDER", 0, null);
    }

    public void addCustomer(String name, String email, String password, int price, LocalDate start) throws SQLException {
        add(name, email, password, "CUSTOMER", price, start);
    }

    private void add(String name, String email, String password, String role, int price, LocalDate start)
            throws SQLException {
        String sql = "INSERT INTO users (name, email, password_hash, role, meal_price, start_date) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = Database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, Passwords.hash(password));
            statement.setString(4, role);
            statement.setInt(5, price);
            statement.setString(6, start == null ? null : start.toString());
            statement.executeUpdate();
        }
    }

    public User findByEmail(String email) throws SQLException {
        return first(find("SELECT * FROM users WHERE email = ?", email));
    }

    public User findById(int id) throws SQLException {
        return first(find("SELECT * FROM users WHERE id = ?", id));
    }

    public List<User> customers() throws SQLException {
        return find("SELECT * FROM users WHERE role = ? ORDER BY name", "CUSTOMER");
    }

    public boolean providerExists() throws SQLException {
        return !find("SELECT * FROM users WHERE role = ?", "PROVIDER").isEmpty();
    }

    /** The customer's last meal is on the given date. */
    public void stopCustomer(int id, LocalDate lastDay) throws SQLException {
        String sql = "UPDATE users SET end_date = ? WHERE id = ? AND role = 'CUSTOMER' AND end_date IS NULL";
        try (Connection connection = Database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, lastDay.toString());
            statement.setInt(2, id);
            statement.executeUpdate();
        }
    }

    private List<User> find(String sql, Object value) throws SQLException {
        try (Connection connection = Database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, value);
            List<User> users = new ArrayList<>();
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    users.add(new User(row.getInt("id"), row.getString("name"), row.getString("email"),
                            row.getString("password_hash"), row.getString("role"), row.getInt("meal_price"),
                            date(row.getString("start_date")), date(row.getString("end_date"))));
                }
            }
            return users;
        }
    }

    private static LocalDate date(String text) {
        return text == null ? null : LocalDate.parse(text);
    }

    private static User first(List<User> users) {
        return users.isEmpty() ? null : users.get(0);
    }
}
