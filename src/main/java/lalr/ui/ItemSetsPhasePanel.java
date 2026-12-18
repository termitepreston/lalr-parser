package lalr.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ItemEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

final class ItemSetsPhasePanel extends JPanel {
    private enum ViewType {
        LR0("LR(0) kernels"),
        CLR1("CLR(1) items");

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
        stateList.setSelectionBackground(new java.awt.Color(207, 226, 247));
        stateList.setSelectionForeground(javax.swing.UIManager.getColor("List.foreground"));
        stateList.setFixedCellHeight(-1);
        JScrollPane stateScroll = new JScrollPane(stateList);
        stateScroll.setPreferredSize(new Dimension(290, 400));
        stateScroll.setBorder(BorderFactory.createTitledBorder("States"));

        JPanel graphPanel = new JPanel(new BorderLayout());
        JPanel graphToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton fit = new JButton("Fit");
        fit.addActionListener(event -> graphCanvas.fitToContent());
        JButton reset = new JButton("Reset");
        reset.addActionListener(event -> graphCanvas.resetView());
        JButton zoomIn = new JButton("Zoom In");
        zoomIn.addActionListener(event -> graphCanvas.zoomIn());
        JButton zoomOut = new JButton("Zoom Out");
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
        showClosure.setVisible(viewType == ViewType.LR0);
        showClosure.setEnabled(viewType == ViewType.LR0);
        stateModel.clear();
        int count = viewType == ViewType.LR0
                ? analysis.lr0().stateCount()
                : analysis.clr().stateCount();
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
        if (viewType == ViewType.LR0) {
            for (Lr0State state : analysis.lr0().states()) {
                nodes.add(new DfaCanvas.Node(
                        state.id(),
                        "State " + state.id(),
                        labelsForLr0(state.kernelItems(), GRAPH_ITEM_LIMIT)));
                addEdges(state.transitions(), state.id(), edges);
            }
        } else {
            for (Lr1State state : analysis.clr().states()) {
                List<Lr0Item> coreKernel = state.coreItems().stream()
                        .filter(item -> item.dot() > 0 || item.production().isAugmented())
                        .toList();
                nodes.add(new DfaCanvas.Node(
                        state.id(),
                        "State " + state.id(),
                        labelsForLr0(coreKernel, GRAPH_ITEM_LIMIT)));
                addEdges(state.transitions(), state.id(), edges);
            }
        }
        graphCanvas.setGraph(nodes, edges, 0, this::selectStateFromGraph);
        graphCanvas.selectNode(selectedState);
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
                labels.add(new LatexCell("\\ldots", "…"));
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
        JLabel title;
        List<LatexCell> items = new ArrayList<>();
        List<TransitionDisplay> transitions = new ArrayList<>();
        if (viewType == ViewType.LR0) {
            Lr0State state = analysis.lr0().state(selectedState);
            title = new JLabel("State " + selectedState + " — complete LR(0) item set");
            for (Lr0Item item : state.items()) {
                items.add(new LatexCell(Latex.item(item), item.display()));
            }
            for (Map.Entry<Symbol, Lr0State> entry : state.transitions().entrySet()) {
                transitions.add(new TransitionDisplay(entry.getKey(), entry.getValue().id()));
            }
        } else {
            Lr1State state = analysis.clr().state(selectedState);
            title = new JLabel("State " + selectedState + " — complete CLR(1) item set");
            for (Lr1Item item : state.items()) {
                items.add(new LatexCell(Latex.item(item), item.display()));
            }
            for (Map.Entry<Symbol, Lr1State> entry : state.transitions().entrySet()) {
                transitions.add(new TransitionDisplay(entry.getKey(), entry.getValue().id()));
            }
        }
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailPanel.add(title);
        detailPanel.add(Box.createVerticalStrut(6));
        for (LatexCell cell : items) {
            LatexLabel label = new LatexLabel(cell.tex(), cell.fallback(), 14f);
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            detailPanel.add(label);
            detailPanel.add(Box.createVerticalStrut(3));
        }
        detailPanel.add(Box.createVerticalStrut(8));
        JLabel transitionsTitle = new JLabel("Transitions");
        transitionsTitle.setFont(transitionsTitle.getFont().deriveFont(Font.BOLD));
        transitionsTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        detailPanel.add(transitionsTitle);
        if (transitions.isEmpty()) {
            JLabel none = new JLabel("none");
            none.setAlignmentX(Component.LEFT_ALIGNMENT);
            detailPanel.add(none);
        } else {
            for (TransitionDisplay transition : transitions) {
                LatexLabel label = new LatexLabel(
                        Latex.transition(transition.symbol(), transition.targetState()),
                        "on " + transition.symbol().name() + " → state " + transition.targetState(),
                        13f);
                label.setAlignmentX(Component.LEFT_ALIGNMENT);
                detailPanel.add(label);
            }
        }
        detailPanel.revalidate();
        detailPanel.repaint();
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
            JLabel heading = new JLabel("State " + value);
            heading.setFont(heading.getFont().deriveFont(Font.BOLD));
            heading.setForeground(isSelected ? list.getSelectionForeground() : list.getForeground());
            heading.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(heading);
            if (analysis != null) {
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
                } else {
                    Lr1State state = analysis.clr().state(value);
                    for (Lr1Item item : state.items()) {
                        cells.add(new LatexCell(Latex.item(item), item.display()));
                    }
                }
                if (viewType == ViewType.LR0) {
                    for (Symbol symbol : analysis.lr0().state(value).transitions().keySet()) {
                        transitionSymbols.add(symbol.name());
                    }
                } else {
                    for (Symbol symbol : analysis.clr().state(value).transitions().keySet()) {
                        transitionSymbols.add(symbol.name());
                    }
                }
                for (LatexCell cell : cells) {
                    LatexLabel label = new LatexLabel(cell.tex(), cell.fallback(), 13f);
                    label.setAlignmentX(Component.LEFT_ALIGNMENT);
                    add(label);
                    add(Box.createVerticalStrut(2));
                }
                add(Box.createVerticalStrut(2));
                JLabel transitions = new JLabel(transitionSymbols.isEmpty()
                        ? "no transitions"
                        : "→ " + String.join(", ", transitionSymbols));
                transitions.setAlignmentX(Component.LEFT_ALIGNMENT);
                transitions.setForeground(isSelected
                        ? list.getSelectionForeground()
                        : javax.swing.UIManager.getColor("Label.disabledForeground"));
                add(transitions);
            }
            return this;
        }
    }

    private record TransitionDisplay(Symbol symbol, int targetState) {
    }
}
