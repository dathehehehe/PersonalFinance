package com.personalfinance.util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {

    // Mã hóa mật khẩu
    public static String hashPassword(String password) {
        return BCrypt.hashpw(
                password,
                BCrypt.gensalt(12)
        );
    }

    // Kiểm tra mật khẩu
    public static boolean checkPassword(
            String password,
            String hashedPassword) {

        return BCrypt.checkpw(
                password,
                hashedPassword
        );
    }
}