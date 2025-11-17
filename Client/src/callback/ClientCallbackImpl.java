package callback;

import rmi.ClientCallback;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class ClientCallbackImpl extends UnicastRemoteObject implements ClientCallback {
    private static final long serialVersionUID = 1L;
    private TransferListener listener;
    
    public ClientCallbackImpl(TransferListener listener) throws RemoteException {
        super();
        this.listener = listener;
    }
    
    @Override
    public void notifyTransfer(String fromAccount, double amount, String message) throws RemoteException {
        if (listener != null) {
            listener.onTransferReceived(fromAccount, amount, message);
        }
    }
    
    public interface TransferListener {
        void onTransferReceived(String fromAccount, double amount, String message);
    }
}
