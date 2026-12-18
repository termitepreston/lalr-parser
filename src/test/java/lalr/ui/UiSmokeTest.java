package lalr.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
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
