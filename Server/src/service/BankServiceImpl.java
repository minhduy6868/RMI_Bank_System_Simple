package service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import model.Account;
import rmi.BankService;
import rmi.ClientCallback;

import java.io.*;
import java.lang.reflect.Type;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BankServiceImpl extends UnicastRemoteObject implements BankService {
    private static final long serialVersionUID = 1L;
    private static final String DATA_FILE = "accounts.json";
    private static final String TRANSACTION_DIR = "transactions";
    
    private List<Account> accounts;
    private Map<String, ClientCallback> callbacks;
    private Gson gson;
    
    public BankServiceImpl() throws RemoteException {
        super();
        this.accounts = new ArrayList<>();
        this.callbacks = new HashMap<>();
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        
        // Tạo thư mục transactions nếu chưa có
        File transactionDir = new File(TRANSACTION_DIR);
        if (!transactionDir.exists()) {
            transactionDir.mkdirs();
        }
        
        loadAccounts();
        
        // Tạo một số tài khoản mẫu nếu file trống
        if (accounts.isEmpty()) {
            createAccount("1001", "Nguyen Van A", 1000000);
            createAccount("1002", "Tran Thi B", 2000000);
            createAccount("1003", "Le Van C", 1500000);
        }
    }
    
    private void loadAccounts() {
        File file = new File(DATA_FILE);
        if (file.exists()) {
            try (Reader reader = new FileReader(file)) {
                Type listType = new TypeToken<ArrayList<Account>>(){}.getType();
                accounts = gson.fromJson(reader, listType);
                if (accounts == null) {
                    accounts = new ArrayList<>();
                }
                System.out.println("Loaded " + accounts.size() + " accounts from file");
            } catch (Exception e) {
                System.err.println("Error loading accounts: " + e.getMessage());
                accounts = new ArrayList<>();
            }
        }
    }
    
    private synchronized void saveAccounts() {
        try (Writer writer = new FileWriter(DATA_FILE)) {
            gson.toJson(accounts, writer);
            System.out.println("Saved " + accounts.size() + " accounts to file");
        } catch (IOException e) {
            System.err.println("Error saving accounts: " + e.getMessage());
        }
    }
    
    private Account findAccount(String accountNumber) {
        for (Account account : accounts) {
            if (account.getAccountNumber().equals(accountNumber)) {
                return account;
            }
        }
        return null;
    }
    
    @Override
    public void registerCallback(String accountNumber, ClientCallback callback) throws RemoteException {
        callbacks.put(accountNumber, callback);
        System.out.println("Registered callback for account: " + accountNumber);
    }
    
    @Override
    public void unregisterCallback(String accountNumber) throws RemoteException {
        callbacks.remove(accountNumber);
        System.out.println("Unregistered callback for account: " + accountNumber);
    }
    
    @Override
    public synchronized Account getAccount(String accountNumber) throws RemoteException {
        Account account = findAccount(accountNumber);
        if (account != null) {
            System.out.println("Query account: " + accountNumber);
            return account;
        }
        return null;
    }
    
    private void logTransaction(String accountNumber, String type, String details) {
        try {
            String fileName = TRANSACTION_DIR + "/" + accountNumber + ".txt";
            File file = new File(fileName);
            
            String timestamp = java.time.LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            
            String logEntry = timestamp + " | " + type + " | " + details + "\n";
            
            try (OutputStreamWriter osw = new OutputStreamWriter(
                    new FileOutputStream(file, true), java.nio.charset.StandardCharsets.UTF_8);
                 BufferedWriter bw = new BufferedWriter(osw);
                 PrintWriter out = new PrintWriter(bw)) {
                out.print(logEntry);
            }
        } catch (IOException e) {
            System.err.println("Error logging transaction: " + e.getMessage());
        }
    }
    
    private String formatMoney(double amount) {
        if (amount >= 1_000_000_000) {
            return String.format("%.2fB", amount / 1_000_000_000);
        } else if (amount >= 1_000_000) {
            return String.format("%.2fM", amount / 1_000_000);
        } else {
            return String.format("%.0f", amount);
        }
    }
    
    @Override
    public synchronized boolean deposit(String accountNumber, double amount) throws RemoteException {
        if (amount <= 0) {
            System.out.println("Deposit failed: Invalid amount");
            return false;
        }
        
        Account account = findAccount(accountNumber);
        if (account != null) {
            double oldBalance = account.getBalance();
            account.setBalance(oldBalance + amount);
            saveAccounts();
            
            String details = "Nạp tiền: +" + formatMoney(amount) + " VND | Số dư: " + formatMoney(account.getBalance()) + " VND";
            logTransaction(accountNumber, "NẠP TIỀN", details);
            
            System.out.println("Deposit successful: " + accountNumber + " + " + amount);
            return true;
        }
        System.out.println("Deposit failed: Account not found");
        return false;
    }
    
    @Override
    public synchronized boolean withdraw(String accountNumber, double amount) throws RemoteException {
        if (amount <= 0) {
            System.out.println("Withdraw failed: Invalid amount");
            return false;
        }
        
        Account account = findAccount(accountNumber);
        if (account != null) {
            if (account.getBalance() >= amount) {
                double oldBalance = account.getBalance();
                account.setBalance(oldBalance - amount);
                saveAccounts();
                
                String details = "Rút tiền: -" + formatMoney(amount) + " VND | Số dư: " + formatMoney(account.getBalance()) + " VND";
                logTransaction(accountNumber, "RÚT TIỀN", details);
                
                System.out.println("Withdraw successful: " + accountNumber + " - " + amount);
                return true;
            } else {
                System.out.println("Withdraw failed: Insufficient balance");
                return false;
            }
        }
        System.out.println("Withdraw failed: Account not found");
        return false;
    }
    
    @Override
    public synchronized boolean transfer(String fromAccount, String toAccount, double amount) throws RemoteException {
        return transfer(fromAccount, toAccount, amount, "");
    }
    
    @Override
    public synchronized boolean transfer(String fromAccount, String toAccount, double amount, String content) throws RemoteException {
        if (amount <= 0) {
            System.out.println("Transfer failed: Invalid amount");
            return false;
        }
        
        Account from = findAccount(fromAccount);
        Account to = findAccount(toAccount);
        
        if (from == null) {
            System.out.println("Transfer failed: Source account not found");
            return false;
        }
        
        if (to == null) {
            System.out.println("Transfer failed: Destination account not found");
            return false;
        }
        
        if (from.getBalance() < amount) {
            System.out.println("Transfer failed: Insufficient balance");
            return false;
        }
        
        // Thực hiện chuyển khoản
        from.setBalance(from.getBalance() - amount);
        to.setBalance(to.getBalance() + amount);
        saveAccounts();
        
        // Log giao dịch cho người gửi
        String contentStr = content.isEmpty() ? "" : " - Nội dung: " + content;
        String fromDetails = "Chuyển đến TK " + toAccount + " (" + to.getAccountName() + "): -" + 
                           formatMoney(amount) + " VND" + contentStr + " | Số dư: " + formatMoney(from.getBalance()) + " VND";
        logTransaction(fromAccount, "CHUYỂN TIỀN", fromDetails);
        
        // Log giao dịch cho người nhận
        String toDetails = "Nhận từ TK " + fromAccount + " (" + from.getAccountName() + "): +" + 
                         formatMoney(amount) + " VND" + contentStr + " | Số dư: " + formatMoney(to.getBalance()) + " VND";
        logTransaction(toAccount, "NHẬN TIỀN", toDetails);
        
        System.out.println("Transfer successful: " + fromAccount + " -> " + toAccount + " : " + amount);
        
        // Gửi callback cho tài khoản nhận
        ClientCallback callback = callbacks.get(toAccount);
        if (callback != null) {
            try {
                String message = "Bạn đã nhận được " + formatMoney(amount) + " VND từ tài khoản " + fromAccount;
                if (!content.isEmpty()) {
                    message += "\nNội dung: " + content;
                }
                callback.notifyTransfer(fromAccount, amount, message);
                System.out.println("Callback sent to account: " + toAccount);
            } catch (Exception e) {
                System.err.println("Failed to send callback: " + e.getMessage());
                callbacks.remove(toAccount); // Remove invalid callback
            }
        }
        
        return true;
    }
    
    @Override
    public synchronized String getTransactionHistory(String accountNumber) throws RemoteException {
        try {
            String fileName = TRANSACTION_DIR + "/" + accountNumber + ".txt";
            File file = new File(fileName);
            
            if (!file.exists()) {
                return "Chưa có giao dịch nào.";
            }
            
            StringBuilder history = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), java.nio.charset.StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    history.append(line).append("\n");
                }
            }
            
            return history.toString();
        } catch (IOException e) {
            System.err.println("Error reading transaction history: " + e.getMessage());
            return "Lỗi đọc lịch sử giao dịch.";
        }
    }
    
    @Override
    public synchronized boolean createAccount(String accountNumber, String accountName, double initialBalance) throws RemoteException {
        if (findAccount(accountNumber) != null) {
            System.out.println("Create account failed: Account already exists");
            return false;
        }
        
        Account newAccount = new Account(accountNumber, accountName, initialBalance);
        accounts.add(newAccount);
        saveAccounts();
        System.out.println("Created new account: " + accountNumber);
        return true;
    }
}
