package rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface ClientCallback extends Remote {
    // Thông báo khi nhận chuyển khoản
    void notifyTransfer(String fromAccount, double amount, String message) throws RemoteException;
}
