package lalr.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Window;
import java.util.prefs.Preferences;

import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import com.formdev.flatlaf.themes.FlatMacLightLaf;

/**
 * Single source of truth for theme, font selection, and live appearance
 * refreshes. The settings dialog and the status-bar theme switch both update
 * this class, then the whole component tree is refreshed.
 */
final class Appearance {
    static final String FONT_ROLE = "lalr.fontRole";
    static final String ROLE_TITLE = "title";
    static final String ROLE_BOLD = "bold";
    static final String ROLE_MONO = "mono";
    static final String ROLE_MONO_SMALL = "mono-small";

    private static final Preferences PREFS = Preferences.userNodeForPackage(Main.class);
    private static final String KEY_DARK = "appearance.dark";
    private static final String KEY_UI_FAMILY = "appearance.ui.family";
    private static final String KEY_UI_SIZE = "appearance.ui.size";
    private static final String KEY_MONO_FAMILY = "appearance.mono.family";
    private static final String KEY_MONO_SIZE = "appearance.mono.size";
    private static final String KEY_MATH_FAMILY = "appearance.math.family";
    private static final String KEY_MATH_SIZE = "appearance.math.size";

    private static boolean dark;
    private static String interfaceFamily = Fonts.UI_FAMILY;
    private static int interfaceSize = 13;
    private static String monoFamily = Fonts.MONO_FAMILY;
    private static int monoSize = 13;
    private static String mathFamily = Fonts.MATH_FAMILY;
    private static int mathSize = 15;
    private static boolean loaded;

    private Appearance() {
    }

    static void install() {
        Fonts.registerBundled();
        load();
        configureFontPreferences();
        installLookAndFeel();
        installDefaultFont();
        Latex.setMathStyle(mathFamily, mathSize);
    }

    static void applyNow() {
        configureFontPreferences();
        installLookAndFeel();
        installDefaultFont();
        Latex.setMathStyle(mathFamily, mathSize);
        FlatLaf.updateUI();
        refreshAllWindows();
    }

    static boolean isDark() {
        return dark;
    }

    static void setDark(boolean newDark) {
        dark = newDark;
        save();
        applyNow();
    }

    static void setFonts(
            String newInterfaceFamily,
            int newInterfaceSize,
            String newMonoFamily,
            int newMonoSize,
            String newMathFamily,
            int newMathSize) {
        interfaceFamily = newInterfaceFamily;
        interfaceSize = clampSize(newInterfaceSize);
        monoFamily = newMonoFamily;
        monoSize = clampSize(newMonoSize);
        mathFamily = newMathFamily;
        mathSize = clampSize(newMathSize);
        save();
        applyNow();
    }

    static void resetFonts() {
        interfaceFamily = Fonts.UI_FAMILY;
        interfaceSize = 13;
        monoFamily = Fonts.MONO_FAMILY;
        monoSize = 13;
        mathFamily = Fonts.MATH_FAMILY;
        mathSize = 15;
        save();
        applyNow();
    }

    static String interfaceFamily() {
        return interfaceFamily;
    }

    static int interfaceSize() {
        return interfaceSize;
    }

    static String monoFamily() {
        return monoFamily;
    }

    static int monoSize() {
        return monoSize;
    }

    static String mathFamily() {
        return mathFamily;
    }

    static int mathSize() {
        return mathSize;
    }

    static void mark(Component component, String role) {
        if (component instanceof JComponent swingComponent) {
            swingComponent.putClientProperty(FONT_ROLE, role);
        }
        applyRole(component);
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            dark = PREFS.getBoolean(KEY_DARK, false);
            interfaceFamily = fontPreference(KEY_UI_FAMILY, Fonts.UI_FAMILY);
            interfaceSize = sizePreference(KEY_UI_SIZE, 13);
            monoFamily = fontPreference(KEY_MONO_FAMILY, Fonts.MONO_FAMILY);
            monoSize = sizePreference(KEY_MONO_SIZE, 13);
            mathFamily = fontPreference(KEY_MATH_FAMILY, Fonts.MATH_FAMILY);
            mathSize = sizePreference(KEY_MATH_SIZE, 15);
        } catch (RuntimeException exception) {
            dark = false;
            interfaceFamily = Fonts.UI_FAMILY;
            interfaceSize = 13;
            monoFamily = Fonts.MONO_FAMILY;
            monoSize = 13;
            mathFamily = Fonts.MATH_FAMILY;
            mathSize = 15;
        }
    }

    private static String fontPreference(String key, String fallback) {
        String value = PREFS.get(key, fallback);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static int sizePreference(String key, int fallback) {
        try {
            return clampSize(Integer.parseInt(PREFS.get(key, Integer.toString(fallback))));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static void save() {
        try {
            PREFS.putBoolean(KEY_DARK, dark);
            PREFS.put(KEY_UI_FAMILY, interfaceFamily);
            PREFS.putInt(KEY_UI_SIZE, interfaceSize);
            PREFS.put(KEY_MONO_FAMILY, monoFamily);
            PREFS.putInt(KEY_MONO_SIZE, monoSize);
            PREFS.put(KEY_MATH_FAMILY, mathFamily);
            PREFS.putInt(KEY_MATH_SIZE, mathSize);
        } catch (RuntimeException exception) {
            // Preferences are best-effort; the in-memory appearance still applies.
        }
    }

    private static int clampSize(int size) {
        return Math.max(9, Math.min(30, size));
    }

    private static void configureFontPreferences() {
        FlatLaf.setPreferredFontFamily(interfaceFamily);
        FlatLaf.setPreferredSemiboldFontFamily(
                interfaceFamily.equals(Fonts.UI_FAMILY)
                        ? Fonts.UI_SEMIBOLD_FAMILY
                        : interfaceFamily);
        FlatLaf.setPreferredMonospacedFontFamily(monoFamily);
    }

    private static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(dark ? new FlatMacDarkLaf() : new FlatMacLightLaf());
        } catch (Exception exception) {
            System.err.println("Unable to install FlatLaf: " + exception.getMessage());
        }
        JFrame.setDefaultLookAndFeelDecorated(true);
        JDialog.setDefaultLookAndFeelDecorated(true);
    }

    private static void installDefaultFont() {
        UIManager.put("defaultFont", new Font(interfaceFamily, Font.PLAIN, interfaceSize));
    }

    private static void refreshAllWindows() {
        for (Window window : Window.getWindows()) {
            if (window.isDisplayable()) {
                refreshComponent(window);
            }
        }
    }

    private static void refreshComponent(Component component) {
        if (component instanceof LatexLabel label) {
            Color foreground = UIManager.getColor("Label.foreground");
            if (foreground != null) {
                label.setForeground(foreground);
            }
            label.refresh();
        }
        if (component instanceof DfaCanvas canvas) {
            canvas.refreshRendering();
        } else if (component instanceof TreeCanvas canvas) {
            canvas.refreshRendering();
        } else if (component instanceof PanZoomCanvas canvas) {
            canvas.refreshTheme();
        }
        if (component instanceof JTable table) {
            table.setRowHeight(Math.max(26, (int) Math.ceil(Latex.scaled(14f)) + 12));
        }
        applyRole(component);
        if (component instanceof AnalysisPanel panel) {
            panel.refreshAppearance();
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                refreshComponent(child);
            }
        }
    }

    private static void applyRole(Component component) {
        if (!(component instanceof JComponent swingComponent)) {
            return;
        }
        Object role = swingComponent.getClientProperty(FONT_ROLE);
        if (role == null) {
            return;
        }
        String value = role.toString();
        if (ROLE_TITLE.equals(value)) {
            component.setFont(new Font(interfaceFamily, Font.BOLD, interfaceSize + 1));
        } else if (ROLE_BOLD.equals(value)) {
            component.setFont(new Font(interfaceFamily, Font.BOLD, interfaceSize));
        } else if (ROLE_MONO.equals(value)) {
            component.setFont(new Font(monoFamily, Font.PLAIN, monoSize));
        } else if (ROLE_MONO_SMALL.equals(value)) {
            component.setFont(new Font(monoFamily, Font.PLAIN, Math.max(9, monoSize - 1)));
        }
        component.revalidate();
        component.repaint();
    }
}
