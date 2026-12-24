package lalr.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import lalr.core.parse.ParseStatus;

final class UiSmokeTest {
    @BeforeAll
    static void installLookAndFeel() throws Exception {
        UIManager.setLookAndFeel(new com.formdev.flatlaf.FlatLightLaf());
    }

    @Test
    void constructsAllPhasesAndAnalyzesSamplesHeadlessly() throws Exception {
        runOnEdt(() -> {
            AnalysisPanel panel = new AnalysisPanel(null);
            panel.loadSample(SampleCatalog.sample("a"));
            assertFalse(panel.isUntouched());
            assertNull(panel.analysis());
            panel.analyze();
            assertNotNull(panel.analysis());
            panel.simulate();
            assertNotNull(panel.parseResult());
            assertTrue(panel.parseResult().accepted());
            assertNotNull(panel.parseResult().tree());
            assertFalse(panel.parseResult().trace().isEmpty());

            for (int phase = 0; phase < 8; phase++) {
                panel.selectPhase(phase);
            }
        });
    }

    @Test
    void reportsBlockedLalrModeForSampleB() throws Exception {
        runOnEdt(() -> {
            AnalysisPanel panel = new AnalysisPanel(null);
            panel.loadSample(SampleCatalog.sample("b"));
            panel.analyze();
            assertNotNull(panel.analysis());
            panel.simulate();
            assertNull(panel.parseResult());
        });
    }

    @Test
    void reportsGrammarErrorsWithoutThrowing() throws Exception {
        runOnEdt(() -> {
            AnalysisPanel panel = new AnalysisPanel(null);
            panel.loadGrammar("S -> ", Path.of("invalid.bnf"));
            panel.analyze();
            assertNull(panel.analysis());
            assertFalse(panel.isDirty());
        });
    }

    @Test
    void acceptsEmptyInputForSampleD() throws Exception {
        runOnEdt(() -> {
            AnalysisPanel panel = new AnalysisPanel(null);
            panel.loadSample(SampleCatalog.sample("d"));
            panel.analyze();
            panel.simulate();
            assertNotNull(panel.parseResult());
            assertTrue(panel.parseResult().status() == ParseStatus.ACCEPT);
        });
    }

    @Test
    void reportsInvalidInputThroughTheTrace() throws Exception {
        runOnEdt(() -> {
            AnalysisPanel panel = new AnalysisPanel(null);
            SampleCatalog.Sample sample = SampleCatalog.sample("a");
            panel.loadSample(sample);
            panel.analyze();
            SampleCatalog.SampleCase invalidCase = sample.cases().stream()
                    .filter(sampleCase -> sampleCase.id().equals("a5"))
                    .findFirst()
                    .orElseThrow();
            panel.loadSampleCase(invalidCase);
            panel.simulate();
            assertNotNull(panel.parseResult());
            assertTrue(panel.parseResult().errored());
            assertTrue(panel.parseResult().trace().getLast().action().isError());
        });
    }

    @Test
    void refusesReservedTokensBeforeParsing() throws Exception {
        runOnEdt(() -> {
            AnalysisPanel panel = new AnalysisPanel(null);
            panel.loadSample(SampleCatalog.sample("a"));
            panel.analyze();
            panel.loadInput("id #", Path.of("reserved.txt"));
            panel.simulate();
            assertNull(panel.parseResult());
        });
    }

    @Test
    void bundledFontsAndIconsArePackaged() {
        Fonts.registerBundled();
        assertTrue(Fonts.availableFamilies().contains(Fonts.UI_FAMILY));
        assertTrue(Fonts.availableFamilies().contains(Fonts.MONO_FAMILY));
        assertTrue(Fonts.availableFamilies().contains(Fonts.MATH_FAMILY));
        assertNotNull(getClass().getResource("/fonts/Inter-Regular.ttf"));
        assertNotNull(getClass().getResource("/fonts/GeistMono-Regular.ttf"));
        assertNotNull(getClass().getResource("/fonts/STIXTwoMath-Regular.otf"));
        assertNotNull(getClass().getResource("/icons/lucide/play.svg"));
        assertNotNull(getClass().getResource("/branding/lalr-parser-icon.png"));
        assertNotNull(getClass().getResource("/branding/lalr-parser-icon.ico"));
        assertEquals(16, Icons.icon("play").getIconWidth());
    }

    @Test
    void stateNamesAndMathScaleRenderAsRequested() {
        Fonts.registerBundled();
        assertEquals("\\textit{I}_{\\text{1,9}}", Latex.stateName(List.of(1, 9)));
        assertEquals("I1,9", Latex.stateNamePlain(List.of(1, 9)));
        float previousSize = Latex.mathSize();
        try {
            Latex.setMathStyle("STIX Two Math", 18f);
            assertEquals(18f, Latex.mathSize(), 0.01f);
            assertNotNull(Latex.icon(Latex.stateName(List.of(3, 4)), 14f));
        } finally {
            Latex.setMathStyle("STIX Two Math", previousSize);
        }
    }

    private void runOnEdt(ThrowingRunnable runnable) throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                runnable.run();
            } catch (Throwable throwable) {
                failure.set(throwable);
            }
        });
        if (failure.get() != null) {
            throw new AssertionError("EDT failure", failure.get());
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
