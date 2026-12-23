package lalr.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import lalr.core.analysis.ActionCell;
import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.ParsingMode;
import lalr.core.analysis.ParsingTable;
import lalr.core.analysis.ParserAction;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Terminal;

final class TablesPhasePanel extends JPanel {
    private static final String PLACEHOLDER = "placeholder";
    private static final String CONTENT = "content";

    private final CardLayout cards = new CardLayout();
    private final JComboBox<ParsingMode> modeSelector = new JComboBox<>(ParsingMode.values());
    private final JTable table = new JTable();
    private final JTextArea conflictArea = new JTextArea(8, 40);
    private final JPanel followRows = new JPanel();
    private final JScrollPane followScroll;
    private final JSplitPane detailSplit;
    private final JLabel status = new JLabel();
    private AnalysisResult analysis;

    TablesPhasePanel() {
        setLayout(cards);
        JLabel placeholder = new JLabel("Analyze the grammar to populate this phase");
        placeholder.setHorizontalAlignment(JLabel.CENTER);
        add(placeholder, PLACEHOLDER);

        JPanel content = new JPanel(new BorderLayout());
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        toolbar.add(new JLabel("Mode:"));
        toolbar.add(modeSelector);
        toolbar.add(status);
        content.add(toolbar, BorderLayout.NORTH);

        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setRowHeight(24);
        table.setDefaultRenderer(Object.class, new ConflictCellRenderer());
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createTitledBorder("ACTION / GOTO"));

        conflictArea.setEditable(false);
        Appearance.mark(conflictArea, Appearance.ROLE_MONO_SMALL);
        conflictArea.setLineWrap(true);
        conflictArea.setWrapStyleWord(true);
        JScrollPane conflictScroll = new JScrollPane(conflictArea);
        conflictScroll.setBorder(BorderFactory.createTitledBorder("Conflict details"));

        followRows.setLayout(new BoxLayout(followRows, BoxLayout.Y_AXIS));
        followRows.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        followScroll = new JScrollPane(followRows);
        followScroll.setBorder(BorderFactory.createTitledBorder("FOLLOW sets (SLR(1))"));

        detailSplit = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT, conflictScroll, followScroll);
        detailSplit.setResizeWeight(0.63);
        detailSplit.setBorder(null);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tableScroll, detailSplit);
        split.setResizeWeight(0.58);
        split.setBorder(null);
        content.add(split, BorderLayout.CENTER);
        add(content, CONTENT);

        modeSelector.setSelectedItem(ParsingMode.LALR);
        modeSelector.addActionListener(event -> refresh());
    }

    void clear() {
        analysis = null;
        table.setModel(new DefaultTableModel());
        conflictArea.setText("");
        followRows.removeAll();
        cards.show(this, PLACEHOLDER);
    }

    void showAnalysis(AnalysisResult analysis) {
        this.analysis = analysis;
        if (analysis == null) {
            clear();
            return;
        }
        cards.show(this, CONTENT);
        refresh();
    }

    void refreshAppearance() {
        status.setForeground(ThemePalette.error());
        table.repaint();
        repaint();
    }

    private void refresh() {
        if (analysis == null) {
            return;
        }
        ParsingMode mode = (ParsingMode) modeSelector.getSelectedItem();
        if (mode == null) {
            mode = ParsingMode.LALR;
        }
        ParsingTable parsingTable = analysis.table(mode);
        List<Terminal> actionColumns = parsingTable.terminalColumns();
        List<Nonterminal> gotoColumns = parsingTable.gotoColumns();
        List<String> columns = new ArrayList<>();
        columns.add("State");
        for (Terminal terminal : actionColumns) {
            columns.add(terminal.name());
        }
        for (Nonterminal nonterminal : gotoColumns) {
            columns.add(nonterminal.name());
        }
        DefaultTableModel model = new DefaultTableModel(
                columns.toArray(new Object[0]), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (int state = 0; state < parsingTable.stateCount(); state++) {
            List<Object> row = new ArrayList<>();
            row.add(state);
            for (Terminal terminal : actionColumns) {
                List<ParserAction> actions = parsingTable.actionsFor(state, terminal);
                row.add(actions.isEmpty()
                        ? ""
                        : String.join(", ", actions.stream().map(ParserAction::simple).toList()));
            }
            for (Nonterminal nonterminal : gotoColumns) {
                Integer target = parsingTable.gotoFor(state, nonterminal);
                row.add(target == null ? "" : target);
            }
            model.addRow(row.toArray());
        }
        table.setModel(model);
        table.getColumnModel().getColumn(0).setPreferredWidth(55);
        for (int i = 1; i < columns.size(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(62);
        }
        table.setDefaultRenderer(Object.class, new ConflictCellRenderer());

        conflictArea.setText(conflictText(parsingTable));
        conflictArea.setCaretPosition(0);
        status.setText(parsingTable.isParseable() ? "" : "This mode is blocked.");
        status.setForeground(ThemePalette.error());

        followRows.removeAll();
        followScroll.setVisible(mode == ParsingMode.SLR);
        if (mode == ParsingMode.SLR) {
            JLabel title = new JLabel("SLR(1) uses FOLLOW sets for reductions");
            title.setAlignmentX(Component.LEFT_ALIGNMENT);
            followRows.add(title);
            followRows.add(Box.createVerticalStrut(6));
            for (Nonterminal nonterminal : analysis.grammar().originalNonterminals()) {
                Set<Terminal> follow = analysis.firstFollow().follow(nonterminal);
                LatexLabel label = new LatexLabel(
                        Latex.followSetLine(nonterminal, follow),
                        followFallback(nonterminal, follow));
                label.setAlignmentX(Component.LEFT_ALIGNMENT);
                followRows.add(label);
                followRows.add(Box.createVerticalStrut(4));
            }
            SwingUtilities.invokeLater(() -> detailSplit.setDividerLocation(0.63));
        } else {
            SwingUtilities.invokeLater(() -> detailSplit.setDividerLocation(1.0));
        }
        followRows.revalidate();
        followRows.repaint();
    }

    private String conflictText(ParsingTable parsingTable) {
        if (parsingTable.conflicts().isEmpty()) {
            return "No shift/reduce or reduce/reduce conflicts.";
        }
        StringBuilder builder = new StringBuilder();
        for (lalr.core.analysis.Conflict conflict : parsingTable.conflicts()) {
            builder.append("State ").append(conflict.state())
                    .append(", lookahead ").append(conflict.lookahead().name())
                    .append(": ")
                    .append(conflict.actions().stream().map(ParserAction::simple).toList())
                    .append(" (").append(conflict.type().label()).append(")\n");
        }
        return builder.toString();
    }

    private String followFallback(Nonterminal nonterminal, Set<Terminal> follow) {
        List<String> names = follow.stream()
                .sorted(lalr.core.grammar.SymbolOrder.lookaheadComparator())
                .map(Terminal::name)
                .toList();
        return "FOLLOW(" + nonterminal.name() + ") = { " + String.join(", ", names) + " }";
    }

    private final class ConflictCellRenderer extends DefaultTableCellRenderer {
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
            ParsingMode mode = (ParsingMode) modeSelector.getSelectedItem();
            if (!isSelected && analysis != null && mode != null && column >= 1) {
                ParsingTable parsingTable = analysis.table(mode);
                if (column <= parsingTable.terminalColumns().size()) {
                    Terminal terminal = parsingTable.terminalColumns().get(column - 1);
                    boolean conflict = parsingTable.conflictCells()
                            .contains(new ActionCell(row, terminal));
                    label.setBackground(conflict
                            ? ThemePalette.conflictBackground()
                            : table.getBackground());
                    label.setToolTipText(conflict ? "Conflict cell" : null);
                } else {
                    label.setBackground(table.getBackground());
                    label.setToolTipText(null);
                }
            }
            return label;
        }
    }
}
