package lalr.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import javax.swing.JComponent;
import javax.swing.UIManager;

/**
 * Shared infinite-canvas viewport with pointer-centred zoom, drag panning,
 * fit-to-content, and reset.
 */
public abstract class PanZoomCanvas extends JComponent {
    private double scale = 1.0;
    private double offsetX = 0.0;
    private double offsetY = 0.0;
    private Rectangle2D contentBounds = new Rectangle2D.Double(0, 0, 1, 1);
    private Point pressPoint;
    private double pressOffsetX;
    private double pressOffsetY;
    private boolean dragged;

    protected PanZoomCanvas() {
        setOpaque(true);
        refreshTheme();
        setFocusable(true);

        addMouseWheelListener((MouseWheelEvent event) -> {
            double factor = Math.pow(1.12, -event.getWheelRotation());
            zoomAt(event.getPoint(), factor);
        });

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (event.getButton() == MouseEvent.BUTTON1) {
                    pressPoint = event.getPoint();
                    pressOffsetX = offsetX;
                    pressOffsetY = offsetY;
                    dragged = false;
                }
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (pressPoint == null) {
                    return;
                }
                int dx = event.getX() - pressPoint.x;
                int dy = event.getY() - pressPoint.y;
                if (Math.abs(dx) > 3 || Math.abs(dy) > 3) {
                    dragged = true;
                }
                offsetX = pressOffsetX + dx;
                offsetY = pressOffsetY + dy;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (event.getButton() == MouseEvent.BUTTON1 && pressPoint != null && !dragged) {
                    onClick(event.getPoint());
                }
                pressPoint = null;
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    protected abstract void paintScene(Graphics2D graphics);

    void refreshTheme() {
        Color background = UIManager.getColor("Panel.background");
        setBackground(background == null ? Color.WHITE : background);
        repaint();
    }

    protected void onClick(Point screenPoint) {
    }

    protected void setContentBounds(Rectangle2D bounds) {
        contentBounds = bounds == null ? new Rectangle2D.Double(0, 0, 1, 1) : bounds;
    }

    public void fitToContent() {
        Insets insets = getInsets();
        double availableWidth = Math.max(1, getWidth() - insets.left - insets.right);
        double availableHeight = Math.max(1, getHeight() - insets.top - insets.bottom);
        double contentWidth = Math.max(1, contentBounds.getWidth());
        double contentHeight = Math.max(1, contentBounds.getHeight());
        scale = Math.min(availableWidth / contentWidth, availableHeight / contentHeight) * 0.92;
        scale = clampScale(scale);
        offsetX = insets.left + (availableWidth - contentWidth * scale) / 2.0
                - contentBounds.getX() * scale;
        offsetY = insets.top + (availableHeight - contentHeight * scale) / 2.0
                - contentBounds.getY() * scale;
        repaint();
    }

    public void resetView() {
        scale = 1.0;
        offsetX = 0.0;
        offsetY = 0.0;
        repaint();
    }

    public void zoomIn() {
        zoomAt(new Point(getWidth() / 2, getHeight() / 2), 1.2);
    }

    public void zoomOut() {
        zoomAt(new Point(getWidth() / 2, getHeight() / 2), 1.0 / 1.2);
    }

    private void zoomAt(Point point, double factor) {
        double newScale = clampScale(scale * factor);
        if (newScale == scale) {
            return;
        }
        double ratio = newScale / scale;
        offsetX = point.x - (point.x - offsetX) * ratio;
        offsetY = point.y - (point.y - offsetY) * ratio;
        scale = newScale;
        repaint();
    }

    private double clampScale(double value) {
        return Math.max(0.1, Math.min(6.0, value));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        graphics.setColor(getBackground());
        graphics.fillRect(0, 0, getWidth(), getHeight());
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.translate(offsetX, offsetY);
        g2.scale(scale, scale);
        paintScene(g2);
        g2.dispose();
    }

    protected Point2D toContent(Point screenPoint) {
        return new Point2D.Double(
                (screenPoint.x - offsetX) / scale,
                (screenPoint.y - offsetY) / scale);
    }
}
