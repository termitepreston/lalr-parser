package lalr.ui;

import java.awt.BorderLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingWorker;

import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.Analyzer;
import lalr.core.analysis.ParsingMode;
import lalr.core.analysis.ParsingTable;
import lalr.core.grammar.Diagnostic;
import lalr.core.grammar.GrammarParseResult;
import lalr.core.grammar.GrammarReader;
import lalr.core.parse.InputException;
import lalr.core.parse.ParseResult;
import lalr.core.parse.ParseStatus;
import lalr.core.parse.Parser;

final class AnalysisPanel extends JPanel {
    private final MainFrame frame;
    private final GrammarPhasePanel grammarPhase;
    private final FirstPhasePanel firstPhase;
    private final ItemSetsPhasePanel itemSetsPhase;
    private final LookaheadsPhasePanel lookaheadsPhase;
    private final TablesPhasePanel tablesPhase;
    private final ParsePhasePanel parsePhase;
    private final ParseTreePhasePanel parseTreePhase;
    private final ComparePhasePanel comparePhase;
    private final JTabbedPane phases = new JTabbedPane(JTabbedPane.LEFT);

    private AnalysisResult analysis;
    private ParseResult parseResult;
    private SampleCatalog.Sample sample;
    private Path grammarFile;
    private Path inputFile;
    private String savedGrammarText = "";
    private String savedInputText = "";
    private boolean analyzing;

    AnalysisPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());
        grammarPhase = new GrammarPhasePanel(this);
        firstPhase = new FirstPhasePanel();
        itemSetsPhase = new ItemSetsPhasePanel();
        lookaheadsPhase = new LookaheadsPhasePanel();
        tablesPhase = new TablesPhasePanel();
        parsePhase = new ParsePhasePanel(this);
        parseTreePhase = new ParseTreePhasePanel();
        comparePhase = new ComparePhasePanel();

        phases.addTab("Grammar", Icons.icon("file-code", 18), grammarPhase);
        phases.addTab("FIRST", Icons.icon("list-filter", 18), firstPhase);
        phases.addTab("Item Sets", Icons.icon("layers", 18), itemSetsPhase);
        phases.addTab("Lookaheads", Icons.icon("eye", 18), lookaheadsPhase);
        phases.addTab("Tables", Icons.icon("table-2", 18), tablesPhase);
        phases.addTab("Parse", Icons.icon("play", 18), parsePhase);
        phases.addTab("Parse Tree", Icons.icon("git-branch", 18), parseTreePhase);
        phases.addTab("Compare", Icons.icon("git-compare-arrows", 18), comparePhase);
        phases.setSelectedIndex(0);
        add(phases, BorderLayout.CENTER);
        parsePhase.updateSimulationAvailability(null, parsePhase.mode());
    }

    MainFrame frame() {
        return frame;
    }

    AnalysisResult analysis() {
        return analysis;
    }

    ParseResult parseResult() {
        return parseResult;
    }

    void selectPhase(int index) {
        phases.setSelectedIndex(index);
    }

    String getTabTitle() {
        String name = grammarFile == null ? "Untitled" : grammarFile.getFileName().toString();
        return isDirty() ? name + " *" : name;
    }

    void requestGrammarFocus() {
        grammarPhase.requestEditorFocus();
    }

    boolean isUntouched() {
        return grammarFile == null
                && inputFile == null
                && sample == null
                && analysis == null
                && parseResult == null
                && grammarPhase.grammarText().isEmpty()
                && parsePhase.inputText().isEmpty();
    }

    boolean isGrammarDirty() {
        return !grammarPhase.grammarText().equals(savedGrammarText);
    }

    boolean isInputDirty() {
        return !parsePhase.inputText().equals(savedInputText);
    }

    boolean isDirty() {
        return isGrammarDirty() || isInputDirty();
    }

    void grammarEdited() {
        analysis = null;
        parseResult = null;
        grammarPhase.clearResults();
        clearResultPanels();
        setStatus("Grammar edited; analyze again.");
        updateTabTitle();
    }

    void inputEdited() {
        parseResult = null;
        parsePhase.clearParseResult();
        parseTreePhase.clear();
        parsePhase.updateSimulationAvailability(analysis, parsePhase.mode());
        setStatus("Input edited.");
        updateTabTitle();
    }

    void modeChanged() {
        parseResult = null;
        parsePhase.clearParseResult();
        parseTreePhase.clear();
        parsePhase.updateSimulationAvailability(analysis, parsePhase.mode());
        setStatus("Parser mode changed.");
    }

    void refreshAppearance() {
        parsePhase.refreshAppearance();
        tablesPhase.refreshAppearance();
    }

    void analyze() {
        if (analyzing) {
            return;
        }
        String text = grammarPhase.grammarText();
        if (frame == null) {
            applyOutcome(computeAnalysis(text));
            return;
        }
        analyzing = true;
        grammarPhase.setEditorEnabled(false);
        grammarPhase.setAnalyzeEnabled(false);
        if (frame != null) {
            frame.analysisStarted();
        }
        setStatus("Analyzing…");
        SwingWorker<AnalysisOutcome, Void> worker = new SwingWorker<>() {
            @Override
            protected AnalysisOutcome doInBackground() {
                return computeAnalysis(text);
            }

            @Override
            protected void done() {
                grammarPhase.setEditorEnabled(true);
                grammarPhase.setAnalyzeEnabled(true);
                analyzing = false;
                if (frame != null) {
                    frame.analysisFinished();
                }
                if (!grammarPhase.grammarText().equals(text)) {
                    setStatus("Analysis discarded because the grammar changed.");
                    return;
                }
                try {
                    applyOutcome(get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    setStatus("Analysis interrupted.");
                } catch (ExecutionException exception) {
                    showAnalysisFailure(exception.getCause() == null
                            ? exception.getMessage()
                            : exception.getCause().getMessage());
                }
            }
        };
        worker.execute();
    }

    private AnalysisOutcome computeAnalysis(String text) {
        try {
            GrammarParseResult parsed = new GrammarReader().read(text);
            if (!parsed.isValid()) {
                return new AnalysisOutcome(parsed, null, null);
            }
            try {
                return new AnalysisOutcome(parsed, Analyzer.analyze(parsed.grammar()), null);
            } catch (RuntimeException exception) {
                return new AnalysisOutcome(parsed, null, exception);
            }
        } catch (RuntimeException exception) {
            return new AnalysisOutcome(null, null, exception);
        }
    }

    private void applyOutcome(AnalysisOutcome outcome) {
        GrammarParseResult parsed = outcome.parsed();
        if (parsed == null) {
            showAnalysisFailure(outcome.failure() == null
                    ? "Analysis failed."
                    : outcome.failure().getMessage());
            return;
        }
        grammarPhase.showDiagnostics(parsed.diagnostics());
        if (outcome.failure() != null) {
            List<Diagnostic> diagnostics = new ArrayList<>(parsed.diagnostics());
            diagnostics.add(Diagnostic.error("Analysis failed: " + outcome.failure().getMessage()));
            grammarPhase.showDiagnostics(diagnostics);
            analysis = null;
            parseResult = null;
            grammarPhase.showAnalysis(null);
            clearResultPanels();
            setStatus("Analysis failed.");
            return;
        }
        if (!parsed.isValid()) {
            analysis = null;
            parseResult = null;
            grammarPhase.showAnalysis(null);
            clearResultPanels();
            setStatus("Grammar has errors (" + parsed.errors().size() + ").");
            return;
        }
        AnalysisResult built = outcome.built();
        analysis = built;
        parseResult = null;
        grammarPhase.showAnalysis(built);
        firstPhase.showAnalysis(built);
        itemSetsPhase.showAnalysis(built);
        lookaheadsPhase.showAnalysis(built);
        tablesPhase.showAnalysis(built);
        comparePhase.showAnalysis(built);
        parseTreePhase.clear();
        parsePhase.clearParseResult();
        parsePhase.updateSimulationAvailability(built, parsePhase.mode());
        setStatus("Analysis complete.");
    }

    private void showAnalysisFailure(String message) {
        grammarPhase.showDiagnostics(List.of(Diagnostic.error(
                message == null ? "Analysis failed." : "Analysis failed: " + message)));
        analysis = null;
        parseResult = null;
        grammarPhase.showAnalysis(null);
        clearResultPanels();
        setStatus("Analysis failed.");
    }

    private record AnalysisOutcome(
            GrammarParseResult parsed,
            AnalysisResult built,
            RuntimeException failure) {
    }

    void simulate() {
        if (analysis == null) {
            setStatus("Analyze the grammar first.");
            return;
        }
        ParsingMode mode = parsePhase.mode();
        ParsingTable table = analysis.table(mode);
        if (table == null || !table.isParseable()) {
            parsePhase.updateSimulationAvailability(analysis, mode);
            setStatus(mode.label() + " is blocked; see Tables for conflicts.");
            return;
        }
        try {
            ParseResult result = Parser.parse(analysis, mode, parsePhase.inputText());
            parseResult = result;
            parseTreePhase.clear();
            parsePhase.showParseResult(result, analysis.grammar());
            setStatus(result.message());
        } catch (InputException exception) {
            parseResult = null;
            parseTreePhase.clear();
            parsePhase.showInputError(exception.getMessage());
            setStatus(exception.getMessage());
        } catch (RuntimeException exception) {
            parseResult = null;
            parseTreePhase.clear();
            parsePhase.showInputError("Parser error: " + exception.getMessage());
            setStatus("Parser error.");
        }
    }

    void viewParseTree() {
        if (parseResult != null && parseResult.accepted()) {
            parseTreePhase.setTree(parseResult.tree());
            phases.setSelectedComponent(parseTreePhase);
        }
    }

    void parseStepChanged(boolean atAccept) {
        if (atAccept && parseResult != null && parseResult.accepted()) {
            parseTreePhase.setTree(parseResult.tree());
        }
    }

    void loadSample(SampleCatalog.Sample sample) {
        this.sample = sample;
        grammarPhase.setGrammarText(sample.grammar());
        parsePhase.setSample(sample);
        SampleCatalog.SampleCase defaultCase = sample.defaultCase();
        String defaultInput = defaultCase == null ? "" : defaultCase.input();
        parsePhase.setInputText(defaultInput);
        savedGrammarText = "";
        savedInputText = "";
        grammarFile = null;
        inputFile = null;
        analysis = null;
        parseResult = null;
        grammarPhase.clearResults();
        clearResultPanels();
        phases.setSelectedComponent(grammarPhase);
        setStatus("Sample " + sample.id().toUpperCase() + " loaded.");
        updateTabTitle();
    }

    void loadSampleCase(SampleCatalog.SampleCase sampleCase) {
        parsePhase.setInputText(sampleCase.input());
        savedInputText = "";
        inputFile = null;
        parseResult = null;
        parsePhase.clearParseResult();
        parseTreePhase.clear();
        parsePhase.updateSimulationAvailability(analysis, parsePhase.mode());
        phases.setSelectedComponent(parsePhase);
        setStatus("Loaded sample input " + sampleCase.id() + ".");
        updateTabTitle();
    }

    void loadGrammar(String text, Path path) {
        grammarPhase.setGrammarText(text);
        savedGrammarText = text;
        grammarFile = path;
        sample = null;
        parsePhase.setSample(null);
        analysis = null;
        parseResult = null;
        grammarPhase.clearResults();
        clearResultPanels();
        phases.setSelectedComponent(grammarPhase);
        setStatus("Opened grammar " + path.getFileName() + ".");
        updateTabTitle();
    }

    void loadInput(String text, Path path) {
        parsePhase.setInputText(text);
        savedInputText = text;
        inputFile = path;
        parseResult = null;
        parsePhase.clearParseResult();
        parseTreePhase.clear();
        parsePhase.updateSimulationAvailability(analysis, parsePhase.mode());
        phases.setSelectedComponent(parsePhase);
        setStatus("Opened input " + path.getFileName() + ".");
        updateTabTitle();
    }

    boolean saveGrammar(boolean saveAs) {
        Path path = grammarFile;
        if (saveAs || path == null) {
            path = FileIo.chooseSave(
                    this,
                    "Save Grammar",
                    path == null ? "grammar.bnf" : path.getFileName().toString(),
                    "Grammar files (*.bnf, *.txt)",
                    "bnf", "bnf", "txt");
            if (path == null) {
                return false;
            }
        }
        String text = grammarPhase.grammarText();
        try {
            FileIo.write(path, text);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to save grammar: " + exception.getMessage(),
                    "File error",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
        grammarFile = path;
        savedGrammarText = text;
        updateTabTitle();
        setStatus("Saved grammar " + path.getFileName() + ".");
        return true;
    }

    boolean saveInput(boolean saveAs) {
        Path path = inputFile;
        if (saveAs || path == null) {
            path = FileIo.chooseSave(
                    this,
                    "Save Input",
                    path == null ? "input.txt" : path.getFileName().toString(),
                    "Input files (*.txt)",
                    "txt", "txt");
            if (path == null) {
                return false;
            }
        }
        String text = parsePhase.inputText();
        try {
            FileIo.write(path, text);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to save input: " + exception.getMessage(),
                    "File error",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
        inputFile = path;
        savedInputText = text;
        updateTabTitle();
        setStatus("Saved input " + path.getFileName() + ".");
        return true;
    }

    boolean confirmClose() {
        if (!isDirty()) {
            return true;
        }
        int choice = JOptionPane.showOptionDialog(
                this,
                "Save changes to this analysis?",
                "Unsaved changes",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                new Object[] {"Save", "Discard", "Cancel"},
                "Save");
        if (choice == 0) {
            if (isGrammarDirty() && !saveGrammar(false)) {
                return false;
            }
            if (isInputDirty() && !saveInput(false)) {
                return false;
            }
            return true;
        }
        return choice == 1;
    }

    boolean confirmReplaceInput() {
        if (!isInputDirty()) {
            return true;
        }
        int choice = JOptionPane.showOptionDialog(
                this,
                "The input string has unsaved changes. Replace it?",
                "Unsaved input",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                new Object[] {"Save", "Discard", "Cancel"},
                "Save");
        if (choice == 0) {
            return saveInput(false);
        }
        return choice == 1;
    }

    private void clearResultPanels() {
        firstPhase.clear();
        itemSetsPhase.clear();
        lookaheadsPhase.clear();
        tablesPhase.clear();
        comparePhase.clear();
        parseTreePhase.clear();
        parsePhase.clearParseResult();
        parsePhase.updateSimulationAvailability(null, parsePhase.mode());
    }

    private void updateTabTitle() {
        if (frame != null) {
            frame.updateTabTitle(this);
        }
    }

    private void setStatus(String message) {
        if (frame != null) {
            frame.setStatus(message);
        }
    }
}
