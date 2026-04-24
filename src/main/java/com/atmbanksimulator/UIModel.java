package com.atmbanksimulator;

// ===== 🧠 UIModel (Brain) =====

// The UIModel represents all the actual content and functionality of the app
// For the ATM, it keeps track of the information shown in the display
// (the laMsg and two tfInput boxes), and the interaction with the bank, executes
// commands provided by the controller and tells the view to update when
// something changes
public class UIModel {
    private static final String BLANK_INPUT = "";

    View view; // Reference to the View (part of the MVC setup)
    private Bank bank; // The ATM communicates with this Bank

    // The ATM UIModel can be in one of three states:
    // 1. Waiting for an account number
    // 2. Waiting for a password
    // 3. Logged in (ready to process requests for the logged-in account)
    // We represent each state with a String constant.
    // The 'final' keyword ensures these values cannot be changed.
    private final String STATE_WELCOME = "welcome";
    private final String STATE_ACCOUNT_NO = "account_no";
    private final String STATE_PASSWORD = "password";
    private final String STATE_LOGGED_IN = "logged_in";
    private final String STATE_GOODBYE = "goodbye";
    private final String STATE_CHANGE_PASSWORD_OLD = "change_password_old";
    private final String STATE_CHANGE_PASSWORD_NEW = "change_password_new";
    private final String STATE_SELECT_TRANSACTION_ACCOUNT = "select_transaction_account";
    private final String STATE_TRANSFER_TARGET = "transfer_target";
    private final String STATE_TRANSFER_AMOUNT = "transfer_amount";
    private final String STATE_TRANSFER_CONFIRM = "transfer_confirm";
    private final String STATE_WITHDRAW_CONFIRM = "withdraw_confirm";
    private final String STATE_RECEIPT = "receipt";
    private final String STATE_CREATE_ACCOUNT_NUMBER = "create_account_number";
    private final String STATE_CREATE_PASSWORD = "create_password";
    private final String STATE_CREATE_BALANCE = "create_balance";
    private final String STATE_CREATE_TYPE = "create_type";
    private final String ACTION_DEPOSIT = "deposit";
    private final String ACTION_WITHDRAW = "withdraw";
    private final String ACTION_TRANSFER = "transfer";
    private final String ACTION_DEPOSIT_EUR = "deposit_eur";
    private final String ACTION_DEPOSIT_USD = "deposit_usd";

    // Variables representing the state and data of the ATM UIModel
    private String state = STATE_ACCOUNT_NO;    // Current state of the ATM
    private String accNumber = "";         // Account number being typed
    private String accPasswd = "";         // Password being typed
    private String pendingOldPassword = "";
    private String transferTargetAccount = "";
    private String pendingTransactionAction = "";
    private String selectedTransactionAccount = BankAccount.ACCOUNT_CURRENT;
    private int pendingTransactionAmount = 0;
    private String newAccountNumber = "";
    private String newAccountPassword = "";
    private int newAccountBalance = 0;

    // Variables shown on the View display
    private String message;                // Message label text
    private String numberPadInput;         // Current number displayed in the TextField (as a string)
    private String result;                 // Contents of the TextArea (may be multiple lines)
    private String receiptContent = "";

    // UIModel constructor: pass a Bank object that the ATM interacts with
    public UIModel(Bank bank) {
        this.bank = bank;
    }

    // Initialize the ATM UIModel: this method is called by Main when starting the app
    // - Set state to STATE_ACCOUNT_NO
    // - Clear the numberPadInput - numbers displayed in the TextField
    // - Display the welcome message and user instructions
    public void initialise() {
        showWelcomePage("Welcome to the ATM");
        update();
    }

    // Reset the ATM UIModel after an invalid action or logout:
    // - Set state to STATE_ACCOUNT_NO
    // - Clear the numberPadInput
    // - Display the provided message and user instructions
    private void reset(String msg) {
        pendingOldPassword = "";
        transferTargetAccount = "";
        pendingTransactionAction = "";
        selectedTransactionAccount = BankAccount.ACCOUNT_CURRENT;
        pendingTransactionAmount = 0;
        newAccountNumber = "";
        newAccountPassword = "";
        newAccountBalance = 0;
        receiptContent = "";
        showWelcomePage(msg);
    }

    // Change the ATM state and print a debug message whenever the state changes
    private void setState(String newState)
    {
        if ( !state.equals(newState) )
        {
            String oldState = state;
            state = newState;
            System.out.println("UIModel::setState: changed state from "+ oldState + " to " + newState);
        }
    }

    // These process**** methods are called by the Controller
    // in response to specific button presses on the GUI.

    // Handle a number button press: append the digit to numberPadInput
    public void processNumber(String numberOnButton) {
        if (acceptsNumericInput()) {
            numberPadInput += numberOnButton;
            message = getEntryMessage();
        } else if (state.equals(STATE_WELCOME)) {
            message = "Press Ent to start login or New to create an account";
        } else if (state.equals(STATE_GOODBYE)) {
            message = "Press Ent to return to the welcome page";
        } else if (state.equals(STATE_RECEIPT)) {
            message = "Press Ent to continue or Fin to log out";
        } else {
            message = "Select one of the available actions";
        }
        update();
    }

    // Handle the Clear button: reset the current number stored in numberPadInput
    public void processClear() {
        if (acceptsNumericInput() && !numberPadInput.isEmpty()) {
            numberPadInput = "";
            message = getEntryMessage() + " - input cleared";
            update();
        } else if (!acceptsNumericInput()) {
            message = "Nothing to clear on this page";
            update();
        }
    }

    // Handle the Enter button.
    // This is a more complex method: pressing Enter causes the ATM to change state,
    // progressing from STATE_ACCOUNT_NO → STATE_PASSWORD → STATE_LOGGED_IN,
    // and back to STATE_ACCOUNT_NO when logging out.
    public void processEnter()
    {
        // The action depends on the current ATM state
        switch ( state )
        {
            case STATE_WELCOME:
                showAccountNumberPage("Login started");
                break;

            case STATE_ACCOUNT_NO:
                // Waiting for a complete account number
                // If nothing was entered, reset with "Invalid Account Number"
                if (numberPadInput.equals("")) {
                    showAccountNumberPage("Enter an account number first");
                }
                else{
                    accNumber = numberPadInput;
                    showPasswordPage("Account Number Accepted");
                }
                break;

            case STATE_PASSWORD:
                    // Waiting for a password
                    // Save the typed number as accPasswd, clear numberPadInput,
                    // then contact the bank to attempt login
                accPasswd = numberPadInput;
                if ( bank.login(accNumber, accPasswd) )
                {
                    showLoggedInPage("Logged In: " + bank.getLoggedInAccountType());
                    view.playSuccessSound();
                } else {
                    if (bank.loginLocked()) {
                        reset("Too many failed login attempts");
                        result = "Login has been reset.\nPress Ent to begin again.";
                        view.playErrorSound();
                        bank.resetLoginAttempts();
                    } else {
                        showPasswordPage("Login failed: " + bank.getRemainingLoginAttempts() + " attempt(s) left");
                        view.playErrorSound();
                    }
                }
                break;

            case STATE_CHANGE_PASSWORD_OLD:
                pendingOldPassword = numberPadInput;
                numberPadInput = "";
                if (!bank.loggedIn()) {
                    reset("You are not logged in");
                    view.playErrorSound();
                } else if (!bank.verifyLoggedInPassword(pendingOldPassword)) {
                    showChangePasswordOldPage("Old Password Incorrect");
                    view.playErrorSound();
                } else {
                    showChangePasswordNewPage("Old Password Accepted");
                }
                break;

            case STATE_CHANGE_PASSWORD_NEW:
                handlePasswordChange();
                break;

            case STATE_SELECT_TRANSACTION_ACCOUNT:
                handleTransactionAccountSelection();
                break;

            case STATE_TRANSFER_TARGET:
                handleTransferTarget();
                break;

            case STATE_TRANSFER_AMOUNT:
                handleTransferAmount();
                break;

            case STATE_TRANSFER_CONFIRM:
                handleTransferConfirmation();
                break;

            case STATE_CREATE_ACCOUNT_NUMBER:
                handleCreateAccountNumber();
                break;

            case STATE_CREATE_PASSWORD:
                handleCreatePassword();
                break;

            case STATE_CREATE_BALANCE:
                handleCreateBalance();
                break;

            case STATE_CREATE_TYPE:
                handleCreateAccountType();
                break;

            case STATE_GOODBYE:
                showWelcomePage("Welcome back");
                break;

            case STATE_RECEIPT:
                showLoggedInPage("Ready for the next transaction");
                break;

            case STATE_LOGGED_IN:
            default:
                message = "Choose a service: Dep, W/D, Bal, Trf, Pwd, or Fin";
        }

        update(); // Refresh the GUI to show messages and input
    }

    /**
     * Parses a string into a valid transaction amount.
     * - If the string is empty, invalid, or consists only of zeros, returns 0.
     * - Otherwise, returns the integer value.
     *
     * Purpose:
     * Helper method for validating user-entered amounts in transactions (Deposit, Withdraw, etc.).
     *
     * Note: If you later add features like Transfer, this method can be reused.
     */
    private int parseValidAmount(String number) {
        if (number.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(number);
        } catch (NumberFormatException e) {
            return 0; // Invalid input -> treated as 0
        }
    }

    // Handle the Balance button:
    // - If the user is logged in, retrieve the current balance and update messages/results accordingly
    // - Otherwise, reset the ATM and display an error message
    public void processBalance() {
        if (state.equals(STATE_LOGGED_IN) ) {
            showLoggedInPage("Balance Available",
                    buildBalanceAndStatementSummary());
        } else {
            reset("You are not logged in");
            view.playErrorSound();
        }
        update();
    }

    public void processMiniStatement() {
        if (state.equals(STATE_LOGGED_IN)) {
            view.showMiniStatementWindow("Mini Statement", buildMiniStatementWindowSummary());
            message = "Mini statement opened";
        } else {
            reset("You are not logged in");
            view.playErrorSound();
        }
        update();
    }

    // Handle the Withdraw button:
    // If the user is logged in, attempt to withdraw the amount entered;
    // otherwise, reset the ATM and display an error message.
    // Reads the amount from numberPadInput, validates it, and updates messages/results accordingly.
    public void processWithdraw() {
        if (state.equals(STATE_LOGGED_IN)) {
            int amount = parseValidAmount(numberPadInput);
            if (amount > 0) {
                pendingTransactionAmount = amount;
                pendingTransactionAction = ACTION_WITHDRAW;
                showTransactionAccountSelectionPage("Choose Withdrawal Account");
            }
            else{
                showLoggedInPage("Invalid Amount",
                        "Enter digits for the amount, then press W/D");
                view.playErrorSound();
            }
        }
        else if (state.equals(STATE_WITHDRAW_CONFIRM)) {
            if(bank.withdraw(pendingTransactionAmount, selectedTransactionAccount)){
                showReceiptPage("Withdraw Successful",
                        buildReceiptSummary("Withdrawn: " + formatCurrency(pendingTransactionAmount),
                                bank.getAccountBucketLabel(selectedTransactionAccount)));
                view.playSuccessSound();
            }
            else{
                showLoggedInPage("Withdraw Failed",
                        buildBalanceAndStatementSummary());
                view.playErrorSound();
            }
            pendingTransactionAction = "";
            pendingTransactionAmount = 0;
        }
        else {
            reset("You are not logged in");
            view.playErrorSound();
        }
        update();
    }

    // Handle the Deposit button:
    // - If the user is logged in, deposit the amount entered into the bank
    // - Reads the amount from numberPadInput, validates it, and updates messages/results accordingly
    // - Otherwise, reset the ATM and display an error message
    public void processDeposit() {
        if (state.equals(STATE_LOGGED_IN)) {
            int amount = parseValidAmount(numberPadInput);
            if (amount > 0) {
                pendingTransactionAmount = amount;
                pendingTransactionAction = ACTION_DEPOSIT;
                showTransactionAccountSelectionPage("Choose Deposit Account");
            }
            else {
                showLoggedInPage("Invalid Amount",
                        "Enter digits for the amount, then press Dep");
                view.playErrorSound();
            }
        }
        else {
            reset("You are not logged in");
            view.playErrorSound();
        }
        update();
    }

    public void processEuroDeposit() {
        processForeignCurrencyDeposit("EUR", ACTION_DEPOSIT_EUR);
    }

    public void processUsdDeposit() {
        processForeignCurrencyDeposit("USD", ACTION_DEPOSIT_USD);
    }

    // Handle the Finish button:
    // - If the user is logged in, log out
    // - Otherwise, reset the ATM and display an error message
    public void processFinish() {
        if (state.equals(STATE_LOGGED_IN) ) {
            bank.logout();
            showGoodbyePage("Thank you for using the Bank ATM");
        } else if (state.equals(STATE_CHANGE_PASSWORD_OLD) || state.equals(STATE_CHANGE_PASSWORD_NEW)) {
            pendingOldPassword = "";
            showLoggedInPage("Password Change Cancelled");
        } else if (state.equals(STATE_SELECT_TRANSACTION_ACCOUNT)) {
            pendingTransactionAction = "";
            pendingTransactionAmount = 0;
            selectedTransactionAccount = BankAccount.ACCOUNT_CURRENT;
            showLoggedInPage("Transaction Cancelled");
        } else if (state.equals(STATE_TRANSFER_TARGET) || state.equals(STATE_TRANSFER_AMOUNT) || state.equals(STATE_TRANSFER_CONFIRM)) {
            transferTargetAccount = "";
            pendingTransactionAction = "";
            pendingTransactionAmount = 0;
            showLoggedInPage("Transfer Cancelled");
        } else if (state.equals(STATE_WITHDRAW_CONFIRM)) {
            pendingTransactionAction = "";
            pendingTransactionAmount = 0;
            showLoggedInPage("Withdrawal Cancelled");
        } else if (state.equals(STATE_RECEIPT)) {
            bank.logout();
            showGoodbyePage("Thank you for using the Bank ATM");
        } else if (state.equals(STATE_CREATE_ACCOUNT_NUMBER) || state.equals(STATE_CREATE_PASSWORD)
                || state.equals(STATE_CREATE_BALANCE) || state.equals(STATE_CREATE_TYPE)) {
            reset("Account Creation Cancelled");
        } else if (state.equals(STATE_GOODBYE)) {
            showWelcomePage("Welcome back");
        } else {
            showGoodbyePage("No active session to finish");
        }
        update();
    }

    public void processTransfer() {
        if (state.equals(STATE_LOGGED_IN)) {
            transferTargetAccount = "";
            pendingTransactionAmount = 0;
            pendingTransactionAction = ACTION_TRANSFER;
            showTransactionAccountSelectionPage("Choose Transfer Account");
        } else if (state.equals(STATE_TRANSFER_CONFIRM)) {
            handleTransferConfirmation();
        } else {
            reset("You are not logged in");
            view.playErrorSound();
        }
        update();
    }

    public void processCreateAccount() {
        if (bank.loggedIn()) {
            showLoggedInPage("Finish current session first",
                    "Press Fin to log out before creating a new account");
        } else {
            newAccountNumber = "";
            newAccountPassword = "";
            newAccountBalance = 0;
            showCreateAccountNumberPage("Create New Account");
        }
        update();
    }

    public void processChangePassword() {
        if (state.equals(STATE_LOGGED_IN)) {
            pendingOldPassword = "";
            showChangePasswordOldPage("Change Password");
        } else {
            reset("Log in before changing password");
            view.playErrorSound();
        }
        update();
    }

    public void processBackToWelcome() {
        if (bank.loggedIn()) {
            bank.logout();
        }

        pendingOldPassword = "";
        transferTargetAccount = "";
        pendingTransactionAction = "";
        selectedTransactionAccount = BankAccount.ACCOUNT_CURRENT;
        pendingTransactionAmount = 0;
        newAccountNumber = "";
        newAccountPassword = "";
        newAccountBalance = 0;
        receiptContent = "";
        showWelcomePage("Welcome to the ATM");
        update();
    }

    // Handle unknown or invalid buttons for the current state:
    // - Reset the ATM and display an "Invalid Command" message
    public void processUnknownKey(String action) {
        reset("Invalid Command");
        view.playErrorSound();
        update();
    }

    // Notify the View of changes by calling its update method
    private void update() {
        view.update(message, numberPadInput, result, state,
                buildDashboardTitle(),
                buildDashboardBalance(),
                buildDashboardDetail(),
                buildDashboardHistory());
    }

    private String getWelcomeInstructions() {
        return "";
    }

    private String getLoggedInInstructions() {
        return "Next actions\n"
                + "Enter an amount, then press Dep for pounds, EUR for euros, or USD for dollars.\n"
                + "Before money moves, choose 1 for Current or 2 for Savings.\n"
                + "Press W/D to withdraw in pounds.\n"
                + "Press Bal for the latest balance view.\n"
                + "Press Mini for a popup mini statement.\n"
                + "Press Trf to transfer money.\n"
                + "Press Pwd to change password.\n"
                + "Press Fin to log out.";
    }

    private String formatCurrency(int amount) {
        return "£" + amount;
    }

    private String formatAccountBucketLabel(String accountBucket) {
        return bank.getAccountBucketLabel(accountBucket);
    }

    private void handlePasswordChange() {
        String newPassword = numberPadInput;
        numberPadInput = "";

        if (!bank.loggedIn()) {
            reset("You are not logged in");
            return;
        }

        String passwordValidation = bank.validatePassword(newPassword);
        if (passwordValidation != null) {
            showChangePasswordNewPage("New Password Invalid",
                    passwordValidation + "\n" + bank.getPasswordRules());
            view.playErrorSound();
            return;
        }
        if (newPassword.equals(pendingOldPassword)) {
            showChangePasswordNewPage("New password must be different");
            view.playErrorSound();
            return;
        }
        if (bank.changeLoggedInPassword(pendingOldPassword, newPassword)) {
            pendingOldPassword = "";
            showLoggedInPage("Password Changed");
            view.playSuccessSound();
        } else {
            pendingOldPassword = "";
            showLoggedInPage("Password Change Failed");
            view.playErrorSound();
        }
    }

    private void handleTransferTarget() {
        String targetAccount = numberPadInput;
        numberPadInput = "";

        String accountValidation = bank.validateAccountNumber(targetAccount);
        if (accountValidation != null) {
            showTransferTargetPage("Target Account Invalid", accountValidation);
            view.playErrorSound();
            return;
        }
        if (!bank.accountExists(targetAccount)) {
            showTransferTargetPage("Target Account Invalid", "Target account was not found");
            view.playErrorSound();
            return;
        }
        if (accNumber.equals(targetAccount)) {
            showTransferTargetPage("Target Account Invalid", "You cannot transfer to the same account");
            view.playErrorSound();
            return;
        }

        transferTargetAccount = targetAccount;
        showTransferAmountPage("Target Account Accepted");
    }

    private void handleTransferAmount() {
        int amount = parseValidAmount(numberPadInput);
        numberPadInput = "";

        if (amount <= 0) {
            showTransferAmountPage("Invalid Transfer Amount");
            view.playErrorSound();
            return;
        }
        pendingTransactionAmount = amount;
        showTransferConfirmationPage("Confirm Transfer",
                "Transfer " + formatCurrency(amount) + " from "
                        + bank.getAccountBucketLabel(selectedTransactionAccount)
                        + " to account " + transferTargetAccount + "?");
    }

    private void handleTransferConfirmation() {
        String transferError = bank.transfer(pendingTransactionAmount, transferTargetAccount, selectedTransactionAccount);
        if (transferError == null) {
            showReceiptPage("Transfer Successful",
                    buildReceiptSummary("Transferred: " + formatCurrency(pendingTransactionAmount)
                            + "\nFrom: " + bank.getAccountBucketLabel(selectedTransactionAccount)
                            + "\nTo account: " + transferTargetAccount,
                            bank.getAccountBucketLabel(selectedTransactionAccount)));
            transferTargetAccount = "";
            pendingTransactionAction = "";
            pendingTransactionAmount = 0;
            view.playSuccessSound();
        } else {
            showTransferAmountPage("Transfer Failed", transferError);
            pendingTransactionAmount = 0;
            view.playErrorSound();
        }
    }

    private void handleTransactionAccountSelection() {
        String selectedOption = numberPadInput;
        numberPadInput = "";

        if ("1".equals(selectedOption)) {
            selectedTransactionAccount = BankAccount.ACCOUNT_CURRENT;
        } else if ("2".equals(selectedOption)) {
            selectedTransactionAccount = BankAccount.ACCOUNT_SAVINGS;
        } else {
            showTransactionAccountSelectionPage("Choose 1 or 2");
            view.playErrorSound();
            return;
        }

        switch (pendingTransactionAction) {
            case ACTION_DEPOSIT -> executeDeposit();
            case ACTION_WITHDRAW -> showWithdrawConfirmationPage("Confirm Withdrawal");
            case ACTION_TRANSFER -> showTransferTargetPage("Transfer Between Accounts");
            case ACTION_DEPOSIT_EUR -> executeForeignCurrencyDeposit("EUR");
            case ACTION_DEPOSIT_USD -> executeForeignCurrencyDeposit("USD");
            default -> showLoggedInPage("Choose a transaction to begin");
        }
    }

    private void handleCreateAccountNumber() {
        String candidateAccountNumber = numberPadInput;
        numberPadInput = "";

        String accountValidation = bank.validateAccountNumber(candidateAccountNumber);
        if (accountValidation != null) {
            showCreateAccountNumberPage("Account Number Invalid",
                    accountValidation + "\n" + bank.getAccountNumberRules());
            view.playErrorSound();
            return;
        }
        if (bank.accountExists(candidateAccountNumber)) {
            showCreateAccountNumberPage("Account Number Already Exists",
                    "Enter a different account number");
            view.playErrorSound();
            return;
        }

        newAccountNumber = candidateAccountNumber;
        showCreatePasswordPage("Account Number Accepted");
    }

    private void handleCreatePassword() {
        String candidatePassword = numberPadInput;
        numberPadInput = "";

        String passwordValidation = bank.validatePassword(candidatePassword);
        if (passwordValidation != null) {
            showCreatePasswordPage("Password Invalid",
                    passwordValidation + "\n" + bank.getPasswordRules());
            view.playErrorSound();
            return;
        }

        newAccountPassword = candidatePassword;
        showCreateBalancePage("Password Accepted");
    }

    private void handleCreateBalance() {
        String balanceInput = numberPadInput;
        int amount = parseValidAmount(balanceInput);
        numberPadInput = "";

        if (!balanceInput.matches("\\d+")) {
            showCreateBalancePage("Invalid Balance",
                    "Enter digits only for the starting balance");
            view.playErrorSound();
            return;
        }

        newAccountBalance = amount;
        showCreateTypePage("Balance Accepted");
    }

    private void handleCreateAccountType() {
        int accountType = parseValidAmount(numberPadInput);
        numberPadInput = "";

        if (accountType < Bank.TYPE_STUDENT || accountType > Bank.TYPE_STANDARD) {
            showCreateTypePage("Invalid Account Type");
            view.playErrorSound();
            return;
        }

        if (bank.createBankAccount(newAccountNumber, newAccountPassword, newAccountBalance, accountType)) {
            reset("New Account Created");
            result = "Welcome Page\n\nAccount " + newAccountNumber + " created successfully with opening balance " + formatCurrency(newAccountBalance) + ".\nPress Ent to log in, or New to create another account.";
            view.playSuccessSound();
        } else {
            reset("Account Creation Failed");
            view.playErrorSound();
        }
    }

    private void executeDeposit() {
        if (bank.deposit(pendingTransactionAmount, selectedTransactionAccount)) {
            showReceiptPage("Deposit Successful",
                    buildReceiptSummary("Deposited: " + formatCurrency(pendingTransactionAmount),
                            bank.getAccountBucketLabel(selectedTransactionAccount)));
            view.playSuccessSound();
        } else {
            showLoggedInPage("Deposit Failed",
                    buildBalanceAndStatementSummary());
            view.playErrorSound();
        }
        pendingTransactionAction = "";
        pendingTransactionAmount = 0;
    }

    private void executeForeignCurrencyDeposit(String currencyCode) {
        int convertedAmount = currencyCode.equals("EUR")
                ? bank.depositEuros(pendingTransactionAmount, selectedTransactionAccount)
                : bank.depositUsd(pendingTransactionAmount, selectedTransactionAccount);

        if (convertedAmount > 0) {
            String symbol = currencyCode.equals("EUR") ? "EUR " : "$";
            showReceiptPage(currencyCode + " Deposit Successful",
                    buildReceiptSummary("Deposited: " + symbol + pendingTransactionAmount
                                    + "\nInto: " + bank.getAccountBucketLabel(selectedTransactionAccount)
                                    + "\nConverted to: " + formatCurrency(convertedAmount)
                                    + "\n" + bank.getDepositExchangeRateMessage(currencyCode),
                            bank.getAccountBucketLabel(selectedTransactionAccount)));
            view.playSuccessSound();
        } else {
            showLoggedInPage(currencyCode + " Deposit Failed",
                    buildBalanceAndStatementSummary());
            view.playErrorSound();
        }

        pendingTransactionAction = "";
        pendingTransactionAmount = 0;
    }

    private boolean acceptsNumericInput() {
        return state.equals(STATE_ACCOUNT_NO)
                || state.equals(STATE_PASSWORD)
                || state.equals(STATE_CHANGE_PASSWORD_OLD)
                || state.equals(STATE_CHANGE_PASSWORD_NEW)
                || state.equals(STATE_SELECT_TRANSACTION_ACCOUNT)
                || state.equals(STATE_TRANSFER_TARGET)
                || state.equals(STATE_TRANSFER_AMOUNT)
                || state.equals(STATE_TRANSFER_CONFIRM)
                || state.equals(STATE_CREATE_ACCOUNT_NUMBER)
                || state.equals(STATE_CREATE_PASSWORD)
                || state.equals(STATE_CREATE_BALANCE)
                || state.equals(STATE_CREATE_TYPE)
                || state.equals(STATE_LOGGED_IN);
    }

    private String getEntryMessage() {
        return switch (state) {
            case STATE_ACCOUNT_NO -> "Enter account number";
            case STATE_PASSWORD -> "Enter password";
            case STATE_CHANGE_PASSWORD_OLD -> "Enter current password";
            case STATE_CHANGE_PASSWORD_NEW -> "Enter new password";
            case STATE_SELECT_TRANSACTION_ACCOUNT -> "Enter 1 for Current or 2 for Savings";
            case STATE_TRANSFER_TARGET -> "Enter target account number";
            case STATE_TRANSFER_AMOUNT -> "Enter transfer amount";
            case STATE_TRANSFER_CONFIRM -> "Press Trf to confirm transfer";
            case STATE_CREATE_ACCOUNT_NUMBER -> "Enter new account number";
            case STATE_CREATE_PASSWORD -> "Enter new account password";
            case STATE_CREATE_BALANCE -> "Enter starting balance";
            case STATE_CREATE_TYPE -> "Enter account type number";
            case STATE_LOGGED_IN -> "Enter amount, then choose Dep, EUR, USD, or W/D";
            case STATE_RECEIPT -> "Press Ent to continue or Fin to log out";
            default -> "Enter digits";
        };
    }

    private void processForeignCurrencyDeposit(String currencyCode, String actionCode) {
        if (!state.equals(STATE_LOGGED_IN)) {
            reset("You are not logged in");
            view.playErrorSound();
            update();
            return;
        }

        int amount = parseValidAmount(numberPadInput);
        if (amount <= 0) {
            showLoggedInPage("Invalid Amount",
                    "Enter digits for the amount, then press " + currencyCode);
            view.playErrorSound();
            update();
            return;
        }

        pendingTransactionAmount = amount;
        pendingTransactionAction = actionCode;
        showTransactionAccountSelectionPage("Choose " + currencyCode + " Deposit Account");
        update();
    }

    private void showWelcomePage(String msg) {
        setState(STATE_WELCOME);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = getWelcomeInstructions();
    }

    private void showAccountNumberPage(String msg) {
        setState(STATE_ACCOUNT_NO);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Login Page\n\nStep 1 of 2\nEnter your account number, then press Ent.\nPress New to create an account instead.";
    }

    private void showPasswordPage(String msg) {
        setState(STATE_PASSWORD);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Login Page\n\nStep 2 of 2\nEnter your password, then press Ent.\n" + bank.getPasswordRules();
    }

    private void showLoggedInPage(String msg) {
        showLoggedInPage(msg, buildBalanceAndStatementSummary());
    }

    private void showLoggedInPage(String msg, String summary) {
        setState(STATE_LOGGED_IN);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = summary + "\n\n" + getLoggedInInstructions();
        receiptContent = "";
    }

    private void showGoodbyePage(String msg) {
        setState(STATE_GOODBYE);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Press Ent to return to the welcome screen.";
    }

    private void showChangePasswordOldPage(String msg) {
        setState(STATE_CHANGE_PASSWORD_OLD);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Change Password\n\nStep 1 of 2\nEnter your current password, then press Ent.\nPress Fin to cancel.";
    }

    private void showChangePasswordNewPage(String msg) {
        showChangePasswordNewPage(msg, bank.getPasswordRules());
    }

    private void showChangePasswordNewPage(String msg, String extraInfo) {
        setState(STATE_CHANGE_PASSWORD_NEW);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Change Password\n\nStep 2 of 2\nEnter your new password, then press Ent.\n"
                + extraInfo + "\nPress Fin to cancel.";
    }

    private void showTransferTargetPage(String msg) {
        showTransferTargetPage(msg, "Enter the target account number, then press Ent.");
    }

    private void showTransferTargetPage(String msg, String extraInfo) {
        setState(STATE_TRANSFER_TARGET);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Transfer Money\n\nFrom: " + formatAccountBucketLabel(selectedTransactionAccount)
                + "\nStep 1 of 2\nEnter the target account number, then press Ent.\n"
                + extraInfo + "\nPress Fin to cancel.";
    }

    private void showTransferAmountPage(String msg) {
        showTransferAmountPage(msg, "Enter the amount to transfer, then press Ent.");
    }

    private void showTransferAmountPage(String msg, String extraInfo) {
        setState(STATE_TRANSFER_AMOUNT);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Transfer Money\n\nFrom: " + formatAccountBucketLabel(selectedTransactionAccount)
                + "\nStep 2 of 2\nTarget account: " + transferTargetAccount
                + "\nEnter the amount to transfer, then press Ent.\n"
                + extraInfo + "\nPress Fin to cancel.";
    }

    private void showTransferConfirmationPage(String msg, String extraInfo) {
        setState(STATE_TRANSFER_CONFIRM);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Transfer Money\n\nReview transfer\n"
                + extraInfo + "\nPress Trf to confirm or Fin to cancel.";
    }

    private void showWithdrawConfirmationPage(String msg) {
        setState(STATE_WITHDRAW_CONFIRM);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Withdraw Money\n\nReview withdrawal\nWithdraw " + formatCurrency(pendingTransactionAmount)
                + " from your " + formatAccountBucketLabel(selectedTransactionAccount)
                + " balance?\nPress W/D to confirm or Fin to cancel.";
    }

    private void showTransactionAccountSelectionPage(String msg) {
        setState(STATE_SELECT_TRANSACTION_ACCOUNT);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Select Transaction Account\n\n1 = Current\n2 = Savings\n\nPress Ent to confirm your choice or Fin to cancel.";
    }

    private void showReceiptPage(String msg, String summary) {
        setState(STATE_RECEIPT);
        numberPadInput = BLANK_INPUT;
        message = msg;
        receiptContent = summary;
        result = summary + "\n\nPress Ent to return to your dashboard or Fin to log out.";
    }

    private String buildBalanceAndStatementSummary() {
        StringBuilder builder = new StringBuilder();
        builder.append("ACCOUNT DASHBOARD")
                .append("\nType: ").append(bank.getLoggedInAccountType())
                .append("\nCurrent: ").append(formatCurrency(bank.getCurrentBalance()))
                .append("\nSavings: ").append(formatCurrency(bank.getSavingsBalance()))
                .append("\nTotal: ").append(formatCurrency(bank.getBalance()));

        String warning = bank.getLowBalanceWarning();
        if (!warning.isBlank()) {
            builder.append("\nAlert: ").append(warning);
        }

        builder.append("\n\nRECENT TRANSACTIONS\n").append(bank.getMiniStatement());
        return builder.toString();
    }

    private String buildReceiptSummary(String headline, String accountLabel) {
        return "TRANSACTION RECEIPT\n"
                + "Account: " + accountLabel + "\n"
                + headline
                + "\nStatus: Approved"
                + "\n\n" + buildBalanceAndStatementSummary();
    }

    private String buildMiniStatementWindowSummary() {
        StringBuilder builder = new StringBuilder();
        builder.append(bank.getLoggedInAccountType())
                .append("\nAccount: ").append(accNumber)
                .append("\nBalance: ").append(formatCurrency(bank.getBalance()));

        String warning = bank.getLowBalanceWarning();
        if (!warning.isBlank()) {
            builder.append("\n").append(warning);
        }

        builder.append("\n\nRecent Transactions\n").append(bank.getMiniStatement());
        return builder.toString();
    }

    private void showCreateAccountNumberPage(String msg) {
        showCreateAccountNumberPage(msg, bank.getAccountNumberRules());
    }

    private void showCreateAccountNumberPage(String msg, String extraInfo) {
        setState(STATE_CREATE_ACCOUNT_NUMBER);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Create Account\n\nStep 1 of 4\nEnter a new account number, then press Ent.\n"
                + extraInfo + "\nPress Fin to cancel.";
    }

    private void showCreatePasswordPage(String msg) {
        showCreatePasswordPage(msg, bank.getPasswordRules());
    }

    private void showCreatePasswordPage(String msg, String extraInfo) {
        setState(STATE_CREATE_PASSWORD);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Create Account\n\nStep 2 of 4\nEnter a password for the new account, then press Ent.\n"
                + extraInfo + "\nPress Fin to cancel.";
    }

    private void showCreateBalancePage(String msg) {
        showCreateBalancePage(msg, "Starting balance can be 0 or more.");
    }

    private void showCreateBalancePage(String msg, String extraInfo) {
        setState(STATE_CREATE_BALANCE);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Create Account\n\nStep 3 of 4\nEnter the starting balance, then press Ent.\n"
                + extraInfo + "\nPress Fin to cancel.";
    }

    private void showCreateTypePage(String msg) {
        setState(STATE_CREATE_TYPE);
        numberPadInput = BLANK_INPUT;
        message = msg;
        result = "Create Account\n\nStep 4 of 4\n" + bank.getAccountTypeMenu()
                + "\nEnter the account type number, then press Ent.\nPress Fin to cancel.";
    }

    private String buildDashboardTitle() {
        if (bank.loggedIn() && state.equals(STATE_LOGGED_IN)) {
            return bank.getLoggedInAccountType();
        }

        return switch (state) {
            case STATE_WELCOME -> "MSA Bank";
            case STATE_GOODBYE -> "Session Closed";
            case STATE_ACCOUNT_NO, STATE_PASSWORD -> "Sign In";
            case STATE_SELECT_TRANSACTION_ACCOUNT -> "Choose Account";
            case STATE_CREATE_ACCOUNT_NUMBER, STATE_CREATE_PASSWORD, STATE_CREATE_BALANCE, STATE_CREATE_TYPE -> "New Account";
            case STATE_TRANSFER_TARGET, STATE_TRANSFER_AMOUNT, STATE_TRANSFER_CONFIRM -> "Transfer Flow";
            case STATE_WITHDRAW_CONFIRM -> "Withdrawal Review";
            case STATE_CHANGE_PASSWORD_OLD, STATE_CHANGE_PASSWORD_NEW -> "Password Update";
            case STATE_RECEIPT -> "Receipt";
            default -> "ATM Overview";
        };
    }

    private String buildDashboardBalance() {
        if (bank.loggedIn()) {
            if (state.equals(STATE_RECEIPT) || state.equals(STATE_SELECT_TRANSACTION_ACCOUNT)
                    || state.equals(STATE_TRANSFER_TARGET) || state.equals(STATE_TRANSFER_AMOUNT)
                    || state.equals(STATE_TRANSFER_CONFIRM) || state.equals(STATE_WITHDRAW_CONFIRM)) {
                return formatCurrency(bank.getBalance(selectedTransactionAccount));
            }
            return formatCurrency(bank.getBalance());
        }
        if (state.equals(STATE_CREATE_BALANCE) || state.equals(STATE_CREATE_TYPE)) {
            return formatCurrency(newAccountBalance);
        }
        return "--";
    }

    private String buildDashboardDetail() {
        if (bank.loggedIn()) {
            StringBuilder builder = new StringBuilder();
            builder.append("Account ").append(accNumber)
                    .append("\nCurrent: ").append(formatCurrency(bank.getCurrentBalance()))
                    .append("\nSavings: ").append(formatCurrency(bank.getSavingsBalance()))
                    .append("\n").append(bank.getLoggedInAccountFeatures());

            String warning = bank.getLowBalanceWarning();
            if (!warning.isBlank()) {
                builder.append("\n").append(warning);
            }
            return builder.toString();
        }

        return switch (state) {
            case STATE_WELCOME -> "Secure access to deposits, withdrawals, transfers, and account management.";
            case STATE_GOODBYE -> "Press Ent to return to the welcome page.";
            case STATE_ACCOUNT_NO -> "Enter your account number to begin a secure login.";
            case STATE_PASSWORD -> "Enter the password linked to the selected account.";
            case STATE_SELECT_TRANSACTION_ACCOUNT -> "Pick 1 for Current or 2 for Savings before the transaction continues.";
            case STATE_CREATE_ACCOUNT_NUMBER -> "Set the new account number for the account being created.";
            case STATE_CREATE_PASSWORD -> "Choose a numeric password for the new account.";
            case STATE_CREATE_BALANCE -> "Set the opening balance for the new account.";
            case STATE_CREATE_TYPE -> "Choose which type of account to create.";
            case STATE_TRANSFER_TARGET -> "Select the account that will receive the transfer.";
            case STATE_TRANSFER_AMOUNT -> "Enter the amount you want to move.";
            case STATE_TRANSFER_CONFIRM -> "Review the transfer details before confirming.";
            case STATE_WITHDRAW_CONFIRM -> "Review the withdrawal details before confirming.";
            case STATE_CHANGE_PASSWORD_OLD -> "Verify the current password before changing it.";
            case STATE_CHANGE_PASSWORD_NEW -> "Enter a stronger new password to finish the update.";
            case STATE_RECEIPT -> "A transaction receipt is being shown. Press Ent to continue.";
            default -> "ATM services are ready.";
        };
    }

    private String buildDashboardHistory() {
        if (bank.loggedIn()) {
            if (state.equals(STATE_SELECT_TRANSACTION_ACCOUNT)) {
                return "Transaction account required.\n\nChoose 1 for Current or 2 for Savings.";
            }
            if (state.equals(STATE_RECEIPT)) {
                return receiptContent;
            }
            return bank.getMiniStatement();
        }

        return switch (state) {
            case STATE_WELCOME -> "No session started.\n\nPress Ent to log in or New to create an account.";
            case STATE_GOODBYE -> "Session finished.\n\nThank you for using MSA Bank.";
            case STATE_CREATE_ACCOUNT_NUMBER, STATE_CREATE_PASSWORD, STATE_CREATE_BALANCE, STATE_CREATE_TYPE ->
                    "Account setup is in progress.\n\nFinish the four steps to open the new account.";
            case STATE_TRANSFER_TARGET, STATE_TRANSFER_AMOUNT, STATE_TRANSFER_CONFIRM ->
                    "No transfer posted yet.\n\nComplete the transfer flow to see it here.";
            default -> "No recent transactions.";
        };
    }
}
