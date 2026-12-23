package lalr.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import lalr.core.analysis.AnalysisResult;
import lalr.core.grammar.Diagnostic;
import lalr.core.grammar.Production;

final class GrammarPhasePanel extends JPanel {
    private final AnalysisPanel owner;
    private final JTextArea editor;
    private final JTextArea diagnostics;
    private final JPanel augmentedPanel;
    private final JButton analyzeButton;
    private boolean suppressEditorEvents;
    private List<Diagnostic> currentDiagnostics = List.of();

    GrammarPhasePanel(AnalysisPanel owner) {
        this.owner = owner;
        setLayout(new BorderLayout());

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton openButton = new JButton("Open Grammar…");
        Icons.apply(openButton, "folder-open");
        openButton.addActionListener(event -> owner.frame().openGrammarFor(owner));
        JButton saveButton = new JButton("Save Grammar");
        Icons.apply(saveButton, "save");
        saveButton.addActionListener(event -> owner.frame().saveGrammar(owner, false));
        JButton saveAsButton = new JButton("Save Grammar As…");
        Icons.apply(saveAsButton, "save-all");
        saveAsButton.addActionListener(event -> owner.frame().saveGrammar(owner, true));
        analyzeButton = new JButton("Analyze");
        Icons.apply(analyzeButton, "cpu");
        analyzeButton.addActionListener(event -> owner.analyze());
        toolbar.add(openButton);
        toolbar.add(saveButton);
        toolbar.add(saveAsButton);
        toolbar.add(analyzeButton);

        editor = new JTextArea(18, 80);
        Appearance.mark(editor, Appearance.ROLE_MONO);
        editor.setTabSize(4);
        editor.setLineWrap(false);
        JScrollPane editorScroll = new JScrollPane(editor);
        LineNumberView lineNumbers = new LineNumberView(editor);
        Appearance.mark(lineNumbers, Appearance.ROLE_MONO);
        editorScroll.setRowHeaderView(lineNumbers);
        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                editorChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                editorChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                editorChanged();
            }
        });
        UndoSupport.install(editor);

        diagnostics = new JTextArea(3, 80);
        diagnostics.setEditable(false);
        Appearance.mark(diagnostics, Appearance.ROLE_MONO_SMALL);
        diagnostics.setLineWrap(false);
        diagnostics.setToolTipText("Click a diagnostic to jump to its source location.");
        diagnostics.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                int offset = diagnostics.viewToModel2D(event.getPoint());
                if (offset < 0) {
                    return;
                }
                try {
                    int line = diagnostics.getLineOfOffset(offset);
                    if (line >= 0 && line < currentDiagnostics.size()) {
                        jumpTo(currentDiagnostics.get(line));
                    }
                } catch (javax.swing.text.BadLocationException ignored) {
                    // The click did not map to a diagnostic line.
                }
            }
        });
        JScrollPane diagnosticsScroll = new JScrollPane(diagnostics);
        diagnosticsScroll.setBorder(BorderFactory.createTitledBorder("Diagnostics"));

        augmentedPanel = new JPanel();
        augmentedPanel.setLayout(new BoxLayout(augmentedPanel, BoxLayout.Y_AXIS));
        augmentedPanel.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane augmentedScroll = new JScrollPane(augmentedPanel);
        augmentedScroll.setBorder(BorderFactory.createTitledBorder("Augmented grammar"));

        JPanel output = new JPanel(new BorderLayout());
        output.add(diagnosticsScroll, BorderLayout.NORTH);
        output.add(augmentedScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, editorScroll, output);
        split.setResizeWeight(0.56);
        split.setBorder(null);

        add(toolbar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        showPlaceholder();
    }

    JTextArea editor() {
        return editor;
    }

    String grammarText() {
        return editor.getText();
    }

    void setGrammarText(String text) {
        suppressEditorEvents = true;
        try {
            editor.setText(text);
            editor.setCaretPosition(0);
        } finally {
            suppressEditorEvents = false;
        }
    }

    private void editorChanged() {
        if (!suppressEditorEvents) {
            owner.grammarEdited();
        }
    }

    void requestEditorFocus() {
        editor.requestFocusInWindow();
    }

    void setAnalyzeEnabled(boolean enabled) {
        analyzeButton.setEnabled(enabled);
    }

    void setEditorEnabled(boolean enabled) {
        editor.setEditable(enabled);
    }

    void showDiagnostics(List<Diagnostic> list) {
        currentDiagnostics = List.copyOf(list);
        if (list.isEmpty()) {
            diagnostics.setText("");
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (Diagnostic diagnostic : list) {
            builder.append(diagnostic.severity()).append(": ").append(diagnostic.display()).append('\n');
        }
        diagnostics.setText(builder.toString());
        diagnostics.setCaretPosition(0);
    }

    void clearResults() {
        currentDiagnostics = List.of();
        diagnostics.setText("");
        showPlaceholder();
    }

    private void jumpTo(Diagnostic diagnostic) {
        if (!diagnostic.location().isPresent()) {
            return;
        }
        int line = diagnostic.location().line();
        int column = diagnostic.location().column();
        if (line < 1 || line > editor.getLineCount()) {
            return;
        }
        try {
            int lineStart = editor.getLineStartOffset(line - 1);
            int lineEnd = editor.getLineEndOffset(line - 1);
            int offset = Math.min(lineEnd, lineStart + Math.max(0, column - 1));
            editor.setCaretPosition(offset);
            editor.requestFocusInWindow();
        } catch (javax.swing.text.BadLocationException ignored) {
            // The diagnostic's source location cannot be mapped into the current editor.
        }
    }

    void showAnalysis(AnalysisResult analysis) {
        augmentedPanel.removeAll();
        if (analysis == null) {
            showPlaceholder();
            return;
        }
        for (Production production : analysis.grammar().productions()) {
            LatexLabel label = new LatexLabel(
                    Latex.production(production, true),
                    production.displayWithNumber());
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            augmentedPanel.add(label);
            augmentedPanel.add(javax.swing.Box.createVerticalStrut(4));
        }
        augmentedPanel.revalidate();
        augmentedPanel.repaint();
    }

    private void showPlaceholder() {
        augmentedPanel.removeAll();
        JLabel placeholder = new JLabel("Analyze the grammar to populate this phase");
        placeholder.setAlignmentX(Component.LEFT_ALIGNMENT);
        augmentedPanel.add(placeholder);
        augmentedPanel.revalidate();
        augmentedPanel.repaint();
    }
}
