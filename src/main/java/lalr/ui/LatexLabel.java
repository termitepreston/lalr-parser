package lalr.ui;

import java.awt.Color;

import javax.swing.JLabel;
import javax.swing.SwingConstants;

import org.scilab.forge.jlatexmath.TeXIcon;

public final class LatexLabel extends JLabel {
    private final float size;
    private String fallback;
    private String tex;
    private boolean ready;

    public LatexLabel(String tex, String fallback) {
        this(tex, fallback, Latex.DEFAULT_SIZE);
    }

    public LatexLabel(String tex, String fallback, float size) {
        this.size = size;
        this.fallback = fallback == null ? "" : fallback;
        setOpaque(false);
        setVerticalAlignment(SwingConstants.TOP);
        setHorizontalAlignment(SwingConstants.LEFT);
        ready = true;
        update(tex);
    }

    public void update(String tex) {
        update(tex, fallback);
    }

    public void update(String tex, String newFallback) {
        fallback = newFallback == null ? "" : newFallback;
        this.tex = tex;
        render();
    }

    public void refresh() {
        render();
    }

    @Override
    public void setForeground(Color foreground) {
        super.setForeground(foreground);
        if (ready) {
            render();
        }
    }

    private void render() {
        if (tex == null) {
            setIcon(null);
            setText("");
            setToolTipText(null);
            return;
        }
        TeXIcon icon = Latex.icon(tex, size, getForeground());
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

    public void clear() {
        tex = null;
        setIcon(null);
        setText("");
        setToolTipText(null);
    }
}
