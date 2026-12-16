
package com.personalfinance.dao;

import com.personalfinance.config.DatabaseConnection;
import com.personalfinance.model.User;
import com.personalfinance.util.PasswordUtil;

import java.sql.*;

public class UserDAO {

    // Kiểm tra username đã tồn tại
    public boolean isUsernameExists(String username)
            throws SQLException {

        String sql = "SELECT id FROM users WHERE username = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Kiểm tra email đã tồn tại
    public boolean isEmailExists(String email)
            throws SQLException {

        if (email == null || email.isBlank()) {
            return false;
        }

        String sql = "SELECT id FROM users WHERE email = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Đăng ký tài khoản
    public boolean register(User user) throws SQLException {

        String sql = """
                INSERT INTO users
                (username, password, full_name, email)
                VALUES (?, ?, ?, ?)
                """;

        String hashedPassword =
                PasswordUtil.hashPassword(user.getPassword());

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, user.getUsername());
            ps.setString(2, hashedPassword);
            ps.setString(3, user.getFullName());

            if (user.getEmail() == null ||
                    user.getEmail().isBlank()) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, user.getEmail());
            }

            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateProfile(User user) throws SQLException {
        String sql = """
                UPDATE users
                SET full_name = ?, email = ?
                WHERE id = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail());
            ps.setInt(3, user.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean changePassword(int userId, String currentPassword,
                                  String newPassword) throws SQLException {
        String selectSql = "SELECT password FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement select = conn.prepareStatement(selectSql)) {
            select.setInt(1, userId);
            try (ResultSet rs = select.executeQuery()) {
                if (!rs.next() || !PasswordUtil.checkPassword(
                        currentPassword, rs.getString("password"))) {
                    return false;
                }
            }

            try (PreparedStatement update = conn.prepareStatement(
                    "UPDATE users SET password = ? WHERE id = ?")) {
                update.setString(1, PasswordUtil.hashPassword(newPassword));
                update.setInt(2, userId);
                return update.executeUpdate() > 0;
            }
        }
    }

    // Đăng nhập
    public User login(String username, String password)
            throws SQLException {

        String sql = """
                SELECT id, username, password, full_name, email
                FROM users
                WHERE username = ?
                """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    String hashedPassword =
                            rs.getString("password");

                    if (PasswordUtil.checkPassword(
                            password, hashedPassword)) {

                        return new User(
                                rs.getInt("id"),
                                rs.getString("username"),
                                hashedPassword,
                                rs.getString("full_name"),
                                rs.getString("email")
                        );
                    }
                }
            }
        }

        return null;
    }
}
