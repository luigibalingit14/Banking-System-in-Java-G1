import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ClientDashboard extends JFrame {
    private JPanel mainPanel;
    private JLabel lblName;
    private JLabel lblAccountNumber;
    private JLabel lblBalance;
    private JButton btnDeposit;
    private JButton btnWithdraw;
    private JButton btnTransfer;
    private JButton btnChangePin;
    private JButton btnLogout;

    private String accountNumber;

    public ClientDashboard(String accountNumber) {
        this.accountNumber = accountNumber;

        setTitle("Client Dashboard - RGBC");
        setContentPane(mainPanel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 350);
        setLocationRelativeTo(null);

        loadClientInfo();

        btnDeposit.addActionListener(e -> deposit());
        btnWithdraw.addActionListener(e -> withdraw());
        btnTransfer.addActionListener(e -> transfer());
        btnChangePin.addActionListener(e -> changePin());
        btnLogout.addActionListener(e -> {
            JOptionPane.showMessageDialog(this, "Logged out successfully.");
            new LoginScreen().setVisible(true);
            dispose();
        });
    }

    private void loadClientInfo() {
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT * FROM accounts WHERE account_number = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, accountNumber);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        lblName.setText("Welcome, " + rs.getString("name"));
                        lblAccountNumber.setText("Account Number: " + rs.getString("account_number"));
                        lblBalance.setText(String.format("Current Balance: PHP %,.2f", rs.getDouble("balance")));
                    }
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading user data: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deposit() {
        String input = JOptionPane.showInputDialog(this, "Enter amount to deposit (PHP):");
        if (input == null || input.trim().isEmpty()) return;

        try {
            double amount = Double.parseDouble(input);
            if (amount < 100) {
                JOptionPane.showMessageDialog(this, "Deposited amount should not be lower than 100 pesos.", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                String sql = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setDouble(1, amount);
                    pstmt.setString(2, accountNumber);
                    pstmt.executeUpdate();
                    
                    JOptionPane.showMessageDialog(this, "Successfully deposited PHP " + amount, "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadClientInfo(); // Refresh UI
                }
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric amount.", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void withdraw() {
        String input = JOptionPane.showInputDialog(this, "Enter amount to withdraw (PHP):");
        if (input == null || input.trim().isEmpty()) return;

        try {
            double amount = Double.parseDouble(input);
            if (amount < 100) {
                JOptionPane.showMessageDialog(this, "Withdrawn amount should not be lower than 100 pesos.", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (amount % 100 != 0) {
                JOptionPane.showMessageDialog(this, "Invalid amount. Valid denominations: 100, 200, 1700, etc.", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                // Check balance first
                String checkSql = "SELECT balance FROM accounts WHERE account_number = ?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setString(1, accountNumber);
                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (rs.next()) {
                            double currentBalance = rs.getDouble("balance");
                            if (amount > currentBalance) {
                                JOptionPane.showMessageDialog(this, "Insufficient balance.", "Error", JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                        }
                    }
                }

                // Proceed with withdrawal
                String sql = "UPDATE accounts SET balance = balance - ? WHERE account_number = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setDouble(1, amount);
                    pstmt.setString(2, accountNumber);
                    pstmt.executeUpdate();

                    JOptionPane.showMessageDialog(this, "Successfully withdrew PHP " + amount, "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadClientInfo();
                }
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric amount.", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void transfer() {
        String targetAccount = JOptionPane.showInputDialog(this, "Enter target Account Number:");
        if (targetAccount == null || targetAccount.trim().isEmpty()) return;

        if (targetAccount.equals(accountNumber)) {
            JOptionPane.showMessageDialog(this, "Cannot transfer to your own account.", "Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String inputAmount = JOptionPane.showInputDialog(this, "Enter amount to transfer (PHP):");
        if (inputAmount == null || inputAmount.trim().isEmpty()) return;

        try {
            double amount = Double.parseDouble(inputAmount);
            if (amount < 1000) {
                JOptionPane.showMessageDialog(this, "Fund Transfer amount must be 1000 or higher.", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            double deduction = Math.floor(amount / 1000) * 25;
            double receivedAmount = amount - deduction;

            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false); // Begin transaction

                try {
                    // Check target account existence and status
                    String targetSql = "SELECT status FROM accounts WHERE account_number = ?";
                    try (PreparedStatement targetStmt = conn.prepareStatement(targetSql)) {
                        targetStmt.setString(1, targetAccount);
                        try (ResultSet rsTarget = targetStmt.executeQuery()) {
                            if (!rsTarget.next()) {
                                JOptionPane.showMessageDialog(this, "Target account not found.", "Error", JOptionPane.ERROR_MESSAGE);
                                conn.rollback();
                                return;
                            }
                            if ("Blocked".equalsIgnoreCase(rsTarget.getString("status"))) {
                                JOptionPane.showMessageDialog(this, "Target account is blocked. Transfer denied.", "Error", JOptionPane.ERROR_MESSAGE);
                                conn.rollback();
                                return;
                            }
                        }
                    }

                    // Check sender balance
                    String checkSql = "SELECT balance FROM accounts WHERE account_number = ?";
                    try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                        checkStmt.setString(1, accountNumber);
                        try (ResultSet rs = checkStmt.executeQuery()) {
                            if (rs.next()) {
                                double currentBalance = rs.getDouble("balance");
                                if (amount > currentBalance) {
                                    JOptionPane.showMessageDialog(this, "Insufficient balance.", "Error", JOptionPane.ERROR_MESSAGE);
                                    conn.rollback();
                                    return;
                                }
                            }
                        }
                    }

                    // Deduct from sender
                    String deductSql = "UPDATE accounts SET balance = balance - ? WHERE account_number = ?";
                    try (PreparedStatement deductStmt = conn.prepareStatement(deductSql)) {
                        deductStmt.setDouble(1, amount);
                        deductStmt.setString(2, accountNumber);
                        deductStmt.executeUpdate();
                    }

                    // Add to receiver
                    String addSql = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";
                    try (PreparedStatement addStmt = conn.prepareStatement(addSql)) {
                        addStmt.setDouble(1, receivedAmount);
                        addStmt.setString(2, targetAccount);
                        addStmt.executeUpdate();
                    }

                    conn.commit();
                    JOptionPane.showMessageDialog(this, "Successfully transferred PHP " + amount + " to " + targetAccount + ".\n(Deduction: PHP " + deduction + ")", "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadClientInfo();
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                } finally {
                    conn.setAutoCommit(true);
                }
            }

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid numeric amount.", "Error", JOptionPane.ERROR_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void changePin() {
        JPasswordField pfCurrent = new JPasswordField();
        JPasswordField pfNew = new JPasswordField();
        
        Object[] message = {
            "Current PIN:", pfCurrent,
            "New PIN (must be 4 digits):", pfNew
        };

        int option = JOptionPane.showConfirmDialog(this, message, "Change PIN", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            String currentPin = new String(pfCurrent.getPassword());
            String newPin = new String(pfNew.getPassword());

            if (newPin.length() != 4 || !newPin.matches("\\d{4}")) {
                JOptionPane.showMessageDialog(this, "New PIN must be exactly 4 digits.", "Invalid PIN", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                // Verify old pin
                String checkSql = "SELECT pin FROM accounts WHERE account_number = ?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                    checkStmt.setString(1, accountNumber);
                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (rs.next()) {
                            String actualPin = rs.getString("pin");
                            if (!actualPin.equals(currentPin)) {
                                JOptionPane.showMessageDialog(this, "Incorrect current PIN.", "Error", JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                        }
                    }
                }

                // Update pin
                String updateSql = "UPDATE accounts SET pin = ? WHERE account_number = ?";
                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setString(1, newPin);
                    updateStmt.setString(2, accountNumber);
                    updateStmt.executeUpdate();
                    JOptionPane.showMessageDialog(this, "PIN successfully updated.", "Success", JOptionPane.INFORMATION_MESSAGE);
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
