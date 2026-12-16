package com.personalfinance.view;

import com.personalfinance.dao.TransactionDAO;
import com.personalfinance.model.Transaction;
import com.personalfinance.session.Session;
import com.personalfinance.util.CsvExportService;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;

public class StatisticsView extends BorderPane {

    private final TransactionDAO dao = new TransactionDAO();
    private final CsvExportService csvExportService = new CsvExportService();
    private final int userId = Session.getCurrentUser().getId();
    private final NumberFormat currency =
            NumberFormat.getNumberInstance(new Locale("vi", "VN"));
    private final DatePicker from =
            new DatePicker(LocalDate.now().withDayOfMonth(1));
    private final DatePicker to = new DatePicker(LocalDate.now());
    private final Label income = createValue();
    private final Label expense = createValue();
    private final Label balance = createValue();
    private final Label status = new Label();

    public StatisticsView() {
        setPadding(new Insets(30));
        setStyle("-fx-background-color:#F1F5F9;");

        Label title = new Label("Thống kê tài chính");
        title.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:#1E293B;");
        Button calculate = new Button("Xem thống kê");
        calculate.setOnAction(e -> load());

        MenuItem exportAll = new MenuItem("Toàn bộ giao dịch");
        MenuItem exportMonth = new MenuItem("Giao dịch tháng chứa ngày Từ");
        MenuItem exportRange = new MenuItem("Giao dịch theo khoảng ngày");
        MenuItem exportSummary = new MenuItem("Báo cáo thu chi theo khoảng ngày");
        exportAll.setOnAction(e -> exportAllTransactions());
        exportMonth.setOnAction(e -> exportMonthTransactions());
        exportRange.setOnAction(e -> exportRangeTransactions());
        exportSummary.setOnAction(e -> exportSummary());
        MenuButton export = new MenuButton("Xuất CSV");
        export.getItems().addAll(exportAll, exportMonth, exportRange, exportSummary);

        HBox filter = new HBox(10, new Label("Từ"), from, new Label("Đến"),
                to, calculate, export);
        filter.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox cards = new HBox(18,
                createCard("TỔNG THU", income, "#16A34A"),
                createCard("TỔNG CHI", expense, "#DC2626"),
                createCard("SỐ DƯ", balance, "#2563EB"));
        status.setStyle("-fx-text-fill:#B91C1C;-fx-font-weight:bold;");

        VBox content = new VBox(20, title, filter, status, cards);
        setCenter(content);
        load();
    }

    private Label createValue() {
        Label label = new Label("—");
        label.setStyle("-fx-font-size:24px;-fx-font-weight:bold;");
        return label;
    }

    private VBox createCard(String title, Label value, String color) {
        value.setStyle("-fx-text-fill:" + color
                + ";-fx-font-size:24px;-fx-font-weight:bold;");
        VBox card = new VBox(10, new Label(title), value);
        card.setPadding(new Insets(22));
        card.setStyle("-fx-background-color:white;-fx-background-radius:12;");
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private boolean hasValidRange() {
        if (from.getValue() == null || to.getValue() == null
                || to.getValue().isBefore(from.getValue())) {
            showAlert(Alert.AlertType.WARNING,
                    "Vui lòng chọn khoảng thời gian hợp lệ.");
            return false;
        }
        return true;
    }

    private void load() {
        if (!hasValidRange()) {
            return;
        }
        try {
            TransactionDAO.FinanceSummary summary =
                    dao.getSummary(userId, from.getValue(), to.getValue());
            income.setText(format(summary.income()));
            expense.setText(format(summary.expense()));
            balance.setText(format(summary.balance()));
            status.setText("");
        } catch (Exception ex) {
            status.setText("Không thể tải thống kê từ cơ sở dữ liệu: "
                    + ex.getMessage());
        }
    }

    private void exportAllTransactions() {
        try {
            exportTransactions("giao-dich-tat-ca.csv", dao.getAll(userId));
        } catch (Exception ex) {
            showExportError(ex);
        }
    }

    private void exportMonthTransactions() {
        if (from.getValue() == null) {
            showAlert(Alert.AlertType.WARNING, "Vui lòng chọn ngày thuộc tháng cần xuất.");
            return;
        }
        try {
            YearMonth month = YearMonth.from(from.getValue());
            exportTransactions("giao-dich-" + month + ".csv",
                    dao.getTransactionsForMonth(userId, month));
        } catch (Exception ex) {
            showExportError(ex);
        }
    }

    private void exportRangeTransactions() {
        if (!hasValidRange()) {
            return;
        }
        try {
            exportTransactions("giao-dich-" + from.getValue()
                            + "-den-" + to.getValue() + ".csv",
                    dao.getTransactionsBetween(userId, from.getValue(), to.getValue()));
        } catch (Exception ex) {
            showExportError(ex);
        }
    }

    private void exportSummary() {
        if (!hasValidRange()) {
            return;
        }
        try {
            TransactionDAO.FinanceSummary summary =
                    dao.getSummary(userId, from.getValue(), to.getValue());
            File file = chooseFile("bao-cao-thu-chi.csv");
            if (file == null) {
                return;
            }
            csvExportService.exportSummary(file.toPath(), from.getValue(),
                    to.getValue(), summary);
            showExportSuccess(file);
        } catch (Exception ex) {
            showExportError(ex);
        }
    }

    private void exportTransactions(String fileName, List<Transaction> transactions)
            throws IOException {
        File file = chooseFile(fileName);
        if (file == null) {
            return;
        }
        csvExportService.exportTransactions(file.toPath(), transactions);
        showExportSuccess(file);
    }

    private File chooseFile(String fileName) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Lưu báo cáo CSV");
        chooser.setInitialFileName(fileName);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV UTF-8", "*.csv"));
        return chooser.showSaveDialog(getScene() == null
                ? null : getScene().getWindow());
    }

    private void showExportSuccess(File file) {
        showAlert(Alert.AlertType.INFORMATION,
                "Đã xuất báo cáo thành công:\n" + file.getAbsolutePath());
    }

    private void showExportError(Exception exception) {
        showAlert(Alert.AlertType.ERROR,
                "Không thể xuất báo cáo: " + exception.getMessage());
    }

    private void showAlert(Alert.AlertType type, String message) {
        new Alert(type, message).showAndWait();
    }

    private String format(BigDecimal amount) {
        return currency.format(amount) + " ₫";
    }
}
