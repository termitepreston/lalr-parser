package lalr.ui;

import javax.swing.JLabel;
import javax.swing.SwingConstants;

import org.scilab.forge.jlatexmath.TeXIcon;

public final class LatexLabel extends JLabel {
    private final float size;
    private final String fallback;

    public LatexLabel(String tex, String fallback) {
        this(tex, fallback, Latex.DEFAULT_SIZE);
    }

    public LatexLabel(String tex, String fallback, float size) {
        this.size = size;
        this.fallback = fallback == null ? "" : fallback;
        setOpaque(false);
        setVerticalAlignment(SwingConstants.TOP);
        setHorizontalAlignment(SwingConstants.LEFT);
        update(tex);
    }

    public void update(String tex) {
        TeXIcon icon = Latex.icon(tex, size);
        if (icon != null) {
            setIcon(icon);
            setText(null);
            setToolTipText(null);
        } else {
            setIcon(null);
            setText(fallback);
            setToolTipText(fallback);
        }
    }
}

