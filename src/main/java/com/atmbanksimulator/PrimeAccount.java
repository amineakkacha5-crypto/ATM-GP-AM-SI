package com.atmbanksimulator;

public class PrimeAccount extends BankAccount {
    private final int overdraftLimit;

    public PrimeAccount(String accNumber, String accPasswd, int balance) {
        this(accNumber, accPasswd, balance, 500);
    }

    public PrimeAccount(String accNumber, String accPasswd, int balance, int overdraftLimit) {
        super(accNumber, accPasswd, balance);
        this.overdraftLimit = overdraftLimit;
    }

    @Override
    public boolean withdraw(int amount) {
        return withdrawFrom(BankAccount.ACCOUNT_CURRENT, amount);
    }

    @Override
    public boolean withdrawFrom(String accountBucket, int amount) {
        if (amount < 0) {
            return false;
        }

        String normalizedBucket = normalizeAccountBucket(accountBucket);
        if (ACCOUNT_CURRENT.equals(normalizedBucket)) {
            if (getCurrentBalance() - amount < -overdraftLimit) {
                return false;
            }
        } else if (getSavingsBalance() < amount) {
            return false;
        }

        changeBalance(normalizedBucket, -amount);
        return true;
    }

    @Override
    public String getAccountType() {
        return "Prime Account";
    }

    @Override
    public String getAccountFeatures() {
        return "Overdraft available up to: " + overdraftLimit;
    }

    @Override
    public int getAccountTypeCode() {
        return Bank.TYPE_PRIME;
    }
}
