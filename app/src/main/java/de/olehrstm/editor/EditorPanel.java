package de.olehrstm.editor;

import com.formdev.flatlaf.fonts.jetbrains_mono.FlatJetBrainsMonoFont;
import com.formdev.flatlaf.util.SystemFileChooser;
import lombok.Getter;
import org.fife.ui.rsyntaxtextarea.FileLocation;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rsyntaxtextarea.TextEditorPane;
import org.fife.ui.rsyntaxtextarea.Theme;
import org.fife.ui.rtextarea.RTextScrollPane;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import java.awt.BorderLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

public class EditorPanel extends JPanel {

    private static final Font FONT = new Font(FlatJetBrainsMonoFont.FAMILY, Font.PLAIN, 16);
    private static final SystemFileChooser.FileFilter JAVA_FILES = new SystemFileChooser.FileNameExtensionFilter("Java files", "java");
    private static int untitledCount;

    @Getter
    private final TextEditorPane editorPane = new TextEditorPane();

    @Getter
    private final RunPanel runPanel = new RunPanel();

    public EditorPanel() {
        super(new BorderLayout());

        this.editorPane.setSyntaxEditingStyle(SyntaxConstants.SYNTAX_STYLE_JAVA);
        this.editorPane.setCodeFoldingEnabled(true);
        this.editorPane.setAntiAliasingEnabled(true);
        this.editorPane.setMarkOccurrences(true);
        this.editorPane.setMarkOccurrencesDelay(0);
        this.editorPane.setMarginLineEnabled(true);
        this.editorPane.setMarginLinePosition(135);
        this.editorPane.setPaintTabLines(true);

        RTextScrollPane scrollPane = new RTextScrollPane(this.editorPane);
        scrollPane.setFoldIndicatorEnabled(true);
        scrollPane.setLineNumbersEnabled(true);

        try {
            Theme.load(App.class.getResourceAsStream("/themes/one-dark.xml")).apply(this.editorPane);
        } catch (IOException exception) {
            Dialogs.showError(this, "An error occurred while loading the editor theme", exception);
        }

        this.editorPane.setFont(FONT);
        this.editorPane.setFractionalFontMetricsEnabled(true);
        scrollPane.getGutter().setLineNumberFont(FONT);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, scrollPane, this.runPanel);
        split.setResizeWeight(0.75);
        add(split, BorderLayout.CENTER);
    }

    public void newFile() {
        if (!confirmDiscardChanges()) {
            return;
        }

        File folder = new File(System.getProperty("user.home"));
        File untitled;
        do {
            untitledCount++;
            untitled = new File(folder, "Untitled-" + untitledCount + ".java");
        } while (untitled.exists());

        try {
            this.editorPane.load(FileLocation.create(untitled));
        } catch (IOException exception) {
            Dialogs.showError(this, "Could not create a new file", exception);
            return;
        }

        String className = untitled.getName().replace(".java", "").replace("-", "");
        this.editorPane.setText("public class " + className + " {\n\n}\n");
        this.editorPane.discardAllEdits();
        this.editorPane.setDirty(false);
        this.editorPane.requestFocusInWindow();
    }

    public void openFile() {
        if (!confirmDiscardChanges()) {
            return;
        }

        SystemFileChooser fileChooser = new SystemFileChooser();
        fileChooser.setFileFilter(JAVA_FILES);
        if (fileChooser.showOpenDialog(this) != SystemFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            this.editorPane.load(FileLocation.create(fileChooser.getSelectedFile()));
            this.editorPane.requestFocusInWindow();
        } catch (IOException exception) {
            Dialogs.showError(this, "An error occurred while opening the file", exception);
        }
    }

    public void runFile() {
        if ((this.editorPane.isDirty() || !this.editorPane.isLocalAndExists()) && !saveFile(false)) {
            return;
        }

        this.runPanel.run(Path.of(this.editorPane.getFileFullPath()));
    }

    public boolean saveFile(boolean saveAs) {
        try {
            if (!saveAs && this.editorPane.isLocalAndExists()) {
                this.editorPane.save();
                return true;
            }

            SystemFileChooser fileChooser = new SystemFileChooser();
            fileChooser.setFileFilter(JAVA_FILES);
            fileChooser.setSelectedFile(new File(this.editorPane.getFileFullPath()));

            if (fileChooser.showSaveDialog(this) != SystemFileChooser.APPROVE_OPTION) {
                return false;
            }

            this.editorPane.saveAs(FileLocation.create(fileChooser.getSelectedFile()));
            return true;
        } catch (IOException exception) {
            Dialogs.showError(this, "An error occurred while saving the file", exception);
            return false;
        }
    }

    public boolean confirmDiscardChanges() {
        if (!this.editorPane.isDirty()) {
            return true;
        }

        int answer = JOptionPane.showConfirmDialog(
                this,
                "Save changes to " + this.editorPane.getFileName() + "?",
                "Unsaved changes",
                JOptionPane.YES_NO_CANCEL_OPTION
        );

        return switch (answer) {
            case JOptionPane.YES_OPTION -> saveFile(false);
            case JOptionPane.NO_OPTION -> true;
            default -> false;
        };
    }
}
