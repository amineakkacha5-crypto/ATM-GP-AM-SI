package com.atmbanksimulator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// ===== 📚🌐Bank

// BankAccount class:
// - Stores instance variables for account number, password, and balance
// - Provides methods to withdraw, deposit, check balance, etc.
public class BankAccount {
    public static final String ACCOUNT_CURRENT = "CURRENT";
    public static final String ACCOUNT_SAVINGS = "SAVINGS";

    private String accNumber = "";
    private String accPasswd ="";
    private int currentBalance = 0;
    private int savingsBalance = 0;
    private final ArrayList<TransactionRecord> transactions = new ArrayList<>();

    public BankAccount() {}
    public BankAccount(String a, String p, int b) {
        this(a, p, b, 0);
    }

    public BankAccount(String a, String p, int currentBalance, int savingsBalance) {
        accNumber = a;
        accPasswd = p;
        this.currentBalance = currentBalance;
        this.savingsBalance = savingsBalance;
    }

    // Withdraw money from this account.
    // Returns true if successful, or false if the amount is negative or exceeds the current balance.
    public boolean withdraw( int amount ) {
        return withdrawFrom(ACCOUNT_CURRENT, amount);
    }

    // deposit the amount of money into this account.
    // Return true if successful,or false if the amount is negative
    public boolean deposit( int amount ) {
        return depositTo(ACCOUNT_CURRENT, amount);
    }

    public boolean passwordMatches(String password) {
        return accPasswd.equals(password);
    }

    public void setPassword(String newPassword) {
        accPasswd = newPassword;
    }

    public String getPassword() {
        return accPasswd;
    }

    protected void changeBalance(int amount) {
        changeBalance(ACCOUNT_CURRENT, amount);
    }

    protected void changeBalance(String accountBucket, int amount) {
        if (ACCOUNT_SAVINGS.equals(normalizeAccountBucket(accountBucket))) {
            savingsBalance += amount;
        } else {
            currentBalance += amount;
        }
    }

    public String getAccountType() {
        return "Standard Account";
    }

    public String getAccountFeatures() {
        return "Standard balance rules";
    }

    public int getAccountTypeCode() {
        return Bank.TYPE_STANDARD;
    }

    // Getter for the account balance
    // Returns the current balance of this account
    public int getBalance() {
        return currentBalance + savingsBalance;
    }

    public int getCurrentBalance() {
        return currentBalance;
    }

    public int getSavingsBalance() {
        return savingsBalance;
    }

    public int getBalance(String accountBucket) {
        return ACCOUNT_SAVINGS.equals(normalizeAccountBucket(accountBucket))
                ? savingsBalance
                : currentBalance;
    }

    public boolean depositTo(String accountBucket, int amount) {
        if (amount < 0) {
            return false;
        }

        changeBalance(accountBucket, amount);
        return true;
    }

    public boolean withdrawFrom(String accountBucket, int amount) {
        String normalizedBucket = normalizeAccountBucket(accountBucket);
        if (amount < 0 || getBalance(normalizedBucket) < amount) {
            return false;
        }

        changeBalance(normalizedBucket, -amount);
        return true;
    }

    public void setBalances(int currentBalance, int savingsBalance) {
        this.currentBalance = currentBalance;
        this.savingsBalance = savingsBalance;
    }

    // Getter for the account number
    public String getAccNumber() {
        return accNumber;
    }

    public void recordTransaction(String type, int amount, String details, int resultingBalance) {
        transactions.add(new TransactionRecord(LocalDateTime.now(), type, amount, details, resultingBalance));
    }

    public void addLoadedTransaction(TransactionRecord transaction) {
        transactions.add(transaction);
    }

    public List<TransactionRecord> getTransactions() {
        return List.copyOf(transactions);
    }

    public String getMiniStatement(int maxEntries) {
        if (transactions.isEmpty()) {
            return "No recent transactions.";
        }

        StringBuilder builder = new StringBuilder();
        int startIndex = Math.max(0, transactions.size() - maxEntries);
        for (int i = transactions.size() - 1; i >= startIndex; i--) {
            if (!builder.isEmpty()) {
                builder.append("\n");
            }
            builder.append(transactions.get(i).formatForStatement());
        }
        return builder.toString();
    }

    public static String normalizeAccountBucket(String accountBucket) {
        return accountBucket != null && ACCOUNT_SAVINGS.equalsIgnoreCase(accountBucket)
                ? ACCOUNT_SAVINGS
                : ACCOUNT_CURRENT;
    }
}
