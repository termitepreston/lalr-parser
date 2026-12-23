package lalr.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;

import lalr.core.parse.ParseTree;

final class ParseTreePhasePanel extends JPanel {
    private static final String PLACEHOLDER = "placeholder";
    private static final String VIEWS = "views";

    private final CardLayout cards = new CardLayout();
    private final TreeCanvas canvas = new TreeCanvas();
    private final JTextArea outline = new JTextArea();

    ParseTreePhasePanel() {
        setLayout(cards);
        JLabel placeholder = new JLabel("Run a successful parse to build the parse tree");
        placeholder.setHorizontalAlignment(JLabel.CENTER);
        add(placeholder, PLACEHOLDER);

        JPanel treeView = new JPanel(new BorderLayout());
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton fit = new JButton("Fit");
        Icons.apply(fit, "maximize");
        fit.addActionListener(event -> canvas.fitToContent());
        JButton reset = new JButton("Reset");
        Icons.apply(reset, "rotate-ccw");
        reset.addActionListener(event -> canvas.resetView());
        JButton zoomIn = new JButton("Zoom In");
        Icons.apply(zoomIn, "zoom-in");
        zoomIn.addActionListener(event -> canvas.zoomIn());
        JButton zoomOut = new JButton("Zoom Out");
        Icons.apply(zoomOut, "zoom-out");
        zoomOut.addActionListener(event -> canvas.zoomOut());
        toolbar.add(fit);
        toolbar.add(reset);
        toolbar.add(zoomIn);
        toolbar.add(zoomOut);
        treeView.add(toolbar, BorderLayout.NORTH);
        treeView.add(canvas, BorderLayout.CENTER);

        outline.setEditable(false);
        Appearance.mark(outline, Appearance.ROLE_MONO);
        JScrollPane outlineScroll = new JScrollPane(outline);

        JTabbedPane views = new JTabbedPane();
        views.addTab("Graphical tree", Icons.icon("network", 16), treeView);
        views.addTab("Outline", Icons.icon("list-tree", 16), outlineScroll);
        add(views, VIEWS);
        cards.show(this, PLACEHOLDER);
    }

    void clear() {
        canvas.clear();
        outline.setText("");
        cards.show(this, PLACEHOLDER);
    }

    void setTree(ParseTree tree) {
        if (tree == null) {
            clear();
            return;
        }
        canvas.setTree(tree);
        outline.setText(outline(tree));
        outline.setCaretPosition(0);
        cards.show(this, VIEWS);
    }

    private String outline(ParseTree tree) {
        StringBuilder builder = new StringBuilder();
        outline(tree, 0, builder);
        return builder.toString();
    }

    private void outline(ParseTree tree, int depth, StringBuilder builder) {
        builder.append("  ".repeat(depth));
        if (tree instanceof ParseTree.Internal internal) {
            builder.append(internal.symbol().name())
                    .append(" (").append(internal.productionNumber()).append(")\n");
            for (ParseTree child : internal.children()) {
                outline(child, depth + 1, builder);
            }
        } else if (tree instanceof ParseTree.Token token) {
            builder.append(token.text()).append('\n');
        } else {
            builder.append("ε\n");
        }
    }
}
