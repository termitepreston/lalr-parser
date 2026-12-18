package lalr.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;

final class MainFrame extends JFrame {
    private final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
    private final JLabel status = new JLabel("Ready");
    private final List<SampleCatalog.Sample> samples = SampleCatalog.loadAll();

    MainFrame() {
        super("LALR(1) Parser — Group 9");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setJMenuBar(buildMenuBar());
        setLayout(new BorderLayout());
        tabs.setTabLayoutPolicy(JTabbedPane.WRAP_TAB_LAYOUT);
        add(tabs, BorderLayout.CENTER);
        status.setBorder(javax.swing.BorderFactory.createEmptyBorder(2, 8, 2, 8));
        add(status, BorderLayout.SOUTH);
        setMinimumSize(new java.awt.Dimension(980, 680));
        setSize(1360, 900);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                exit();
            }
        });
        newAnalysis();
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");
        JMenuItem newAnalysis = item("New Analysis", KeyStroke.getKeyStroke(
                KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK), event -> newAnalysis());
        JMenuItem openGrammar = item("Open Grammar…", KeyStroke.getKeyStroke(
                KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK),
                event -> openGrammarFor(activePanel()));
        JMenuItem openInput = item("Open Input…", KeyStroke.getKeyStroke(
                KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
                event -> openInputFor(activePanel()));
        JMenuItem saveGrammar = item("Save Grammar", KeyStroke.getKeyStroke(
                KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK),
                event -> saveGrammar(activePanel(), false));
        JMenuItem saveGrammarAs = item("Save Grammar As…", KeyStroke.getKeyStroke(
                KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
                event -> saveGrammar(activePanel(), true));
        JMenuItem saveInput = item("Save Input", null,
                event -> saveInput(activePanel(), false));
        JMenuItem saveInputAs = item("Save Input As…", null,
                event -> saveInput(activePanel(), true));
        JMenuItem close = item("Close Analysis", KeyStroke.getKeyStroke(
                KeyEvent.VK_W, InputEvent.CTRL_DOWN_MASK), event -> closeActive());
        JMenuItem exit = item("Exit", KeyStroke.getKeyStroke(
                KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK), event -> exit());
        file.add(newAnalysis);
        file.add(openGrammar);
        file.add(openInput);
        file.addSeparator();
        file.add(saveGrammar);
        file.add(saveGrammarAs);
        file.add(saveInput);
        file.add(saveInputAs);
        file.addSeparator();
        file.add(close);
        file.add(exit);

        JMenu samplesMenu = new JMenu("Samples");
        for (SampleCatalog.Sample sample : samples) {
            JMenuItem item = new JMenuItem(sample.label());
            item.addActionListener(event -> openSample(sample));
            samplesMenu.add(item);
        }

        JMenu help = new JMenu("Help");
        JMenuItem about = new JMenuItem("About");
        about.addActionListener(event -> JOptionPane.showMessageDialog(
                this,
                "Group 9 — LALR(1) Parser\n"
                        + "A grammar reader, SLR/LALR/CLR analysis workbench, "
                        + "interactive stack parser, and parse-tree viewer.\n"
                        + "See docs/SPEC.md for the normative specification.",
                "About LALR(1) Parser",
                JOptionPane.INFORMATION_MESSAGE));
        help.add(about);

        bar.add(file);
        bar.add(samplesMenu);
        bar.add(help);
        return bar;
    }

    private JMenuItem item(String label, KeyStroke accelerator, java.awt.event.ActionListener listener) {
        JMenuItem item = new JMenuItem(label);
        if (accelerator != null) {
            item.setAccelerator(accelerator);
        }
        item.addActionListener(listener);
        return item;
    }

    AnalysisPanel activePanel() {
        Component selected = tabs.getSelectedComponent();
        return selected instanceof AnalysisPanel panel ? panel : null;
    }

    void setStatus(String message) {
        status.setText(message);
    }

    void newAnalysis() {
        AnalysisPanel panel = createPanel();
        tabs.setSelectedComponent(panel);
        panel.requestGrammarFocus();
        setStatus("Ready.");
    }

    private AnalysisPanel createPanel() {
        AnalysisPanel panel = new AnalysisPanel(this);
        tabs.addTab(panel.getTabTitle(), panel);
        return panel;
    }

    void openGrammarFor(AnalysisPanel target) {
        Path path = FileIo.chooseOpen(
                this,
                "Open Grammar",
                "Grammar files (*.bnf, *.txt, *.grammar)",
                "bnf", "txt", "grammar");
        if (path == null) {
            return;
        }
        String text;
        try {
            text = FileIo.read(path);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to read grammar: " + exception.getMessage(),
                    "File error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        AnalysisPanel destination;
        if (target != null && target.isUntouched()) {
            destination = target;
        } else {
            destination = createPanel();
        }
        destination.loadGrammar(text, path);
        tabs.setSelectedComponent(destination);
        setStatus("Opened grammar " + path.getFileName() + ".");
    }

    void openInputFor(AnalysisPanel target) {
        if (target == null) {
            return;
        }
        Path path = FileIo.chooseOpen(
                this,
                "Open Input",
                "Input files (*.txt)",
                "txt", "in");
        if (path == null) {
            return;
        }
        String text;
        try {
            text = FileIo.read(path);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to read input: " + exception.getMessage(),
                    "File error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!target.confirmReplaceInput()) {
            return;
        }
        target.loadInput(text, path);
        setStatus("Opened input " + path.getFileName() + ".");
    }

    void saveGrammar(AnalysisPanel target, boolean saveAs) {
        if (target != null) {
            target.saveGrammar(saveAs);
        }
    }

    void saveInput(AnalysisPanel target, boolean saveAs) {
        if (target != null) {
            target.saveInput(saveAs);
        }
    }

    void openSample(SampleCatalog.Sample sample) {
        AnalysisPanel target = activePanel();
        if (target == null || !target.isUntouched()) {
            target = createPanel();
        }
        target.loadSample(sample);
        tabs.setSelectedComponent(target);
        setStatus("Sample " + sample.id().toUpperCase() + " loaded.");
    }

    void updateTabTitle(AnalysisPanel panel) {
        int index = tabs.indexOfComponent(panel);
        if (index >= 0) {
            tabs.setTitleAt(index, panel.getTabTitle());
        }
    }

    void closeActive() {
        AnalysisPanel panel = activePanel();
        if (panel == null) {
            return;
        }
        if (!panel.confirmClose()) {
            return;
        }
        tabs.remove(panel);
        if (tabs.getTabCount() == 0) {
            newAnalysis();
        }
        setStatus("Ready.");
    }

    void exit() {
        for (Component component : tabs.getComponents()) {
            if (component instanceof AnalysisPanel panel && !panel.confirmClose()) {
                return;
            }
        }
        dispose();
        System.exit(0);
    }
}

