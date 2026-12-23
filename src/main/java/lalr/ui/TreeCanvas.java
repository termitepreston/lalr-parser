package lalr.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import org.scilab.forge.jlatexmath.TeXIcon;

import lalr.core.parse.ParseTree;

final class TreeCanvas extends PanZoomCanvas {
    private static final class TreeVisual {
        final ParseTree tree;
        final TeXIcon icon;
        final String fallback;
        final List<TreeVisual> children = new ArrayList<>();
        final double width;
        final double height;
        double x;
        double y;

        TreeVisual(ParseTree tree, TeXIcon icon, String fallback, double width, double height) {
            this.tree = tree;
            this.icon = icon;
            this.fallback = fallback;
            this.width = width;
            this.height = height;
        }
    }

    private ParseTree root;
    private TreeVisual rootVisual;
    private List<TreeVisual> allVisuals = List.of();
    private double maxNodeHeight;
    private boolean fitPending;

    TreeCanvas() {
        setPreferredSize(new Dimension(700, 480));
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                if (fitPending && getWidth() > 20 && getHeight() > 20) {
                    fitPending = false;
                    fitToContent();
                }
            }
        });
    }

    void setTree(ParseTree root) {
        this.root = root;
        if (root == null) {
            clear();
            return;
        }
        rootVisual = build(root);
        allVisuals = new ArrayList<>();
        collect(rootVisual, allVisuals);
        maxNodeHeight = allVisuals.stream().mapToDouble(visual -> visual.height).max().orElse(30);
        double[] cursor = {40};
        double horizontalGap = 24;
        layout(rootVisual, 0, cursor, horizontalGap);
        double minX = allVisuals.stream().mapToDouble(visual -> visual.x).min().orElse(0);
        double maxX = allVisuals.stream().mapToDouble(visual -> visual.x + visual.width).max().orElse(1);
        double maxY = allVisuals.stream().mapToDouble(visual -> visual.y + visual.height).max().orElse(1);
        double verticalGap = 42;
        // The recursive layout uses depth rows; ensure vertical spacing accounts for node heights.
        for (TreeVisual visual : allVisuals) {
            int depth = depthOf(rootVisual, visual);
            visual.y = 40 + depth * (maxNodeHeight + verticalGap);
        }
        maxY = allVisuals.stream().mapToDouble(visual -> visual.y + visual.height).max().orElse(1);
        setContentBounds(new Rectangle2D.Double(
                Math.min(0, minX - 30),
                Math.min(0, 0),
                (maxX - Math.min(0, minX - 30)) + 60,
                maxY + 50));
        fitPending = true;
        repaint();
        SwingUtilities.invokeLater(() -> {
            if (getWidth() > 20 && getHeight() > 20) {
                fitPending = false;
                fitToContent();
            }
        });
    }

    void clear() {
        root = null;
        rootVisual = null;
        allVisuals = List.of();
        setContentBounds(new Rectangle2D.Double(0, 0, 1, 1));
        repaint();
    }

    void refreshRendering() {
        refreshTheme();
        if (root == null) {
            repaint();
            return;
        }
        setTree(root);
    }

    private TreeVisual build(ParseTree tree) {
        String tex;
        String fallback;
        if (tree instanceof ParseTree.Internal internal) {
            tex = Latex.parseTreeLabel(internal);
            fallback = internal.symbol().name() + " (" + internal.productionNumber() + ")";
        } else if (tree instanceof ParseTree.Token token) {
            tex = Latex.parseTreeToken(token);
            fallback = token.text();
        } else {
            tex = Latex.parseTreeEpsilon();
            fallback = "ε";
        }
        Color textColor = UIManager.getColor("Label.foreground");
        if (textColor == null) {
            textColor = Color.BLACK;
        }
        TeXIcon icon = Latex.icon(tex, 14f, textColor);
        Font fallbackFont = fallbackFont();
        int iconWidth = icon == null
                ? getFontMetrics(fallbackFont).stringWidth(fallback)
                : icon.getIconWidth();
        int iconHeight = icon == null
                ? getFontMetrics(fallbackFont).getHeight()
                : icon.getIconHeight();
        TreeVisual visual = new TreeVisual(
                tree,
                icon,
                fallback,
                Math.max(32, iconWidth + 18),
                Math.max(26, iconHeight + 12));
        if (tree instanceof ParseTree.Internal internal) {
            for (ParseTree child : internal.children()) {
                visual.children.add(build(child));
            }
        }
        return visual;
    }

    private void collect(TreeVisual visual, List<TreeVisual> target) {
        target.add(visual);
        for (TreeVisual child : visual.children) {
            collect(child, target);
        }
    }

    private void layout(TreeVisual visual, int depth, double[] cursor, double horizontalGap) {
        if (visual.children.isEmpty()) {
            visual.x = cursor[0];
            cursor[0] += visual.width + horizontalGap;
            return;
        }
        for (TreeVisual child : visual.children) {
            layout(child, depth + 1, cursor, horizontalGap);
        }
        TreeVisual first = visual.children.get(0);
        TreeVisual last = visual.children.get(visual.children.size() - 1);
        visual.x = ((first.x + first.width / 2.0) + (last.x + last.width / 2.0)) / 2.0
                - visual.width / 2.0;
    }

    private int depthOf(TreeVisual rootVisual, TreeVisual target) {
        if (rootVisual == target) {
            return 0;
        }
        for (TreeVisual child : rootVisual.children) {
            int depth = depthOf(child, target);
            if (depth >= 0) {
                return depth + 1;
            }
        }
        return -1;
    }

    @Override
    protected void paintScene(Graphics2D graphics) {
        if (allVisuals.isEmpty()) {
            return;
        }
        Color nodeFill = UIManager.getColor("TextArea.background");
        if (nodeFill == null) {
            nodeFill = Color.WHITE;
        }
        Color borderColor = ThemePalette.graphBorder();
        Color edgeColor = ThemePalette.graphEdge();
        Color textColor = UIManager.getColor("Label.foreground");
        if (textColor == null) {
            textColor = Color.BLACK;
        }

        graphics.setColor(edgeColor);
        for (TreeVisual visual : allVisuals) {
            for (TreeVisual child : visual.children) {
                double startX = visual.x + visual.width / 2.0;
                double startY = visual.y + visual.height;
                double endX = child.x + child.width / 2.0;
                double endY = child.y;
                graphics.draw(new Line2D.Double(startX, startY, endX, endY));
            }
        }

        for (TreeVisual visual : allVisuals) {
            RoundRectangle2D shape = new RoundRectangle2D.Double(
                    visual.x, visual.y, visual.width, visual.height, 12, 12);
            graphics.setColor(nodeFill);
            graphics.fill(shape);
            graphics.setStroke(new BasicStroke(1.0f));
            graphics.setColor(borderColor);
            graphics.draw(shape);
            if (visual.icon != null) {
                visual.icon.paintIcon(
                        this,
                        graphics,
                        (int) Math.round(visual.x + (visual.width - visual.icon.getIconWidth()) / 2.0),
                        (int) Math.round(visual.y + (visual.height - visual.icon.getIconHeight()) / 2.0));
            } else {
                graphics.setFont(fallbackFont());
                graphics.setColor(textColor);
                int width = graphics.getFontMetrics().stringWidth(visual.fallback);
                graphics.drawString(
                        visual.fallback,
                        (float) (visual.x + (visual.width - width) / 2.0),
                        (float) (visual.y + (visual.height + graphics.getFontMetrics().getAscent()) / 2.0 - 2));
            }
        }
    }

    private Font fallbackFont() {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        }
        return base.deriveFont(Font.PLAIN, Math.max(11f, Latex.scaled(14f)));
    }
}
