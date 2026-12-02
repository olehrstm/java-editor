package de.olehrstm.editor;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.fonts.jetbrains_mono.FlatJetBrainsMonoFont;
import com.formdev.flatlaf.intellijthemes.FlatOneDarkIJTheme;
import org.fife.ui.rsyntaxtextarea.TextEditorPane;
import org.fife.ui.rtextarea.RTextArea;

import javax.swing.Action;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class App extends JFrame {

    private final EditorPanel editor = new EditorPanel();
    private final FindBar findBar = new FindBar(this.editor.getEditorPane());

    public App() {
        super("java-editor");

        JPanel contentPanel = new JPanel(new BorderLayout());
        contentPanel.add(this.findBar, BorderLayout.NORTH);
        contentPanel.add(this.editor, BorderLayout.CENTER);
        setContentPane(contentPanel);
        setJMenuBar(createMenuBar());

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                exitApp();
            }
        });

        TextEditorPane editorPane = this.editor.getEditorPane();
        editorPane.addPropertyChangeListener(TextEditorPane.FULL_PATH_PROPERTY, _ -> updateTitle());
        editorPane.addPropertyChangeListener(TextEditorPane.DIRTY_PROPERTY, _ -> updateTitle());
        updateTitle();

        setSize(1024, 1024);
        setLocationRelativeTo(null);
    }

    static void main() {
        FlatJetBrainsMonoFont.install();
        FlatOneDarkIJTheme.setup();
        FlatLaf.setPreferredMonospacedFontFamily(FlatJetBrainsMonoFont.FAMILY);
        setDefaultLookAndFeelDecorated(true);
        JDialog.setDefaultLookAndFeelDecorated(true);

        SwingUtilities.invokeLater(() -> {
            App app = new App();
            app.setVisible(true);
        });
    }

    private JMenuBar createMenuBar() {
        JMenu file = new JMenu("File");
        file.add(item("New", _ -> this.editor.newFile(), KeyStroke.getKeyStroke("ctrl N")));
        file.add(item("Open", _ -> this.editor.openFile(), KeyStroke.getKeyStroke("ctrl O")));
        file.addSeparator();
        file.add(item("Save", _ -> this.editor.saveFile(false)));
        file.add(item("Save as", _ -> this.editor.saveFile(true)));
        file.add(item("Save", _ -> this.editor.saveFile(false), KeyStroke.getKeyStroke("ctrl S")));
        file.add(item("Save as", _ -> this.editor.saveFile(true), KeyStroke.getKeyStroke("ctrl shift S")));
        file.addSeparator();
        file.add(item("Exit", _ -> exitApp()));

        JMenu edit = new JMenu("Edit");
        edit.add(item(RTextArea.getAction(RTextArea.UNDO_ACTION)));
        edit.add(item(RTextArea.getAction(RTextArea.REDO_ACTION)));
        edit.addSeparator();
        edit.add(item(RTextArea.getAction(RTextArea.CUT_ACTION)));
        edit.add(item(RTextArea.getAction(RTextArea.COPY_ACTION)));
        edit.add(item(RTextArea.getAction(RTextArea.PASTE_ACTION)));
        edit.add(item(RTextArea.getAction(RTextArea.DELETE_ACTION)));
        edit.addSeparator();
        edit.add(item(RTextArea.getAction(RTextArea.SELECT_ALL_ACTION)));

        JMenu navigate = new JMenu("Navigate");
        navigate.add(item("Find", _ -> this.findBar.toggle()));

        JMenuBar bar = new JMenuBar();
        bar.add(file);
        bar.add(edit);
        bar.add(navigate);

        return bar;
    }

    private void updateTitle() {
        TextEditorPane editorPane = this.editor.getEditorPane();
        setTitle((editorPane.isDirty() ? "*" : "") + editorPane.getFileName() + " - java-editor");
    }

    private void exitApp() {
        if (this.editor.confirmDiscardChanges()) {
            dispose();
            System.exit(0);
        }
    }

    private JMenuItem item(String text, ActionListener action) {
        return item(text, action, null);
    }

    private JMenuItem item(String text, ActionListener action, KeyStroke keyStroke) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(action);
        if (keyStroke != null) {
            item.setAccelerator(keyStroke);
        }

        return item;
    }

    private JMenuItem item(Action action) {
        JMenuItem item = new JMenuItem(action);
        item.setToolTipText(null);

        return item;
    }
}
