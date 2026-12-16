package com.personalfinance.view;

import com.personalfinance.dao.TransactionDAO;
import com.personalfinance.dao.TransactionDAO.CategoryOption;
import com.personalfinance.session.Session;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class CategoryView extends BorderPane {
    private final TransactionDAO dao = new TransactionDAO();
    private final int userId = Session.getCurrentUser().getId();
    private final ListView<CategoryOption> incomeList = new ListView<>();
    private final ListView<CategoryOption> expenseList = new ListView<>();

    public CategoryView() {
        setPadding(new Insets(25));
        setStyle("-fx-background-color: #F1F5F9;");
        Label title = new Label("Quản lý danh mục");
        title.setStyle("-fx-font-size:26px;-fx-font-weight:bold;-fx-text-fill:#1E293B;");
        Button add = new Button("+ Thêm danh mục");
        add.setOnAction(e -> showDialog(null));
        add.setStyle("-fx-background-color:#2563EB;-fx-text-fill:white;");

        HBox header = new HBox(10, title, new Region(), add);
        HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);
        HBox left = createColumn("Danh mục thu", incomeList);
        HBox right = createColumn("Danh mục chi", expenseList);
        HBox lists = new HBox(20, left, right);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        setTop(header);
        setCenter(lists);
        BorderPane.setMargin(lists, new Insets(20, 0, 0, 0));

        ContextMenu incomeMenu = createMenu(incomeList);
        ContextMenu expenseMenu = createMenu(expenseList);
        incomeList.setContextMenu(incomeMenu);
        expenseList.setContextMenu(expenseMenu);
        load();
    }

    private HBox createColumn(String name, ListView<CategoryOption> list) {
        VBox box = new VBox(10, new Label(name), list);
        box.setPadding(new Insets(15));
        box.setStyle("-fx-background-color:white;-fx-background-radius:10;");
        VBox.setVgrow(list, Priority.ALWAYS);
        HBox wrapper = new HBox(box);
        HBox.setHgrow(wrapper, Priority.ALWAYS);
        return wrapper;
    }

    private ContextMenu createMenu(ListView<CategoryOption> list) {
        ContextMenu menu = new ContextMenu();
        MenuItem edit = new MenuItem("Sửa");
        MenuItem delete = new MenuItem("Xóa");
        edit.setOnAction(e -> {
            CategoryOption selected = list.getSelectionModel().getSelectedItem();
            if (selected != null) showDialog(selected);
        });
        delete.setOnAction(e -> {
            CategoryOption selected = list.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Danh mục này có thể xóa nếu chưa có giao dịch.");
            confirm.showAndWait().ifPresent(r -> {
                if (r == ButtonType.OK) {
                    try {
                        if (dao.deleteCategory(selected.id(), userId)) {
                            load();
                        } else showWarning("Không thể xóa danh mục đang được sử dụng.");
                    } catch (Exception ex) { showWarning(ex.getMessage()); }
                }
            });
        });
        menu.getItems().addAll(edit, delete);
        return menu;
    }

    private void load() {
        try {
            dao.ensureDefaultCategories(userId);
            incomeList.setItems(FXCollections.observableArrayList(
                    dao.getCategories(userId, "INCOME")));
            expenseList.setItems(FXCollections.observableArrayList(
                    dao.getCategories(userId, "EXPENSE")));
        } catch (Exception ex) { showWarning(ex.getMessage()); }
    }

    private void showDialog(CategoryOption selected) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(selected == null ? "Thêm danh mục" : "Sửa danh mục");
        ButtonType save = new ButtonType("Lưu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        TextField name = new TextField(selected == null ? "" : selected.name());
        ComboBox<String> type = new ComboBox<>();
        type.getItems().addAll("INCOME", "EXPENSE");
        type.setValue("EXPENSE");
        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10); grid.setPadding(new Insets(15));
        grid.addRow(0, new Label("Tên:"), name);
        grid.addRow(1, new Label("Loại:"), type);
        dialog.getDialogPane().setContent(grid);
        dialog.showAndWait().ifPresent(result -> {
            if (result != save || name.getText().trim().isEmpty()) return;
            try {
                boolean ok = selected == null
                        ? dao.insertCategory(userId, name.getText().trim(), type.getValue())
                        : dao.updateCategory(selected.id(), userId, name.getText().trim(), type.getValue());
                if (ok) load();
                else showWarning("Không thể lưu danh mục.");
            } catch (Exception ex) { showWarning(ex.getMessage()); }
        });
    }

    private void showWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.showAndWait();
    }
}
