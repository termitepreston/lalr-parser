package lalr.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.ParsingMode;
import lalr.core.analysis.ParsingTable;
import lalr.core.analysis.ParserAction;
import lalr.core.grammar.Grammar;
import lalr.core.grammar.Production;
import lalr.core.grammar.Symbol;
import lalr.core.parse.ParseResult;
import lalr.core.parse.ParseStatus;
import lalr.core.parse.TraceRow;

final class ParsePhasePanel extends JPanel {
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
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton firstButton = new JButton("First");
    private final JButton previousButton = new JButton("Previous");
    private final JButton playButton = new JButton("Play");
    private final JButton nextButton = new JButton("Next");
    private final JButton lastButton = new JButton("Last");
    private final JButton treeButton = new JButton("View parse tree");
    private final JSlider speedSlider = new JSlider(1, 5, 3);

    private List<TraceRow> trace = List.of();
    private ParseResult parseResult;
    private Grammar grammar;
    private int currentStep = -1;
    private Timer playTimer;
    private boolean suppressInputEvents;
    private boolean selectingRow;

    ParsePhasePanel(AnalysisPanel owner) {
        this.owner = owner;
        setLayout(new BorderLayout());

        inputEditor.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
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

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JPanel fileRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        JButton openButton = new JButton("Open Input…");
        openButton.addActionListener(event -> owner.frame().openInputFor(owner));
        JButton saveButton = new JButton("Save Input");
        saveButton.addActionListener(event -> owner.frame().saveInput(owner, false));
        JButton saveAsButton = new JButton("Save Input As…");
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
        JScrollPane traceScroll = new JScrollPane(traceTable);
        traceScroll.setBorder(javax.swing.BorderFactory.createTitledBorder("Trace"));

        configArea.setEditable(false);
        configArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane configScroll = new JScrollPane(configArea);
        configScroll.setBorder(javax.swing.BorderFactory.createTitledBorder("Current configuration"));
        JSplitPane traceAndConfig = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT, traceScroll, configScroll);
        traceAndConfig.setResizeWeight(0.68);
        traceAndConfig.setBorder(null);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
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
        lower.add(controls, BorderLayout.NORTH);
        lower.add(traceAndConfig, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, inputScroll, lower);
        split.setResizeWeight(0.18);
        split.setBorder(null);

        add(header, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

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
            return;
        }
        ParsingTable table = analysis.table(mode);
        boolean parseable = table != null && table.isParseable();
        simulateButton.setEnabled(parseable);
        if (parseable) {
            availabilityLabel.setText("");
        } else {
            availabilityLabel.setText(mode.label() + " is blocked; see Tables for conflicts.");
        }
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
                    row.action().traceLabel(grammar)
            });
        }
        traceTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        traceTable.getColumnModel().getColumn(1).setPreferredWidth(260);
        traceTable.getColumnModel().getColumn(2).setPreferredWidth(170);
        traceTable.getColumnModel().getColumn(3).setPreferredWidth(260);

        statusLabel.setText(result.message());
        statusLabel.setToolTipText(result.message());
        if (result.status() == ParseStatus.ACCEPT) {
            statusLabel.setForeground(new Color(20, 110, 40));
        } else if (result.status() == ParseStatus.ERROR) {
            statusLabel.setForeground(new Color(180, 30, 30));
        } else {
            statusLabel.setForeground(new Color(150, 90, 0));
        }

        currentStep = trace.isEmpty() ? -1 : 0;
        if (!trace.isEmpty()) {
            selectingRow = true;
            traceTable.setRowSelectionInterval(0, 0);
            traceTable.scrollRectToVisible(traceTable.getCellRect(0, 0, true));
            selectingRow = false;
            updateCurrentConfig();
        } else {
            configArea.setText("");
        }
        treeButton.setEnabled(result.accepted());
        updateControlState();
    }

    void clearParseResult() {
        stopPlayback();
        parseResult = null;
        grammar = null;
        trace = List.of();
        currentStep = -1;
        traceModel.setRowCount(0);
        configArea.setText("");
        statusLabel.setText(" ");
        statusLabel.setToolTipText(null);
        treeButton.setEnabled(false);
        updateControlState();
    }

    void showInputError(String message) {
        clearParseResult();
        statusLabel.setText(message);
        statusLabel.setToolTipText(message);
        statusLabel.setForeground(new Color(180, 30, 30));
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
        selectingRow = true;
        try {
            traceTable.setRowSelectionInterval(currentStep, currentStep);
            traceTable.scrollRectToVisible(traceTable.getCellRect(currentStep, 0, true));
        } finally {
            selectingRow = false;
        }
        updateCurrentConfig();
        updateControlState();
    }

    private void updateControlState() {
        boolean hasTrace = !trace.isEmpty();
        firstButton.setEnabled(hasTrace && currentStep > 0);
        previousButton.setEnabled(hasTrace && currentStep > 0);
        nextButton.setEnabled(hasTrace && currentStep < trace.size() - 1);
        lastButton.setEnabled(hasTrace && currentStep < trace.size() - 1);
        playButton.setEnabled(hasTrace);
        treeButton.setEnabled(parseResult != null && parseResult.accepted());
    }

    private void updateCurrentConfig() {
        if (currentStep < 0 || currentStep >= trace.size() || grammar == null) {
            configArea.setText("");
            return;
        }
        TraceRow row = trace.get(currentStep);
        StringBuilder builder = new StringBuilder();
        builder.append("Step: ").append(row.step()).append('\n');
        builder.append("State: ").append(row.currentState()).append('\n');
        builder.append("Lookahead token: ").append(row.currentInputToken()).append('\n');
        builder.append("Stack: ").append(stackText(row)).append('\n');
        builder.append("Input: ").append(String.join(" ", row.remainingInput())).append('\n');
        builder.append("Action: ").append(row.action().traceLabel(grammar)).append('\n');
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
        StringBuilder builder = new StringBuilder(
                "<html><body style='font-family:monospace;white-space:nowrap'>");
        for (int i = 0; i < row.stateStack().size(); i++) {
            if (i > 0) {
                builder.append(' ');
            }
            builder.append("<span style='color:#0b61a4;font-weight:bold'>")
                    .append(row.stateStack().get(i))
                    .append("</span>");
            if (i < row.symbolStack().size()) {
                builder.append(' ').append(html(row.symbolStack().get(i).name()));
            }
        }
        builder.append("</body></html>");
        return builder.toString();
    }

    private String html(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
