package lalr.core;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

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
}

