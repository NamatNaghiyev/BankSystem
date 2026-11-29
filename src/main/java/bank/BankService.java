package bank;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BankService {
    private static final String ACCOUNT_COLUMNS = "account_number, owner_name, balance_in_qepik";

    public boolean createAccount(String number, String owner) throws SQLException {
        Account account = new Account(number, owner);
        String sql = "INSERT INTO bank.accounts(account_number, owner_name) VALUES (?, ?) ON CONFLICT (account_number) DO NOTHING";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, account.getAccountNumber());
            ps.setString(2, account.getOwnerName());
            return ps.executeUpdate() == 1;
        }
    }

    public Account findAccount(String number) throws SQLException {
        String sql = "SELECT " + ACCOUNT_COLUMNS + " FROM bank.accounts WHERE account_number = ?";
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, number);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? readAccount(rs) : null;
            }
        }
    }

    public List<Account> listAccounts() throws SQLException {
        String sql = "SELECT " + ACCOUNT_COLUMNS + " FROM bank.accounts ORDER BY account_number";
        List<Account> accounts = new ArrayList<>();
        try (Connection c = Database.connect(); Statement statement = c.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) accounts.add(readAccount(rows));
        }
        return accounts;
    }

    public long getAccountCount() throws SQLException {
        try (Connection c = Database.connect();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT count(*) FROM bank.accounts")) {
            rs.next();
            return rs.getLong(1);
        }
    }

    public void deposit(String number, long amount) throws SQLException {
        apply(Operation.DEPOSIT, null, number, amount);
    }

    public void withdraw(String number, long amount) throws SQLException {
        apply(Operation.WITHDRAW, number, null, amount);
    }

    public void transfer(String sender, String receiver, long amount) throws SQLException {
        apply(Operation.TRANSFER, sender, receiver, amount);
    }

    private enum Operation { DEPOSIT, WITHDRAW, TRANSFER }

    private void apply(Operation kind, String sender, String receiver, long amount) throws SQLException {
        if (amount <= 0) throw new IllegalArgumentException("Məbləğ müsbət olmalıdır.");
        if (sender != null && sender.equals(receiver)) throw new IllegalArgumentException("İki fərqli hesab seç.");
        try (Connection c = Database.connect()) {
            c.setAutoCommit(false);
            try {
                Map<String, Account> accounts = lockAccounts(c, sender, receiver);
                Account from = accounts.get(sender);
                Account to = accounts.get(receiver);
                boolean ok = switch (kind) {
                    case DEPOSIT -> to != null && to.deposit(amount);
                    case WITHDRAW -> from != null && from.withdraw(amount);
                    case TRANSFER -> from != null && from.transfer(to, amount);
                };
                if (!ok) {
                    throw new IllegalArgumentException("Əməliyyat alınmadı. Hesab nömrəsini, qalığı və məbləği yoxla.");
                }
                for (Account account : accounts.values()) saveBalance(c, account);
                String sql = "INSERT INTO bank.transactions(kind, sender, receiver, amount_in_qepik) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, kind.name());
                    ps.setString(2, sender);
                    ps.setString(3, receiver);
                    ps.setLong(4, amount);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                try {
                    c.rollback();
                } catch (SQLException rollbackFailure) {
                    ex.addSuppressed(rollbackFailure);
                }
                throw ex;
            }
        }
    }

    private static Map<String, Account> lockAccounts(Connection c, String sender, String receiver) throws SQLException {
        // Hər iki istiqamətdə köçürmələr hesabları eyni ardıcıllıqda kilidləyir.
        String sql = "SELECT " + ACCOUNT_COLUMNS + " FROM bank.accounts WHERE account_number IN (?, ?) ORDER BY account_number FOR UPDATE";
        Map<String, Account> accounts = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sender);
            ps.setString(2, receiver);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Account account = readAccount(rs);
                    accounts.put(account.getAccountNumber(), account);
                }
            }
        }
        return accounts;
    }

    private static Account readAccount(ResultSet rs) throws SQLException {
        return new Account(rs.getString("account_number"), rs.getString("owner_name"), rs.getLong("balance_in_qepik"));
    }

    private static void saveBalance(Connection c, Account account) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE bank.accounts SET balance_in_qepik = ? WHERE account_number = ?")) {
            ps.setLong(1, account.getBalanceInQepik());
            ps.setString(2, account.getAccountNumber());
            ps.executeUpdate();
        }
    }

    public record Entry(long id, java.time.OffsetDateTime time, String kind, String sender, String receiver, long amount) {}

    public List<Entry> recentHistory(String number) throws SQLException {
        String sql = """
                SELECT id, created_at, kind, sender, receiver, amount_in_qepik
                FROM bank.transactions WHERE sender = ? OR receiver = ? ORDER BY id DESC LIMIT 20
                """;
        List<Entry> entries = new ArrayList<>();
        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, number);
            ps.setString(2, number);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(new Entry(rs.getLong(1), rs.getObject(2, java.time.OffsetDateTime.class),
                            rs.getString(3), rs.getString(4), rs.getString(5), rs.getLong(6)));
                }
            }
        }
        return entries;
    }
}
