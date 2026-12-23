package lalr.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

import org.scilab.forge.jlatexmath.TeXIcon;

import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Terminal;

/** Font settings for the interface, monospaced editors, and LaTeX formulas. */
final class AppearanceDialog extends JDialog {
    private static final String MATH_PREVIEW_SUFFIX = "\\;\\; ";

    private final MainFrame frame;
    private final JComboBox<String> interfaceFamily;
    private final JSpinner interfaceSize;
    private final JComboBox<String> monospaceFamily;
    private final JSpinner monospaceSize;
    private final JComboBox<String> mathFamily;
    private final JSpinner mathSize;
    private final JLabel interfacePreview = new JLabel("LALR(1) Parser — interface preview");
    private final JLabel monospacePreview =
            new JLabel("stack: 0 id 2  •  input: id = id $");
    private final JLabel mathPreview = new JLabel();

    AppearanceDialog(MainFrame frame) {
        super(frame, "Fonts", true);
        this.frame = frame;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        List<String> families = new ArrayList<>(Fonts.availableFamilies());
        addIfMissing(families, Fonts.UI_FAMILY);
        addIfMissing(families, Fonts.MONO_FAMILY);
        addIfMissing(families, Fonts.MATH_FAMILY);
        families.sort(String.CASE_INSENSITIVE_ORDER);

        interfaceFamily = familyCombo(families, Appearance.interfaceFamily());
        interfaceSize = sizeSpinner(Appearance.interfaceSize());
        monospaceFamily = familyCombo(families, Appearance.monoFamily());
        monospaceSize = sizeSpinner(Appearance.monoSize());
        mathFamily = familyCombo(families, Appearance.mathFamily());
        mathSize = sizeSpinner(Appearance.mathSize());

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.gridy = 0;
        addRow(form, constraints, "Interface", interfaceFamily, interfaceSize);
        constraints.gridy = 1;
        addRow(form, constraints, "Monospace", monospaceFamily, monospaceSize);
        constraints.gridy = 2;
        addRow(form, constraints, "LaTeX math", mathFamily, mathSize);

        interfacePreview.setAlignmentX(Component.LEFT_ALIGNMENT);
        monospacePreview.setAlignmentX(Component.LEFT_ALIGNMENT);
        mathPreview.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel preview = new JPanel();
        preview.setLayout(new BoxLayout(preview, BoxLayout.Y_AXIS));
        preview.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Preview"),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        preview.add(interfacePreview);
        preview.add(Box.createVerticalStrut(6));
        preview.add(monospacePreview);
        preview.add(Box.createVerticalStrut(8));
        preview.add(mathPreview);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.add(form, BorderLayout.NORTH);
        content.add(preview, BorderLayout.CENTER);
        content.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));
        add(content, BorderLayout.CENTER);

        JButton apply = new JButton("Apply");
        Icons.apply(apply, "check");
        JButton reset = new JButton("Defaults");
        Icons.apply(reset, "rotate-ccw");
        JButton cancel = new JButton("Cancel");
        Icons.apply(cancel, "x");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 6));
        buttons.add(reset);
        buttons.add(cancel);
        buttons.add(apply);
        buttons.setBorder(BorderFactory.createEmptyBorder(0, 10, 6, 10));
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(apply);

        apply.addActionListener(event -> apply());
        cancel.addActionListener(event -> dispose());
        reset.addActionListener(event -> {
            select(interfaceFamily, Fonts.UI_FAMILY);
            interfaceSize.setValue(13);
            select(monospaceFamily, Fonts.MONO_FAMILY);
            monospaceSize.setValue(13);
            select(mathFamily, Fonts.MATH_FAMILY);
            mathSize.setValue(15);
            updatePreview();
        });
        interfaceFamily.addActionListener(event -> updatePreview());
        interfaceSize.addChangeListener(event -> updatePreview());
        monospaceFamily.addActionListener(event -> updatePreview());
        monospaceSize.addChangeListener(event -> updatePreview());
        mathFamily.addActionListener(event -> updatePreview());
        mathSize.addChangeListener(event -> updatePreview());

        updatePreview();
        pack();
        setMinimumSize(getSize());
        setResizable(false);
        setLocationRelativeTo(frame);
    }

    private JComboBox<String> familyCombo(List<String> families, String selected) {
        JComboBox<String> combo = new JComboBox<>(new DefaultComboBoxModel<>(
                families.toArray(String[]::new)));
        combo.setMaximumRowCount(20);
        select(combo, selected);
        return combo;
    }

    private JSpinner sizeSpinner(int value) {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, 9, 30, 1));
        spinner.setPreferredSize(new java.awt.Dimension(64, spinner.getPreferredSize().height));
        return spinner;
    }

    private void addRow(
            JPanel form,
            GridBagConstraints constraints,
            String label,
            JComboBox<String> family,
            JSpinner size) {
        constraints.gridx = 0;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        form.add(new JLabel(label), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        form.add(family, constraints);
        constraints.gridx = 2;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        form.add(size, constraints);
        constraints.gridx = 3;
        form.add(new JLabel("pt"), constraints);
    }

    private static void addIfMissing(List<String> families, String family) {
        if (!families.contains(family)) {
            families.add(family);
        }
    }

    private static void select(JComboBox<String> combo, String value) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).equals(value)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        combo.addItem(value);
        combo.setSelectedItem(value);
    }

    private void updatePreview() {
        String uiValue = (String) interfaceFamily.getSelectedItem();
        String monoValue = (String) monospaceFamily.getSelectedItem();
        String mathValue = (String) mathFamily.getSelectedItem();
        int uiPointSize = (Integer) interfaceSize.getValue();
        int monoPointSize = (Integer) monospaceSize.getValue();
        int mathPointSize = (Integer) mathSize.getValue();
        if (uiValue == null || monoValue == null || mathValue == null) {
            return;
        }
        interfacePreview.setFont(new Font(uiValue, Font.PLAIN, uiPointSize));
        monospacePreview.setFont(new Font(monoValue, Font.PLAIN, monoPointSize));
        Color foreground = UIManager.getColor("Label.foreground");
        String sample = Latex.firstSetLine(
                "FIRST",
                new Nonterminal("S"),
                List.of(new Terminal("id"), new Terminal("=")),
                false)
                + MATH_PREVIEW_SUFFIX
                + Latex.stateNameBold(List.of(3, 4));
        TeXIcon icon = Latex.previewIcon(
                sample, Latex.DEFAULT_SIZE, mathValue, mathPointSize, foreground);
        if (icon != null) {
            mathPreview.setIcon(icon);
            mathPreview.setText(null);
            mathPreview.setToolTipText("LaTeX math preview");
        } else {
            mathPreview.setIcon(null);
            mathPreview.setText("LaTeX preview unavailable");
            mathPreview.setFont(new Font(mathValue, Font.PLAIN, mathPointSize));
        }
        mathPreview.setHorizontalAlignment(SwingConstants.LEFT);
    }

    private void apply() {
        String uiValue = (String) interfaceFamily.getSelectedItem();
        String monoValue = (String) monospaceFamily.getSelectedItem();
        String mathValue = (String) mathFamily.getSelectedItem();
        if (uiValue == null || monoValue == null || mathValue == null) {
            return;
        }
        Appearance.setFonts(
                uiValue,
                (Integer) interfaceSize.getValue(),
                monoValue,
                (Integer) monospaceSize.getValue(),
                mathValue,
                (Integer) mathSize.getValue());
        if (frame != null) {
            frame.setStatus("Fonts updated.");
        }
        dispose();
    }
}
