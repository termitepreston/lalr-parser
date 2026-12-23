package lalr.ui;

import java.awt.Color;

import javax.swing.UIManager;

import com.formdev.flatlaf.FlatLaf;

/** Theme-aware colours for custom-painted and status UI. */
final class ThemePalette {
    private ThemePalette() {
    }

    static boolean dark() {
        return FlatLaf.isLafDark();
    }

    static Color success() {
        return dark() ? new Color(112, 204, 132) : new Color(20, 110, 40);
    }

    static Color warning() {
        return dark() ? new Color(236, 184, 92) : new Color(150, 90, 0);
    }

    static Color error() {
        return dark() ? new Color(248, 128, 128) : new Color(180, 30, 30);
    }

    static Color conflictBackground() {
        return dark() ? new Color(91, 45, 48) : new Color(255, 214, 214);
    }

    static Color graphBorder() {
        return dark() ? new Color(92, 100, 112) : new Color(170, 176, 183);
    }

    static Color graphEdge() {
        return dark() ? new Color(151, 159, 171) : new Color(120, 126, 134);
    }

    static Color lineNumberBorder() {
        Color color = UIManager.getColor("Separator.foreground");
        return color == null ? new Color(214, 218, 224) : color;
    }
}
