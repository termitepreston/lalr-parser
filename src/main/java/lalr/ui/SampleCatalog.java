package lalr.ui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class SampleCatalog {
    public record SampleCase(String id, String grammarId, boolean valid, String input) {
        public String displayLabel() {
            String tokens = input.isEmpty() ? "(empty)" : input;
            return id + " · " + (valid ? "valid" : "invalid") + " · " + tokens;
        }

        @Override
        public String toString() {
            return displayLabel();
        }
    }

    public record Sample(String id, String label, String grammar, List<SampleCase> cases) {
        public Sample {
            cases = List.copyOf(cases);
        }

        public SampleCase defaultCase() {
            return cases.stream().filter(SampleCase::valid).findFirst()
                    .orElseGet(() -> cases.isEmpty() ? null : cases.get(0));
        }
    }

    private static final Map<String, String> LABELS = Map.of(
            "a", "A — LALR(1) but not SLR(1)",
            "b", "B — LR(1) but not LALR(1)",
            "c", "C — Expression grammar",
            "d", "D — Epsilon grammar");

    private SampleCatalog() {
    }

    public static List<Sample> loadAll() {
        String casesText = resource("cases.tsv");
        Map<String, List<SampleCase>> casesByGrammar = new LinkedHashMap<>();
        for (String line : casesText.split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split("\t", -1);
            if (parts.length != 4) {
                throw new IllegalStateException("Malformed bundled case line: " + line);
            }
            SampleCase sampleCase = new SampleCase(parts[0], parts[1], parts[2].equals("valid"), parts[3]);
            casesByGrammar.computeIfAbsent(parts[1], ignored -> new ArrayList<>()).add(sampleCase);
        }

        List<Sample> samples = new ArrayList<>();
        for (String id : List.of("a", "b", "c", "d")) {
            samples.add(new Sample(
                    id,
                    LABELS.get(id),
                    resource(id + ".bnf"),
                    casesByGrammar.getOrDefault(id, List.of())));
        }
        return List.copyOf(samples);
    }

    public static Sample sample(String id) {
        return loadAll().stream()
                .filter(sample -> sample.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown sample: " + id));
    }

    private static String resource(String name) {
        try (InputStream stream = SampleCatalog.class.getResourceAsStream("/samples/" + name)) {
            if (stream == null) {
                throw new IllegalStateException("Missing bundled resource samples/" + name);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read bundled resource samples/" + name, exception);
        }
    }
}
