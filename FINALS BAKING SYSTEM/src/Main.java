import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import java.awt.Color;
import java.awt.Font;

public class Main {
    public static void main(String[] args) {
        // Apply Premium Apple-style MacDark Theme
        try {
            // macOS standard unified title bar styling
            UIManager.put("TitlePane.unifiedBackground", true);

            // Global Customization for modern geometry
            UIManager.put("Button.arc", 16); 
            UIManager.put("Component.arc", 12); 
            UIManager.put("TextComponent.arc", 12);
            UIManager.put("ProgressBar.arc", 12);

            // Brand Colors (Accent Gold)
            Color accentGold = new Color(212, 175, 55); 
            UIManager.put("Component.focusColor", accentGold);
            UIManager.put("Component.focusedBorderColor", accentGold);
            UIManager.put("TextComponent.focusedBorderColor", accentGold);

            // Give default buttons a gold tint
            UIManager.put("Button.default.background", accentGold);
            UIManager.put("Button.default.hoverBackground", accentGold.brighter());
            UIManager.put("Button.default.foreground", Color.BLACK);

            // Typography: crisp, modern, larger font
            UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 14));

            FlatMacDarkLaf.setup();
        } catch (Exception e) {
            System.err.println("Failed to initialize FlatMacDarkLaf theme.");
        }

        // Launch the Login Screen on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            LoginScreen login = new LoginScreen();
            login.setVisible(true);
        });
    }
}
