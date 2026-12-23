package lalr.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JProgressBar;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.Conflict;
import lalr.core.analysis.ParsingMode;
import lalr.core.analysis.ParsingTable;
import lalr.core.analysis.ParserAction;
import lalr.core.grammar.Grammar;
import lalr.core.grammar.Production;
import lalr.core.grammar.Symbol;
import lalr.core.grammar.Terminal;
import lalr.core.parse.ParseResult;
import lalr.core.parse.ParseStatus;
import lalr.core.parse.TraceRow;

final class ParsePhasePanel extends JPanel {
    private enum Tone {
        NORMAL,
        SUCCESS,
        ERROR,
        WARNING
    }

    private final AnalysisPanel owner;
    private final JTextArea inputEditor = new JTextArea(6, 60);
    private final JComboBox<ParsingMode> modeSelector = new JComboBox<>(
            new ParsingMode[] {ParsingMode.LALR, ParsingMode.CLR, ParsingMode.SLR});
    private final JButton simulateButton = new JButton("Simulate");
    private final JLabel availabilityLabel = new JLabel();
    private final JPanel samplePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
    private final JComboBox<SampleCatalog.SampleCase> caseSelector = new JComboBox<>();
    private final JButton loadCaseButton = new JButton("Load");
    private final DefaultTableModel traceModel = new DefaultTableModel(
            new Object[] {"Step", "Stack", "Input", "Action"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable traceTable = new JTable(traceModel);
    private final JTextArea configArea = new JTextArea(8, 34);
    private final LatexLabel configAction = new LatexLabel("", "", 14f);
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton firstButton = new JButton("First");
    private final JButton previousButton = new JButton("Previous");
    private final JButton playButton = new JButton("Play");
    private final JButton nextButton = new JButton("Next");
    private final JButton lastButton = new JButton("Last");
    private final JButton treeButton = new JButton("View parse tree");
    private final JSlider speedSlider = new JSlider(1, 5, 3);
    private final JProgressBar traceProgress = new JProgressBar(0, 1);
    private final JPanel traceProgressRow = new JPanel(new BorderLayout());

    private List<TraceRow> trace = List.of();
    private ParseResult parseResult;
    private Grammar grammar;
    private int currentStep = -1;
    private Timer playTimer;
    private boolean suppressInputEvents;
    private boolean selectingRow;
    private Tone statusTone = Tone.NORMAL;

    ParsePhasePanel(AnalysisPanel owner) {
        this.owner = owner;
        setLayout(new BorderLayout());

        Appearance.mark(inputEditor, Appearance.ROLE_MONO);
        inputEditor.setLineWrap(true);
        inputEditor.setWrapStyleWord(false);
        inputEditor.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                inputChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                inputChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                inputChanged();
            }
        });
        UndoSupport.install(inputEditor);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JPanel fileRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        JButton openButton = new JButton("Open Input…");
        Icons.apply(openButton, "folder-open");
        openButton.addActionListener(event -> owner.frame().openInputFor(owner));
        JButton saveButton = new JButton("Save Input");
        Icons.apply(saveButton, "save");
        saveButton.addActionListener(event -> owner.frame().saveInput(owner, false));
        JButton saveAsButton = new JButton("Save Input As…");
        Icons.apply(saveAsButton, "save-all");
        saveAsButton.addActionListener(event -> owner.frame().saveInput(owner, true));
        fileRow.add(openButton);
        fileRow.add(saveButton);
        fileRow.add(saveAsButton);
        fileRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(fileRow);

        samplePanel.add(new JLabel("Sample input:"));
        samplePanel.add(caseSelector);
        samplePanel.add(loadCaseButton);
        samplePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        samplePanel.setVisible(false);
        header.add(samplePanel);

        JPanel modeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        modeRow.add(new JLabel("Mode:"));
        modeRow.add(modeSelector);
        modeRow.add(simulateButton);
        modeRow.add(availabilityLabel);
        modeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(modeRow);

        loadCaseButton.addActionListener(event -> {
            SampleCatalog.SampleCase selected = (SampleCatalog.SampleCase) caseSelector.getSelectedItem();
            if (selected != null) {
                owner.loadSampleCase(selected);
            }
        });
        simulateButton.addActionListener(event -> owner.simulate());
        modeSelector.addActionListener(event -> owner.modeChanged());
        treeButton.addActionListener(event -> owner.viewParseTree());

        JScrollPane inputScroll = new JScrollPane(inputEditor);
        inputScroll.setBorder(javax.swing.BorderFactory.createTitledBorder("Input string"));

        traceTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        traceTable.setRowHeight(24);
        traceTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        Appearance.mark(traceTable, Appearance.ROLE_MONO);
        traceTable.getSelectionModel().addListSelectionListener(event -> {
            if (selectingRow || currentStep < 0 || trace.isEmpty() || event.getValueIsAdjusting()) {
                return;
            }
            int selected = traceTable.getSelectedRow();
            if (selected >= 0 && selected != currentStep) {
                stopPlayback();
                setCurrentStep(selected);
            }
        });
        traceTable.setToolTipText(
                "Home/End: first/last; Left/Right: previous/next; Space: play/pause; "
                        + "Ctrl+Up/Down: speed");
        JScrollPane traceScroll = new JScrollPane(traceTable);
        traceScroll.setBorder(javax.swing.BorderFactory.createTitledBorder("Trace"));

        configArea.setEditable(false);
        Appearance.mark(configArea, Appearance.ROLE_MONO_SMALL);
        JScrollPane configScroll = new JScrollPane(configArea);
        JPanel configActionPanel = new JPanel(new BorderLayout(4, 0));
        configActionPanel.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 4, 3, 4));
        configActionPanel.add(new JLabel("Action:"), BorderLayout.WEST);
        configActionPanel.add(configAction, BorderLayout.CENTER);
        JPanel configPanel = new JPanel(new BorderLayout());
        configPanel.setBorder(javax.swing.BorderFactory.createTitledBorder("Current configuration"));
        configPanel.add(configActionPanel, BorderLayout.NORTH);
        configPanel.add(configScroll, BorderLayout.CENTER);
        JSplitPane traceAndConfig = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT, traceScroll, configPanel);
        traceAndConfig.setResizeWeight(0.68);
        traceAndConfig.setBorder(null);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        Icons.apply(firstButton, "skip-back");
        Icons.apply(previousButton, "step-back");
        Icons.apply(playButton, "play");
        Icons.apply(nextButton, "step-forward");
        Icons.apply(lastButton, "skip-forward");
        Icons.apply(treeButton, "list-tree");
        Icons.apply(simulateButton, "play");
        Icons.apply(loadCaseButton, "chevron-right");
        controls.add(firstButton);
        controls.add(previousButton);
        controls.add(playButton);
        controls.add(nextButton);
        controls.add(lastButton);
        controls.add(new JLabel("Speed"));
        speedSlider.setPreferredSize(new Dimension(100, 24));
        speedSlider.setToolTipText("Playback speed");
        controls.add(speedSlider);
        controls.add(treeButton);
        controls.add(Box.createHorizontalStrut(12));
        controls.add(statusLabel);

        traceProgress.setStringPainted(true);
        traceProgress.setVisible(false);
        traceProgressRow.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 8, 2, 8));
        traceProgressRow.add(traceProgress, BorderLayout.CENTER);
        traceProgressRow.setVisible(false);

        firstButton.addActionListener(event -> {
            stopPlayback();
            setCurrentStep(0);
        });
        previousButton.addActionListener(event -> {
            stopPlayback();
            setCurrentStep(currentStep - 1);
        });
        nextButton.addActionListener(event -> {
            stopPlayback();
            setCurrentStep(currentStep + 1);
        });
        lastButton.addActionListener(event -> {
            stopPlayback();
            setCurrentStep(trace.size() - 1);
        });
        playButton.addActionListener(event -> togglePlayback());
        speedSlider.addChangeListener(event -> {
            if (playTimer != null) {
                playTimer.setDelay(delayForSpeed());
            }
        });

        JPanel lower = new JPanel(new BorderLayout());
        JPanel transport = new JPanel(new BorderLayout());
        transport.add(controls, BorderLayout.CENTER);
        transport.add(traceProgressRow, BorderLayout.SOUTH);
        lower.add(transport, BorderLayout.NORTH);
        lower.add(traceAndConfig, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, inputScroll, lower);
        split.setResizeWeight(0.18);
        split.setBorder(null);

        add(header, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        installKeyBindings();
        updateControlState();
        updateSimulationAvailability(null, ParsingMode.LALR);
    }

    JTextArea inputEditor() {
        return inputEditor;
    }

    String inputText() {
        return inputEditor.getText();
    }

    void setInputText(String text) {
        suppressInputEvents = true;
        try {
            inputEditor.setText(text);
            inputEditor.setCaretPosition(0);
        } finally {
            suppressInputEvents = false;
        }
    }

    ParsingMode mode() {
        ParsingMode selected = (ParsingMode) modeSelector.getSelectedItem();
        return selected == null ? ParsingMode.LALR : selected;
    }

    void setSample(SampleCatalog.Sample sample) {
        if (sample == null) {
            samplePanel.setVisible(false);
            caseSelector.setModel(new DefaultComboBoxModel<>());
            return;
        }
        DefaultComboBoxModel<SampleCatalog.SampleCase> model = new DefaultComboBoxModel<>();
        for (SampleCatalog.SampleCase sampleCase : sample.cases()) {
            model.addElement(sampleCase);
        }
        caseSelector.setModel(model);
        if (sample.defaultCase() != null) {
            caseSelector.setSelectedItem(sample.defaultCase());
        }
        samplePanel.setVisible(true);
    }

    void updateSimulationAvailability(AnalysisResult analysis, ParsingMode mode) {
        if (analysis == null) {
            simulateButton.setEnabled(false);
            availabilityLabel.setText("Analyze the grammar first.");
            availabilityLabel.setToolTipText(null);
            statusLabel.setText("Analyze the grammar first.");
            statusLabel.setToolTipText(null);
            setStatusTone(Tone.NORMAL);
            return;
        }
        ParsingTable table = analysis.table(mode);
        boolean parseable = table != null && table.isParseable();
        simulateButton.setEnabled(parseable);
        if (parseable) {
            availabilityLabel.setText("");
            availabilityLabel.setToolTipText(null);
            if (parseResult == null) {
                statusLabel.setText(" ");
                statusLabel.setToolTipText(null);
                setStatusTone(Tone.NORMAL);
            }
        } else {
            availabilityLabel.setText(
                    mode.label() + " is blocked at " + conflictSummary(table) + "; see Tables.");
            availabilityLabel.setToolTipText(conflictDetails(table));
            statusLabel.setText(mode.label() + " is blocked; no trace.");
            statusLabel.setToolTipText(conflictDetails(table));
            setStatusTone(Tone.WARNING);
        }
    }

    private String conflictSummary(ParsingTable table) {
        Map<Integer, Set<Terminal>> states = new LinkedHashMap<>();
        for (Conflict conflict : table.conflicts()) {
            states.computeIfAbsent(conflict.state(), ignored -> new LinkedHashSet<>())
                    .add(conflict.lookahead());
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<Integer, Set<Terminal>> entry : states.entrySet()) {
            List<String> names = entry.getValue().stream().map(Terminal::name).toList();
            parts.add("state " + entry.getKey() + " (" + String.join(", ", names) + ")");
        }
        return String.join("; ", parts);
    }

    private String conflictDetails(ParsingTable table) {
        StringBuilder builder = new StringBuilder("<html><body>");
        for (Conflict conflict : table.conflicts()) {
            builder.append("State ").append(conflict.state())
                    .append(", lookahead ").append(html(conflict.lookahead().name()))
                    .append(": ")
                    .append(html(conflict.actions().stream()
                            .map(ParserAction::simple)
                            .reduce((left, right) -> left + ", " + right)
                            .orElse("")))
                    .append(" (").append(html(conflict.type().label())).append(")<br>");
        }
        builder.append("</body></html>");
        return builder.toString();
    }

    void showParseResult(ParseResult result, Grammar grammar) {
        stopPlayback();
        this.parseResult = result;
        this.grammar = grammar;
        this.trace = result.trace();
        traceModel.setRowCount(0);
        for (TraceRow row : trace) {
            traceModel.addRow(new Object[] {
                    row.step(),
                    stackHtml(row),
                    String.join(" ", row.remainingInput()),
                    actionCell(row, grammar)
            });
        }
        traceTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        traceTable.getColumnModel().getColumn(1).setPreferredWidth(260);
        traceTable.getColumnModel().getColumn(2).setPreferredWidth(170);
        traceTable.getColumnModel().getColumn(3).setPreferredWidth(260);
        traceTable.getColumnModel().getColumn(3).setCellRenderer(new LatexTableCellRenderer(14f));

        statusLabel.setText(result.message());
        statusLabel.setToolTipText(result.message());
        if (result.status() == ParseStatus.ACCEPT) {
            setStatusTone(Tone.SUCCESS);
        } else if (result.status() == ParseStatus.ERROR) {
            setStatusTone(Tone.ERROR);
        } else {
            setStatusTone(Tone.WARNING);
        }

        currentStep = trace.isEmpty() ? -1 : 0;
        traceProgressRow.setVisible(!trace.isEmpty());
        traceProgress.setVisible(!trace.isEmpty());
        updateTraceProgress();
        if (!trace.isEmpty()) {
            selectingRow = true;
            traceTable.setRowSelectionInterval(0, 0);
            traceTable.scrollRectToVisible(traceTable.getCellRect(0, 0, true));
            selectingRow = false;
            updateCurrentConfig();
            SwingUtilities.invokeLater(traceTable::requestFocusInWindow);
        } else {
            configArea.setText("");
            configAction.clear();
        }
        updateControlState();
        owner.parseStepChanged(atAccept());
    }

    void clearParseResult() {
        stopPlayback();
        parseResult = null;
        grammar = null;
        trace = List.of();
        currentStep = -1;
        traceModel.setRowCount(0);
        configArea.setText("");
        configAction.clear();
        statusLabel.setText(" ");
        statusLabel.setToolTipText(null);
        setStatusTone(Tone.NORMAL);
        traceProgressRow.setVisible(false);
        traceProgress.setVisible(false);
        treeButton.setEnabled(false);
        updateControlState();
        owner.parseStepChanged(false);
    }

    void refreshAppearance() {
        applyStatusTone();
        if (parseResult != null) {
            for (int i = 0; i < trace.size(); i++) {
                traceModel.setValueAt(stackHtml(trace.get(i)), i, 1);
            }
        }
        repaint();
    }

    private void setStatusTone(Tone tone) {
        statusTone = tone;
        applyStatusTone();
    }

    private void applyStatusTone() {
        switch (statusTone) {
            case SUCCESS -> statusLabel.setForeground(ThemePalette.success());
            case ERROR -> statusLabel.setForeground(ThemePalette.error());
            case WARNING -> statusLabel.setForeground(ThemePalette.warning());
            case NORMAL -> {
                Color foreground = UIManager.getColor("Label.foreground");
                statusLabel.setForeground(
                        foreground == null ? statusLabel.getForeground() : foreground);
            }
        }
    }

    void showInputError(String message) {
        clearParseResult();
        statusLabel.setText(message);
        statusLabel.setToolTipText(message);
        setStatusTone(Tone.ERROR);
    }

    private void inputChanged() {
        if (suppressInputEvents) {
            return;
        }
        owner.inputEdited();
    }

    private void togglePlayback() {
        if (trace.isEmpty()) {
            return;
        }
        if (playTimer != null && playTimer.isRunning()) {
            stopPlayback();
            return;
        }
        if (currentStep >= trace.size() - 1) {
            setCurrentStep(0);
        }
        playTimer = new Timer(delayForSpeed(), event -> advancePlayback());
        playTimer.setRepeats(true);
        playButton.setText("Pause");
        Icons.apply(playButton, "pause");
        playTimer.start();
        updateControlState();
    }

    private void advancePlayback() {
        if (currentStep >= trace.size() - 1) {
            stopPlayback();
            return;
        }
        setCurrentStep(currentStep + 1);
        if (currentStep >= trace.size() - 1) {
            stopPlayback();
        }
    }

    private void stopPlayback() {
        if (playTimer != null) {
            playTimer.stop();
            playTimer = null;
        }
        playButton.setText("Play");
        Icons.apply(playButton, "play");
        updateControlState();
    }

    private int delayForSpeed() {
        return Math.max(80, 1200 / speedSlider.getValue());
    }

    private void setCurrentStep(int step) {
        if (trace.isEmpty()) {
            return;
        }
        int next = Math.max(0, Math.min(trace.size() - 1, step));
        currentStep = next;
        updateTraceProgress();
        selectingRow = true;
        try {
            traceTable.setRowSelectionInterval(currentStep, currentStep);
            traceTable.scrollRectToVisible(traceTable.getCellRect(currentStep, 0, true));
        } finally {
            selectingRow = false;
        }
        updateCurrentConfig();
        updateControlState();
        owner.parseStepChanged(atAccept());
    }

    private void updateTraceProgress() {
        if (trace.isEmpty()) {
            traceProgress.setString("");
            return;
        }
        traceProgress.setMaximum(Math.max(1, trace.size() - 1));
        traceProgress.setValue(Math.max(0, currentStep));
        int shownStep = currentStep < 0 ? 0 : currentStep + 1;
        traceProgress.setString("Step " + shownStep + " of " + trace.size());
    }

    private void updateControlState() {
        boolean hasTrace = !trace.isEmpty();
        firstButton.setEnabled(hasTrace && currentStep > 0);
        previousButton.setEnabled(hasTrace && currentStep > 0);
        nextButton.setEnabled(hasTrace && currentStep < trace.size() - 1);
        lastButton.setEnabled(hasTrace && currentStep < trace.size() - 1);
        playButton.setEnabled(hasTrace);
        treeButton.setEnabled(atAccept());
    }

    private boolean atAccept() {
        return parseResult != null
                && parseResult.accepted()
                && !trace.isEmpty()
                && currentStep == trace.size() - 1;
    }

    private void updateCurrentConfig() {
        if (currentStep < 0 || currentStep >= trace.size() || grammar == null) {
            configArea.setText("");
            configAction.clear();
            return;
        }
        TraceRow row = trace.get(currentStep);
        LatexCell action = actionCell(row, grammar);
        configAction.update(action.tex(), action.fallback());
        StringBuilder builder = new StringBuilder();
        builder.append("Step: ").append(row.step()).append('\n');
        builder.append("State: ").append(row.currentState()).append('\n');
        builder.append("Lookahead token: ").append(row.currentInputToken()).append('\n');
        builder.append("Stack: ").append(stackText(row)).append('\n');
        builder.append("Input: ").append(String.join(" ", row.remainingInput())).append('\n');
        if (row.action().isAccept()) {
            builder.append("Table: ACTION[").append(row.currentState()).append(", ")
                    .append(row.lookahead() == null ? "?" : row.lookahead().name())
                    .append("] = acc\n");
        } else if (row.action().isReduce()) {
            Production production = grammar.production(row.action().target());
            builder.append("Table: ACTION[").append(row.currentState()).append(", ")
                    .append(row.lookahead() == null ? "?" : row.lookahead().name())
                    .append("] = ").append(row.action().simple()).append('\n');
            if (row.reduceFromState() != null && row.reduceToState() != null) {
                builder.append("GOTO[").append(row.reduceFromState()).append(", ")
                        .append(production.lhs().name()).append("] = ")
                        .append(row.reduceToState()).append('\n');
            }
        } else if (row.action().isShift()) {
            builder.append("Table: ACTION[").append(row.currentState()).append(", ")
                    .append(row.lookahead() == null ? "?" : row.lookahead().name())
                    .append("] = ").append(row.action().simple()).append('\n');
        } else {
            builder.append("Table: no action\n");
        }
        configArea.setText(builder.toString());
        configArea.setCaretPosition(0);
    }

    private String stackText(TraceRow row) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < row.stateStack().size(); i++) {
            if (i > 0) {
                builder.append(' ');
            }
            builder.append(row.stateStack().get(i));
            if (i < row.symbolStack().size()) {
                builder.append(' ').append(row.symbolStack().get(i).name());
            }
        }
        return builder.toString();
    }

    private String stackHtml(TraceRow row) {
        String mono = Appearance.monoFamily().replace("\"", "").replace("'", "");
        StringBuilder builder = new StringBuilder(
                "<html><body style='font-family:\"")
                .append(mono)
                .append("\",monospace;white-space:nowrap'>");
        for (int i = 0; i < row.stateStack().size(); i++) {
            if (i > 0) {
                builder.append(' ');
            }
            builder.append("<span style='font-weight:bold'>")
                    .append(row.stateStack().get(i))
                    .append("</span>");
            if (i < row.symbolStack().size()) {
                builder.append(' ').append(html(row.symbolStack().get(i).name()));
            }
        }
        builder.append("</body></html>");
        return builder.toString();
    }

    private LatexCell actionCell(TraceRow row, Grammar grammar) {
        ParserAction action = row.action();
        String fallback = action.traceLabel(grammar);
        String tex;
        if (action.isShift()) {
            tex = "\\text{shift }" + Latex.text(String.valueOf(action.target()));
        } else if (action.isReduce()) {
            Production production = grammar.production(action.target());
            tex = "\\text{reduce }\\text{(" + production.number() + ")}\\; "
                    + Latex.production(production, false);
        } else if (action.isAccept()) {
            tex = "\\text{accept}";
        } else {
            tex = "\\text{error}";
        }
        return new LatexCell(tex, fallback);
    }

    private String html(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private void installKeyBindings() {
        ActionMap actions = new ActionMap();
        actions.put("sim-first", action(() -> {
            stopPlayback();
            setCurrentStep(0);
        }));
        actions.put("sim-previous", action(() -> {
            stopPlayback();
            setCurrentStep(currentStep - 1);
        }));
        actions.put("sim-next", action(() -> {
            stopPlayback();
            setCurrentStep(currentStep + 1);
        }));
        actions.put("sim-last", action(() -> {
            stopPlayback();
            setCurrentStep(trace.size() - 1);
        }));
        actions.put("sim-play", action(this::togglePlayback));
        actions.put("sim-speed-up", action(() -> speedSlider.setValue(
                Math.min(speedSlider.getMaximum(), speedSlider.getValue() + 1))));
        actions.put("sim-speed-down", action(() -> speedSlider.setValue(
                Math.max(speedSlider.getMinimum(), speedSlider.getValue() - 1))));

        ActionMap panelActions = getActionMap();
        ActionMap tableActions = traceTable.getActionMap();
        for (Object key : actions.allKeys()) {
            panelActions.put(key, actions.get(key));
            tableActions.put(key, actions.get(key));
        }

        InputMap panelMap = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        bind(panelMap, KeyEvent.VK_HOME, 0, "sim-first");
        bind(panelMap, KeyEvent.VK_END, 0, "sim-last");
        bind(panelMap, KeyEvent.VK_LEFT, 0, "sim-previous");
        bind(panelMap, KeyEvent.VK_RIGHT, 0, "sim-next");
        bind(panelMap, KeyEvent.VK_SPACE, 0, "sim-play");
        bind(panelMap, KeyEvent.VK_UP, 0, "sim-speed-up");
        bind(panelMap, KeyEvent.VK_DOWN, 0, "sim-speed-down");

        InputMap tableMap = traceTable.getInputMap(JComponent.WHEN_FOCUSED);
        bind(tableMap, KeyEvent.VK_HOME, 0, "sim-first");
        bind(tableMap, KeyEvent.VK_END, 0, "sim-last");
        bind(tableMap, KeyEvent.VK_LEFT, 0, "sim-previous");
        bind(tableMap, KeyEvent.VK_RIGHT, 0, "sim-next");
        bind(tableMap, KeyEvent.VK_SPACE, 0, "sim-play");
        bind(tableMap, KeyEvent.VK_UP, InputEvent.CTRL_DOWN_MASK, "sim-speed-up");
        bind(tableMap, KeyEvent.VK_DOWN, InputEvent.CTRL_DOWN_MASK, "sim-speed-down");
    }

    private AbstractAction action(Runnable runnable) {
        return new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                runnable.run();
            }
        };
    }

    private void bind(InputMap inputMap, int keyCode, int modifiers, String action) {
        inputMap.put(KeyStroke.getKeyStroke(keyCode, modifiers), action);
    }
}
