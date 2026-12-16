# Personal Finance

A JavaFX desktop application for managing personal income, expenses, budgets,
and savings goals, using MySQL for persistent storage.

## Requirements

- JDK 21
- MySQL with the `personal_finance` database and application tables

## Database configuration

Set the MySQL password in the environment before launching the application.
Database URL and username can also be overridden:

```powershell
$env:PERSONAL_FINANCE_DB_PASSWORD = "your-mysql-password"
$env:PERSONAL_FINANCE_DB_USERNAME = "root"
$env:PERSONAL_FINANCE_DB_URL = "jdbc:mysql://localhost:3306/personal_finance?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8"
```

Run the application with Maven:

```powershell
mvn javafx:run
```

The application logs whether the JDBC connection succeeds at startup. Do not
commit database passwords or other credentials to the repository.
