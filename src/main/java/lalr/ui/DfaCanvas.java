package lalr.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import org.scilab.forge.jlatexmath.TeXIcon;

final class DfaCanvas extends PanZoomCanvas {
    record Node(int id, LatexCell title, List<LatexCell> labels) {
    }

    record Edge(int source, int target, LatexCell label) {
    }

    private record LabelVisual(TeXIcon icon, String fallback, int width, int height) {
    }

    private static final class NodeVisual {
        final Node node;
        final LabelVisual title;
        final List<LabelVisual> labels;
        final double width;
        final double height;
        Rectangle2D.Double bounds;

        NodeVisual(
                Node node,
                LabelVisual title,
                List<LabelVisual> labels,
                double width,
                double height) {
            this.node = node;
            this.title = title;
            this.labels = labels;
            this.width = width;
            this.height = height;
        }
    }

    private List<Node> nodes = List.of();
    private List<Edge> edges = List.of();
    private final Map<Integer, NodeVisual> visuals = new LinkedHashMap<>();
    private final Map<Integer, List<Integer>> adjacency = new HashMap<>();
    private final Map<Edge, TeXIcon> edgeIcons = new HashMap<>();
    private int startId;
    private int selectedId = -1;
    private Consumer<Integer> selectionListener = ignored -> {
    };
    private boolean fitPending;

    DfaCanvas() {
        setPreferredSize(new Dimension(640, 460));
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

    void setGraph(
            List<Node> nodes,
            List<Edge> edges,
            int startId,
            Consumer<Integer> selectionListener) {
        this.nodes = List.copyOf(nodes);
        this.edges = List.copyOf(edges);
        this.startId = startId;
        this.selectionListener = selectionListener == null ? ignored -> {
        } : selectionListener;
        this.selectedId = startId;
        layoutGraph();
        fitPending = true;
        repaint();
        SwingUtilities.invokeLater(() -> {
            if (getWidth() > 20 && getHeight() > 20) {
                fitPending = false;
                fitToContent();
            }
        });
    }

    void clearGraph() {
        nodes = List.of();
        edges = List.of();
        visuals.clear();
        adjacency.clear();
        edgeIcons.clear();
        selectedId = -1;
        setContentBounds(new Rectangle2D.Double(0, 0, 1, 1));
        repaint();
    }

    void selectNode(int nodeId) {
        if (selectedId != nodeId) {
            selectedId = nodeId;
            repaint();
        }
    }

    void refreshRendering() {
        refreshTheme();
        if (nodes.isEmpty()) {
            repaint();
            return;
        }
        layoutGraph();
        repaint();
        SwingUtilities.invokeLater(this::fitToContent);
    }

    private void layoutGraph() {
        visuals.clear();
        adjacency.clear();
        edgeIcons.clear();
        for (Edge edge : edges) {
            adjacency.computeIfAbsent(edge.source(), ignored -> new ArrayList<>()).add(edge.target());
        }

        Map<Integer, Integer> depths = new HashMap<>();
        Queue<Integer> queue = new ArrayDeque<>();
        if (nodes.stream().anyMatch(node -> node.id() == startId)) {
            depths.put(startId, 0);
            queue.add(startId);
        }
        while (!queue.isEmpty()) {
            int current = queue.remove();
            int nextDepth = depths.get(current) + 1;
            for (int next : adjacency.getOrDefault(current, List.of())) {
                if (!depths.containsKey(next)) {
                    depths.put(next, nextDepth);
                    queue.add(next);
                }
            }
        }
        int maxDepth = depths.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        for (Node node : nodes) {
            depths.putIfAbsent(node.id(), maxDepth + 1);
        }

        Font titleFont = titleFont();
        Font labelFont = labelFont();
        FontMetrics titleMetrics = getFontMetrics(titleFont);
        FontMetrics labelMetrics = getFontMetrics(labelFont);
        for (Node node : nodes) {
            List<LabelVisual> labels = new ArrayList<>();
            double maxLabelWidth = 0;
            double labelHeight = 0;
            Color textColor = UIManager.getColor("Label.foreground");
            if (textColor == null) {
                textColor = Color.BLACK;
            }
            for (LatexCell cell : node.labels()) {
                TeXIcon icon = Latex.icon(cell.tex(), 13f, textColor);
                int width;
                int height;
                if (icon != null) {
                    width = icon.getIconWidth();
                    height = icon.getIconHeight();
                } else {
                    width = labelMetrics.stringWidth(cell.fallback());
                    height = labelMetrics.getHeight();
                }
                labels.add(new LabelVisual(icon, cell.fallback(), width, height));
                maxLabelWidth = Math.max(maxLabelWidth, width);
                labelHeight += height + 3;
            }
            TeXIcon titleIcon = Latex.icon(node.title().tex(), 14f, textColor);
            int titleWidth;
            int titleHeight;
            if (titleIcon != null) {
                titleWidth = titleIcon.getIconWidth();
                titleHeight = titleIcon.getIconHeight();
            } else {
                titleWidth = titleMetrics.stringWidth(node.title().fallback());
                titleHeight = titleMetrics.getHeight();
            }
            LabelVisual title = new LabelVisual(
                    titleIcon, node.title().fallback(), titleWidth, titleHeight);
            double contentWidth = Math.max(titleWidth, maxLabelWidth);
            double width = Math.max(120, contentWidth + 24);
            double height = titleHeight + 10 + labelHeight + 16;
            visuals.put(node.id(), new NodeVisual(node, title, labels, width, height));
        }

        Color edgeTextColor = UIManager.getColor("Label.foreground");
        if (edgeTextColor == null) {
            edgeTextColor = Color.BLACK;
        }
        for (Edge edge : edges) {
            edgeIcons.put(edge, Latex.icon(edge.label().tex(), 12f, edgeTextColor));
        }

        Map<Integer, List<NodeVisual>> layers = new LinkedHashMap<>();
        for (Node node : nodes) {
            NodeVisual visual = visuals.get(node.id());
            layers.computeIfAbsent(depths.get(node.id()), ignored -> new ArrayList<>()).add(visual);
        }
        for (List<NodeVisual> layer : layers.values()) {
            layer.sort(Comparator.comparingInt(visual -> visual.node.id()));
        }

        double horizontalGap = 70;
        double verticalGap = 38;
        double margin = 40;
        double x = margin;
        double maxY = margin;
        for (List<NodeVisual> layer : layers.values()) {
            double layerWidth = layer.stream().mapToDouble(visual -> visual.width).max().orElse(120);
            double y = margin;
            for (NodeVisual visual : layer) {
                visual.bounds = new Rectangle2D.Double(x, y, visual.width, visual.height);
                y += visual.height + verticalGap;
            }
            maxY = Math.max(maxY, y);
            x += layerWidth + horizontalGap;
        }
        setContentBounds(new Rectangle2D.Double(0, 0, Math.max(margin, x), Math.max(margin, maxY)));
    }

    @Override
    protected void paintScene(Graphics2D graphics) {
        Color nodeFill = UIManager.getColor("TextArea.background");
        if (nodeFill == null) {
            nodeFill = Color.WHITE;
        }
        Color borderColor = ThemePalette.graphBorder();
        Color edgeColor = ThemePalette.graphEdge();
        Color selectedColor = UIManager.getColor("Component.accentColor");
        if (selectedColor == null) {
            selectedColor = new Color(0, 112, 192);
        }
        Color textColor = UIManager.getColor("Label.foreground");
        if (textColor == null) {
            textColor = Color.BLACK;
        }

        graphics.setFont(labelFont());
        for (Edge edge : edges) {
            NodeVisual source = visuals.get(edge.source());
            NodeVisual target = visuals.get(edge.target());
            if (source == null || target == null) {
                continue;
            }
            drawEdge(graphics, source, target, edge, edgeColor, nodeFill, textColor);
        }

        for (NodeVisual visual : visuals.values()) {
            Rectangle2D.Double bounds = visual.bounds;
            boolean selected = visual.node.id() == selectedId;
            RoundRectangle2D shape = new RoundRectangle2D.Double(
                    bounds.x, bounds.y, bounds.width, bounds.height, 14, 14);
            graphics.setColor(nodeFill);
            graphics.fill(shape);
            graphics.setStroke(new BasicStroke(selected ? 2.2f : 1.0f));
            graphics.setColor(selected ? selectedColor : borderColor);
            graphics.draw(shape);
            graphics.setStroke(new BasicStroke(1.0f));

            LabelVisual title = visual.title;
            if (title.icon != null) {
                title.icon.paintIcon(
                        this, graphics, (int) (bounds.x + 12), (int) (bounds.y + 8));
            } else {
                graphics.setFont(titleFont());
                graphics.setColor(textColor);
                FontMetrics titleMetrics = graphics.getFontMetrics();
                graphics.drawString(
                        title.fallback,
                        (float) (bounds.x + 12),
                        (float) (bounds.y + 8 + titleMetrics.getAscent()));
            }

            graphics.setFont(labelFont());
            double y = bounds.y + 8 + title.height + 4;
            for (LabelVisual label : visual.labels) {
                if (label.icon != null) {
                    label.icon.paintIcon(this, graphics, (int) (bounds.x + 12), (int) y);
                } else {
                    graphics.setColor(textColor);
                    graphics.drawString(label.fallback, (float) (bounds.x + 12), (float) (y + labelMetricsAscent(graphics)));
                }
                y += label.height + 3;
            }
        }
    }

    private int labelMetricsAscent(Graphics2D graphics) {
        return graphics.getFontMetrics().getAscent();
    }

    private void drawEdge(
            Graphics2D graphics,
            NodeVisual source,
            NodeVisual target,
            Edge edge,
            Color edgeColor,
            Color labelBackground,
            Color textColor) {
        graphics.setColor(edgeColor);
        graphics.setFont(labelFont());
        if (source == target) {
            double x = source.bounds.getCenterX();
            double y = source.bounds.y;
            graphics.drawArc((int) (x - 30), (int) (y - 34), 60, 40, 0, 180);
            drawEdgeLabel(graphics, x, y - 38, edge, labelBackground, textColor);
            return;
        }
        Point2D.Double sourceCenter = center(source.bounds);
        Point2D.Double targetCenter = center(target.bounds);
        Point2D.Double start = borderPoint(source.bounds, sourceCenter, targetCenter);
        Point2D.Double end = borderPoint(target.bounds, targetCenter, sourceCenter);
        graphics.draw(new Line2D.Double(start, end));
        drawArrowHead(graphics, start, end, edgeColor);
        double labelX = (start.x + end.x) / 2.0;
        double labelY = (start.y + end.y) / 2.0;
        drawEdgeLabel(graphics, labelX, labelY, edge, labelBackground, textColor);
    }

    private void drawArrowHead(Graphics2D graphics, Point2D start, Point2D end, Color color) {
        double angle = Math.atan2(end.getY() - start.getY(), end.getX() - start.getX());
        double arrowLength = 9;
        double arrowWidth = 5;
        double x1 = end.getX() - arrowLength * Math.cos(angle) + arrowWidth * Math.sin(angle);
        double y1 = end.getY() - arrowLength * Math.sin(angle) - arrowWidth * Math.cos(angle);
        double x2 = end.getX() - arrowLength * Math.cos(angle) - arrowWidth * Math.sin(angle);
        double y2 = end.getY() - arrowLength * Math.sin(angle) + arrowWidth * Math.cos(angle);
        java.awt.Polygon arrow = new java.awt.Polygon(
                new int[] {(int) end.getX(), (int) x1, (int) x2},
                new int[] {(int) end.getY(), (int) y1, (int) y2},
                3);
        graphics.setColor(color);
        graphics.fill(arrow);
    }

    private void drawEdgeLabel(
            Graphics2D graphics,
            double x,
            double y,
            Edge edge,
            Color background,
            Color textColor) {
        TeXIcon icon = edgeIcons.get(edge);
        if (icon != null) {
            int width = icon.getIconWidth();
            int height = icon.getIconHeight();
            graphics.setColor(background);
            graphics.fillRoundRect(
                    (int) x - width / 2 - 3,
                    (int) y - height / 2 - 2,
                    width + 6,
                    height + 4,
                    5,
                    5);
            icon.paintIcon(this, graphics, (int) x - width / 2, (int) y - height / 2);
        } else {
            FontMetrics metrics = graphics.getFontMetrics();
            String label = edge.label().fallback();
            int width = metrics.stringWidth(label);
            int height = metrics.getHeight();
            graphics.setColor(background);
            graphics.fillRoundRect(
                    (int) x - width / 2 - 3,
                    (int) y - height / 2 - 2,
                    width + 6,
                    height + 4,
                    5,
                    5);
            graphics.setColor(textColor);
            graphics.drawString(
                    label,
                    (float) x - width / 2.0f,
                    (float) (y + (metrics.getAscent() - metrics.getDescent()) / 2.0));
        }
    }

    private Font titleFont() {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        }
        return base.deriveFont(Font.BOLD, Math.max(12f, Latex.scaled(14f)));
    }

    private Font labelFont() {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        }
        return base.deriveFont(Font.PLAIN, Math.max(11f, Latex.scaled(13f)));
    }

    private Point2D.Double borderPoint(
            Rectangle2D rectangle,
            Point2D.Double center,
            Point2D.Double toward) {
        double dx = toward.x - center.x;
        double dy = toward.y - center.y;
        if (dx == 0 && dy == 0) {
            return center;
        }
        double tx = dx == 0 ? Double.POSITIVE_INFINITY : (rectangle.getWidth() / 2.0) / Math.abs(dx);
        double ty = dy == 0 ? Double.POSITIVE_INFINITY : (rectangle.getHeight() / 2.0) / Math.abs(dy);
        double t = Math.min(tx, ty);
        return new Point2D.Double(center.x + dx * t, center.y + dy * t);
    }

    private Point2D.Double center(Rectangle2D rectangle) {
        return new Point2D.Double(rectangle.getCenterX(), rectangle.getCenterY());
    }

    @Override
    protected void onClick(Point screenPoint) {
        Point2D content = toContent(screenPoint);
        for (NodeVisual visual : visuals.values()) {
            if (visual.bounds != null && visual.bounds.contains(content)) {
                selectedId = visual.node.id();
                repaint();
                selectionListener.accept(selectedId);
                return;
            }
        }
    }
}
