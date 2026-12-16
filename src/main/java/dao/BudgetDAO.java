package com.personalfinance.dao;

import com.personalfinance.config.DatabaseConnection;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class BudgetDAO {

    public record BudgetItem(int id, int categoryId, String categoryName,
                             BigDecimal limitAmount, BigDecimal spent,
                             int month, int year) {
        public BigDecimal usagePercent() {
            if (limitAmount.signum() <= 0) {
                return BigDecimal.ZERO;
            }
            return spent.multiply(BigDecimal.valueOf(100))
                    .divide(limitAmount, 1, RoundingMode.HALF_UP);
        }
    }

    public record GoalItem(int id, String name, BigDecimal targetAmount,
                           BigDecimal savedAmount, LocalDate targetDate) {
        public BigDecimal remainingAmount() {
            return targetAmount.subtract(savedAmount).max(BigDecimal.ZERO);
        }

        public BigDecimal progressPercent() {
            if (targetAmount.signum() <= 0) {
                return BigDecimal.ZERO;
            }
            return savedAmount.multiply(BigDecimal.valueOf(100))
                    .divide(targetAmount, 1, RoundingMode.HALF_UP);
        }
    }

    public record GoalEntry(int id, String type, BigDecimal amount,
                            LocalDate entryDate, String note) {}

    public void ensureTables() throws SQLException {
        String budgets = """
                CREATE TABLE IF NOT EXISTS budgets (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    user_id INT NOT NULL,
                    category_id INT NOT NULL,
                    amount DECIMAL(15,2) NOT NULL,
                    month INT NOT NULL,
                    year INT NOT NULL,
                    UNIQUE KEY unique_budget (user_id, category_id, month, year),
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                    FOREIGN KEY (category_id) REFERENCES categories(id)
                )
                """;
        String goals = """
                CREATE TABLE IF NOT EXISTS savings_goals (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    user_id INT NOT NULL,
                    name VARCHAR(100) NOT NULL,
                    target_amount DECIMAL(15,2) NOT NULL,
                    current_amount DECIMAL(15,2) NOT NULL DEFAULT 0,
                    deadline DATE,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                )
                """;
        String goalEntries = """
                CREATE TABLE IF NOT EXISTS savings_goal_entries (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    user_id INT NOT NULL,
                    goal_id INT NOT NULL,
                    type ENUM('CONTRIBUTION', 'WITHDRAWAL') NOT NULL,
                    amount DECIMAL(15,2) NOT NULL,
                    entry_date DATE NOT NULL,
                    note VARCHAR(500),
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_goal_entries_user_goal_date
                        (user_id, goal_id, entry_date),
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                    FOREIGN KEY (goal_id) REFERENCES savings_goals(id) ON DELETE CASCADE
                )
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            st.execute(budgets);
            st.execute(goals);
            st.execute(goalEntries);
        }
    }

    public List<BudgetItem> getBudgets(int userId) throws SQLException {
        ensureTables();
        String sql = """
                SELECT b.id, b.category_id, c.name, b.amount,
                       b.month, b.year,
                       COALESCE(SUM(t.amount), 0) spent
                FROM budgets b
                JOIN categories c ON c.id = b.category_id
                LEFT JOIN transactions t
                  ON t.category_id = b.category_id
                 AND t.user_id = b.user_id
                 AND t.type = 'EXPENSE'
                 AND MONTH(t.transaction_date) = b.month
                 AND YEAR(t.transaction_date) = b.year
                WHERE b.user_id = ?
                GROUP BY b.id, b.category_id, c.name, b.amount, b.month, b.year
                ORDER BY b.year DESC, b.month DESC, c.name
                """;
        List<BudgetItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new BudgetItem(
                            rs.getInt("id"),
                            rs.getInt("category_id"),
                            rs.getString("name"),
                            rs.getBigDecimal("amount"),
                            rs.getBigDecimal("spent"),
                            rs.getInt("month"),
                            rs.getInt("year")));
                }
            }
        }
        return list;
    }

    public boolean saveBudget(int userId, int categoryId,
                              BigDecimal limitAmount, YearMonth period)
            throws SQLException {
        if (limitAmount == null || limitAmount.signum() <= 0 || period == null) {
            throw new IllegalArgumentException("Invalid budget amount or period.");
        }
        ensureTables();
        String sql = """
                INSERT INTO budgets (user_id, category_id, amount, month, year)
                SELECT ?, c.id, ?, ?, ?
                FROM categories c
                WHERE c.id = ? AND c.user_id = ? AND c.type = 'EXPENSE'
                ON DUPLICATE KEY UPDATE amount = VALUES(amount)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setBigDecimal(2, limitAmount);
            ps.setInt(3, period.getMonthValue());
            ps.setInt(4, period.getYear());
            ps.setInt(5, categoryId);
            ps.setInt(6, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deleteBudget(int id, int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM budgets WHERE id = ? AND user_id = ?")) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }

    public List<GoalItem> getGoals(int userId) throws SQLException {
        ensureTables();
        List<GoalItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT id, name, target_amount, "
                             + "COALESCE(current_amount, 0) current_amount, deadline "
                             + "FROM savings_goals WHERE user_id = ? "
                             + "ORDER BY deadline")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date date = rs.getDate("deadline");
                    list.add(new GoalItem(
                            rs.getInt("id"),
                            rs.getString("name"),
                            rs.getBigDecimal("target_amount"),
                            rs.getBigDecimal("current_amount"),
                            date == null ? null : date.toLocalDate()));
                }
            }
        }
        return list;
    }

    public boolean saveGoal(int userId, String name,
                            BigDecimal targetAmount, BigDecimal savedAmount,
                            LocalDate targetDate) throws SQLException {
        if (name == null || name.isBlank()
                || targetAmount == null || targetAmount.signum() <= 0
                || savedAmount == null || savedAmount.signum() < 0) {
            throw new IllegalArgumentException("Invalid savings goal details.");
        }
        try {
            targetAmount = targetAmount.setScale(2, RoundingMode.UNNECESSARY);
            savedAmount = savedAmount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "Savings amounts may have at most two decimal places.", exception);
        }
        ensureTables();
        String sql = """
                INSERT INTO savings_goals
                (user_id, name, target_amount, current_amount, deadline)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {
            conn.setAutoCommit(false);
            try {
                lockUser(conn, userId);
                BigDecimal availableBalance = getAvailableBalance(conn, userId);
                if (savedAmount.compareTo(availableBalance) > 0) {
                    throw insufficientBalance(availableBalance);
                }

                ps.setInt(1, userId);
                ps.setString(2, name.trim());
                ps.setBigDecimal(3, targetAmount);
                ps.setBigDecimal(4, savedAmount);
                if (targetDate == null) {
                    ps.setNull(5, Types.DATE);
                } else {
                    ps.setDate(5, Date.valueOf(targetDate));
                }
                if (ps.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }

                if (savedAmount.signum() > 0) {
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Could not retrieve the new savings goal ID.");
                        }
                        insertGoalEntry(conn, userId, keys.getInt(1),
                                "CONTRIBUTION", savedAmount, LocalDate.now(),
                                "Số dư ban đầu");
                    }
                }
                conn.commit();
                return true;
            } catch (SQLException | RuntimeException exception) {
                rollback(conn, exception);
                throw exception;
            }
        }
    }

    public void recordGoalEntry(int userId, int goalId, String type,
                                BigDecimal amount, LocalDate entryDate,
                                String note) throws SQLException {
        if (!"CONTRIBUTION".equals(type) && !"WITHDRAWAL".equals(type)) {
            throw new IllegalArgumentException("Invalid savings goal entry type.");
        }
        if (amount == null || amount.signum() <= 0 || entryDate == null) {
            throw new IllegalArgumentException("Enter a positive amount and a valid date.");
        }
        try {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "Savings amounts may have at most two decimal places.", exception);
        }
        if (note != null && note.length() > 500) {
            throw new IllegalArgumentException("The note cannot exceed 500 characters.");
        }

        ensureTables();
        String selectGoal = """
                SELECT COALESCE(current_amount, 0) current_amount
                FROM savings_goals
                WHERE id = ? AND user_id = ?
                FOR UPDATE
                """;
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                lockUser(conn, userId);
                BigDecimal currentAmount;
                try (PreparedStatement ps = conn.prepareStatement(selectGoal)) {
                    ps.setInt(1, goalId);
                    ps.setInt(2, userId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalArgumentException("Savings goal not found.");
                        }
                        currentAmount = rs.getBigDecimal("current_amount");
                    }
                }

                BigDecimal updatedAmount;
                if ("WITHDRAWAL".equals(type)) {
                    if (amount.compareTo(currentAmount) > 0) {
                        throw new IllegalArgumentException(
                                "Số tiền rút vượt quá số dư hiện có của mục tiêu.");
                    }
                    updatedAmount = currentAmount.subtract(amount);
                } else {
                    BigDecimal availableBalance = getAvailableBalance(conn, userId);
                    if (amount.compareTo(availableBalance) > 0) {
                        throw insufficientBalance(availableBalance);
                    }
                    updatedAmount = currentAmount.add(amount);
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE savings_goals SET current_amount = ? "
                                + "WHERE id = ? AND user_id = ?")) {
                    ps.setBigDecimal(1, updatedAmount);
                    ps.setInt(2, goalId);
                    ps.setInt(3, userId);
                    if (ps.executeUpdate() != 1) {
                        throw new SQLException("Could not update the savings goal balance.");
                    }
                }

                insertGoalEntry(conn, userId, goalId, type, amount,
                        entryDate, note == null || note.isBlank() ? null : note.trim());
                conn.commit();
            } catch (SQLException | RuntimeException exception) {
                rollback(conn, exception);
                throw exception;
            }
        }
    }

    private void lockUser(Connection conn, int userId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT id FROM users WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Không tìm thấy tài khoản.");
                }
            }
        }
    }

    private BigDecimal getAvailableBalance(Connection conn, int userId)
            throws SQLException {
        String sql = """
                SELECT COALESCE((
                    SELECT SUM(CASE
                        WHEN type = 'INCOME' THEN amount
                        ELSE -amount
                    END)
                    FROM transactions
                    WHERE user_id = ?
                ), 0) - COALESCE((
                    SELECT SUM(current_amount)
                    FROM savings_goals
                    WHERE user_id = ?
                ), 0) available_balance
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal("available_balance");
            }
        }
    }

    private IllegalArgumentException insufficientBalance(BigDecimal available) {
        return new IllegalArgumentException(
                "Số dư khả dụng không đủ để góp. Hiện còn: "
                        + available.toPlainString() + " ₫.");
    }

    public List<GoalEntry> getGoalEntries(int userId, int goalId)
            throws SQLException {
        ensureTables();
        String sql = """
                SELECT id, type, amount, entry_date, note
                FROM savings_goal_entries
                WHERE user_id = ? AND goal_id = ?
                ORDER BY entry_date DESC, id DESC
                """;
        List<GoalEntry> entries = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, goalId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(new GoalEntry(
                            rs.getInt("id"),
                            rs.getString("type"),
                            rs.getBigDecimal("amount"),
                            rs.getDate("entry_date").toLocalDate(),
                            rs.getString("note")));
                }
            }
        }
        return entries;
    }

    private void insertGoalEntry(Connection conn, int userId, int goalId,
                                 String type, BigDecimal amount,
                                 LocalDate entryDate, String note)
            throws SQLException {
        String sql = """
                INSERT INTO savings_goal_entries
                (user_id, goal_id, type, amount, entry_date, note)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, goalId);
            ps.setString(3, type);
            ps.setBigDecimal(4, amount);
            ps.setDate(5, Date.valueOf(entryDate));
            ps.setString(6, note);
            ps.executeUpdate();
        }
    }

    private void rollback(Connection conn, Exception exception) {
        try {
            conn.rollback();
        } catch (SQLException rollbackException) {
            exception.addSuppressed(rollbackException);
        }
    }

    public boolean deleteGoal(int id, int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM savings_goals WHERE id = ? AND user_id = ?")) {
            ps.setInt(1, id);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        }
    }
}
