package com.personalfinance.view;

import com.personalfinance.dao.BudgetDAO;
import com.personalfinance.dao.TransactionDAO;
import com.personalfinance.dao.TransactionDAO.CategoryOption;
import com.personalfinance.session.Session;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;

public class BudgetGoalView extends BorderPane {
    private final BudgetDAO dao = new BudgetDAO();
    private final TransactionDAO transactionDao = new TransactionDAO();
    private final int userId = Session.getCurrentUser().getId();
    private final TableView<BudgetDAO.BudgetItem> budgetTable = new TableView<>();
    private final TableView<BudgetDAO.GoalItem> goalTable = new TableView<>();
    private final Label budgetNotice = new Label();
    private final NumberFormat currency =
            NumberFormat.getNumberInstance(new Locale("vi", "VN"));

    public BudgetGoalView() {
        setPadding(new Insets(25));
        setStyle("-fx-background-color:#F1F5F9;");
        Label title = new Label("Ngân sách và mục tiêu tiết kiệm");
        title.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:#1E293B;");
        Button addBudget = new Button("+ Thêm ngân sách");
        Button addGoal = new Button("+ Thêm mục tiêu");
        addBudget.setOnAction(e -> showBudgetDialog());
        addGoal.setOnAction(e -> showGoalDialog());
        HBox actions = new HBox(10, addBudget, addGoal);
        budgetNotice.setStyle("-fx-text-fill:#B45309;-fx-font-weight:bold;");
        createBudgetTable();
        createGoalTable();
        VBox budgets = new VBox(10, new Label("Ngân sách"), budgetTable);
        Button contribute = new Button("Góp tiền");
        Button withdraw = new Button("Rút tiền");
        Button history = new Button("Lịch sử");
        contribute.setOnAction(e -> showGoalEntryDialog("CONTRIBUTION"));
        withdraw.setOnAction(e -> showGoalEntryDialog("WITHDRAWAL"));
        history.setOnAction(e -> showGoalHistory());
        HBox goalActions = new HBox(8, contribute, withdraw, history);
        VBox goals = new VBox(10, new Label("Mục tiêu tiết kiệm"),
                goalActions, goalTable);
        VBox.setVgrow(budgetTable, Priority.ALWAYS);
        VBox.setVgrow(goalTable, Priority.ALWAYS);
        HBox tables = new HBox(20, budgets, goals);
        HBox.setHgrow(budgets, Priority.ALWAYS);
        HBox.setHgrow(goals, Priority.ALWAYS);
        setTop(new VBox(12, title, actions, budgetNotice));
        setCenter(tables);
        BorderPane.setMargin(tables, new Insets(15, 0, 0, 0));
        load();
    }

    private void createBudgetTable() {
        TableColumn<BudgetDAO.BudgetItem, String> name = new TableColumn<>("Danh mục");
        name.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().categoryName()));
        TableColumn<BudgetDAO.BudgetItem, String> limit = new TableColumn<>("Hạn mức");
        limit.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().limitAmount().toPlainString()));
        TableColumn<BudgetDAO.BudgetItem, String> spent = new TableColumn<>("Đã chi");
        spent.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().spent().toPlainString()));
        TableColumn<BudgetDAO.BudgetItem, String> usage = new TableColumn<>("% đã dùng");
        usage.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().usagePercent().toPlainString() + "%"));
        TableColumn<BudgetDAO.BudgetItem, String> status = new TableColumn<>("Trạng thái");
        status.setCellValueFactory(c -> {
            BigDecimal percent = c.getValue().usagePercent();
            String text = percent.compareTo(BigDecimal.valueOf(100)) >= 0
                    ? "Đã vượt ngân sách"
                    : percent.compareTo(BigDecimal.valueOf(80)) >= 0
                    ? "Sắp vượt ngân sách" : "Trong hạn";
            return new javafx.beans.property.SimpleStringProperty(text);
        });
        TableColumn<BudgetDAO.BudgetItem, String> period = new TableColumn<>("Tháng");
        period.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                String.format("%02d/%d", c.getValue().month(), c.getValue().year())));
        budgetTable.getColumns().addAll(name, limit, spent, usage, status, period);
        budgetTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        budgetTable.setRowFactory(tv -> {
            TableRow<BudgetDAO.BudgetItem> row = new TableRow<>();
            ContextMenu menu = new ContextMenu();
            MenuItem delete = new MenuItem("Xóa");
            delete.setOnAction(e -> deleteBudget(row.getItem()));
            menu.getItems().add(delete);
            row.setContextMenu(menu);
            return row;
        });
    }

    private void createGoalTable() {
        TableColumn<BudgetDAO.GoalItem, String> name = new TableColumn<>("Mục tiêu");
        name.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().name()));
        TableColumn<BudgetDAO.GoalItem, String> target = new TableColumn<>("Cần đạt");
        target.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().targetAmount().toPlainString()));
        TableColumn<BudgetDAO.GoalItem, String> saved = new TableColumn<>("Đã tiết kiệm");
        saved.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                formatCurrency(c.getValue().savedAmount())));
        TableColumn<BudgetDAO.GoalItem, String> remaining = new TableColumn<>("Còn thiếu");
        remaining.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                formatCurrency(c.getValue().remainingAmount())));
        TableColumn<BudgetDAO.GoalItem, String> progress = new TableColumn<>("Tiến độ");
        progress.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().progressPercent().toPlainString() + "%"));
        goalTable.getColumns().addAll(name, target, saved, remaining, progress);
        goalTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        goalTable.setRowFactory(tv -> {
            TableRow<BudgetDAO.GoalItem> row = new TableRow<>();
            ContextMenu menu = new ContextMenu();
            MenuItem contribute = new MenuItem("Góp tiền");
            contribute.setOnAction(e -> {
                if (row.getItem() != null) {
                    goalTable.getSelectionModel().select(row.getItem());
                    showGoalEntryDialog("CONTRIBUTION");
                }
            });
            MenuItem withdraw = new MenuItem("Rút tiền");
            withdraw.setOnAction(e -> {
                if (row.getItem() != null) {
                    goalTable.getSelectionModel().select(row.getItem());
                    showGoalEntryDialog("WITHDRAWAL");
                }
            });
            MenuItem history = new MenuItem("Lịch sử");
            history.setOnAction(e -> {
                if (row.getItem() != null) {
                    goalTable.getSelectionModel().select(row.getItem());
                    showGoalHistory();
                }
            });
            MenuItem delete = new MenuItem("Xóa");
            delete.setOnAction(e -> deleteGoal(row.getItem()));
            menu.getItems().addAll(contribute, withdraw, history,
                    new SeparatorMenuItem(), delete);
            row.setContextMenu(menu);
            return row;
        });
    }

    private void showBudgetDialog() {
        try {
            var categories = transactionDao.getCategories(userId, "EXPENSE");
            if (categories.isEmpty()) {
                transactionDao.ensureDefaultCategories(userId);
                categories = transactionDao.getCategories(userId, "EXPENSE");
            }
            ComboBox<CategoryOption> category = new ComboBox<>();
            category.setItems(FXCollections.observableArrayList(categories));
            TextField limit = new TextField();
            DatePicker period = new DatePicker(LocalDate.now());
            Dialog<ButtonType> dialog = createDialog("Thêm ngân sách",
                    new Label("Danh mục:"), category,
                    new Label("Hạn mức:"), limit,
                    new Label("Tháng áp dụng:"), period);
            dialog.showAndWait().ifPresent(result -> {
                if (result.getButtonData() != ButtonBar.ButtonData.OK_DONE) return;
                try {
                    if (category.getValue() == null || limit.getText().isBlank()
                            || period.getValue() == null) {
                        warning("Vui lòng nhập đầy đủ thông tin."); return;
                    }
                    BigDecimal amount = new BigDecimal(limit.getText().trim());
                    if (amount.signum() <= 0) { warning("Hạn mức phải lớn hơn 0."); return; }
                    dao.saveBudget(userId, category.getValue().id(), amount,
                            YearMonth.from(period.getValue()));
                    load();
                } catch (Exception ex) { warning(ex.getMessage()); }
            });
        } catch (Exception ex) { warning(ex.getMessage()); }
    }

    private void showGoalDialog() {
        TextField name = new TextField();
        TextField target = new TextField();
        TextField saved = new TextField("0");
        saved.setPromptText("Số dư ban đầu nếu đã có");
        DatePicker date = new DatePicker();
        Dialog<ButtonType> dialog = createDialog("Thêm mục tiêu",
                new Label("Tên mục tiêu:"), name,
                new Label("Số tiền mục tiêu:"), target,
                new Label("Số dư ban đầu:"), saved,
                new Label("Ngày mục tiêu:"), date);
        dialog.showAndWait().ifPresent(result -> {
            if (result.getButtonData() != ButtonBar.ButtonData.OK_DONE) return;
            try {
                if (name.getText().isBlank() || target.getText().isBlank()) {
                    warning("Vui lòng nhập tên và số tiền mục tiêu."); return;
                }
                BigDecimal targetAmount = new BigDecimal(target.getText().trim());
                BigDecimal savedAmount = new BigDecimal(saved.getText().trim());
                if (targetAmount.signum() <= 0 || savedAmount.signum() < 0) {
                    warning("Số tiền không hợp lệ."); return;
                }
                dao.saveGoal(userId, name.getText().trim(), targetAmount,
                        savedAmount, date.getValue());
                load();
            } catch (Exception ex) { warning(ex.getMessage()); }
        });
    }

    private void showGoalEntryDialog(String type) {
        BudgetDAO.GoalItem goal = goalTable.getSelectionModel().getSelectedItem();
        if (goal == null) {
            warning("Vui lòng chọn mục tiêu tiết kiệm.");
            return;
        }

        boolean contribution = "CONTRIBUTION".equals(type);
        TextField amount = new TextField();
        amount.setPromptText("Ví dụ: 500000");
        DatePicker date = new DatePicker(LocalDate.now());
        TextField note = new TextField();
        note.setPromptText("Ghi chú (không bắt buộc)");
        Dialog<ButtonType> dialog = createDialog(
                contribution ? "Góp tiền vào mục tiêu" : "Rút tiền khỏi mục tiêu",
                new Label("Mục tiêu:"), new Label(goal.name()),
                new Label("Số tiền:"), amount,
                new Label("Ngày:"), date,
                new Label("Ghi chú:"), note);

        dialog.showAndWait().ifPresent(result -> {
            if (result.getButtonData() != ButtonBar.ButtonData.OK_DONE) {
                return;
            }
            try {
                if (amount.getText().isBlank() || date.getValue() == null) {
                    warning("Vui lòng nhập số tiền và ngày giao dịch.");
                    return;
                }
                BigDecimal value = new BigDecimal(amount.getText().trim());
                if (value.signum() <= 0) {
                    warning("Số tiền phải lớn hơn 0.");
                    return;
                }
                if (!contribution) {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                            "Xác nhận rút " + formatCurrency(value)
                                    + " khỏi mục tiêu \"" + goal.name() + "\"?");
                    confirm.setHeaderText(null);
                    if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                        return;
                    }
                }
                dao.recordGoalEntry(userId, goal.id(), type, value,
                        date.getValue(), note.getText());
                load();
                info(contribution
                        ? "Đã ghi nhận khoản góp tiền."
                        : "Đã ghi nhận khoản rút tiền.");
            } catch (Exception ex) {
                warning(ex.getMessage());
            }
        });
    }

    private void showGoalHistory() {
        BudgetDAO.GoalItem goal = goalTable.getSelectionModel().getSelectedItem();
        if (goal == null) {
            warning("Vui lòng chọn mục tiêu tiết kiệm.");
            return;
        }
        try {
            TableView<BudgetDAO.GoalEntry> historyTable = new TableView<>();
            TableColumn<BudgetDAO.GoalEntry, String> date =
                    new TableColumn<>("Ngày");
            date.setCellValueFactory(c ->
                    new javafx.beans.property.SimpleStringProperty(
                            c.getValue().entryDate().toString()));
            TableColumn<BudgetDAO.GoalEntry, String> type =
                    new TableColumn<>("Loại");
            type.setCellValueFactory(c ->
                    new javafx.beans.property.SimpleStringProperty(
                            "CONTRIBUTION".equals(c.getValue().type())
                                    ? "Góp tiền" : "Rút tiền"));
            TableColumn<BudgetDAO.GoalEntry, String> amount =
                    new TableColumn<>("Số tiền");
            amount.setCellValueFactory(c ->
                    new javafx.beans.property.SimpleStringProperty(
                            formatCurrency(c.getValue().amount())));
            TableColumn<BudgetDAO.GoalEntry, String> note =
                    new TableColumn<>("Ghi chú");
            note.setCellValueFactory(c ->
                    new javafx.beans.property.SimpleStringProperty(
                            c.getValue().note() == null ? "" : c.getValue().note()));
            historyTable.getColumns().addAll(date, type, amount, note);
            historyTable.setColumnResizePolicy(
                    TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            historyTable.setItems(FXCollections.observableArrayList(
                    dao.getGoalEntries(userId, goal.id())));
            historyTable.setPlaceholder(new Label("Chưa có lịch sử góp/rút tiền."));
            historyTable.setPrefSize(600, 350);

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Lịch sử mục tiêu: " + goal.name());
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.getDialogPane().setContent(historyTable);
            dialog.showAndWait();
        } catch (Exception ex) {
            warning(ex.getMessage());
        }
    }

    private Dialog<ButtonType> createDialog(String title, Control... fields) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        ButtonType save = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10); grid.setPadding(new Insets(15));
        for (int i = 0; i < fields.length; i += 2)
            grid.addRow(i / 2, fields[i], fields[i + 1]);
        dialog.getDialogPane().setContent(grid);
        return dialog;
    }

    private void deleteBudget(BudgetDAO.BudgetItem item) {
        if (item == null) return;
        confirmAndRun(() -> {
            try {
                dao.deleteBudget(item.id(), userId);
                load();
            } catch (Exception ex) {
                warning(ex.getMessage());
            }
        });
    }

    private void deleteGoal(BudgetDAO.GoalItem item) {
        if (item == null) return;
        confirmAndRun(() -> {
            try {
                dao.deleteGoal(item.id(), userId);
                load();
            } catch (Exception ex) {
                warning(ex.getMessage());
            }
        });
    }

    private void confirmAndRun(Runnable action) {
        new Alert(Alert.AlertType.CONFIRMATION, "Bạn có chắc muốn xóa?")
                .showAndWait().ifPresent(r -> {
                    if (r == ButtonType.OK) {
                        try { action.run(); } catch (Exception ex) { warning(ex.getMessage()); }
                    }
                });
    }

    private void load() {
        try {
            var budgets = dao.getBudgets(userId);
            budgetTable.setItems(FXCollections.observableArrayList(budgets));
            goalTable.setItems(FXCollections.observableArrayList(dao.getGoals(userId)));
            boolean exceeded = budgets.stream().anyMatch(
                    item -> item.usagePercent().compareTo(BigDecimal.valueOf(100)) >= 0);
            boolean nearLimit = budgets.stream().anyMatch(
                    item -> item.usagePercent().compareTo(BigDecimal.valueOf(80)) >= 0);
            budgetNotice.setText(exceeded
                    ? "Cảnh báo: Có ngân sách đã vượt hạn mức."
                    : nearLimit
                    ? "Lưu ý: Có ngân sách đã sử dụng từ 80% trở lên."
                    : "");
        } catch (Exception ex) { warning(ex.getMessage()); }
    }

    private void warning(String message) {
        new Alert(Alert.AlertType.WARNING, message).showAndWait();
    }

    private void info(String message) {
        new Alert(Alert.AlertType.INFORMATION, message).showAndWait();
    }

    private String formatCurrency(BigDecimal amount) {
        return currency.format(amount == null ? BigDecimal.ZERO : amount) + " ₫";
    }
}
