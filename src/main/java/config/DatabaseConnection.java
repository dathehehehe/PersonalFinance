
package com.personalfinance.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/personal_finance"
                    + "?useSSL=false"
                    + "&serverTimezone=Asia/Ho_Chi_Minh"
                    + "&characterEncoding=UTF-8";

    private static final String URL = getEnvironmentValue(
            "PERSONAL_FINANCE_DB_URL", DEFAULT_URL);
    private static final String USERNAME = getEnvironmentValue(
            "PERSONAL_FINANCE_DB_USERNAME", "root");

    // Hàm tạo kết nối
    public static Connection getConnection()
            throws SQLException {

        String password = System.getenv("PERSONAL_FINANCE_DB_PASSWORD");
        if (password == null) {
            throw new SQLException(
                    "PERSONAL_FINANCE_DB_PASSWORD environment variable is not set.");
        }

        return DriverManager.getConnection(
                URL,
                USERNAME,
                password
        );
    }

    private static String getEnvironmentValue(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    // Kiểm tra kết nối database
    public static boolean testConnection() {

        try (Connection connection = getConnection()) {

            boolean connected = connection != null && !connection.isClosed();
            if (connected) {
                System.out.println("Database connection successful.");
            }
            return connected;

        } catch (SQLException e) {

            System.out.println(
                    "Database connection failed: "
                            + e.getMessage()
            );

            return false;
        }
    }
}
