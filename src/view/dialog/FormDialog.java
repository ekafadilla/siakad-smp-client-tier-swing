package view.dialog;
import net.miginfocom.swing.MigLayout;
import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public final class FormDialog extends JDialog {
    private final Map<String,JComponent> inputs = new LinkedHashMap<>();
    public FormDialog(Window owner, String title, String[] labels) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        JPanel form = new JPanel(new MigLayout("fillx, wrap 2", "[140!][grow,fill]", "[]12[]"));
        form.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));
        for (String label : labels) {
            JLabel l = new JLabel(label);
            JTextField field = new JTextField(22);
            form.add(l);
            form.add(field, "growx");
            inputs.put(label, field);
        }
        JButton cancel = new JButton("Batal");
        cancel.addActionListener(e -> dispose());
        JButton save = new JButton("Simpan");
        save.addActionListener(e -> { getRootPane().putClientProperty("confirmed", Boolean.TRUE); dispose(); });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(cancel); actions.add(save);
        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER); add(actions, BorderLayout.SOUTH);
        pack(); setMinimumSize(new Dimension(420, getHeight())); setLocationRelativeTo(owner);
    }
    public Map<String,Object> getValues() {
        Map<String,Object> result = new LinkedHashMap<>();
        inputs.forEach((key, component) -> result.put(key, ((JTextField)component).getText().trim()));
        return result;
    }
    public boolean isConfirmed() { return Boolean.TRUE.equals(getRootPane().getClientProperty("confirmed")); }
}
