package bank;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

final class Database {
    static Connection connect() throws SQLException {
        String url = System.getenv().getOrDefault("BANK_DB_URL", "jdbc:postgresql://localhost:5432/bank_db");
        String user = System.getenv().getOrDefault("BANK_DB_USER", "postgres");
        String password = System.getenv("BANK_DB_PASSWORD");
        if (password == null) {
            throw new IllegalStateException("Run Configuration daxilində BANK_DB_PASSWORD dəyişənini təyin et.");
        }
        return DriverManager.getConnection(url, user, password);
    }

    private Database() {}
}
