package tiffin;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Opens JDBC connections to the SQLite file and creates the tables. */
public class Database {
    private static String file = System.getenv().getOrDefault("TIFFIN_DB", "tiffin.db");

    public static void useFile(String path) {
        file = path;
    }

    public static Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON"); // SQLite needs this on every connection
        }
        return connection;
    }

    public static void createTables() throws SQLException {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id            INTEGER PRIMARY KEY AUTOINCREMENT,
                    name          TEXT NOT NULL,
                    email         TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    role          TEXT NOT NULL CHECK (role IN ('PROVIDER', 'CUSTOMER')),
                    meal_price    INTEGER NOT NULL DEFAULT 0,
                    start_date    TEXT,
                    end_date      TEXT
                )""");
            // Only one provider can exist
            statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS one_provider ON users (role) WHERE role = 'PROVIDER'");
            statement.execute("""
                CREATE TABLE IF NOT EXISTS skips (
                    user_id   INTEGER NOT NULL REFERENCES users (id),
                    meal_date TEXT NOT NULL,
                    PRIMARY KEY (user_id, meal_date)
                )""");
        }
    }
}
