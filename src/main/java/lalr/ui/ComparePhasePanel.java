package lalr.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Font;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.ParsingMode;
import lalr.core.analysis.TableStats;

final class ComparePhasePanel extends JPanel {
    private static final String PLACEHOLDER = "placeholder";
    private static final String TABLE = "table";

    private final CardLayout cards = new CardLayout();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"Metric", "SLR(1)", "LALR(1)", "CLR(1)"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    ComparePhasePanel() {
        setLayout(cards);
        JLabel placeholder = new JLabel("Analyze the grammar to populate this phase");
        placeholder.setHorizontalAlignment(JLabel.CENTER);
        add(placeholder, PLACEHOLDER);

        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFillsViewportHeight(true);
        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, TABLE);
        cards.show(this, PLACEHOLDER);
    }

    void clear() {
        model.setRowCount(0);
        cards.show(this, PLACEHOLDER);
    }

    void showAnalysis(AnalysisResult analysis) {
        if (analysis == null) {
            clear();
            return;
        }
        TableStats slr = analysis.table(ParsingMode.SLR).stats();
        TableStats lalr = analysis.table(ParsingMode.LALR).stats();
        TableStats clr = analysis.table(ParsingMode.CLR).stats();
        model.setRowCount(0);
        model.addRow(new Object[] {"States", slr.stateCount(), lalr.stateCount(), clr.stateCount()});
        model.addRow(new Object[] {
                "Shift/reduce conflict cells",
                slr.shiftReduceConflictCells(),
                lalr.shiftReduceConflictCells(),
                clr.shiftReduceConflictCells()});
        model.addRow(new Object[] {
                "Reduce/reduce conflict cells",
                slr.reduceReduceConflictCells(),
                lalr.reduceReduceConflictCells(),
                clr.reduceReduceConflictCells()});
        model.addRow(new Object[] {
                "Total distinct conflict cells",
                slr.totalConflictCells(),
                lalr.totalConflictCells(),
                clr.totalConflictCells()});
        cards.show(this, TABLE);
    }
}
