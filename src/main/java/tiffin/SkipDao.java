package tiffin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/** Reads and writes the skips table. */
public class SkipDao {
    public void skip(int userId, LocalDate date) throws SQLException {
        // The primary key allows one skip per day, so a second click changes nothing
        change("INSERT OR IGNORE INTO skips (user_id, meal_date) VALUES (?, ?)", userId, date);
    }

    public void undo(int userId, LocalDate date) throws SQLException {
        change("DELETE FROM skips WHERE user_id = ? AND meal_date = ?", userId, date);
    }

    public Set<LocalDate> datesFor(int userId) throws SQLException {
        try (Connection connection = Database.connect();
             PreparedStatement statement = connection.prepareStatement("SELECT meal_date FROM skips WHERE user_id = ?")) {
            statement.setInt(1, userId);
            Set<LocalDate> dates = new HashSet<>();
            try (ResultSet row = statement.executeQuery()) {
                while (row.next()) {
                    dates.add(LocalDate.parse(row.getString(1)));
                }
            }
            return dates;
        }
    }

    private void change(String sql, int userId, LocalDate date) throws SQLException {
        try (Connection connection = Database.connect(); PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, date.toString());
            statement.executeUpdate();
        }
    }
}
