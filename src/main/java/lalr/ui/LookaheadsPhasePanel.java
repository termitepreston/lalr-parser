package lalr.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.LalrLookaheads;
import lalr.core.analysis.Lr0Item;
import lalr.core.analysis.Lr0State;
import lalr.core.analysis.PropagationEdge;
import lalr.core.analysis.StateItem;
import lalr.core.grammar.SymbolOrder;
import lalr.core.grammar.Terminal;

final class LookaheadsPhasePanel extends JPanel {
    private final JPanel content = new JPanel(new BorderLayout());
    private final DefaultTableModel propagationModel = new DefaultTableModel(
            new Object[] {
                    "Source state", "Source item", "Symbol", "Target state",
                    "Target item", "Spontaneous lookaheads", "Propagates #"},
            0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultTableModel finalModel = new DefaultTableModel(
            new Object[] {"State", "Kernel item", "Final lookahead set"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable propagationTable = new JTable(propagationModel);
    private final JTable finalTable = new JTable(finalModel);
    private final JCheckBox showClosure = new JCheckBox("Show closure items");
    private final JLabel placeholder = new JLabel("Analyze the grammar to populate this phase");
    private final JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
    private AnalysisResult analysis;

    LookaheadsPhasePanel() {
        setLayout(new BorderLayout());
        placeholder.setHorizontalAlignment(JLabel.CENTER);
        add(placeholder, BorderLayout.CENTER);

        content.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        content.add(legend, BorderLayout.NORTH);

        configureTable(propagationTable);
        configureTable(finalTable);
        JScrollPane propagationScroll = new JScrollPane(propagationTable);
        propagationScroll.setBorder(BorderFactory.createTitledBorder("Propagation edges"));

        JPanel finalPanel = new JPanel(new BorderLayout());
        JPanel finalHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        JLabel finalTitle = new JLabel("Final lookahead sets");
        finalTitle.setFont(finalTitle.getFont().deriveFont(Font.BOLD));
        finalHeader.add(finalTitle);
        finalHeader.add(showClosure);
        finalPanel.add(finalHeader, BorderLayout.NORTH);
        JScrollPane finalScroll = new JScrollPane(finalTable);
        finalScroll.setBorder(BorderFactory.createTitledBorder("Final lookahead table"));
        finalPanel.add(finalScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, propagationScroll, finalPanel);
        split.setResizeWeight(0.5);
        split.setBorder(null);
        content.add(split, BorderLayout.CENTER);

        showClosure.addActionListener(event -> refreshFinalTable());
    }

    private void configureTable(JTable table) {
        table.setRowHeight(26);
        table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class, new LatexTableCellRenderer(14f));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
    }

    void clear() {
        analysis = null;
        propagationModel.setRowCount(0);
        finalModel.setRowCount(0);
        removeAll();
        add(placeholder, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    void showAnalysis(AnalysisResult analysis) {
        this.analysis = analysis;
        if (analysis == null) {
            clear();
            return;
        }
        removeAll();
        add(content, BorderLayout.CENTER);
        legend.removeAll();
        Lr0Item seedItem = new Lr0Item(analysis.grammar().production(0), 0);
        legend.add(new JLabel("Seed:"));
        legend.add(new LatexLabel(Latex.item(seedItem), seedItem.display(), 13f));
        legend.add(new JLabel("is seeded with $; # propagates the source set."));
        legend.revalidate();
        legend.repaint();
        rebuildPropagationTable();
        refreshFinalTable();
        revalidate();
        repaint();
    }

    private void rebuildPropagationTable() {
        propagationModel.setRowCount(0);
        LalrLookaheads lalr = analysis.lalr();
        for (PropagationEdge edge : lalr.propagationEdges()) {
            propagationModel.addRow(new Object[] {
                    edge.source().stateId(),
                    new LatexCell(Latex.item(edge.source().item()), edge.source().item().display()),
                    new LatexCell(Latex.symbol(edge.symbol()), edge.symbol().name()),
                    edge.target().stateId(),
                    new LatexCell(Latex.item(edge.target().item()), edge.target().item().display()),
                    new LatexCell(
                            Latex.lookaheadSet(edge.spontaneousLookaheads()),
                            terminalSetText(edge.spontaneousLookaheads())),
                    edge.propagates() ? "#" : ""
            });
        }
        propagationTable.getColumnModel().getColumn(0).setPreferredWidth(85);
        propagationTable.getColumnModel().getColumn(1).setPreferredWidth(230);
        propagationTable.getColumnModel().getColumn(2).setPreferredWidth(70);
        propagationTable.getColumnModel().getColumn(3).setPreferredWidth(85);
        propagationTable.getColumnModel().getColumn(4).setPreferredWidth(230);
        propagationTable.getColumnModel().getColumn(5).setPreferredWidth(180);
        propagationTable.getColumnModel().getColumn(6).setPreferredWidth(85);
    }

    private void refreshFinalTable() {
        finalModel.setRowCount(0);
        if (analysis == null) {
            return;
        }
        LalrLookaheads lalr = analysis.lalr();
        for (Lr0State state : analysis.lr0().states()) {
            if (showClosure.isSelected()) {
                for (Map.Entry<Lr0Item, Set<Terminal>> entry
                        : lalr.allLookaheads().getOrDefault(state.id(), Map.of()).entrySet()) {
                    addFinalRow(state.id(), entry.getKey(), entry.getValue());
                }
            } else {
                for (Lr0Item item : state.kernelItems()) {
                    addFinalRow(state.id(), item, lalr.kernelLookaheadSet(state.id(), item));
                }
            }
        }
        finalTable.getColumnModel().getColumn(0).setPreferredWidth(60);
        finalTable.getColumnModel().getColumn(1).setPreferredWidth(260);
        finalTable.getColumnModel().getColumn(2).setPreferredWidth(200);
    }

    private void addFinalRow(int stateId, Lr0Item item, Set<Terminal> lookaheads) {
        finalModel.addRow(new Object[] {
                stateId,
                new LatexCell(Latex.item(item), item.display()),
                new LatexCell(Latex.lookaheadSet(lookaheads), terminalSetText(lookaheads))
        });
    }

    private String terminalSetText(Set<Terminal> terminals) {
        List<Terminal> sorted = new ArrayList<>(terminals);
        sorted.sort(SymbolOrder.lookaheadComparator());
        List<String> names = sorted.stream().map(Terminal::name).toList();
        return names.isEmpty() ? "∅" : "{ " + String.join(", ", names) + " }";
    }
}
