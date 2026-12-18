package lalr.ui;

import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.undo.UndoManager;

final class UndoSupport {
    private UndoSupport() {
    }

    static void install(JTextArea area) {
        UndoManager manager = new UndoManager();
        manager.setLimit(200);
        area.getDocument().addUndoableEditListener(manager);
        InputMap inputMap = area.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actionMap = area.getActionMap();
        inputMap.put(
                KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK),
                "lalr-undo");
        actionMap.put("lalr-undo", new AbstractAction("Undo") {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (area.isEditable() && manager.canUndo()) {
                    manager.undo();
                }
            }
        });
        inputMap.put(
                KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK),
                "lalr-redo");
        inputMap.put(
                KeyStroke.getKeyStroke(
                        KeyEvent.VK_Z,
                        InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
                "lalr-redo");
        actionMap.put("lalr-redo", new AbstractAction("Redo") {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (area.isEditable() && manager.canRedo()) {
                    manager.redo();
                }
            }
        });
    }
}
