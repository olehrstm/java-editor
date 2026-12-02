package de.olehrstm.editor;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.formdev.flatlaf.fonts.jetbrains_mono.FlatJetBrainsMonoFont;
import com.formdev.flatlaf.intellijthemes.FlatOneDarkIJTheme;
import org.fife.ui.rsyntaxtextarea.TextEditorPane;
import org.fife.ui.rtextarea.RTextArea;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.Icon;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class App extends JFrame {

    private static final Icon RUN_ICON = new FlatSVGIcon("icons/run.svg");
    private static final Icon STOP_ICON = new FlatSVGIcon("icons/stop.svg");

    private final EditorPanel editor = new EditorPanel();
    private final FindBar findBar = new FindBar(this.editor.getEditorPane());
    private final Action newAction = action("New", "icons/add.svg", KeyStroke.getKeyStroke("ctrl N"), _ -> this.editor.newFile());
    private final Action openAction = action("Open", "icons/open.svg", KeyStroke.getKeyStroke("ctrl O"), _ -> this.editor.openFile());
    private final Action saveAction = action(
            "Save",
            "icons/save.svg",
            KeyStroke.getKeyStroke("ctrl S"),
            _ -> this.editor.saveFile(false)
    );
    private final Action runAction = action(
            "Run", "icons/run.svg", KeyStroke.getKeyStroke("F5"), _ -> {
                RunPanel runPanel = this.editor.getRunPanel();
                if (runPanel.isRunning()) {
                    runPanel.stop();
                } else {
                    this.editor.runFile();
                }
            }
    );
    private final Action exitAction = action("Exit", "icons/exit.svg", KeyStroke.getKeyStroke("alt F4"), _ -> exitApp());

    public App() {
        super("java-editor");

        JPanel top = new JPanel(new BorderLayout());
        top.add(createToolBar(), BorderLayout.NORTH);
        top.add(this.findBar, BorderLayout.SOUTH);

        JPanel contentPanel = new JPanel(new BorderLayout());
        contentPanel.add(top, BorderLayout.NORTH);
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

        this.editor.getRunPanel().addPropertyChangeListener("running", event -> updateRunAction((boolean) event.getNewValue()));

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

    private static Action action(String name, String icon, KeyStroke key, ActionListener listener) {
        Action action = new AbstractAction(name, new FlatSVGIcon(icon)) {
            @Override
            public void actionPerformed(ActionEvent event) {
                listener.actionPerformed(event);
            }
        };
        action.putValue(Action.ACCELERATOR_KEY, key);
        action.putValue(Action.SHORT_DESCRIPTION, name);
        return action;
    }

    private JMenuBar createMenuBar() {
        JMenu file = new JMenu("File");
        file.add(item(this.newAction));
        file.add(item(this.openAction));
        file.addSeparator();
        file.add(item(this.saveAction));
        file.add(item("Save as", _ -> this.editor.saveFile(true), KeyStroke.getKeyStroke("ctrl shift S")));
        file.addSeparator();
        file.add(item(this.runAction));
        file.addSeparator();
        file.add(item(this.exitAction));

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

    private JToolBar createToolBar() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);

        toolBar.add(this.newAction);
        toolBar.add(this.openAction);
        toolBar.add(this.saveAction);
        toolBar.addSeparator();
        toolBar.add(this.runAction);

        return toolBar;
    }

    private void updateTitle() {
        TextEditorPane editorPane = this.editor.getEditorPane();
        setTitle((editorPane.isDirty() ? "*" : "") + editorPane.getFileName() + " - java-editor");
    }

    private void updateRunAction(boolean running) {
        String name = running ? "Stop" : "Run";
        this.runAction.putValue(Action.NAME, name);
        this.runAction.putValue(Action.SHORT_DESCRIPTION, name);
        this.runAction.putValue(Action.SMALL_ICON, running ? STOP_ICON : RUN_ICON);
    }

    private void exitApp() {
        if (this.editor.confirmDiscardChanges()) {
            this.editor.getRunPanel().stop();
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
