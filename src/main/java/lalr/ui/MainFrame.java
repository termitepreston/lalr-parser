package lalr.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.JTabbedPane;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;

final class MainFrame extends JFrame {
    private final JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
    private final JLabel status = new JLabel("Ready");
    private final JProgressBar analysisProgress = new JProgressBar();
    private final List<SampleCatalog.Sample> samples = SampleCatalog.loadAll();
    private JToggleButton themeToggle;
    private JCheckBoxMenuItem darkModeItem;
    private int activeAnalyses;

    MainFrame() {
        super("LALR(1) Parser — Group 9");
        java.net.URL icon = MainFrame.class.getResource("/branding/lalr-parser-icon.png");
        if (icon != null) {
            setIconImage(new javax.swing.ImageIcon(icon).getImage());
        }
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setJMenuBar(buildMenuBar());
        setLayout(new BorderLayout());
        tabs.setTabLayoutPolicy(JTabbedPane.WRAP_TAB_LAYOUT);
        add(tabs, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
        setMinimumSize(new java.awt.Dimension(980, 680));
        setSize(1360, 900);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                exit();
            }
        });
        syncThemeControls();
        newAnalysis();
    }

    private Component buildStatusBar() {
        javax.swing.JPanel bar = new javax.swing.JPanel(new BorderLayout(8, 0));
        bar.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 8, 3, 8));
        bar.add(status, BorderLayout.CENTER);

        analysisProgress.setIndeterminate(true);
        analysisProgress.setBorderPainted(false);
        analysisProgress.setPreferredSize(new Dimension(130, 12));
        analysisProgress.setToolTipText("Analysis in progress");
        analysisProgress.setVisible(false);

        themeToggle = new JToggleButton();
        themeToggle.setFocusable(false);
        themeToggle.setBorderPainted(false);
        themeToggle.addActionListener(event -> setDarkMode(themeToggle.isSelected()));

        javax.swing.JPanel right = new javax.swing.JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        right.add(analysisProgress);
        right.add(themeToggle);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");
        file.setIcon(Icons.icon("file-text"));
        JMenuItem newAnalysis = item("New Analysis", KeyStroke.getKeyStroke(
                KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK), "file-plus",
                event -> newAnalysis());
        JMenuItem openGrammar = item("Open Grammar…", KeyStroke.getKeyStroke(
                KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK), "folder-open",
                event -> openGrammarFor(activePanel()));
        JMenuItem openInput = item("Open Input…", KeyStroke.getKeyStroke(
                KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK), "file-text",
                event -> openInputFor(activePanel()));
        JMenuItem saveGrammar = item("Save Grammar", KeyStroke.getKeyStroke(
                KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK), "save",
                event -> saveGrammar(activePanel(), false));
        JMenuItem saveGrammarAs = item("Save Grammar As…", KeyStroke.getKeyStroke(
                KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK), "save-all",
                event -> saveGrammar(activePanel(), true));
        JMenuItem saveInput = item("Save Input", null, "save",
                event -> saveInput(activePanel(), false));
        JMenuItem saveInputAs = item("Save Input As…", null, "save-all",
                event -> saveInput(activePanel(), true));
        JMenuItem close = item("Close Analysis", KeyStroke.getKeyStroke(
                KeyEvent.VK_W, InputEvent.CTRL_DOWN_MASK), "x", event -> closeActive());
        JMenuItem exit = item("Exit", KeyStroke.getKeyStroke(
                KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK), "log-out", event -> exit());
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
        samplesMenu.setIcon(Icons.icon("graduation-cap"));
        for (SampleCatalog.Sample sample : samples) {
            JMenuItem item = new JMenuItem(sample.label());
            item.addActionListener(event -> openSample(sample));
            samplesMenu.add(item);
        }

        JMenu settings = new JMenu("Settings");
        settings.setIcon(Icons.icon("settings"));
        JMenuItem fonts = item("Fonts…", null, "settings", event -> openFontSettings());
        JMenuItem resetFonts = item("Reset fonts to defaults", null, "rotate-ccw", event -> {
            Appearance.resetFonts();
            setStatus("Fonts reset to defaults.");
        });
        darkModeItem = new JCheckBoxMenuItem("Dark mode");
        darkModeItem.setSelected(Appearance.isDark());
        darkModeItem.setIcon(Icons.icon("moon"));
        darkModeItem.addActionListener(event -> setDarkMode(darkModeItem.isSelected()));
        settings.add(fonts);
        settings.add(resetFonts);
        settings.addSeparator();
        settings.add(darkModeItem);

        JMenu help = new JMenu("Help");
        help.setIcon(Icons.icon("circle-help"));
        JMenuItem about = new JMenuItem("About");
        Icons.apply(about, "info");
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
        bar.add(settings);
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

    private JMenuItem item(
            String label,
            KeyStroke accelerator,
            String icon,
            java.awt.event.ActionListener listener) {
        JMenuItem item = item(label, accelerator, listener);
        if (icon != null) {
            Icons.apply(item, icon);
        }
        return item;
    }

    AnalysisPanel activePanel() {
        Component selected = tabs.getSelectedComponent();
        return selected instanceof AnalysisPanel panel ? panel : null;
    }

    void setStatus(String message) {
        status.setText(message);
    }

    void analysisStarted() {
        activeAnalyses++;
        analysisProgress.setVisible(true);
        if (analysisProgress.getParent() != null) {
            analysisProgress.getParent().revalidate();
        }
    }

    void analysisFinished() {
        activeAnalyses = Math.max(0, activeAnalyses - 1);
        if (activeAnalyses == 0) {
            analysisProgress.setVisible(false);
            if (analysisProgress.getParent() != null) {
                analysisProgress.getParent().revalidate();
            }
        }
    }

    private void setDarkMode(boolean dark) {
        if (dark == Appearance.isDark()) {
            syncThemeControls();
            return;
        }
        Appearance.setDark(dark);
        syncThemeControls();
        setStatus(dark ? "Dark theme enabled." : "Light theme enabled.");
    }

    private void syncThemeControls() {
        boolean dark = Appearance.isDark();
        if (darkModeItem != null) {
            darkModeItem.setSelected(dark);
            darkModeItem.setIcon(Icons.icon(dark ? "sun" : "moon"));
        }
        if (themeToggle != null) {
            themeToggle.setSelected(dark);
            themeToggle.setIcon(Icons.icon(dark ? "sun" : "moon"));
            themeToggle.setToolTipText(
                    dark ? "Switch to light theme" : "Switch to dark theme");
        }
    }

    private void openFontSettings() {
        AppearanceDialog dialog = new AppearanceDialog(this);
        dialog.setVisible(true);
    }

    void newAnalysis() {
        AnalysisPanel panel = createPanel();
        tabs.setSelectedComponent(panel);
        panel.requestGrammarFocus();
        setStatus("Ready.");
    }

    private AnalysisPanel createPanel() {
        AnalysisPanel panel = new AnalysisPanel(this);
        tabs.addTab(panel.getTabTitle(), Icons.icon("file-code"), panel);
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
