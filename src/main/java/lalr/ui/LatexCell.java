package lalr.ui;

public record LatexCell(String tex, String fallback) {
    public LatexCell {
        if (tex == null) {
            tex = "";
        }
        if (fallback == null) {
            fallback = "";
        }
    }
}

