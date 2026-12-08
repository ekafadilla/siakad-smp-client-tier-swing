package view.components;
import net.miginfocom.swing.MigLayout;
import javax.swing.JPanel;
public class MigLayoutPanel extends JPanel {
    public MigLayoutPanel() { super(new MigLayout("fill, insets 0", "[grow]", "[grow]")); }
}
