
package com.personalfinance;

import com.personalfinance.config.DatabaseConnection;
import com.personalfinance.view.LoginView;
import com.personalfinance.view.RegisterView;
import com.personalfinance.view.DashboardView;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.stage.Stage;

public class Main extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) {

        DatabaseConnection.testConnection();

        primaryStage = stage;

        primaryStage.setTitle(
                "Personal Finance - Quản lý thu chi cá nhân"
        );

        primaryStage.setMinWidth(800);
        primaryStage.setMinHeight(550);

        showLogin();

        primaryStage.show();
    }

    public static void showLogin() {
        setScene(new LoginView(), 900, 600);
    }

    public static void showRegister() {
        setScene(new RegisterView(), 900, 650);
    }

    public static void showDashboard() {
        setScene(new DashboardView(), 1100, 700);
    }

    private static void setScene(Parent root,
                                 double width,
                                 double height) {

        Scene scene = new Scene(root, width, height);

        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
