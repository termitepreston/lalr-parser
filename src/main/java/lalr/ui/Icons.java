package lalr.ui;

import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JLabel;

import com.formdev.flatlaf.extras.FlatSVGIcon;

/** Lucide icon helpers. Icons use {@code currentColor}, so FlatSVGIcon paints them with the component foreground. */
final class Icons {
    private Icons() {
    }

    static Icon icon(String name) {
        return icon(name, 16);
    }

    static Icon icon(String name, int size) {
        return new FlatSVGIcon("icons/lucide/" + name + ".svg", size, size);
    }

    static void apply(AbstractButton button, String name) {
        button.setIcon(icon(name));
    }

    static void apply(AbstractButton button, String name, int size) {
        button.setIcon(icon(name, size));
    }

    static void apply(JLabel label, String name) {
        label.setIcon(icon(name));
    }
}
