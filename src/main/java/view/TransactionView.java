
package view;

import com.personalfinance.dao.TransactionDAO;
import com.personalfinance.dao.TransactionDAO.CategoryOption;
import com.personalfinance.model.Transaction;
import com.personalfinance.session.Session;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.Locale;

public class TransactionView extends BorderPane {

    private final TransactionDAO dao = new TransactionDAO();

    private final int userId = Session.getCurrentUser().getId();

    private final TableView<Transaction> table = new TableView<>();

    private final TextField txtSearch = new TextField();

    private final ComboBox<String> cbFilter = new ComboBox<>();

    private final NumberFormat currency =
            NumberFormat.getNumberInstance(new Locale("vi", "VN"));

    public TransactionView() {
        setPadding(new Insets(25));
        setStyle("-fx-background-color: #F1F5F9;");

        createInterface();
        loadTransactions();
    }

    // ================= GIAO DIỆN =================

    private void createInterface() {

        Label title = new Label("Quản lý giao dịch");
        title.setStyle(
                "-fx-font-size: 26px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #1E293B;"
        );

        Label subtitle = new Label(
                "Theo dõi tất cả khoản thu và chi của bạn"
        );

        subtitle.setStyle("-fx-text-fill: #64748B;");

        VBox heading = new VBox(7, title, subtitle);

        txtSearch.setPromptText("Tìm kiếm giao dịch...");
        txtSearch.setPrefWidth(250);

        cbFilter.getItems().addAll(
                "Tất cả",
                "INCOME",
                "EXPENSE"
        );

        cbFilter.setValue("Tất cả");

        Button btnSearch = new Button("Tìm kiếm");

        btnSearch.setOnAction(e -> loadTransactions());

        txtSearch.setOnAction(e -> loadTransactions());

        cbFilter.setOnAction(e -> loadTransactions());

        HBox filterBar = new HBox(
                10, txtSearch, cbFilter, btnSearch
        );

        filterBar.setAlignment(Pos.CENTER_LEFT);

        Button btnAdd = new Button("+ Thêm giao dịch");
        Button btnEdit = new Button("Sửa");
        Button btnDelete = new Button("Xóa");
        Button btnRefresh = new Button("Làm mới");

        btnAdd.setStyle(
                "-fx-background-color: #2563EB;" +
                        "-fx-text-fill: white;" +
                        "-fx-padding: 10 18;" +
                        "-fx-background-radius: 7;"
        );

        btnEdit.setStyle(
                "-fx-background-color: #F59E0B;" +
                        "-fx-text-fill: white;" +
                        "-fx-padding: 10 18;"
        );

        btnDelete.setStyle(
                "-fx-background-color: #DC2626;" +
                        "-fx-text-fill: white;" +
                        "-fx-padding: 10 18;"
        );

        btnRefresh.setStyle(
                "-fx-background-color: #64748B;" +
                        "-fx-text-fill: white;" +
                        "-fx-padding: 10 18;"
        );

        btnAdd.setOnAction(e -> showTransactionDialog(null));

        btnEdit.setOnAction(e -> {
            Transaction selected =
                    table.getSelectionModel().getSelectedItem();

            if (selected == null) {
                showAlert("Vui lòng chọn giao dịch cần sửa!");
                return;
            }

            showTransactionDialog(selected);
        });

        btnDelete.setOnAction(e -> deleteTransaction());

        btnRefresh.setOnAction(e -> {
            txtSearch.clear();
            cbFilter.setValue("Tất cả");
            loadTransactions();
        });

        HBox actions = new HBox(
                10, btnAdd, btnEdit, btnDelete, btnRefresh
        );

        actions.setAlignment(Pos.CENTER_LEFT);

        createTable();

        VBox content = new VBox(
                20, heading, filterBar, actions, table
        );

        VBox.setVgrow(table, Priority.ALWAYS);

        setCenter(content);
    }

    // ================= BẢNG GIAO DỊCH =================

    private void createTable() {

        TableColumn<Transaction, Integer> colId =
                new TableColumn<>("Mã");

        colId.setCellValueFactory(
                new PropertyValueFactory<>("id")
        );

        TableColumn<Transaction, String> colName =
                new TableColumn<>("Danh mục");

        colName.setCellValueFactory(
                cell -> new SimpleStringProperty(
                        cell.getValue().getCategoryName()
                )
        );

        TableColumn<Transaction, String> colType =
                new TableColumn<>("Loại giao dịch");

        colType.setCellValueFactory(
                cell -> new SimpleStringProperty(
                        "INCOME".equals(cell.getValue().getType())
                                ? "Khoản thu"
                                : "Khoản chi"
                )
        );

        TableColumn<Transaction, String> colAmount =
                new TableColumn<>("Số tiền");

        colAmount.setCellValueFactory(
                cell -> new SimpleStringProperty(
                        currency.format(
                                cell.getValue().getAmount()
                        ) + " ₫"
                )
        );

        TableColumn<Transaction, String> colDate =
                new TableColumn<>("Ngày giao dịch");

        colDate.setCellValueFactory(
                cell -> new SimpleStringProperty(
                        cell.getValue().getTransactionDate().toString()
                )
        );

        TableColumn<Transaction, String> colNote =
                new TableColumn<>("Ghi chú");

        colNote.setCellValueFactory(
                new PropertyValueFactory<>("note")
        );

        table.getColumns().addAll(
                colId, colName, colType,
                colAmount, colDate, colNote
        );

        colId.setPrefWidth(60);
        colName.setPrefWidth(130);
        colType.setPrefWidth(120);
        colAmount.setPrefWidth(150);
        colDate.setPrefWidth(130);
        colNote.setPrefWidth(200);

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setPlaceholder(
                new Label("Chưa có giao dịch nào")
        );

        table.setPrefHeight(450);
    }

    // ================= TẢI DỮ LIỆU =================

    private void loadTransactions() {

        try {
            var transactions = dao.search(
                    userId,
                    txtSearch.getText(),
                    cbFilter.getValue()
            );

            table.setItems(
                    FXCollections.observableArrayList(transactions)
            );

        } catch (Exception e) {
            showAlert(
                    "Không thể tải giao dịch: " + e.getMessage()
            );
        }
    }

    // ================= THÊM / SỬA =================

    private void showTransactionDialog(Transaction selected) {

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle(
                selected == null ? "Thêm giao dịch" : "Cập nhật giao dịch"
        );

        dialog.setHeaderText(
                selected == null
                        ? "Nhập thông tin giao dịch mới"
                        : "Chỉnh sửa thông tin giao dịch"
        );

        ButtonType saveButton = new ButtonType(
                selected == null ? "Thêm" : "Cập nhật",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton, ButtonType.CANCEL
        );

        ComboBox<String> cbType = new ComboBox<>();

        cbType.getItems().addAll("INCOME", "EXPENSE");

        cbType.setValue(
                selected == null ? "INCOME" : selected.getType()
        );

        ComboBox<CategoryOption> cbCategory = new ComboBox<>();

        cbCategory.setPrefWidth(250);

        TextField txtAmount = new TextField();
        txtAmount.setPromptText("Ví dụ: 500000");

        DatePicker datePicker = new DatePicker(
                selected == null
                        ? LocalDate.now()
                        : selected.getTransactionDate()
        );

        TextField txtNote = new TextField();
        txtNote.setPromptText("Ghi chú giao dịch");

        Runnable loadCategories = () -> {
            try {
                var categories = dao.getCategories(
                        userId, cbType.getValue()
                );

                cbCategory.setItems(
                        FXCollections.observableArrayList(categories)
                );

                if (selected != null) {
                    for (CategoryOption category : categories) {
                        if (category.id() == selected.getCategoryId()) {
                            cbCategory.setValue(category);
                            break;
                        }
                    }
                }

            } catch (Exception e) {
                showAlert(
                        "Không tải được danh mục: " + e.getMessage()
                );
            }
        };

        cbType.setOnAction(e -> loadCategories.run());

        loadCategories.run();

        if (selected != null) {
            txtAmount.setText(
                    selected.getAmount().toPlainString()
            );

            txtNote.setText(
                    selected.getNote() == null
                            ? ""
                            : selected.getNote()
            );
        }

        GridPane grid = new GridPane();

        grid.setHgap(15);
        grid.setVgap(15);
        grid.setPadding(new Insets(20));

        grid.add(new Label("Loại giao dịch:"), 0, 0);
        grid.add(cbType, 1, 0);

        grid.add(new Label("Danh mục:"), 0, 1);
        grid.add(cbCategory, 1, 1);

        grid.add(new Label("Số tiền:"), 0, 2);
        grid.add(txtAmount, 1, 2);

        grid.add(new Label("Ngày giao dịch:"), 0, 3);
        grid.add(datePicker, 1, 3);

        grid.add(new Label("Ghi chú:"), 0, 4);
        grid.add(txtNote, 1, 4);

        dialog.getDialogPane().setContent(grid);

        Button save = (Button) dialog.getDialogPane()
                .lookupButton(saveButton);

        save.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {
                    if (!validateForm(
                            cbType, cbCategory, txtAmount, datePicker
                    )) {
                        event.consume();
                    }
                }
        );

        dialog.showAndWait().ifPresent(result -> {

            if (result == saveButton) {
                try {
                    BigDecimal amount = new BigDecimal(
                            txtAmount.getText().trim()
                    );

                    Transaction transaction = new Transaction(
                            userId,
                            cbCategory.getValue().id(),
                            amount,
                            cbType.getValue(),
                            datePicker.getValue(),
                            txtNote.getText().trim()
                    );

                    boolean success;

                    if (selected == null) {
                        success = dao.insert(transaction);
                    } else {
                        transaction.setId(selected.getId());
                        success = dao.update(transaction);
                    }

                    if (success) {
                        showSuccess(
                                selected == null
                                        ? "Thêm giao dịch thành công!"
                                        : "Cập nhật giao dịch thành công!"
                        );

                        loadTransactions();

                    } else {
                        showAlert("Không thể lưu giao dịch!");
                    }

                } catch (Exception e) {
                    showAlert("Lỗi lưu giao dịch: " + e.getMessage());
                }
            }
        });
    }

    // ================= KIỂM TRA DỮ LIỆU =================

    private boolean validateForm(
            ComboBox<String> cbType,
            ComboBox<CategoryOption> cbCategory,
            TextField txtAmount,
            DatePicker datePicker
    ) {

        if (cbType.getValue() == null) {
            showAlert("Vui lòng chọn loại giao dịch!");
            return false;
        }

        if (cbCategory.getValue() == null) {
            showAlert("Vui lòng chọn danh mục!");
            return false;
        }

        if (txtAmount.getText().trim().isEmpty()) {
            showAlert("Vui lòng nhập số tiền!");
            return false;
        }

        try {
            BigDecimal amount = new BigDecimal(
                    txtAmount.getText().trim()
            );

            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                showAlert("Số tiền phải lớn hơn 0!");
                return false;
            }

        } catch (NumberFormatException e) {
            showAlert("Số tiền không hợp lệ!");
            return false;
        }

        if (datePicker.getValue() == null) {
            showAlert("Vui lòng chọn ngày giao dịch!");
            return false;
        }

        return true;
    }

    // ================= XÓA GIAO DỊCH =================

    private void deleteTransaction() {

        Transaction selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Vui lòng chọn giao dịch cần xóa!");
            return;
        }

        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirm.setTitle("Xác nhận xóa");
        confirm.setHeaderText("Bạn có chắc chắn muốn xóa?");

        confirm.setContentText(
                "Giao dịch: " + selected.getCategoryName()
        );

        confirm.showAndWait().ifPresent(result -> {

            if (result == ButtonType.OK) {
                try {
                    if (dao.delete(selected.getId(), userId)) {
                        showSuccess("Xóa giao dịch thành công!");
                        loadTransactions();
                    } else {
                        showAlert("Không thể xóa giao dịch!");
                    }

                } catch (Exception e) {
                    showAlert("Lỗi xóa giao dịch: " + e.getMessage());
                }
            }
        });
    }

    // ================= LỌC TỪ DASHBOARD =================

    public void setInitialFilter(String type) {
        cbFilter.setValue(type);
        loadTransactions();
    }

    // ================= THÔNG BÁO =================

    private void showAlert(String message) {

        Alert alert = new Alert(Alert.AlertType.WARNING);

        alert.setTitle("Thông báo");
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }

    private void showSuccess(String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("Thành công");
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
