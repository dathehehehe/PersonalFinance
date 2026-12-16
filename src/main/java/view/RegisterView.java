
package com.personalfinance.view;

import com.personalfinance.Main;
import com.personalfinance.dao.UserDAO;
import com.personalfinance.model.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class RegisterView extends VBox {

    private final TextField txtFullName = new TextField();
    private final TextField txtUsername = new TextField();
    private final TextField txtEmail = new TextField();

    private final PasswordField txtPassword = new PasswordField();
    private final PasswordField txtConfirmPassword =
            new PasswordField();

    private final UserDAO userDAO = new UserDAO();

    public RegisterView() {

        setAlignment(Pos.CENTER);
        setSpacing(12);
        setPadding(new Insets(30));
        setStyle("-fx-background-color: #F1F5F9;");

        Label title = new Label("TẠO TÀI KHOẢN");
        title.setStyle(
                "-fx-font-size: 26px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #2563EB;"
        );

        txtFullName.setPromptText("Họ và tên");
        txtUsername.setPromptText("Tên đăng nhập");
        txtEmail.setPromptText("Email (không bắt buộc)");
        txtPassword.setPromptText("Mật khẩu");
        txtConfirmPassword.setPromptText("Nhập lại mật khẩu");

        for (Control control : new Control[]{
                txtFullName,
                txtUsername,
                txtEmail,
                txtPassword,
                txtConfirmPassword
        }) {
            control.setMaxWidth(320);
        }

        Button btnRegister = new Button("ĐĂNG KÝ");
        btnRegister.setMaxWidth(320);
        btnRegister.setStyle(
                "-fx-background-color: #2563EB;"
                        + "-fx-text-fill: white;"
                        + "-fx-font-weight: bold;"
                        + "-fx-padding: 12;"
        );

        Hyperlink linkLogin = new Hyperlink(
                "Đã có tài khoản? Đăng nhập"
        );

        btnRegister.setOnAction(event -> register());

        linkLogin.setOnAction(event ->
                Main.showLogin()
        );

        getChildren().addAll(
                title,
                txtFullName,
                txtUsername,
                txtEmail,
                txtPassword,
                txtConfirmPassword,
                btnRegister,
                linkLogin
        );
    }

    private void register() {

        String fullName = txtFullName.getText().trim();
        String username = txtUsername.getText().trim();
        String email = txtEmail.getText().trim();
        String password = txtPassword.getText();
        String confirmPassword = txtConfirmPassword.getText();

        if (fullName.isEmpty() || username.isEmpty()
                || password.isEmpty()
                || confirmPassword.isEmpty()) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Vui lòng nhập đầy đủ thông tin bắt buộc!"
            );
            return;
        }

        if (username.length() < 4) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Tên đăng nhập phải có ít nhất 4 ký tự!"
            );
            return;
        }

        if (password.length() < 8) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Mật khẩu phải có ít nhất 8 ký tự!"
            );
            return;
        }

        if (!password.equals(confirmPassword)) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Mật khẩu nhập lại không khớp!"
            );
            return;
        }

        if (!email.isEmpty()
                && !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Email không hợp lệ!"
            );
            return;
        }

        try {

            if (userDAO.isUsernameExists(username)) {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Tên đăng nhập đã tồn tại!"
                );
                return;
            }

            if (!email.isEmpty()
                    && userDAO.isEmailExists(email)) {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Email đã được sử dụng!"
                );
                return;
            }

            User user = new User(
                    username,
                    password,
                    fullName,
                    email.isEmpty() ? null : email
            );

            if (userDAO.register(user)) {

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Đăng ký tài khoản thành công!"
                );

                Main.showLogin();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Đăng ký thất bại!"
                );
            }

        } catch (Exception e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Lỗi: " + e.getMessage()
            );
        }
    }

    private void showAlert(Alert.AlertType type, String message) {

        Alert alert = new Alert(type);
        alert.setTitle("Thông báo");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
