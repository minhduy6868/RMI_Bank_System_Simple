import service.BankServiceImpl;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class BankServer {
    private static final int PORT = 1099;
    private static final String SERVICE_NAME = "BankService";
    
    public static void main(String[] args) {
        try {
            // Tạo RMI registry
            Registry registry = LocateRegistry.createRegistry(PORT);
            
            // Tạo service implementation
            BankServiceImpl bankService = new BankServiceImpl();
            
            // Đăng ký service
            registry.rebind(SERVICE_NAME, bankService);
            
            System.out.println("==============================================");
            System.out.println("Bank Server started successfully!");
            System.out.println("RMI Registry running on port: " + PORT);
            System.out.println("Service name: " + SERVICE_NAME);
            System.out.println("==============================================");
            System.out.println("Server is ready to accept connections...");
            System.out.println();
            
        } catch (Exception e) {
            System.err.println("Server exception: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
