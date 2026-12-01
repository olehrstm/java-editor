package de.olehrstm.editor;

import lombok.extern.slf4j.Slf4j;

import javax.swing.JOptionPane;
import java.awt.Component;

@Slf4j
public final class Dialogs {

    private Dialogs() {
    }

    public static void showError(Component parent, String message, Exception exception) {
        log.error(message, exception);
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
