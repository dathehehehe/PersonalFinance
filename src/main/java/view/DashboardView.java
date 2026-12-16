package com.personalfinance.view;

import com.personalfinance.Main;
import com.personalfinance.dao.TransactionDAO;
import com.personalfinance.model.Transaction;
import com.personalfinance.model.User;
import com.personalfinance.session.Session;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import view.TransactionView;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;

public class DashboardView extends BorderPane {

    private static final String BLUE = "#2563EB";
    private static final String DARK = "#1E293B";
    private static final String BACKGROUND = "#F1F5F9";

    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final NumberFormat currency =
            NumberFormat.getNumberInstance(new Locale("vi", "VN"));
    private TransactionView transactionView;
    private int selectedMonth = LocalDate.now().getMonthValue();
    private int selectedYear = LocalDate.now().getYear();

    public DashboardView() {
        User user = Session.getCurrentUser();
        if (user == null) {
            Main.showLogin();
            return;
        }

        setLeft(createSidebar(user));
        setCenter(createDashboard(user));
        setStyle("-fx-background-color: " + BACKGROUND + ";");
    }

    private VBox createSidebar(User user) {
        VBox sidebar = new VBox(12);
        sidebar.setPadding(new Insets(25, 15, 20, 15));
        sidebar.setPrefWidth(225);
        sidebar.setStyle("-fx-background-color: " + DARK + ";");

        Label logo = new Label("PERSONAL\nFINANCE");
        logo.setStyle("-fx-text-fill:white;-fx-font-size:23px;-fx-font-weight:bold;");
        Label menuTitle = new Label("MENU CHÍNH");
        menuTitle.setStyle("-fx-text-fill:#94A3B8;-fx-font-size:11px;-fx-font-weight:bold;");

        Button btnDashboard = createMenuButton("▦   Tổng quan");
        Button btnIncome = createMenuButton("↗   Quản lý thu");
        Button btnExpense = createMenuButton("↘   Quản lý chi");
        Button btnCategory = createMenuButton("▤   Danh mục");
        Button btnBudget = createMenuButton("◷   Ngân sách");
        Button btnStatistics = createMenuButton("▥   Thống kê");
        Button btnAccount = createMenuButton("👤   Tài khoản");
        btnDashboard.setStyle("-fx-background-color:#334155;-fx-text-fill:white;"
                + "-fx-background-radius:8;-fx-padding:13;-fx-font-size:14px;"
                + "-fx-alignment:CENTER_LEFT;");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button btnLogout = createMenuButton("⇥   Đăng xuất");
        btnLogout.setOnAction(event -> {
            Session.logout();
            Main.showLogin();
        });

        sidebar.getChildren().addAll(logo, new Separator(), menuTitle,
                btnDashboard, btnIncome, btnExpense, btnCategory, btnBudget,
                btnStatistics, spacer, new Separator(), btnAccount, btnLogout);
        btnIncome.setOnAction(e -> openTransactionView("INCOME"));
        btnExpense.setOnAction(e -> openTransactionView("EXPENSE"));
        btnDashboard.setOnAction(e -> setCenter(createDashboard(user)));
        btnCategory.setOnAction(e -> setCenter(new CategoryView()));
        btnBudget.setOnAction(e -> setCenter(new BudgetGoalView()));
        btnStatistics.setOnAction(e -> setCenter(new StatisticsView()));
        btnAccount.setOnAction(e -> setCenter(new AccountView()));
        return sidebar;
    }

    private void openTransactionView(String type) {
        if (transactionView == null) {
            transactionView = new TransactionView();
        }
        transactionView.setInitialFilter(type);
        setCenter(transactionView);
    }

    private Button createMenuButton(String text) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setStyle("-fx-background-color:transparent;-fx-text-fill:#CBD5E1;"
                + "-fx-font-size:14px;-fx-padding:13;-fx-cursor:hand;");
        button.setOnMouseEntered(event -> button.setStyle(
                "-fx-background-color:#334155;-fx-text-fill:white;"
                        + "-fx-background-radius:8;-fx-padding:13;-fx-font-size:14px;"));
        button.setOnMouseExited(event -> button.setStyle(
                "-fx-background-color:transparent;-fx-text-fill:#CBD5E1;"
                        + "-fx-font-size:14px;-fx-padding:13;-fx-cursor:hand;"));
        return button;
    }

    private ScrollPane createDashboard(User user) {
        VBox content = new VBox(22);
        content.setPadding(new Insets(28));

        ComboBox<Integer> monthFilter = new ComboBox<>();
        for (int month = 1; month <= 12; month++) {
            monthFilter.getItems().add(month);
        }
        monthFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(Integer month) {
                return month == null ? "" : String.format("Tháng %02d", month);
            }

            @Override
            public Integer fromString(String value) {
                return null;
            }
        });
        monthFilter.setValue(selectedMonth);

        ComboBox<Integer> yearFilter = new ComboBox<>();
        int currentYear = LocalDate.now().getYear();
        for (int year = currentYear - 5; year <= currentYear + 1; year++) {
            yearFilter.getItems().add(year);
        }
        yearFilter.setValue(selectedYear);
        monthFilter.setOnAction(e -> refreshDashboard(user, monthFilter, yearFilter));
        yearFilter.setOnAction(e -> refreshDashboard(user, monthFilter, yearFilter));

        Label welcome = new Label("Xin chào, " + user.getFullName() + "!");
        welcome.setStyle("-fx-font-size:27px;-fx-font-weight:bold;-fx-text-fill:#1E293B;");
        Label subtitle = new Label("Chúc bạn có một ngày quản lý tài chính hiệu quả.");
        subtitle.setStyle("-fx-text-fill:#64748B;-fx-font-size:13px;");
        VBox welcomeBox = new VBox(7, welcome, subtitle);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        VBox filters = new VBox(5, new Label("Lọc tháng / năm"),
                new HBox(8, monthFilter, yearFilter));
        HBox header = new HBox(16, welcomeBox, headerSpacer, filters);
        header.setAlignment(Pos.CENTER_LEFT);

        HBox cards = new HBox(18);
        Label balanceValue = new Label("—");
        Label incomeValue = new Label("—");
        Label expenseValue = new Label("—");
        VBox balanceCard = createCard("SỐ DƯ KHẢ DỤNG", balanceValue,
                "#2563EB", "Thu - chi - tiền đang để dành");
        VBox incomeCard = createCard("TỔNG THU", incomeValue,
                "#16A34A", "Trong tháng được chọn");
        VBox expenseCard = createCard("TỔNG CHI", expenseValue,
                "#DC2626", "Trong tháng được chọn");
        HBox.setHgrow(balanceCard, Priority.ALWAYS);
        HBox.setHgrow(incomeCard, Priority.ALWAYS);
        HBox.setHgrow(expenseCard, Priority.ALWAYS);
        cards.getChildren().addAll(balanceCard, incomeCard, expenseCard);

        CategoryAxis monthAxis = new CategoryAxis();
        monthAxis.setLabel("Tháng");
        NumberAxis amountAxis = new NumberAxis();
        amountAxis.setLabel("Số tiền (₫)");
        BarChart<String, Number> monthlyChart =
                new BarChart<>(monthAxis, amountAxis);
        monthlyChart.setTitle("Thu chi theo tháng");
        monthlyChart.setAnimated(false);
        monthlyChart.setMinHeight(300);

        PieChart categoryChart = new PieChart();
        categoryChart.setTitle("Chi tiêu theo danh mục");
        categoryChart.setAnimated(false);
        categoryChart.setMinHeight(300);

        VBox monthlyBox = new VBox(monthlyChart);
        VBox categoryBox = new VBox(categoryChart);
        monthlyBox.setStyle("-fx-background-color:white;-fx-background-radius:12;");
        categoryBox.setStyle("-fx-background-color:white;-fx-background-radius:12;");
        monthlyBox.setPadding(new Insets(12));
        categoryBox.setPadding(new Insets(12));
        HBox.setHgrow(monthlyBox, Priority.ALWAYS);
        HBox.setHgrow(categoryBox, Priority.ALWAYS);
        HBox charts = new HBox(18, monthlyBox, categoryBox);

        Label errorMessage = new Label();
        errorMessage.setStyle("-fx-text-fill:#B91C1C;-fx-font-weight:bold;");

        Label transactionTitle = new Label("Giao dịch gần đây");
        transactionTitle.setStyle("-fx-font-size:19px;-fx-font-weight:bold;"
                + "-fx-text-fill:#1E293B;");
        Button addTransaction = new Button("+ Thêm giao dịch");
        addTransaction.setStyle("-fx-background-color:" + BLUE
                + ";-fx-text-fill:white;-fx-padding:10 18;-fx-background-radius:7;");
        addTransaction.setOnAction(e -> openTransactionView("Tất cả"));
        Region titleSpacer = new Region();
        HBox.setHgrow(titleSpacer, Priority.ALWAYS);
        HBox transactionHeader = new HBox(transactionTitle, titleSpacer, addTransaction);
        transactionHeader.setAlignment(Pos.CENTER_LEFT);

        TableView<Transaction> table = new TableView<>();
        TableColumn<Transaction, String> nameColumn = new TableColumn<>("Tên giao dịch");
        nameColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getNote() == null || c.getValue().getNote().isBlank()
                        ? c.getValue().getCategoryName() : c.getValue().getNote()));
        TableColumn<Transaction, String> categoryColumn = new TableColumn<>("Danh mục");
        categoryColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getCategoryName()));
        TableColumn<Transaction, String> dateColumn = new TableColumn<>("Ngày");
        dateColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getTransactionDate().toString()));
        TableColumn<Transaction, String> amountColumn = new TableColumn<>("Số tiền");
        amountColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                formatCurrency(c.getValue().getAmount())));
        TableColumn<Transaction, String> typeColumn = new TableColumn<>("Loại");
        typeColumn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                "INCOME".equals(c.getValue().getType()) ? "Khoản thu" : "Khoản chi"));
        table.getColumns().addAll(nameColumn, categoryColumn, dateColumn,
                amountColumn, typeColumn);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Chưa có giao dịch nào"));
        table.setPrefHeight(300);

        content.getChildren().addAll(header, cards, charts, errorMessage,
                transactionHeader, table);

        try {
            YearMonth month = YearMonth.of(selectedYear, selectedMonth);
            LocalDate from = month.atDay(1);
            LocalDate to = month.atEndOfMonth();
            TransactionDAO.FinanceSummary summary =
                    transactionDAO.getSummary(user.getId(), from, to);
            balanceValue.setText(formatCurrency(transactionDAO.getCurrentBalance(user.getId())));
            incomeValue.setText(formatCurrency(summary.income()));
            expenseValue.setText(formatCurrency(summary.expense()));

            XYChart.Series<String, Number> incomeSeries = new XYChart.Series<>();
            incomeSeries.setName("Thu");
            XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();
            expenseSeries.setName("Chi");
            for (TransactionDAO.MonthlyBreakdown item
                    : transactionDAO.getMonthlyBreakdown(user.getId(), selectedYear)) {
                String monthName = String.format("%02d", item.month());
                incomeSeries.getData().add(new XYChart.Data<>(monthName, item.income()));
                expenseSeries.getData().add(new XYChart.Data<>(monthName, item.expense()));
            }
            monthlyChart.getData().addAll(incomeSeries, expenseSeries);

            for (TransactionDAO.CategoryExpense item
                    : transactionDAO.getExpensesByCategory(user.getId(), from, to)) {
                categoryChart.getData().add(
                        new PieChart.Data(item.categoryName(), item.amount().doubleValue()));
            }
            if (categoryChart.getData().isEmpty()) {
                categoryChart.setTitle("Chưa có chi tiêu trong tháng này");
            }
            table.setItems(FXCollections.observableArrayList(
                    transactionDAO.getRecentTransactions(user.getId(), 8)));
        } catch (Exception ex) {
            errorMessage.setText("Không thể tải dữ liệu từ cơ sở dữ liệu: "
                    + ex.getMessage());
            table.setPlaceholder(new Label("Không thể tải giao dịch"));
        }

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background:" + BACKGROUND + ";-fx-background-color:"
                + BACKGROUND + ";");
        return scrollPane;
    }

    private void refreshDashboard(User user, ComboBox<Integer> month,
                                  ComboBox<Integer> year) {
        if (month.getValue() == null || year.getValue() == null) {
            return;
        }
        selectedMonth = month.getValue();
        selectedYear = year.getValue();
        setCenter(createDashboard(user));
    }

    private VBox createCard(String title, Label amount, String color,
                            String description) {
        VBox card = new VBox(12);
        card.setPadding(new Insets(22));
        card.setMinHeight(145);
        card.setStyle("-fx-background-color:white;-fx-background-radius:12;"
                + "-fx-effect:dropshadow(gaussian,rgba(0,0,0,0.06),10,0,0,3);");
        Label label = new Label(title);
        label.setStyle("-fx-text-fill:#64748B;-fx-font-size:12px;-fx-font-weight:bold;");
        amount.setStyle("-fx-text-fill:" + color
                + ";-fx-font-size:25px;-fx-font-weight:bold;");
        Label detail = new Label(description);
        detail.setStyle("-fx-text-fill:#94A3B8;-fx-font-size:12px;");
        card.getChildren().addAll(label, amount, detail);
        return card;
    }

    private String formatCurrency(BigDecimal amount) {
        return currency.format(amount == null ? BigDecimal.ZERO : amount) + " ₫";
    }
}
