package rmi;

import model.Account;
import java.rmi.Remote;
import java.rmi.RemoteException;

public interface BankService extends Remote {
    // Đăng ký callback client
    void registerCallback(String accountNumber, ClientCallback callback) throws RemoteException;
    
    // Hủy đăng ký callback
    void unregisterCallback(String accountNumber) throws RemoteException;
    
    // Truy vấn tài khoản
    Account getAccount(String accountNumber) throws RemoteException;
    
    // Nạp tiền
    boolean deposit(String accountNumber, double amount) throws RemoteException;
    
    // Rút tiền
    boolean withdraw(String accountNumber, double amount) throws RemoteException;
    
    // Chuyển khoản
    boolean transfer(String fromAccount, String toAccount, double amount) throws RemoteException;
    
    // Chuyển khoản với nội dung
    boolean transfer(String fromAccount, String toAccount, double amount, String content) throws RemoteException;
    
    // Lấy lịch sử giao dịch
    String getTransactionHistory(String accountNumber) throws RemoteException;
    
    // Tạo tài khoản mới
    boolean createAccount(String accountNumber, String accountName, double initialBalance) throws RemoteException;
}
