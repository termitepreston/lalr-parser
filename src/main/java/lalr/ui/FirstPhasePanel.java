package lalr.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.FirstFollow;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.SymbolOrder;
import lalr.core.grammar.Terminal;

final class FirstPhasePanel extends JPanel {
    private final JPanel rows = new JPanel();

    FirstPhasePanel() {
        setLayout(new BorderLayout());
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane scrollPane = new JScrollPane(rows);
        scrollPane.setBorder(null);
        add(scrollPane, BorderLayout.CENTER);
        clear();
    }

    void clear() {
        rows.removeAll();
        JLabel placeholder = new JLabel("Analyze the grammar to populate this phase");
        placeholder.setAlignmentX(Component.LEFT_ALIGNMENT);
        rows.add(placeholder);
        rows.revalidate();
        rows.repaint();
    }

    void showAnalysis(AnalysisResult analysis) {
        if (analysis == null) {
            clear();
            return;
        }
        rows.removeAll();
        JLabel title = new JLabel("FIRST sets");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        rows.add(title);
        rows.add(Box.createVerticalStrut(8));
        FirstFollow firstFollow = analysis.firstFollow();
        for (Map.Entry<Nonterminal, Set<Terminal>> entry : firstFollow.firstSets().entrySet()) {
            Nonterminal nonterminal = entry.getKey();
            boolean nullable = firstFollow.isNullable(nonterminal);
            LatexLabel label = new LatexLabel(
                    Latex.firstSetLine("FIRST", nonterminal, entry.getValue(), nullable),
                    firstSetFallback(nonterminal, entry.getValue(), nullable));
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            rows.add(label);
            rows.add(Box.createVerticalStrut(5));
        }
        rows.revalidate();
        rows.repaint();
    }

    private String firstSetFallback(Nonterminal nonterminal, Set<Terminal> terminals, boolean nullable) {
        List<String> names = new ArrayList<>(terminals.stream()
                .sorted(SymbolOrder.lookaheadComparator())
                .map(Terminal::name)
                .collect(Collectors.toList()));
        if (nullable) {
            names.add("ε");
        }
        return "FIRST(" + nonterminal.name() + ") = { " + String.join(", ", names) + " }";
    }
}

