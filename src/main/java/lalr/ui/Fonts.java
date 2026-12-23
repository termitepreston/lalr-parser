package lalr.ui;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

/**
 * Loads the fonts shipped inside the application and exposes the installed
 * font families for the settings dialog.
 */
final class Fonts {
    static final String UI_FAMILY = "Inter";
    static final String UI_SEMIBOLD_FAMILY = "Inter SemiBold";
    static final String MONO_FAMILY = "Geist Mono";
    static final String MATH_FAMILY = Latex.DEFAULT_MATH_FONT;

    private static final String[] BUNDLED = {
            "/fonts/Inter-Regular.ttf",
            "/fonts/Inter-Italic.ttf",
            "/fonts/Inter-SemiBold.ttf",
            "/fonts/Inter-Bold.ttf",
            "/fonts/GeistMono-Regular.ttf",
            "/fonts/GeistMono-Medium.ttf",
            "/fonts/GeistMono-SemiBold.ttf",
            "/fonts/GeistMono-Bold.ttf",
            "/fonts/STIXTwoMath-Regular.otf"
    };

    private static boolean registered;

    private Fonts() {
    }

    static synchronized void registerBundled() {
        if (registered) {
            return;
        }
        registered = true;
        GraphicsEnvironment environment = GraphicsEnvironment.getLocalGraphicsEnvironment();
        for (String resource : BUNDLED) {
            try (InputStream input = Fonts.class.getResourceAsStream(resource)) {
                if (input == null) {
                    System.err.println("Bundled font missing: " + resource);
                    continue;
                }
                environment.registerFont(Font.createFont(Font.TRUETYPE_FONT, input));
            } catch (Exception exception) {
                System.err.println("Unable to load bundled font " + resource
                        + ": " + exception.getMessage());
            }
        }
    }

    static List<String> availableFamilies() {
        String[] families = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames(Locale.ENGLISH);
        return java.util.Arrays.stream(families)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
