
package com.personalfinance.view;

import com.personalfinance.Main;
import com.personalfinance.dao.UserDAO;
import com.personalfinance.dao.TransactionDAO;
import com.personalfinance.model.User;
import com.personalfinance.session.Session;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class LoginView extends VBox {

    private final TextField txtUsername = new TextField();
    private final PasswordField txtPassword = new PasswordField();

    private final UserDAO userDAO = new UserDAO();

    public LoginView() {

        setAlignment(Pos.CENTER);
        setSpacing(15);
        setPadding(new Insets(40));
        setStyle("-fx-background-color: #F1F5F9;");

        Label title = new Label("PERSONAL FINANCE");
        title.setStyle(
                "-fx-font-size: 28px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #2563EB;"
        );

        Label subtitle = new Label(
                "Đăng nhập để quản lý tài chính cá nhân"
        );

        txtUsername.setPromptText("Tên đăng nhập");
        txtUsername.setMaxWidth(300);

        txtPassword.setPromptText("Mật khẩu");
        txtPassword.setMaxWidth(300);

        Button btnLogin = new Button("ĐĂNG NHẬP");
        btnLogin.setMaxWidth(300);
        btnLogin.setStyle(
                "-fx-background-color: #2563EB;"
                        + "-fx-text-fill: white;"
                        + "-fx-font-weight: bold;"
                        + "-fx-padding: 12;"
                        + "-fx-cursor: hand;"
        );

        Hyperlink linkRegister = new Hyperlink(
                "Chưa có tài khoản? Đăng ký ngay"
        );

        btnLogin.setOnAction(event -> login());

        linkRegister.setOnAction(event ->
                Main.showRegister()
        );

        getChildren().addAll(
                title,
                subtitle,
                txtUsername,
                txtPassword,
                btnLogin,
                linkRegister
        );
    }

    private void login() {

        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "Vui lòng nhập đầy đủ tài khoản và mật khẩu!"
            );
            return;
        }

        try {

            User user = userDAO.login(username, password);

            if (user != null) {

                Session.setCurrentUser(user);
                new TransactionDAO().ensureDefaultCategories(user.getId());

                Main.showDashboard();

            } else {

                showAlert(
                        Alert.AlertType.ERROR,
                        "Tên đăng nhập hoặc mật khẩu không chính xác!"
                );
            }

        } catch (Exception e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Lỗi đăng nhập: " + e.getMessage()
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
