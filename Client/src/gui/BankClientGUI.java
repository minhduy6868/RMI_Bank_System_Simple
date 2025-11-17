package gui;

import callback.ClientCallbackImpl;
import model.Account;
import rmi.BankService;

import javax.swing.*;
import java.awt.*;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.text.NumberFormat;
import java.util.Locale;

public class BankClientGUI extends JFrame {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 1099;
    private static final String SERVICE_NAME = "BankService";
    
    private BankService bankService;
    private ClientCallbackImpl callback;
    private String currentAccountNumber;
    
    private JTextField accountNumberField;
    private JLabel accountNameLabel;
    private JLabel balanceLabel;
    private JTextArea logArea;
    
    private NumberFormat currencyFormat;
    
    public BankClientGUI() {
        currencyFormat = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        
        setTitle("eBanking Client - RMI");
        setSize(700, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        initComponents();
        connectToServer();
        
        // Shutdown hook để hủy callback
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (bankService != null && currentAccountNumber != null) {
                try {
                    bankService.unregisterCallback(currentAccountNumber);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }));
    }
    
    private void initComponents() {
        setLayout(new BorderLayout(10, 10));
        
        // Panel header
        JPanel headerPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        headerPanel.setBackground(new Color(41, 128, 185));
        JLabel titleLabel = new JLabel("eBanking System");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        titleLabel.setForeground(Color.WHITE);
        headerPanel.add(titleLabel);
        add(headerPanel, BorderLayout.NORTH);
        
        // Panel chính
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Panel thông tin tài khoản
        JPanel accountPanel = createAccountPanel();
        mainPanel.add(accountPanel, BorderLayout.NORTH);
        
        // Panel các chức năng
        JPanel functionPanel = createFunctionPanel();
        mainPanel.add(functionPanel, BorderLayout.CENTER);
        
        // Panel log
        JPanel logPanel = createLogPanel();
        mainPanel.add(logPanel, BorderLayout.SOUTH);
        
        add(mainPanel, BorderLayout.CENTER);
    }
    
    private JPanel createAccountPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Thông tin tài khoản"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // Số tài khoản
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Số tài khoản:"), gbc);
        
        gbc.gridx = 1; gbc.weightx = 1.0;
        accountNumberField = new JTextField(15);
        panel.add(accountNumberField, gbc);
        
        gbc.gridx = 2; gbc.weightx = 0;
        JButton queryButton = new JButton("Truy vấn");
        queryButton.addActionListener(e -> queryAccount());
        panel.add(queryButton, gbc);
        
        // Tên tài khoản
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        panel.add(new JLabel("Tên tài khoản:"), gbc);
        
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 1.0;
        accountNameLabel = new JLabel("-");
        accountNameLabel.setFont(new Font("Arial", Font.BOLD, 14));
        panel.add(accountNameLabel, gbc);
        
        // Số dư
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 1; gbc.weightx = 0;
        panel.add(new JLabel("Số dư:"), gbc);
        
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.weightx = 1.0;
        balanceLabel = new JLabel("-");
        balanceLabel.setFont(new Font("Arial", Font.BOLD, 14));
        balanceLabel.setForeground(new Color(39, 174, 96));
        panel.add(balanceLabel, gbc);
        
        return panel;
    }
    
    private JPanel createFunctionPanel() {
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.setBorder(BorderFactory.createTitledBorder("Chức năng"));
        
        // Nạp tiền
        JButton depositButton = createStyledButton("Nạp tiền", new Color(52, 152, 219));
        depositButton.addActionListener(e -> depositMoney());
        panel.add(depositButton);
        
        // Rút tiền
        JButton withdrawButton = createStyledButton("Rút tiền", new Color(231, 76, 60));
        withdrawButton.addActionListener(e -> withdrawMoney());
        panel.add(withdrawButton);
        
        // Chuyển khoản
        JButton transferButton = createStyledButton("Chuyển khoản", new Color(155, 89, 182));
        transferButton.addActionListener(e -> transferMoney());
        panel.add(transferButton);
        
        // Lịch sử giao dịch
        JButton historyButton = createStyledButton("Lịch sử GD", new Color(241, 196, 15));
        historyButton.addActionListener(e -> viewHistory());
        panel.add(historyButton);
        
        // Tạo tài khoản
        JButton createButton = createStyledButton("Tạo tài khoản", new Color(46, 204, 113));
        createButton.addActionListener(e -> createAccount());
        panel.add(createButton);
        
        return panel;
    }
    
    private JButton createStyledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setPreferredSize(new Dimension(150, 50));
        return button;
    }
    
    private JPanel createLogPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Nhật ký giao dịch"));
        
        logArea = new JTextArea(8, 40);
        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(logArea);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private void connectToServer() {
        try {
            Registry registry = LocateRegistry.getRegistry(SERVER_HOST, SERVER_PORT);
            bankService = (BankService) registry.lookup(SERVICE_NAME);
            
            // Tạo callback
            callback = new ClientCallbackImpl(this::onTransferReceived);
            
            log("Kết nối server thành công!");
            log("Sẵn sàng sử dụng...");
        } catch (Exception e) {
            log("LỖI: Không thể kết nối tới server!");
            log("Chi tiết: " + e.getMessage());
            JOptionPane.showMessageDialog(this,
                "Không thể kết nối tới server!\nVui lòng kiểm tra server đã chạy chưa.",
                "Lỗi kết nối",
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void queryAccount() {
        String accountNumber = accountNumberField.getText().trim();
        if (accountNumber.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập số tài khoản!");
            return;
        }
        
        try {
            Account account = bankService.getAccount(accountNumber);
            if (account != null) {
                currentAccountNumber = accountNumber;
                accountNameLabel.setText(account.getAccountName());
                balanceLabel.setText(formatMoney(account.getBalance()) + " VND");
                
                // Đăng ký callback
                bankService.registerCallback(accountNumber, callback);
                
                log("Truy vấn tài khoản " + accountNumber + " thành công");
            } else {
                accountNameLabel.setText("-");
                balanceLabel.setText("-");
                currentAccountNumber = null;
                JOptionPane.showMessageDialog(this, "Tài khoản không tồn tại!");
                log("Tài khoản " + accountNumber + " không tồn tại");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Lỗi: " + e.getMessage());
            log("LỖI: " + e.getMessage());
        }
    }
    
    private void depositMoney() {
        if (currentAccountNumber == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng truy vấn tài khoản trước!");
            return;
        }
        
        String input = JOptionPane.showInputDialog(this, "Nhập số tiền nạp:");
        if (input != null && !input.trim().isEmpty()) {
            try {
                double amount = Double.parseDouble(input);
                if (bankService.deposit(currentAccountNumber, amount)) {
                    JOptionPane.showMessageDialog(this, "Nạp tiền thành công!");
                    log("Nạp " + formatMoney(amount) + " VND vào TK " + currentAccountNumber);
                    queryAccount(); // Cập nhật số dư
                } else {
                    JOptionPane.showMessageDialog(this, "Nạp tiền thất bại!");
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Số tiền không hợp lệ!");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Lỗi: " + e.getMessage());
            }
        }
    }
    
    private void withdrawMoney() {
        if (currentAccountNumber == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng truy vấn tài khoản trước!");
            return;
        }
        
        String input = JOptionPane.showInputDialog(this, "Nhập số tiền rút:");
        if (input != null && !input.trim().isEmpty()) {
            try {
                double amount = Double.parseDouble(input);
                if (bankService.withdraw(currentAccountNumber, amount)) {
                    JOptionPane.showMessageDialog(this, "Rút tiền thành công!");
                    log("Rút " + formatMoney(amount) + " VND từ TK " + currentAccountNumber);
                    queryAccount(); // Cập nhật số dư
                } else {
                    JOptionPane.showMessageDialog(this, "Rút tiền thất bại! Kiểm tra số dư.");
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Số tiền không hợp lệ!");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Lỗi: " + e.getMessage());
            }
        }
    }
    
    private void transferMoney() {
        if (currentAccountNumber == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng truy vấn tài khoản trước!");
            return;
        }
        
        JTextField toAccountField = new JTextField();
        JTextField amountField = new JTextField();
        JTextField contentField = new JTextField();
        
        Object[] message = {
            "Tài khoản nhận:", toAccountField,
            "Số tiền:", amountField,
            "Nội dung:", contentField
        };
        
        int option = JOptionPane.showConfirmDialog(this, message, "Chuyển khoản", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            try {
                String toAccount = toAccountField.getText().trim();
                double amount = Double.parseDouble(amountField.getText());
                String content = contentField.getText().trim();
                
                if (bankService.transfer(currentAccountNumber, toAccount, amount, content)) {
                    JOptionPane.showMessageDialog(this, "Chuyển khoản thành công!");
                    String logMsg = "Chuyển " + formatMoney(amount) + " VND từ TK " + 
                        currentAccountNumber + " đến TK " + toAccount;
                    if (!content.isEmpty()) {
                        logMsg += " - ND: " + content;
                    }
                    log(logMsg);
                    queryAccount(); // Cập nhật số dư
                } else {
                    JOptionPane.showMessageDialog(this, "Chuyển khoản thất bại! Kiểm tra số dư hoặc tài khoản nhận.");
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Số tiền không hợp lệ!");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Lỗi: " + e.getMessage());
            }
        }
    }
    
    private void viewHistory() {
        if (currentAccountNumber == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng truy vấn tài khoản trước!");
            return;
        }
        
        try {
            String history = bankService.getTransactionHistory(currentAccountNumber);
            
            JTextArea textArea = new JTextArea(history);
            textArea.setEditable(false);
            textArea.setFont(new Font("Consolas", Font.PLAIN, 12));
            JScrollPane scrollPane = new JScrollPane(textArea);
            scrollPane.setPreferredSize(new Dimension(700, 400));
            
            JOptionPane.showMessageDialog(this, scrollPane, 
                "Lịch sử giao dịch - TK " + currentAccountNumber, 
                JOptionPane.INFORMATION_MESSAGE);
            
            log("Xem lịch sử giao dịch TK " + currentAccountNumber);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Lỗi: " + e.getMessage());
            log("LỖI: " + e.getMessage());
        }
    }
    
    private String formatMoney(double amount) {
        if (amount >= 1_000_000_000) {
            return String.format("%.2fB", amount / 1_000_000_000);
        } else if (amount >= 1_000_000) {
            return String.format("%.2fM", amount / 1_000_000);
        } else {
            return currencyFormat.format(amount);
        }
    }
    
    private void createAccount() {
        JTextField accountNumberField = new JTextField();
        JTextField accountNameField = new JTextField();
        JTextField balanceField = new JTextField("0");
        
        Object[] message = {
            "Số tài khoản:", accountNumberField,
            "Tên tài khoản:", accountNameField,
            "Số dư ban đầu:", balanceField
        };
        
        int option = JOptionPane.showConfirmDialog(this, message, "Tạo tài khoản mới", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            try {
                String accountNumber = accountNumberField.getText().trim();
                String accountName = accountNameField.getText().trim();
                double balance = Double.parseDouble(balanceField.getText());
                
                if (bankService.createAccount(accountNumber, accountName, balance)) {
                    JOptionPane.showMessageDialog(this, "Tạo tài khoản thành công!");
                    log("Tạo TK " + accountNumber + " - " + accountName);
                } else {
                    JOptionPane.showMessageDialog(this, "Tạo tài khoản thất bại! Tài khoản đã tồn tại.");
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Số dư không hợp lệ!");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Lỗi: " + e.getMessage());
            }
        }
    }
    
    private void onTransferReceived(String fromAccount, double amount, String message) {
        SwingUtilities.invokeLater(() -> {
            log(">>> THÔNG BÁO: " + message);
            
            // Tạo panel hiển thị thông tin chi tiết
            JPanel panel = new JPanel();
            panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
            panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            
            JLabel titleLabel = new JLabel("💰 BẠN ĐÃ NHẬN ĐƯỢC CHUYỂN KHOẢN");
            titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
            titleLabel.setForeground(new Color(39, 174, 96));
            titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            JLabel amountLabel = new JLabel(formatMoney(amount) + " VND");
            amountLabel.setFont(new Font("Arial", Font.BOLD, 24));
            amountLabel.setForeground(new Color(39, 174, 96));
            amountLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            JLabel fromLabel = new JLabel("Từ tài khoản: " + fromAccount);
            fromLabel.setFont(new Font("Arial", Font.PLAIN, 14));
            fromLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            
            panel.add(titleLabel);
            panel.add(Box.createVerticalStrut(15));
            panel.add(amountLabel);
            panel.add(Box.createVerticalStrut(10));
            panel.add(fromLabel);
            
            // Thêm nội dung nếu có
            if (message.contains("Nội dung:")) {
                panel.add(Box.createVerticalStrut(10));
                String content = message.substring(message.indexOf("Nội dung:"));
                JTextArea contentArea = new JTextArea(content);
                contentArea.setEditable(false);
                contentArea.setBackground(panel.getBackground());
                contentArea.setFont(new Font("Arial", Font.ITALIC, 13));
                contentArea.setForeground(new Color(52, 73, 94));
                contentArea.setAlignmentX(Component.CENTER_ALIGNMENT);
                panel.add(contentArea);
            }
            
            JOptionPane.showMessageDialog(this,
                panel,
                "🔔 Thông báo nhận tiền",
                JOptionPane.INFORMATION_MESSAGE);
            
            if (currentAccountNumber != null) {
                queryAccount(); // Cập nhật số dư
            }
        });
    }
    
    private void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + java.time.LocalTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss")) + "] " + message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BankClientGUI gui = new BankClientGUI();
            gui.setVisible(true);
        });
    }
}
