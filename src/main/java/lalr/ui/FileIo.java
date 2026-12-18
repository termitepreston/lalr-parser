package lalr.ui;

import java.awt.Component;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

final class FileIo {
    private FileIo() {
    }

    static Path chooseOpen(
            Component parent,
            String title,
            String description,
            String... extensions) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter(description, extensions));
        chooser.setAcceptAllFileFilterUsed(true);
        if (chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) {
            return chooser.getSelectedFile().toPath();
        }
        return null;
    }

    static Path chooseSave(
            Component parent,
            String title,
            String suggestedName,
            String description,
            String defaultExtension,
            String... extensions) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        chooser.setSelectedFile(new java.io.File(suggestedName));
        chooser.setFileFilter(new FileNameExtensionFilter(
                description,
                extensions.length == 0 ? new String[] {defaultExtension} : extensions));
        chooser.setAcceptAllFileFilterUsed(true);
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        Path path = chooser.getSelectedFile().toPath();
        String fileName = path.getFileName().toString();
        if (!fileName.contains(".")) {
            path = path.resolveSibling(fileName + "." + defaultExtension);
        }
        return path;
    }

    static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    static void write(Path path, String text) throws IOException {
        Files.writeString(path, text, StandardCharsets.UTF_8);
    }
}
