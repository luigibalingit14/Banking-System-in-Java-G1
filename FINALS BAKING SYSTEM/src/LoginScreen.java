import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class LoginScreen extends JFrame {
    private JPanel mainPanel;
    private JTextField txtAccountNumber;
    private JPasswordField txtPin;
    private JButton btnLogin;
    
    private Map<String, Integer> failedAttempts = new HashMap<>();

    public LoginScreen() {
        setTitle("RGBC Login");
        setContentPane(mainPanel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 350);
        setLocationRelativeTo(null);

        // Make labels transparent and white so background is visible
        for (Component comp : mainPanel.getComponents()) {
            if (comp instanceof JLabel) {
                ((JLabel) comp).setOpaque(false);
                comp.setForeground(Color.WHITE);
            }
        }

        btnLogin.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String accountNum = txtAccountNumber.getText();
                String pin = new String(txtPin.getPassword());

                if (accountNum.trim().isEmpty() || pin.trim().isEmpty()) {
                    JOptionPane.showMessageDialog(LoginScreen.this, "Please enter both Account Number and PIN.", "Warning", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                login(accountNum, pin);
            }
        });
    }

    private void login(String accountNumber, String pin) {
        if (accountNumber.equals("0000-000-0000") && pin.equals("0000")) {
            JOptionPane.showMessageDialog(this, "Welcome Admin");
            new AdminDashboard().setVisible(true);
            this.dispose();
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            String checkSql = "SELECT * FROM accounts WHERE account_number = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
                pstmt.setString(1, accountNumber);

                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        String status = rs.getString("status");
                        if ("Blocked".equalsIgnoreCase(status)) {
                            JOptionPane.showMessageDialog(this, "Account Blocked", "Login Failed", JOptionPane.ERROR_MESSAGE);
                            return;
                        }

                        String actualPin = rs.getString("pin");
                        if (actualPin.equals(pin)) {
                            failedAttempts.remove(accountNumber);
                            JOptionPane.showMessageDialog(this, "Login Success", "Success", JOptionPane.INFORMATION_MESSAGE);
                            new ClientDashboard(accountNumber).setVisible(true);
                            this.dispose();
                        } else {
                            int attempts = failedAttempts.getOrDefault(accountNumber, 0) + 1;
                            failedAttempts.put(accountNumber, attempts);

                            if (attempts >= 3) {
                                String blockSql = "UPDATE accounts SET status = 'Blocked' WHERE account_number = ?";
                                try (PreparedStatement blockStmt = conn.prepareStatement(blockSql)) {
                                    blockStmt.setString(1, accountNumber);
                                    blockStmt.executeUpdate();
                                }
                                JOptionPane.showMessageDialog(this, "CAPTURED CARD.... PLEASE CALL 143-44", "Account Blocked", JOptionPane.ERROR_MESSAGE);
                            } else {
                                JOptionPane.showMessageDialog(this, "Invalid PIN. Attempts remaining: " + (3 - attempts), "Login Failed", JOptionPane.WARNING_MESSAGE);
                            }
                        }
                    } else {
                        JOptionPane.showMessageDialog(this, "Invalid Account Number.", "Login Failed", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Database Connection Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void createUIComponents() {
        mainPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                try {
                    URL imageUrl = getClass().getResource("/bg.png");
                    if (imageUrl != null) {
                        Image bg = new ImageIcon(imageUrl).getImage();
                        g.drawImage(bg, 0, 0, getWidth(), getHeight(), this);

                        // Apple Glassmorphism Overlay Layer
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        
                        // Translucent frosted glass effect
                        g2.setColor(new Color(15, 20, 30, 200)); 
                        g2.fillRoundRect(30, 30, getWidth() - 60, getHeight() - 60, 25, 25);
                        
                        // Thin glowing glass border
                        g2.setColor(new Color(255, 255, 255, 40)); 
                        g2.drawRoundRect(30, 30, getWidth() - 60, getHeight() - 60, 25, 25);
                        
                        g2.dispose();
                    } else {
                        // Fallback dark color if image isn't built yet
                        g.setColor(new Color(25, 30, 45));
                        g.fillRect(0, 0, getWidth(), getHeight());
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
    }
}
