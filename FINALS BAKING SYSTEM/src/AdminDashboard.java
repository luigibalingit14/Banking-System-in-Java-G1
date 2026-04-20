import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AdminDashboard extends JFrame {
    private JPanel mainPanel;
    private JTable tblAccounts;
    private JTextField txtSearch;
    private JButton btnSearch;
    private JButton btnShowAll;
    private JButton btnAddCustomer;
    private JButton btnEditName;
    private JButton btnChangePin;
    private JButton btnTransferFund;
    private JButton btnToggleStatus;
    private JButton btnLogout;

    private DefaultTableModel tableModel;

    public AdminDashboard() {
        setTitle("Admin Dashboard - RGBC");
        setContentPane(mainPanel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);

        initTable();
        loadAllAccounts();

        btnSearch.addActionListener(e -> searchAccounts(txtSearch.getText().trim()));
        btnShowAll.addActionListener(e -> {
            txtSearch.setText("");
            loadAllAccounts();
        });
        btnAddCustomer.addActionListener(e -> addCustomer());
        btnEditName.addActionListener(e -> editName());
        btnChangePin.addActionListener(e -> changePin());
        btnTransferFund.addActionListener(e -> transferFund());
        btnToggleStatus.addActionListener(e -> toggleStatus());
        btnLogout.addActionListener(e -> {
            JOptionPane.showMessageDialog(this, "Admin Logged out successfully.");
            new LoginScreen().setVisible(true);
            dispose();
        });
    }

    private void initTable() {
        tableModel = new DefaultTableModel(new String[]{"Account Number", "Name", "Balance", "PIN", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Prevent manual editing in table
            }
        };
        tblAccounts.setModel(tableModel);
        tblAccounts.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    }

    private void loadAllAccounts() {
        tableModel.setRowCount(0);
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT * FROM accounts WHERE account_number != '0000-000-0000'";
            try (PreparedStatement pstmt = conn.prepareStatement(sql);
                 ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    tableModel.addRow(new Object[]{
                            rs.getString("account_number"),
                            rs.getString("name"),
                            rs.getDouble("balance"),
                            rs.getString("pin"),
                            rs.getString("status")
                    });
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error loading accounts: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchAccounts(String query) {
        if (query.isEmpty()) {
            loadAllAccounts();
            return;
        }

        tableModel.setRowCount(0);
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT * FROM accounts WHERE account_number != '0000-000-0000' AND (account_number LIKE ? OR name LIKE ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, "%" + query + "%");
                pstmt.setString(2, "%" + query + "%");
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        tableModel.addRow(new Object[]{
                                rs.getString("account_number"),
                                rs.getString("name"),
                                rs.getDouble("balance"),
                                rs.getString("pin"),
                                rs.getString("status")
                        });
                    }
                }
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Error searching accounts: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String getSelectedAccount() {
        int row = tblAccounts.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select an account from the table first.", "Warning", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return tableModel.getValueAt(row, 0).toString();
    }

    private void addCustomer() {
        JTextField txtAcctNum = new JTextField();
        JTextField txtName = new JTextField();
        JTextField txtBalance = new JTextField();
        JTextField txtPin = new JPasswordField();

        Object[] message = {
                "Account Number (e.g. 1111-2222-3333):", txtAcctNum,
                "Full Name:", txtName,
                "Initial Balance (PHP):", txtBalance,
                "PIN (4 digits):", txtPin
        };

        int option = JOptionPane.showConfirmDialog(this, message, "Add New Customer", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            String acct = txtAcctNum.getText().trim();
            String name = txtName.getText().trim();
            String balStr = txtBalance.getText().trim();
            String pin = txtPin.getText().trim();

            if (acct.isEmpty() || name.isEmpty() || balStr.isEmpty() || pin.isEmpty()) {
                JOptionPane.showMessageDialog(this, "All fields are required.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (pin.length() != 4 || !pin.matches("\\d{4}")) {
                JOptionPane.showMessageDialog(this, "PIN must be exactly 4 digits.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                double balance = Double.parseDouble(balStr);
                if (balance < 0) throw new NumberFormatException();

                try (Connection conn = DBConnection.getConnection()) {
                    String sql = "INSERT INTO accounts (account_number, name, balance, pin, status) VALUES (?, ?, ?, ?, 'Active')";
                    try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                        pstmt.setString(1, acct);
                        pstmt.setString(2, name);
                        pstmt.setDouble(3, balance);
                        pstmt.setString(4, pin);
                        pstmt.executeUpdate();

                        JOptionPane.showMessageDialog(this, "Customer added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                        loadAllAccounts();
                    }
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid balance amount.", "Error", JOptionPane.ERROR_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error (Account may already exist): " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void editName() {
        String acct = getSelectedAccount();
        if (acct == null) return;

        int row = tblAccounts.getSelectedRow();
        String currentName = tableModel.getValueAt(row, 1).toString();

        String newName = JOptionPane.showInputDialog(this, "Enter new name for " + acct + ":", currentName);
        if (newName != null && !newName.trim().isEmpty()) {
            try (Connection conn = DBConnection.getConnection()) {
                String sql = "UPDATE accounts SET name = ? WHERE account_number = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, newName.trim());
                    pstmt.setString(2, acct);
                    pstmt.executeUpdate();
                    
                    JOptionPane.showMessageDialog(this, "Name updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadAllAccounts();
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void changePin() {
        String acct = getSelectedAccount();
        if (acct == null) return;

        JPasswordField pfNew = new JPasswordField();
        Object[] message = { "New PIN (4 digits):", pfNew };
        int option = JOptionPane.showConfirmDialog(this, message, "Change PIN for " + acct, JOptionPane.OK_CANCEL_OPTION);
        
        if (option == JOptionPane.OK_OPTION) {
            String newPin = new String(pfNew.getPassword());
            if (newPin.length() != 4 || !newPin.matches("\\d{4}")) {
                JOptionPane.showMessageDialog(this, "PIN must be exactly 4 digits.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try (Connection conn = DBConnection.getConnection()) {
                String sql = "UPDATE accounts SET pin = ? WHERE account_number = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setString(1, newPin);
                    pstmt.setString(2, acct);
                    pstmt.executeUpdate();
                    
                    JOptionPane.showMessageDialog(this, "PIN updated successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    loadAllAccounts();
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void transferFund() {
        String senderAcct = getSelectedAccount();
        if (senderAcct == null) return;

        JTextField txtReceiver = new JTextField();
        JTextField txtAmount = new JTextField();
        Object[] message = {
                "Target Account Number:", txtReceiver,
                "Amount to Transfer (PHP):", txtAmount
        };

        int option = JOptionPane.showConfirmDialog(this, message, "Transfer from " + senderAcct, JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            String receiverAcct = txtReceiver.getText().trim();
            String amountStr = txtAmount.getText().trim();

            if (receiverAcct.isEmpty() || amountStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "All fields are required.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (senderAcct.equals(receiverAcct)) {
                JOptionPane.showMessageDialog(this, "Cannot transfer to the same account.", "Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                double amount = Double.parseDouble(amountStr);
                if (amount < 1000) {
                    JOptionPane.showMessageDialog(this, "Fund Transfer amount must be 1000 or higher.", "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                double deduction = Math.floor(amount / 1000) * 25;
                double receivedAmount = amount - deduction;

                try (Connection conn = DBConnection.getConnection()) {
                    conn.setAutoCommit(false);
                    try {
                        // Check receiver exists
                        String checkRcvr = "SELECT status FROM accounts WHERE account_number = ?";
                        try (PreparedStatement checkStmt = conn.prepareStatement(checkRcvr)) {
                            checkStmt.setString(1, receiverAcct);
                            try (ResultSet rs = checkStmt.executeQuery()) {
                                if (!rs.next()) {
                                    JOptionPane.showMessageDialog(this, "Target account not found.", "Error", JOptionPane.ERROR_MESSAGE);
                                    conn.rollback();
                                    return;
                                }
                            }
                        }

                        // Check sender balance
                        String checkSender = "SELECT balance FROM accounts WHERE account_number = ?";
                        try (PreparedStatement checkStmt = conn.prepareStatement(checkSender)) {
                            checkStmt.setString(1, senderAcct);
                            try (ResultSet rs = checkStmt.executeQuery()) {
                                if (rs.next()) {
                                    if (amount > rs.getDouble("balance")) {
                                        JOptionPane.showMessageDialog(this, "Sender has insufficient balance.", "Error", JOptionPane.ERROR_MESSAGE);
                                        conn.rollback();
                                        return;
                                    }
                                }
                            }
                        }

                        // Deduct
                        String deduct = "UPDATE accounts SET balance = balance - ? WHERE account_number = ?";
                        try (PreparedStatement stmt = conn.prepareStatement(deduct)) {
                            stmt.setDouble(1, amount);
                            stmt.setString(2, senderAcct);
                            stmt.executeUpdate();
                        }

                        // Add
                        String add = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";
                        try (PreparedStatement stmt = conn.prepareStatement(add)) {
                            stmt.setDouble(1, receivedAmount);
                            stmt.setString(2, receiverAcct);
                            stmt.executeUpdate();
                        }

                        conn.commit();
                        JOptionPane.showMessageDialog(this, "Transfer successful.\n(Deduction: PHP " + deduction + ")", "Success", JOptionPane.INFORMATION_MESSAGE);
                        loadAllAccounts();
                    } catch (SQLException e) {
                        conn.rollback();
                        throw e;
                    } finally {
                        conn.setAutoCommit(true);
                    }
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Invalid transfer amount.", "Error", JOptionPane.ERROR_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void toggleStatus() {
        String acct = getSelectedAccount();
        if (acct == null) return;

        int row = tblAccounts.getSelectedRow();
        String currentStatus = tableModel.getValueAt(row, 4).toString();
        String newStatus = currentStatus.equalsIgnoreCase("Active") ? "Blocked" : "Active";

        try (Connection conn = DBConnection.getConnection()) {
            String sql = "UPDATE accounts SET status = ? WHERE account_number = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, newStatus);
                pstmt.setString(2, acct);
                pstmt.executeUpdate();
                
                JOptionPane.showMessageDialog(this, "Account status changed to " + newStatus, "Success", JOptionPane.INFORMATION_MESSAGE);
                loadAllAccounts();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
