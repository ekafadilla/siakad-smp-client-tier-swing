import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.JOptionPane;
import api.RealtimeClient;
import view.FrameUtama;

public class SIEJAApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                FlatLightLaf.setup();
                UIManager.put("Component.focusWidth", 1);
                UIManager.put("Button.arc", 10);
                UIManager.put("Component.arc", 10);
                RealtimeClient.getInstance().start();
                FrameUtama frame = new FrameUtama();
                frame.setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                    "Gagal menjalankan SIEJA: " + e.getMessage(),
                    "SIEJA Error", JOptionPane.ERROR_MESSAGE);
                e.printStackTrace();
            }
        });
    }
}
