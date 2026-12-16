
package com.personalfinance.dao;

import com.personalfinance.config.DatabaseConnection;
import com.personalfinance.model.Transaction;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class TransactionDAO {

    public record FinanceSummary(BigDecimal income, BigDecimal expense) {
        public BigDecimal balance() {
            return income.subtract(expense);
        }
    }

    public record MonthlyBreakdown(int month, BigDecimal income,
                                   BigDecimal expense) {}

    public record CategoryExpense(String categoryName, BigDecimal amount) {}

    // Đối tượng danh mục dùng cho ComboBox
    public record CategoryOption(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    // Tạo danh mục mặc định nếu tài khoản chưa có
    public void ensureDefaultCategories(int userId)
            throws SQLException {

        String sql = """
                INSERT IGNORE INTO categories
                (user_id, name, type)
                VALUES (?, ?, ?)
                """;

        String[][] defaults = {
                {"Lương", "INCOME"},
                {"Thưởng", "INCOME"},
                {"Làm thêm", "INCOME"},
                {"Thu nhập khác", "INCOME"},
                {"Ăn uống", "EXPENSE"},
                {"Đi lại", "EXPENSE"},
                {"Nhà ở", "EXPENSE"},
                {"Mua sắm", "EXPENSE"},
                {"Giải trí", "EXPENSE"},
                {"Khác", "EXPENSE"}
        };

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            for (String[] item : defaults) {
                ps.setInt(1, userId);
                ps.setString(2, item[0]);
                ps.setString(3, item[1]);
                ps.addBatch();
            }

            ps.executeBatch();
        }
    }

    // Lấy danh sách danh mục theo loại thu hoặc chi
    public List<CategoryOption> getCategories(
            int userId, String type) throws SQLException {

        List<CategoryOption> list = new ArrayList<>();

        String sql = """
                SELECT id, name
                FROM categories
                WHERE user_id = ? AND type = ?
                ORDER BY name
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setString(2, type);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new CategoryOption(
                            rs.getInt("id"),
                            rs.getString("name")
                    ));
                }
            }
        }

        return list;
    }

    public boolean insertCategory(int userId, String name, String type)
            throws SQLException {
        String sql = """
                INSERT INTO categories (user_id, name, type)
                SELECT ?, ?, ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM categories
                    WHERE user_id = ? AND name = ? AND type = ?
                )
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, name);
            ps.setString(3, type);
            ps.setInt(4, userId);
            ps.setString(5, name);
            ps.setString(6, type);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateCategory(int id, int userId, String name, String type)
            throws SQLException {
        String sql = """
                UPDATE categories
                SET name = ?, type = ?
                WHERE id = ? AND user_id = ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, type);
            ps.setInt(3, id);
            ps.setInt(4, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteCategory(int id, int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM categories WHERE id = ? AND user_id = ? "
                             + "AND NOT EXISTS (SELECT 1 FROM transactions "
                             + "WHERE category_id = ? AND user_id = ?)")) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            ps.setInt(3, id);
            ps.setInt(4, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public FinanceSummary getSummary(int userId, LocalDate from, LocalDate to)
            throws SQLException {
        String sql = """
                SELECT
                    COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) income,
                    COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) expense
                FROM transactions
                WHERE user_id = ?
                  AND transaction_date BETWEEN ? AND ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new FinanceSummary(
                        rs.getBigDecimal("income"),
                        rs.getBigDecimal("expense"));
            }
        }
    }

    public BigDecimal getCurrentBalance(int userId) throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(CASE
                    WHEN type = 'INCOME' THEN amount
                    ELSE -amount
                END), 0)
                - COALESCE((
                    SELECT SUM(current_amount)
                    FROM savings_goals
                    WHERE user_id = ?
                ), 0) balance
                FROM transactions
                WHERE user_id = ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal("balance");
            }
        }
    }

    public List<MonthlyBreakdown> getMonthlyBreakdown(int userId, int year)
            throws SQLException {
        String sql = """
                SELECT MONTH(transaction_date) month_number,
                       COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) income,
                       COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) expense
                FROM transactions
                WHERE user_id = ? AND transaction_date >= ? AND transaction_date < ?
                GROUP BY MONTH(transaction_date)
                """;
        BigDecimal[] incomes = new BigDecimal[12];
        BigDecimal[] expenses = new BigDecimal[12];
        for (int i = 0; i < 12; i++) {
            incomes[i] = BigDecimal.ZERO;
            expenses[i] = BigDecimal.ZERO;
        }

        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to = from.plusYears(1);
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int month = rs.getInt("month_number") - 1;
                    incomes[month] = rs.getBigDecimal("income");
                    expenses[month] = rs.getBigDecimal("expense");
                }
            }
        }

        List<MonthlyBreakdown> result = new ArrayList<>(12);
        for (int i = 0; i < 12; i++) {
            result.add(new MonthlyBreakdown(i + 1, incomes[i], expenses[i]));
        }
        return result;
    }

    public List<CategoryExpense> getExpensesByCategory(
            int userId, LocalDate from, LocalDate to) throws SQLException {
        String sql = """
                SELECT c.name category_name, SUM(t.amount) amount
                FROM transactions t
                JOIN categories c ON c.id = t.category_id
                WHERE t.user_id = ? AND t.type = 'EXPENSE'
                  AND t.transaction_date BETWEEN ? AND ?
                GROUP BY c.id, c.name
                ORDER BY amount DESC, c.name
                """;
        List<CategoryExpense> result = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new CategoryExpense(
                            rs.getString("category_name"),
                            rs.getBigDecimal("amount")));
                }
            }
        }
        return result;
    }

    public List<Transaction> getRecentTransactions(int userId, int limit)
            throws SQLException {
        if (limit < 1) {
            throw new IllegalArgumentException("Limit must be positive.");
        }
        String sql = """
                SELECT t.id, t.user_id, t.category_id, t.amount, t.type,
                       t.transaction_date, t.note, c.name category_name
                FROM transactions t
                JOIN categories c ON c.id = t.category_id
                WHERE t.user_id = ?
                ORDER BY t.transaction_date DESC, t.id DESC
                LIMIT ?
                """;
        List<Transaction> result = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapTransaction(rs));
                }
            }
        }
        return result;
    }

    public List<Transaction> getTransactionsBetween(
            int userId, LocalDate from, LocalDate to) throws SQLException {
        if (from == null || to == null || to.isBefore(from)) {
            throw new IllegalArgumentException("A valid date range is required.");
        }
        String sql = """
                SELECT t.id, t.user_id, t.category_id, t.amount, t.type,
                       t.transaction_date, t.note, c.name category_name
                FROM transactions t
                JOIN categories c ON c.id = t.category_id
                WHERE t.user_id = ? AND t.transaction_date BETWEEN ? AND ?
                ORDER BY t.transaction_date DESC, t.id DESC
                """;
        List<Transaction> result = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapTransaction(rs));
                }
            }
        }
        return result;
    }

    public List<Transaction> getTransactionsForMonth(
            int userId, YearMonth month) throws SQLException {
        if (month == null) {
            throw new IllegalArgumentException("A month is required.");
        }
        return getTransactionsBetween(userId, month.atDay(1), month.atEndOfMonth());
    }

    // Lấy tất cả giao dịch của một người dùng
    public List<Transaction> getAll(int userId)
            throws SQLException {

        return search(userId, "", "Tất cả");
    }

    // Tìm kiếm và lọc giao dịch
    public List<Transaction> search(
            int userId,
            String keyword,
            String type
    ) throws SQLException {

        List<Transaction> list = new ArrayList<>();

        StringBuilder sql = new StringBuilder("""
                SELECT t.id, t.user_id, t.category_id,
                       t.amount, t.type, t.transaction_date,
                       t.note, c.name AS category_name
                FROM transactions t
                INNER JOIN categories c
                    ON t.category_id = c.id
                WHERE t.user_id = ?
                """);

        if (type != null && !type.equals("Tất cả")) {
            sql.append(" AND t.type = ?");
        }

        sql.append("""
                AND (
                    c.name LIKE ?
                    OR COALESCE(t.note, '') LIKE ?
                )
                ORDER BY t.transaction_date DESC, t.id DESC
                """);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int index = 1;

            ps.setInt(index++, userId);

            if (type != null && !type.equals("Tất cả")) {
                ps.setString(index++, type);
            }

            String searchValue = "%" +
                    (keyword == null ? "" : keyword.trim()) + "%";

            ps.setString(index++, searchValue);
            ps.setString(index, searchValue);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    list.add(mapTransaction(rs));
                }
            }
        }

        return list;
    }

    private Transaction mapTransaction(ResultSet rs) throws SQLException {
        Transaction transaction = new Transaction(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getInt("category_id"),
                rs.getBigDecimal("amount"),
                rs.getString("type"),
                rs.getDate("transaction_date").toLocalDate(),
                rs.getString("note"));
        transaction.setCategoryName(rs.getString("category_name"));
        return transaction;
    }

    // Thêm giao dịch
    public boolean insert(Transaction transaction)
            throws SQLException {

        String sql = """
                INSERT INTO transactions
                (user_id, category_id, amount, type,
                 transaction_date, note)
                SELECT ?, c.id, ?, ?, ?, ?
                FROM categories c
                WHERE c.id = ?
                  AND c.user_id = ?
                  AND c.type = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, transaction.getUserId());
            ps.setBigDecimal(2, transaction.getAmount());
            ps.setString(3, transaction.getType());
            ps.setDate(4, Date.valueOf(
                    transaction.getTransactionDate()
            ));
            ps.setString(5, transaction.getNote());
            ps.setInt(6, transaction.getCategoryId());
            ps.setInt(7, transaction.getUserId());
            ps.setString(8, transaction.getType());

            return ps.executeUpdate() > 0;
        }
    }

    // Cập nhật giao dịch
    public boolean update(Transaction transaction)
            throws SQLException {

        String sql = """
                UPDATE transactions t
                SET t.category_id = ?,
                    t.amount = ?,
                    t.type = ?,
                    t.transaction_date = ?,
                    t.note = ?
                WHERE t.id = ?
                  AND t.user_id = ?
                  AND EXISTS (
                      SELECT 1
                      FROM categories c
                      WHERE c.id = ?
                        AND c.user_id = t.user_id
                        AND c.type = ?
                  )
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, transaction.getCategoryId());
            ps.setBigDecimal(2, transaction.getAmount());
            ps.setString(3, transaction.getType());
            ps.setDate(4, Date.valueOf(
                    transaction.getTransactionDate()
            ));
            ps.setString(5, transaction.getNote());
            ps.setInt(6, transaction.getId());
            ps.setInt(7, transaction.getUserId());
            ps.setInt(8, transaction.getCategoryId());
            ps.setString(9, transaction.getType());

            return ps.executeUpdate() > 0;
        }
    }

    // Xóa giao dịch
    public boolean delete(int id, int userId)
            throws SQLException {

        String sql = """
                DELETE FROM transactions
                WHERE id = ? AND user_id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.setInt(2, userId);

            return ps.executeUpdate() > 0;
        }
    }
}
