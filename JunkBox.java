import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDesktopPane;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

class GreeterPT2 {
    private static final Color BACKGROUND = new Color(20, 24, 36);
    private static int windowCount;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(GreeterPT2::showGreeting);
    }

    static void showGreeting() {
        JFrame frame = new JFrame("JunkBox");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 500);
        frame.setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BACKGROUND);
        JLabel title = new JLabel("JunkBox");
        title.setFont(new Font("Segoe UI", Font.BOLD, 56));
        title.setForeground(Color.WHITE);

        JLabel hello = new JLabel(timeGreeting() + ", welcome to JunkBox");
        hello.setFont(new Font("Segoe UI", Font.PLAIN, 20));
        hello.setForeground(new Color(180, 190, 210));

        JButton start = new JButton("Start");
        start.setFocusPainted(false);
        start.addActionListener(e -> {
            frame.dispose();
            showDesktop();
        });

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(10, 10, 10, 10);
        c.gridy = 0;
        panel.add(title, c);
        c.gridy = 1;
        panel.add(hello, c);
        c.gridy = 2;
        panel.add(start, c);

        frame.add(panel);
        frame.setVisible(true);
    }

    static String timeGreeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) return "Good morning";
        if (hour < 18) return "Good afternoon";
        return "Good evening";
    }

    private static List<String> listWslDistros() throws IOException, InterruptedException {
        Process process = new ProcessBuilder("wsl.exe", "--list", "--quiet")
                .redirectErrorStream(true)
                .start();
        byte[] output = process.getInputStream().readAllBytes();
        int exitCode = process.waitFor();
        String text = new String(output, StandardCharsets.UTF_16LE)
                .replace("\u0000", "")
                .replace("\uFEFF", "");
        if (exitCode != 0) {
            throw new IOException("Could not list WSL distributions: " + text.trim());
        }

        List<String> distros = new ArrayList<>();
        for (String line : text.split("\\R")) {
            String distro = line.trim();
            if (!distro.isEmpty()) distros.add(distro);
        }
        return distros;
    }

    static void showDesktop() {
        List<String> distros;
        try {
            distros = listWslDistros();
        } catch (IOException e) {
            showError("Could not check WSL: " + e.getMessage());
            distros = new ArrayList<>();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            showError("Checking WSL was interrupted.");
            distros = new ArrayList<>();
        }
        List<String> availableDistros = distros;

        JFrame desk = new JFrame("JunkBox Desktop");
        desk.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        desk.setExtendedState(JFrame.MAXIMIZED_BOTH);

        JDesktopPane screen = new JDesktopPane();
        screen.setBackground(new Color(40, 70, 110));

        JPanel taskbar = new JPanel(new BorderLayout());
        taskbar.setBackground(BACKGROUND);
        taskbar.setPreferredSize(new Dimension(0, 48));

        JPanel apps = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 7));
        apps.setOpaque(false);
        JButton notepadButton = new JButton("Notepad");
        notepadButton.addActionListener(e -> openNotepad(screen));
        apps.add(notepadButton);

        JButton calculatorButton = new JButton("Calculator");
        calculatorButton.addActionListener(e -> openCalculator(screen));
        apps.add(calculatorButton);

        JButton filesButton = new JButton("Files");
        filesButton.addActionListener(e -> chooseFileToOpen(desk, screen, availableDistros));
        apps.add(filesButton);

        JComboBox<String> distroPicker = new JComboBox<>(distros.toArray(new String[0]));
        if (!distros.isEmpty()) {
            for (String distro : distros) {
                if (distro.toLowerCase().startsWith("ubuntu")) {
                    distroPicker.setSelectedItem(distro);
                    break;
                }
            }
        }
        distroPicker.setToolTipText("Choose the WSL distribution for Linux apps");
        distroPicker.setEnabled(!distros.isEmpty());
        JLabel linuxLabel = new JLabel("Linux:");
        linuxLabel.setForeground(Color.WHITE);
        apps.add(linuxLabel);
        apps.add(distroPicker);

        JButton terminalButton = new JButton("Linux Terminal");
        terminalButton.setEnabled(!distros.isEmpty());
        terminalButton.addActionListener(e -> openTerminal(screen, selectedDistro(distroPicker), null));
        apps.add(terminalButton);

        JButton linuxAppButton = new JButton("Run Linux App");
        linuxAppButton.setEnabled(!distros.isEmpty());
        linuxAppButton.addActionListener(e -> promptForLinuxApp(screen, selectedDistro(distroPicker)));
        apps.add(linuxAppButton);

        DateTimeFormatter format = DateTimeFormatter.ofPattern("HH:mm");
        JLabel clock = new JLabel(LocalTime.now().format(format));
        clock.setForeground(Color.WHITE);
        clock.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        clock.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 15));
        new Timer(1000, e -> clock.setText(LocalTime.now().format(format))).start();

        taskbar.add(apps, BorderLayout.WEST);
        taskbar.add(clock, BorderLayout.EAST);
        desk.add(taskbar, BorderLayout.SOUTH);
        desk.add(screen, BorderLayout.CENTER);
        desk.setVisible(true);

        if (distros.isEmpty()) {
            JOptionPane.showMessageDialog(
                    desk,
                    "No WSL distributions were found. Install Ubuntu with `wsl --install -d Ubuntu`, "
                            + "then restart this app.",
                    "Linux is not installed",
                    JOptionPane.INFORMATION_MESSAGE);
        } else if (distros.stream().noneMatch(distro -> distro.toLowerCase().startsWith("ubuntu"))) {
            JOptionPane.showMessageDialog(
                    desk,
                    "Ubuntu is not installed in WSL. This desktop can use the listed Linux distribution now. "
                            + "To add Ubuntu, run `wsl --install -d Ubuntu` in PowerShell, finish its first-run "
                            + "setup, then restart this app.",
                    "Ubuntu is not installed",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private static String selectedDistro(JComboBox<String> picker) {
        Object selection = picker.getSelectedItem();
        return selection == null ? null : selection.toString();
    }

    private static void openNotepad(JDesktopPane screen) {
        JInternalFrame note = new JInternalFrame("Notepad", true, true, true, true);
        JTextArea text = new JTextArea();
        text.setFont(new Font("Consolas", Font.PLAIN, 15));
        note.add(new JScrollPane(text));
        note.setSize(500, 350);
        note.setLocation(nextWindowX(), nextWindowY());
        screen.add(note);
        note.setVisible(true);
        selectWindow(note);
    }

    private static void openCalculator(JDesktopPane screen) {
        JInternalFrame calculator = new JInternalFrame("Calculator", true, true, true, true);
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.gridx = 0;
        c.gridy = 0;
        panel.add(new JLabel("First number:"), c);
        JTextField first = new JTextField(12);
        c.gridx = 1;
        panel.add(first, c);

        c.gridx = 0;
        c.gridy = 1;
        panel.add(new JLabel("Operation:"), c);
        JComboBox<String> operation = new JComboBox<>(new String[] { "+", "-", "*", "/" });
        c.gridx = 1;
        panel.add(operation, c);

        c.gridx = 0;
        c.gridy = 2;
        panel.add(new JLabel("Second number:"), c);
        JTextField second = new JTextField(12);
        c.gridx = 1;
        panel.add(second, c);

        JLabel result = new JLabel("Result: ");
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 2;
        panel.add(result, c);

        JButton calculate = new JButton("Calculate");
        calculate.addActionListener(e -> {
            try {
                double left = Double.parseDouble(first.getText().trim());
                double right = Double.parseDouble(second.getText().trim());
                String op = (String) operation.getSelectedItem();
                if ("/".equals(op) && right == 0) {
                    showError("Cannot divide by zero.");
                    return;
                }
                double value;
                switch (op) {
                    case "+" -> value = left + right;
                    case "-" -> value = left - right;
                    case "*" -> value = left * right;
                    case "/" -> value = left / right;
                    default -> throw new IllegalStateException("Unknown operation: " + op);
                }
                result.setText("Result: " + value);
            } catch (NumberFormatException ex) {
                showError("Enter a valid number in both fields.");
            }
        });
        c.gridy = 4;
        panel.add(calculate, c);

        calculator.add(panel);
        calculator.pack();
        calculator.setLocation(nextWindowX(), nextWindowY());
        screen.add(calculator);
        calculator.setVisible(true);
        selectWindow(calculator);
    }

    private static void chooseFileToOpen(JFrame owner, JDesktopPane screen, List<String> distros) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a file or folder to open in Linux");
        chooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
        if (chooser.showOpenDialog(owner) != JFileChooser.APPROVE_OPTION) return;
        if (distros.isEmpty()) {
            showError("No WSL distribution is available. Install Ubuntu with `wsl --install -d Ubuntu` first.");
            return;
        }

        boolean isDirectory = chooser.getSelectedFile().isDirectory();
        Object[] actions = isDirectory
                ? new Object[] { "Open in Linux" }
                : new Object[] { "Open in Linux", "Run in Linux Terminal" };
        int action = JOptionPane.showOptionDialog(
                owner,
                "Choose what to do with the selected item:",
                "Open or Run",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                actions,
                actions[0]);
        if (action < 0) return;
        boolean runAsProgram = !isDirectory && action == 1;

        Object selection = JOptionPane.showInputDialog(
                owner, "Use this WSL distribution:", "Open in Linux",
                JOptionPane.QUESTION_MESSAGE, null, distros.toArray(), distros.get(0));
        if (selection == null) return;
        String distro = selection.toString();

        String windowsPath = chooser.getSelectedFile().getAbsolutePath();
        Thread worker = new Thread(() -> {
            try {
                Process convert = new ProcessBuilder(
                        "wsl.exe", "-d", distro, "--", "wslpath", "-a", windowsPath)
                        .redirectErrorStream(true)
                        .start();
                String converted = new String(convert.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                int exitCode = convert.waitFor();
                if (exitCode != 0 || converted.isEmpty()) {
                    throw new IOException("Could not convert the Windows path: " + converted);
                }

                if (runAsProgram) {
                    int separator = converted.lastIndexOf('/');
                    String directory = separator <= 0 ? "/" : converted.substring(0, separator);
                    String lowerPath = converted.toLowerCase();
                    String runCommand;
                    if (lowerPath.endsWith(".sh")) {
                        runCommand = "bash " + shellQuote(converted);
                    } else if (lowerPath.endsWith(".py")) {
                        runCommand = "python3 " + shellQuote(converted);
                    } else {
                        runCommand = shellQuote(converted);
                    }
                    String command = "cd " + shellQuote(directory) + " && " + runCommand;
                    SwingUtilities.invokeLater(() -> openTerminal(screen, distro, command));
                    return;
                }

                String command = "nohup xdg-open " + shellQuote(converted)
                        + " >/tmp/junkbox-open.log 2>&1 </dev/null &";
                Process launch = new ProcessBuilder(
                        "wsl.exe", "-d", distro, "--", "bash", "-lc", command)
                        .redirectErrorStream(true)
                        .start();
                String output = new String(launch.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                int launchCode = launch.waitFor();
                if (launchCode != 0) {
                    throw new IOException(output.isEmpty() ? "WSL could not open the selected item." : output);
                }
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                        owner,
                        "Open request sent to " + distro + ". If it did not open, check "
                                + "/tmp/junkbox-open.log in that Linux distribution.",
                        "Open in Linux",
                        JOptionPane.INFORMATION_MESSAGE));
            } catch (IOException e) {
                showError("Could not open the selected item in WSL: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                showError("Opening the selected item was interrupted.");
            }
        }, "wsl-open-file");
        worker.setDaemon(true);
        worker.start();
    }

    private static void promptForLinuxApp(JDesktopPane screen, String distro) {
        String app = JOptionPane.showInputDialog(
                screen,
                "Enter an installed Linux GUI app and optional arguments (for example: xclock).\n"
                        + "GUI apps require WSLg. If launch fails, check /tmp/junkbox-app.log.",
                "Run Linux App",
                JOptionPane.QUESTION_MESSAGE);
        if (app == null || app.trim().isEmpty()) return;
        String command = "nohup " + app.trim()
                + " >/tmp/junkbox-app.log 2>&1 </dev/null & "
                + "echo 'App launch requested; check /tmp/junkbox-app.log if it fails.'";
        openTerminal(screen, distro, command);
    }

    private static void openTerminal(JDesktopPane screen, String distro, String initialCommand) {
        if (distro == null || distro.isEmpty()) {
            showError("Select an installed WSL distribution first.");
            return;
        }

        JInternalFrame terminal = new JInternalFrame("Linux Terminal - " + distro, true, true, true, true);
        terminal.setLayout(new BorderLayout(6, 6));
        JTextArea output = new JTextArea();
        output.setEditable(false);
        output.setFont(new Font("Consolas", Font.PLAIN, 14));
        JTextField command = new JTextField();
        command.setToolTipText("Enter a Linux shell command to run in " + distro);
        JButton run = new JButton("Run");
        JPanel input = new JPanel(new BorderLayout(6, 0));
        input.add(command, BorderLayout.CENTER);
        input.add(run, BorderLayout.EAST);
        terminal.add(new JLabel("Runs a shell command in WSL. Commands can modify Linux files."), BorderLayout.NORTH);
        terminal.add(new JScrollPane(output), BorderLayout.CENTER);
        terminal.add(input, BorderLayout.SOUTH);
        terminal.setSize(700, 420);
        terminal.setLocation(nextWindowX(), nextWindowY());
        screen.add(terminal);
        terminal.setVisible(true);
        selectWindow(terminal);

        Runnable execute = () -> {
            String text = command.getText().trim();
            if (text.isEmpty()) return;
            command.setText("");
            output.append("$ " + text + "\n");
            run.setEnabled(false);
            Thread worker = new Thread(() -> {
                int exitCode = -1;
                try {
                    Process process = new ProcessBuilder(
                            "wsl.exe", "-d", distro, "--", "bash", "-lc", text)
                            .redirectErrorStream(true)
                            .start();
                    try (var reader = new java.io.BufferedReader(
                            new java.io.InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            String outputLine = line;
                            SwingUtilities.invokeLater(() -> output.append(outputLine + "\n"));
                        }
                    }
                    exitCode = process.waitFor();
                } catch (IOException e) {
                    String message = "Could not run command: " + e.getMessage();
                    SwingUtilities.invokeLater(() -> output.append(message + "\n"));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    SwingUtilities.invokeLater(() -> output.append("Command was interrupted.\n"));
                }
                int resultCode = exitCode;
                SwingUtilities.invokeLater(() -> {
                    if (resultCode >= 0) output.append("[exit code " + resultCode + "]\n");
                    run.setEnabled(true);
                });
            }, "wsl-command");
            worker.setDaemon(true);
            worker.start();
        };
        run.addActionListener(e -> execute.run());
        command.addActionListener(e -> execute.run());
        if (initialCommand != null) {
            command.setText(initialCommand);
            execute.run();
        }
    }

    private static String shellQuote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    private static int nextWindowX() {
        return 40 + (windowCount++ % 10) * 30;
    }

    private static int nextWindowY() {
        return 40 + (windowCount % 10) * 30;
    }

    private static void selectWindow(JInternalFrame window) {
        try {
            window.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            showError("Could not select the new window: " + e.getMessage());
        }
    }

    private static void showError(String message) {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                null, message, "JunkBox error", JOptionPane.ERROR_MESSAGE));
    }
}
