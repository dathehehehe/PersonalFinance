package com.personalfinance.view;

import com.personalfinance.dao.UserDAO;
import com.personalfinance.model.User;
import com.personalfinance.session.Session;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class AccountView extends BorderPane {
    private final UserDAO dao = new UserDAO();
    private final User user = Session.getCurrentUser();

    public AccountView() {
        setPadding(new Insets(30));
        setStyle("-fx-background-color:#F1F5F9;");
        Label title = new Label("Quản lý tài khoản");
        title.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:#1E293B;");
        TextField fullName = new TextField(user.getFullName());
        TextField email = new TextField(user.getEmail() == null ? "" : user.getEmail());
        TextField username = new TextField(user.getUsername());
        username.setDisable(true);

        GridPane profile = new GridPane();
        profile.setHgap(12); profile.setVgap(12); profile.setPadding(new Insets(20));
        profile.addRow(0, new Label("Tên đăng nhập:"), username);
        profile.addRow(1, new Label("Họ tên:"), fullName);
        profile.addRow(2, new Label("Email:"), email);

        Button save = new Button("Lưu hồ sơ");
        save.setOnAction(e -> {
            if (fullName.getText().trim().isEmpty()) { warning("Họ tên không được để trống."); return; }
            try {
                user.setFullName(fullName.getText().trim());
                user.setEmail(email.getText().trim().isEmpty() ? null : email.getText().trim());
                if (dao.updateProfile(user)) info("Cập nhật hồ sơ thành công.");
                else warning("Không thể cập nhật hồ sơ.");
            } catch (Exception ex) { warning(ex.getMessage()); }
        });

        PasswordField current = new PasswordField();
        PasswordField newPassword = new PasswordField();
        PasswordField confirm = new PasswordField();
        current.setPromptText("Mật khẩu hiện tại");
        newPassword.setPromptText("Mật khẩu mới");
        confirm.setPromptText("Nhập lại mật khẩu mới");

        VBox password = new VBox(10,
                new Label("Đổi mật khẩu"),
                current, newPassword, confirm,
                new Button("Cập nhật mật khẩu"));
        ((Button) password.getChildren().get(password.getChildren().size() - 1))
                .setOnAction(e -> changePassword(current, newPassword, confirm));

        VBox box = new VBox(20, title, profile, save,
                new Separator(), password);
        setCenter(box);
    }

    private void changePassword(PasswordField current, PasswordField password,
                                PasswordField confirm) {
        if (password.getText().length() < 8) {
            warning("Mật khẩu mới phải có ít nhất 8 ký tự.");
            return;
        }
        if (!password.getText().equals(confirm.getText())) {
            warning("Mật khẩu nhập lại không khớp.");
            return;
        }
        try {
            if (dao.changePassword(user.getId(), current.getText(), password.getText()))
                info("Đổi mật khẩu thành công.");
            else warning("Mật khẩu hiện tại không đúng.");
        } catch (Exception ex) { warning(ex.getMessage()); }
    }

    private void warning(String message) {
        new Alert(Alert.AlertType.WARNING, message).showAndWait();
    }
    private void info(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }
}
