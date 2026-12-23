package lalr.ui;

import java.awt.Component;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;

import org.scilab.forge.jlatexmath.TeXIcon;

public final class LatexTableCellRenderer extends DefaultTableCellRenderer {
    private final float size;

    public LatexTableCellRenderer(float size) {
        this.size = size;
        setHorizontalAlignment(SwingConstants.LEFT);
    }

    @Override
    public Component getTableCellRendererComponent(
            JTable table,
            Object value,
            boolean isSelected,
            boolean hasFocus,
            int row,
            int column) {
        JLabel label = (JLabel) super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);
        if (value instanceof LatexCell cell) {
            TeXIcon icon = Latex.icon(cell.tex(), size, label.getForeground());
            if (icon != null) {
                label.setIcon(icon);
                label.setText(null);
            } else {
                label.setIcon(null);
                label.setText(cell.fallback());
            }
        } else {
            label.setIcon(null);
            label.setText(value == null ? "" : value.toString());
        }
        label.setToolTipText(value == null ? null : value.toString());
        return label;
    }
}
