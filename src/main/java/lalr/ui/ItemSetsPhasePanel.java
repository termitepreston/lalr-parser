package lalr.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ItemEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;

import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.Lr0Item;
import lalr.core.analysis.Lr0State;
import lalr.core.analysis.Lr1Item;
import lalr.core.analysis.Lr1State;
import lalr.core.grammar.Symbol;
import lalr.core.grammar.Terminal;

final class ItemSetsPhasePanel extends JPanel {
    private enum ViewType {
        LR0("LR(0) kernels"),
        CLR1("CLR(1) items"),
        LALR1("LALR(1) items");

        private final String label;

        ViewType(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final String PLACEHOLDER = "placeholder";
    private static final String VIEWS = "views";
    private static final int GRAPH_ITEM_LIMIT = 4;

    private final CardLayout cards = new CardLayout();
    private final DefaultListModel<Integer> stateModel = new DefaultListModel<>();
    private final JList<Integer> stateList = new JList<>(stateModel);
    private final DfaCanvas graphCanvas = new DfaCanvas();
    private final JPanel detailPanel = new JPanel();
    private final JComboBox<ViewType> typeSelector = new JComboBox<>(ViewType.values());
    private final JCheckBox showClosure = new JCheckBox("Show closure");
    private AnalysisResult analysis;
    private ViewType viewType = ViewType.LR0;
    private int selectedState = 0;
    private boolean syncingSelection;

    ItemSetsPhasePanel() {
        setLayout(cards);
        JLabel placeholder = new JLabel("Analyze the grammar to populate this phase");
        placeholder.setHorizontalAlignment(JLabel.CENTER);
        add(placeholder, PLACEHOLDER);

        JPanel views = new JPanel(new BorderLayout());
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        toolbar.add(new JLabel("View:"));
        toolbar.add(typeSelector);
        toolbar.add(showClosure);
        views.add(toolbar, BorderLayout.NORTH);

        stateList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stateList.setCellRenderer(new StateCellRenderer());
        stateList.setFixedCellHeight(-1);
        JScrollPane stateScroll = new JScrollPane(stateList);
        stateScroll.setPreferredSize(new Dimension(290, 400));
        stateScroll.setBorder(BorderFactory.createTitledBorder("States"));

        JPanel graphPanel = new JPanel(new BorderLayout());
        JPanel graphToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton fit = new JButton("Fit");
        Icons.apply(fit, "maximize");
        fit.addActionListener(event -> graphCanvas.fitToContent());
        JButton reset = new JButton("Reset");
        Icons.apply(reset, "rotate-ccw");
        reset.addActionListener(event -> graphCanvas.resetView());
        JButton zoomIn = new JButton("Zoom In");
        Icons.apply(zoomIn, "zoom-in");
        zoomIn.addActionListener(event -> graphCanvas.zoomIn());
        JButton zoomOut = new JButton("Zoom Out");
        Icons.apply(zoomOut, "zoom-out");
        zoomOut.addActionListener(event -> graphCanvas.zoomOut());
        graphToolbar.add(fit);
        graphToolbar.add(reset);
        graphToolbar.add(zoomIn);
        graphToolbar.add(zoomOut);
        graphPanel.add(graphToolbar, BorderLayout.NORTH);
        graphPanel.add(graphCanvas, BorderLayout.CENTER);

        detailPanel.setLayout(new BoxLayout(detailPanel, BoxLayout.Y_AXIS));
        detailPanel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane detailScroll = new JScrollPane(detailPanel);
        detailScroll.setBorder(BorderFactory.createTitledBorder("Selected state"));

        JSplitPane graphDetail = new JSplitPane(JSplitPane.VERTICAL_SPLIT, graphPanel, detailScroll);
        graphDetail.setResizeWeight(0.68);
        graphDetail.setBorder(null);

        JSplitPane main = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, stateScroll, graphDetail);
        main.setResizeWeight(0.26);
        main.setBorder(null);
        views.add(main, BorderLayout.CENTER);
        add(views, VIEWS);
        cards.show(this, PLACEHOLDER);

        typeSelector.addItemListener(event -> {
            if (event.getStateChange() == ItemEvent.SELECTED) {
                viewType = (ViewType) event.getItem();
                refreshView();
            }
        });
        showClosure.addActionListener(event -> {
            stateList.repaint();
            updateDetail();
        });
        stateList.addListSelectionListener(event -> {
            if (event.getValueIsAdjusting() || syncingSelection) {
                return;
            }
            Integer selected = stateList.getSelectedValue();
            if (selected != null) {
                selectedState = selected;
                syncingSelection = true;
                graphCanvas.selectNode(selectedState);
                syncingSelection = false;
                updateDetail();
            }
        });
    }

    void clear() {
        analysis = null;
        stateModel.clear();
        graphCanvas.clearGraph();
        detailPanel.removeAll();
        detailPanel.revalidate();
        detailPanel.repaint();
        cards.show(this, PLACEHOLDER);
    }

    void showAnalysis(AnalysisResult analysis) {
        this.analysis = analysis;
        if (analysis == null) {
            clear();
            return;
        }
        cards.show(this, VIEWS);
        refreshView();
    }

    private void refreshView() {
        if (analysis == null) {
            return;
        }
        boolean closureOption = viewType != ViewType.CLR1;
        showClosure.setVisible(closureOption);
        showClosure.setEnabled(closureOption);
        stateModel.clear();
        int count = viewType == ViewType.CLR1
                ? analysis.clr().stateCount()
                : analysis.lr0().stateCount();
        for (int i = 0; i < count; i++) {
            stateModel.addElement(i);
        }
        selectedState = 0;
        stateList.setSelectedIndex(0);
        stateList.ensureIndexIsVisible(0);
        rebuildGraph();
        updateDetail();
        stateList.revalidate();
        stateList.repaint();
    }

    private void rebuildGraph() {
        List<DfaCanvas.Node> nodes = new ArrayList<>();
        List<DfaCanvas.Edge> edges = new ArrayList<>();
        if (viewType == ViewType.CLR1) {
            for (Lr1State state : analysis.clr().states()) {
                List<Lr0Item> coreKernel = state.coreItems().stream()
                        .filter(item -> item.dot() > 0 || item.production().isAugmented())
                        .toList();
                nodes.add(new DfaCanvas.Node(
                        state.id(),
                        stateNameCell(List.of(state.id())),
                        labelsForLr0(coreKernel, GRAPH_ITEM_LIMIT)));
                addEdges(state.transitions(), state.id(), edges);
            }
        } else {
            for (Lr0State state : analysis.lr0().states()) {
                List<Integer> stateIds = viewType == ViewType.LALR1
                        ? analysis.lalrMergeMap().canonicalStates(state.id())
                        : List.of(state.id());
                nodes.add(new DfaCanvas.Node(
                        state.id(),
                        stateNameCell(stateIds),
                        labelsForLr0(state.kernelItems(), GRAPH_ITEM_LIMIT)));
                addEdges(state.transitions(), state.id(), edges);
            }
        }
        graphCanvas.setGraph(nodes, edges, 0, this::selectStateFromGraph);
        graphCanvas.selectNode(selectedState);
    }

    private LatexCell stateNameCell(List<Integer> stateIds) {
        return new LatexCell(Latex.stateNameBold(stateIds), Latex.stateNamePlain(stateIds));
    }

    private void addEdges(
            Map<Symbol, ? extends Object> transitions,
            int sourceId,
            List<DfaCanvas.Edge> edges) {
        for (Map.Entry<Symbol, ? extends Object> entry : transitions.entrySet()) {
            Object target = entry.getValue();
            int targetId = target instanceof Lr0State lr0State
                    ? lr0State.id()
                    : ((Lr1State) target).id();
            edges.add(new DfaCanvas.Edge(
                    sourceId,
                    targetId,
                    new LatexCell(Latex.symbol(entry.getKey()), entry.getKey().name())));
        }
    }

    private List<LatexCell> labelsForLr0(Iterable<Lr0Item> items, int limit) {
        List<LatexCell> labels = new ArrayList<>();
        int count = 0;
        for (Lr0Item item : items) {
            if (count >= limit) {
                labels.add(new LatexCell("\\text{…}", "…"));
                break;
            }
            labels.add(new LatexCell(Latex.item(item), item.display()));
            count++;
        }
        return labels;
    }

    private void selectStateFromGraph(int stateId) {
        if (stateId == selectedState || syncingSelection) {
            return;
        }
        syncingSelection = true;
        selectedState = stateId;
        stateList.setSelectedValue(stateId, true);
        syncingSelection = false;
        graphCanvas.selectNode(stateId);
        updateDetail();
    }

    private void updateDetail() {
        detailPanel.removeAll();
        if (analysis == null) {
            detailPanel.revalidate();
            detailPanel.repaint();
            return;
        }
        List<Integer> displayIds;
        List<LatexCell> items = new ArrayList<>();
        List<TransitionDisplay> transitions = new ArrayList<>();
        String modeLabel;
        if (viewType == ViewType.LR0) {
            Lr0State state = analysis.lr0().state(selectedState);
            displayIds = List.of(selectedState);
            modeLabel = "LR(0)";
            for (Lr0Item item : state.items()) {
                items.add(new LatexCell(Latex.item(item), item.display()));
            }
            for (Map.Entry<Symbol, Lr0State> entry : state.transitions().entrySet()) {
                transitions.add(new TransitionDisplay(
                        entry.getKey(), List.of(entry.getValue().id())));
            }
        } else if (viewType == ViewType.CLR1) {
            Lr1State state = analysis.clr().state(selectedState);
            displayIds = List.of(selectedState);
            modeLabel = "CLR(1)";
            for (Lr1Item item : state.items()) {
                items.add(new LatexCell(Latex.item(item), item.display()));
            }
            for (Map.Entry<Symbol, Lr1State> entry : state.transitions().entrySet()) {
                transitions.add(new TransitionDisplay(
                        entry.getKey(), List.of(entry.getValue().id())));
            }
        } else {
            Lr0State state = analysis.lr0().state(selectedState);
            displayIds = analysis.lalrMergeMap().canonicalStates(selectedState);
            modeLabel = "LALR(1)";
            for (Lr1Item item : lalrItems(selectedState, true)) {
                items.add(new LatexCell(Latex.item(item), item.display()));
            }
            for (Map.Entry<Symbol, Lr0State> entry : state.transitions().entrySet()) {
                transitions.add(new TransitionDisplay(
                        entry.getKey(),
                        analysis.lalrMergeMap().canonicalStates(entry.getValue().id())));
            }
        }
        addDetailHeading(displayIds, modeLabel);
        detailPanel.add(Box.createVerticalStrut(6));
        LatexCell mapping = mappingCell(displayIds);
        LatexLabel mappingLabel = new LatexLabel(mapping.tex(), mapping.fallback(), 13f);
        mappingLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailPanel.add(mappingLabel);
        detailPanel.add(Box.createVerticalStrut(8));
        for (LatexCell cell : items) {
            LatexLabel label = new LatexLabel(cell.tex(), cell.fallback(), 14f);
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            detailPanel.add(label);
            detailPanel.add(Box.createVerticalStrut(3));
        }
        detailPanel.add(Box.createVerticalStrut(8));
        JLabel transitionsTitle = new JLabel("Transitions");
        Appearance.mark(transitionsTitle, Appearance.ROLE_BOLD);
        transitionsTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailPanel.add(transitionsTitle);
        if (transitions.isEmpty()) {
            JLabel none = new JLabel("none");
            none.setAlignmentX(Component.LEFT_ALIGNMENT);
            detailPanel.add(none);
        } else {
            for (TransitionDisplay transition : transitions) {
                LatexLabel label = new LatexLabel(
                        Latex.transition(
                                transition.symbol(),
                                Latex.stateName(transition.targetStateIds())),
                        "on " + transition.symbol().name() + " → "
                                + Latex.stateNamePlain(transition.targetStateIds()),
                        13f);
                label.setAlignmentX(Component.LEFT_ALIGNMENT);
                detailPanel.add(label);
            }
        }
        detailPanel.revalidate();
        detailPanel.repaint();
    }

    private void addDetailHeading(List<Integer> stateIds, String modeLabel) {
        JPanel headingPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        headingPanel.setOpaque(false);
        headingPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        LatexLabel stateLabel = new LatexLabel(
                Latex.stateNameBold(stateIds), Latex.stateNamePlain(stateIds), 16f);
        JLabel suffix = new JLabel("— complete " + modeLabel + " item set");
        Appearance.mark(suffix, Appearance.ROLE_TITLE);
        headingPanel.add(stateLabel);
        headingPanel.add(suffix);
        detailPanel.add(headingPanel);
    }

    private LatexCell mappingCell(List<Integer> stateIds) {
        String prefix;
        List<Integer> targetIds;
        if (viewType == ViewType.LR0) {
            prefix = "LALR(1) state ";
            targetIds = analysis.lalrMergeMap().canonicalStates(selectedState);
        } else if (viewType == ViewType.CLR1) {
            int lalrState = analysis.lalrMergeMap().lalrStateOf(selectedState);
            targetIds = analysis.lalrMergeMap().canonicalStates(lalrState);
            prefix = targetIds.size() > 1
                    ? "Merges into LALR(1) state "
                    : "Corresponds to LALR(1) state ";
        } else {
            targetIds = stateIds;
            prefix = targetIds.size() > 1
                    ? "Merged from CLR(1) states "
                    : "Corresponds to CLR(1) state ";
        }
        return mappingCell(prefix, targetIds);
    }

    private LatexCell mappingCell(String prefix, List<Integer> targetIds) {
        StringBuilder tex = new StringBuilder(Latex.text(prefix));
        StringBuilder plain = new StringBuilder(prefix);
        for (int i = 0; i < targetIds.size(); i++) {
            if (i > 0) {
                tex.append(",\\;");
                plain.append(", ");
            }
            tex.append(Latex.stateName(targetIds.get(i)));
            plain.append(Latex.stateNamePlain(targetIds.get(i)));
        }
        return new LatexCell(tex.toString(), plain.toString());
    }

    private List<Lr1Item> lalrItems(int stateId, boolean closure) {
        Lr0State state = analysis.lr0().state(stateId);
        Iterable<Lr0Item> source = closure ? state.items() : state.kernelItems();
        TreeSet<Lr1Item> result = new TreeSet<>();
        for (Lr0Item item : source) {
            for (Terminal lookahead : analysis.lalr().allLookaheadSet(stateId, item)) {
                result.add(new Lr1Item(item, lookahead));
            }
        }
        return new ArrayList<>(result);
    }

    private final class StateCellRenderer extends JPanel implements ListCellRenderer<Integer> {
        StateCellRenderer() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends Integer> list,
                Integer value,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {
            removeAll();
            setBackground(isSelected ? list.getSelectionBackground() : list.getBackground());
            Color foreground = isSelected ? list.getSelectionForeground() : list.getForeground();
            List<Integer> displayIds = List.of(value);
            if (analysis != null && viewType == ViewType.LALR1) {
                displayIds = analysis.lalrMergeMap().canonicalStates(value);
            }
            LatexLabel heading = new LatexLabel(
                    Latex.stateNameBold(displayIds), Latex.stateNamePlain(displayIds), 14f);
            heading.setForeground(foreground);
            heading.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(heading);
            if (analysis != null) {
                if (viewType == ViewType.CLR1) {
                    int lalrState = analysis.lalrMergeMap().lalrStateOf(value);
                    List<Integer> lalrIds = analysis.lalrMergeMap().canonicalStates(lalrState);
                    if (lalrIds.size() > 1) {
                        LatexCell mapping = mappingCell(
                                "Merges into LALR(1) state ", lalrIds);
                        LatexLabel mappingLabel = new LatexLabel(
                                mapping.tex(), mapping.fallback(), 12f);
                        mappingLabel.setForeground(foreground);
                        mappingLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                        add(mappingLabel);
                        add(Box.createVerticalStrut(2));
                    }
                }
                List<LatexCell> cells = new ArrayList<>();
                List<String> transitionSymbols = new ArrayList<>();
                if (viewType == ViewType.LR0) {
                    Lr0State state = analysis.lr0().state(value);
                    Iterable<Lr0Item> items = showClosure.isSelected()
                            ? state.items()
                            : state.kernelItems();
                    for (Lr0Item item : items) {
                        cells.add(new LatexCell(Latex.item(item), item.display()));
                    }
                } else if (viewType == ViewType.CLR1) {
                    Lr1State state = analysis.clr().state(value);
                    for (Lr1Item item : state.items()) {
                        cells.add(new LatexCell(Latex.item(item), item.display()));
                    }
                } else {
                    for (Lr1Item item : lalrItems(value, showClosure.isSelected())) {
                        cells.add(new LatexCell(Latex.item(item), item.display()));
                    }
                }
                if (viewType == ViewType.LR0) {
                    for (Symbol symbol : analysis.lr0().state(value).transitions().keySet()) {
                        transitionSymbols.add(symbol.name());
                    }
                } else if (viewType == ViewType.CLR1) {
                    for (Symbol symbol : analysis.clr().state(value).transitions().keySet()) {
                        transitionSymbols.add(symbol.name());
                    }
                } else {
                    for (Symbol symbol : analysis.lr0().state(value).transitions().keySet()) {
                        transitionSymbols.add(symbol.name());
                    }
                }
                for (LatexCell cell : cells) {
                    LatexLabel label = new LatexLabel(cell.tex(), cell.fallback(), 13f);
                    label.setForeground(foreground);
                    label.setAlignmentX(Component.LEFT_ALIGNMENT);
                    add(label);
                    add(Box.createVerticalStrut(2));
                }
                add(Box.createVerticalStrut(2));
                JLabel transitions = new JLabel(transitionSymbols.isEmpty()
                        ? "no transitions"
                        : "→ " + String.join(", ", transitionSymbols));
                transitions.setAlignmentX(Component.LEFT_ALIGNMENT);
                transitions.setForeground(foreground);
                add(transitions);
            }
            return this;
        }
    }

    private record TransitionDisplay(Symbol symbol, List<Integer> targetStateIds) {
    }
}
