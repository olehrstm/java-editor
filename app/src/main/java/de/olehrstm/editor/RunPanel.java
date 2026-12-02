package de.olehrstm.editor;

import com.formdev.flatlaf.fonts.jetbrains_mono.FlatJetBrainsMonoFont;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Font;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public class RunPanel extends JPanel {

    private static final Font FONT = new Font(FlatJetBrainsMonoFont.FAMILY, Font.PLAIN, 14);

    private final JTextArea output = new JTextArea();
    private final JTextField input = new JTextField();
    private Process process;
    private BufferedWriter stdin;

    public RunPanel() {
        super(new BorderLayout());

        this.output.setEditable(false);
        this.output.setFont(FONT);

        this.input.setFont(FONT);
        this.input.addActionListener(_ -> sendInput());

        add(new JScrollPane(this.output), BorderLayout.CENTER);
        add(this.input, BorderLayout.SOUTH);
    }

    public void run(Path file) {
        stop();
        this.output.setText("Compiling and starting...\n");

        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        ProcessBuilder builder = new ProcessBuilder(
                java, "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                file.getFileName().toString()
        )
                .directory(file.getParent().toFile())
                .redirectErrorStream(true);

        try {
            Process started = builder.start();
            this.process = started;
            this.stdin = started.outputWriter(StandardCharsets.UTF_8);
            Thread.ofVirtual().start(() -> forwardOutput(started));

            firePropertyChange("running", false, true);
            started.onExit().thenRun(() -> SwingUtilities.invokeLater(() -> {
                if (started == this.process) { // ignore an older run ending after a restart
                    firePropertyChange("running", true, false);
                }
            }));
        } catch (IOException exception) {
            Dialogs.showError(this, "Could not start the program", exception);
        }
    }

    public void stop() {
        if (!isRunning()) {
            return;
        }

        this.process.descendants().forEach(ProcessHandle::destroy);
        this.process.destroy();
    }

    public boolean isRunning() {
        return this.process != null && this.process.isAlive();
    }

    private void forwardOutput(Process started) {
        try (Reader reader = started.inputReader(StandardCharsets.UTF_8)) {
            char[] buffer = new char[1024];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                appendLater(started, new String(buffer, 0, read));
            }
            appendLater(started, "\nProcess finished with exit code " + started.waitFor() + "\n");
        } catch (IOException _) {
            // the pipe broke because the process was killed
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private void sendInput() {
        if (!isRunning()) {
            return;
        }

        String line = this.input.getText();
        this.input.setText("");
        this.output.append(line + "\n");

        try {
            this.stdin.write(line);
            this.stdin.newLine();
            this.stdin.flush();
        } catch (IOException exception) {
            Dialogs.showError(this, "Could not send input", exception);
        }
    }

    private void appendLater(Process source, String text) {
        SwingUtilities.invokeLater(() -> {
            if (source == this.process) { // ignore leftovers from an older run
                this.output.append(text);
            }
        });
    }
}
