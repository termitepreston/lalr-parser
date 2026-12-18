package lalr.core;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class TestSupport {
    private TestSupport() {
    }

    public static String sample(String name) {
        try (InputStream stream = TestSupport.class.getResourceAsStream("/samples/" + name)) {
            assertNotNull(stream, "sample resource " + name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new AssertionError(exception);
        }
    }

    public record Case(String id, String grammar, boolean valid, String input) {
    }

    public static List<Case> cases() {
        List<Case> cases = new ArrayList<>();
        for (String line : sample("cases.tsv").split("\\R")) {
            if (line.isBlank()) {
                continue;
            }
            String[] parts = line.split("\t", -1);
            if (parts.length != 4) {
                throw new AssertionError("Malformed sample case line: " + line);
            }
            cases.add(new Case(parts[0], parts[1], parts[2].equals("valid"), parts[3]));
        }
        return cases;
    }
}
