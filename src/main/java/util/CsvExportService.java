package com.personalfinance.util;

import com.personalfinance.dao.TransactionDAO;
import com.personalfinance.model.Transaction;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.List;

public class CsvExportService {

    private static final String DELIMITER = ";";

    public void exportTransactions(Path path, List<Transaction> transactions)
            throws IOException {
        try (BufferedWriter writer = openWriter(path)) {
            writeRow(writer, List.of(
                    "Mã giao dịch", "Ngày", "Loại", "Danh mục", "Số tiền", "Ghi chú"));
            for (Transaction transaction : transactions) {
                writeRow(writer, List.of(
                        Integer.toString(transaction.getId()),
                        transaction.getTransactionDate().toString(),
                        "INCOME".equals(transaction.getType()) ? "Thu" : "Chi",
                        safeText(transaction.getCategoryName()),
                        formatAmount(transaction.getAmount()),
                        safeText(transaction.getNote())));
            }
        }
    }

    public void exportSummary(Path path, LocalDate from, LocalDate to,
                              TransactionDAO.FinanceSummary summary)
            throws IOException {
        try (BufferedWriter writer = openWriter(path)) {
            writeRow(writer, List.of("Báo cáo thu chi"));
            writeRow(writer, List.of("Từ ngày", from.toString()));
            writeRow(writer, List.of("Đến ngày", to.toString()));
            writeRow(writer, List.of("Tổng thu", formatAmount(summary.income())));
            writeRow(writer, List.of("Tổng chi", formatAmount(summary.expense())));
            writeRow(writer, List.of("Số dư", formatAmount(summary.balance())));
        }
    }

    private BufferedWriter openWriter(Path path) throws IOException {
        BufferedWriter writer = Files.newBufferedWriter(
                path, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        writer.write('\uFEFF');
        return writer;
    }

    private void writeRow(BufferedWriter writer, List<String> values)
            throws IOException {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                writer.write(DELIMITER);
            }
            writer.write(quote(values.get(i)));
        }
        writer.newLine();
    }

    private String quote(String value) {
        return "\"" + (value == null ? "" : value.replace("\"", "\"\"")) + "\"";
    }

    private String safeText(String value) {
        if (value == null) {
            return "";
        }
        if (value.matches("^[\\s\\u0000-\\u0020]*[=+\\-@].*")) {
            return "'" + value;
        }
        return value;
    }

    private String formatAmount(BigDecimal amount) {
        return amount == null ? "0" : amount.toPlainString().replace('.', ',');
    }
}
