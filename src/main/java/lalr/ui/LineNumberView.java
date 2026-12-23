package lalr.ui;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Insets;

import javax.swing.JComponent;
import javax.swing.JTextArea;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

final class LineNumberView extends JComponent {
    private final JTextArea textArea;

    LineNumberView(JTextArea textArea) {
        this.textArea = textArea;
        setFont(textArea.getFont());
        setForeground(UIManager.getColor("Label.disabledForeground"));
        setBackground(textArea.getBackground());
        textArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshed();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshed();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshed();
            }
        });
    }

    private void refreshed() {
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics metrics = textArea.getFontMetrics(textArea.getFont());
        int digits = Math.max(2, Integer.toString(Math.max(1, textArea.getLineCount())).length());
        int width = metrics.charWidth('0') * digits + 16;
        Insets insets = textArea.getInsets();
        return new Dimension(width, textArea.getPreferredSize().height + insets.top + insets.bottom);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        java.awt.Color background = UIManager.getColor("TextArea.background");
        graphics.setColor(background == null ? getBackground() : background);
        graphics.fillRect(0, 0, getWidth(), getHeight());
        java.awt.Color foreground = UIManager.getColor("Label.disabledForeground");
        graphics.setColor(foreground == null ? getForeground() : foreground);
        graphics.setFont(getFont());
        FontMetrics metrics = graphics.getFontMetrics();
        Insets insets = textArea.getInsets();
        int lineHeight = metrics.getHeight();
        int y = insets.top + metrics.getAscent();
        int lineCount = Math.max(1, textArea.getLineCount());
        int right = getWidth() - 8;
        for (int line = 1; line <= lineCount; line++) {
            String number = Integer.toString(line);
            int x = right - metrics.stringWidth(number);
            graphics.drawString(number, x, y);
            y += lineHeight;
        }
        graphics.setColor(ThemePalette.lineNumberBorder());
        graphics.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
    }
}
