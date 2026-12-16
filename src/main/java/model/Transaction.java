
package com.personalfinance.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Transaction {

    private int id;
    private int userId;
    private int categoryId;
    private BigDecimal amount;
    private String type;
    private LocalDate transactionDate;
    private String note;
    private String categoryName;

    public Transaction() {
    }

    public Transaction(
            int id,
            int userId,
            int categoryId,
            BigDecimal amount,
            String type,
            LocalDate transactionDate,
            String note
    ) {
        this.id = id;
        this.userId = userId;
        this.categoryId = categoryId;
        this.amount = amount;
        this.type = type;
        this.transactionDate = transactionDate;
        this.note = note;
    }

    public Transaction(
            int userId,
            int categoryId,
            BigDecimal amount,
            String type,
            LocalDate transactionDate,
            String note
    ) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.amount = amount;
        this.type = type;
        this.transactionDate = transactionDate;
        this.note = note;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }
}
