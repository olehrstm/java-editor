package de.olehrstm.editor;

import org.fife.ui.rtextarea.RTextArea;
import org.fife.ui.rtextarea.SearchContext;
import org.fife.ui.rtextarea.SearchEngine;

import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;

public class FindBar extends JToolBar {

    private final RTextArea textArea;
    private final JTextField searchField = new JTextField(30);
    private final JCheckBox regexCheckBox = new JCheckBox("Regex");
    private final JCheckBox matchCaseCheckBox = new JCheckBox("Match Case");

    public FindBar(RTextArea textArea) {
        this.textArea = textArea;
        setFloatable(false);

        JButton nextButton = new JButton("Find Next");
        nextButton.addActionListener(_ -> find(true));
        JButton previousButton = new JButton("Find Previous");
        previousButton.addActionListener(_ -> find(false));
        this.searchField.addActionListener(_ -> find(true));

        add(this.searchField);
        add(nextButton);
        add(previousButton);
        add(this.regexCheckBox);
        add(this.matchCaseCheckBox);
        setVisible(false);

        // close on escape
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                "closeFindBar"
        );
        getActionMap().put(
                "closeFindBar", new AbstractAction() {
                    @Override
                    public void actionPerformed(ActionEvent event) {
                        close();
                    }
                }
        );
    }

    public void toggle() {
        if (isVisible()) {
            close();
        } else {
            open();
        }
    }

    public void open() {
        setVisible(true);
        this.searchField.selectAll();
        this.searchField.requestFocusInWindow();
    }

    public void close() {
        setVisible(false);
        this.textArea.clearMarkAllHighlights();
        this.textArea.requestFocusInWindow();
    }

    private void find(boolean forward) {
        String text = this.searchField.getText();
        if (text.isEmpty()) {
            return;
        }

        SearchContext context = new SearchContext(text);
        context.setMatchCase(this.matchCaseCheckBox.isSelected());
        context.setRegularExpression(this.regexCheckBox.isSelected());
        context.setSearchForward(forward);
        context.setSearchWrap(true);
        context.setWholeWord(false);

        if (!SearchEngine.find(this.textArea, context).wasFound()) {
            JOptionPane.showMessageDialog(this, "No match found", "Find", JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
