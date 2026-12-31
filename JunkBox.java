import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.CardLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.lang.management.ManagementFactory;
import java.nio.charset.Charset;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDesktopPane;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.ImageIcon;
import javax.swing.JInternalFrame;
import javax.swing.JColorChooser;
import javax.swing.JLayeredPane;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;

public class JunkBox {
    private static final Color BACKGROUND = new Color(20, 24, 36);
    private static final int PASSWORD_ITERATIONS = 310_000;
    private static final int HASH_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static int windowCount;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Properties adminSettings = loadProperties(adminConfigFile());
                String skipLogin = adminSettings.getProperty("skipLogin", "false").trim();
                if (!"true".equalsIgnoreCase(skipLogin) && !"false".equalsIgnoreCase(skipLogin)) {
                    throw new IOException("admin.properties must set skipLogin to true or false.");
                }
                if (Boolean.parseBoolean(skipLogin)) {
                    showDesktop("Admin");
                } else {
                    showLogin();
                }
            } catch (IOException e) {
                showError("Could not read admin.properties: " + e.getMessage());
                showLogin();
            }
        });
    }

    private static Path adminConfigFile() {
        return Paths.get(System.getProperty("user.dir")).toAbsolutePath().resolve("admin.properties");
    }

    private static void showLogin() {
        JFrame frame = new JFrame("JunkBox | Sign in");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(460, 440);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(BACKGROUND);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(30, 38, 30, 38));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 8, 0);

        JLabel title = new JLabel("JunkBox", JLabel.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 38));
        title.setForeground(Color.WHITE);
        c.gridy = 0;
        panel.add(title, c);

        JLabel subtitle = new JLabel("Sign in or create a local account", JLabel.CENTER);
        subtitle.setForeground(new Color(180, 190, 210));
        c.gridy = 1;
        panel.add(subtitle, c);

        JTextField username = new JTextField();
        username.setToolTipText("Username");
        c.gridy = 2;
        c.insets = new Insets(18, 0, 8, 0);
        panel.add(username, c);

        JPasswordField password = new JPasswordField();
        password.setToolTipText("Password");
        c.gridy = 3;
        c.insets = new Insets(8, 0, 14, 0);
        panel.add(password, c);

        JButton signIn = new JButton("Sign in");
        signIn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        c.gridy = 4;
        panel.add(signIn, c);

        JButton createAccount = new JButton("Create account");
        c.gridy = 5;
        c.insets = new Insets(6, 0, 8, 0);
        panel.add(createAccount, c);

        JLabel privacy = new JLabel(
                "<html><center>Passwords are stored only as salted hashes on this computer.<br>"
                        + "They cannot be recovered if forgotten.</center></html>",
                JLabel.CENTER);
        privacy.setForeground(new Color(145, 155, 175));
        privacy.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        c.gridy = 6;
        c.insets = new Insets(14, 0, 0, 0);
        panel.add(privacy, c);

        signIn.addActionListener(e -> {
            char[] secret = password.getPassword();
            password.setText("");
            try {
                String account = authenticate(username.getText(), secret);
                frame.dispose();
                showDesktop(account);
            } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
                showError("Could not verify the account: " + ex.getMessage());
            } finally {
                Arrays.fill(secret, '\0');
            }
        });
        password.addActionListener(e -> signIn.doClick());
        createAccount.addActionListener(e -> createAccount(frame));
        frame.add(panel);
        frame.setVisible(true);
    }

    private static void createAccount(JFrame owner) {
        JTextField username = new JTextField(18);
        JPasswordField password = new JPasswordField(18);
        JPasswordField confirm = new JPasswordField(18);
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 7, 7, 7);
        c.anchor = GridBagConstraints.LINE_START;
        c.gridx = 0;
        c.gridy = 0;
        form.add(new JLabel("Username"), c);
        c.gridx = 1;
        form.add(username, c);
        c.gridx = 0;
        c.gridy = 1;
        form.add(new JLabel("Password (12+ characters)"), c);
        c.gridx = 1;
        form.add(password, c);
        c.gridx = 0;
        c.gridy = 2;
        form.add(new JLabel("Confirm password"), c);
        c.gridx = 1;
        form.add(confirm, c);
        int result = JOptionPane.showConfirmDialog(
                owner, form, "Create local account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) {
            password.setText("");
            confirm.setText("");
            return;
        }

        char[] secret = password.getPassword();
        char[] confirmation = confirm.getPassword();
        password.setText("");
        confirm.setText("");
        try {
            registerAccount(username.getText(), secret, confirmation);
            JOptionPane.showMessageDialog(owner, "Account created. Sign in to continue.", "Account created",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | GeneralSecurityException | IllegalArgumentException ex) {
            showError("Could not create the account: " + ex.getMessage());
        } finally {
            Arrays.fill(secret, '\0');
            Arrays.fill(confirmation, '\0');
        }
    }

    private static String authenticate(String username, char[] password)
            throws IOException, GeneralSecurityException {
        String normalized = normalizeUsername(username);
        Properties accounts = loadProperties(accountFile());
        String record = accounts.getProperty(accountKey(normalized));
        if (record == null) {
            throw new IllegalArgumentException("Invalid username or password.");
        }
        String[] parts = record.split(":", -1);
        if (parts.length != 2) throw new IOException("The local account record is invalid.");
        byte[] salt = Base64.getDecoder().decode(parts[0]);
        byte[] expected = Base64.getDecoder().decode(parts[1]);
        byte[] actual = derivePasswordHash(password, salt);
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new IllegalArgumentException("Invalid username or password.");
        }
        return normalized;
    }

    private static void registerAccount(String username, char[] password, char[] confirmation)
            throws IOException, GeneralSecurityException {
        String normalized = normalizeUsername(username);
        if (password.length < 12) throw new IllegalArgumentException("Choose a password with at least 12 characters.");
        if (!Arrays.equals(password, confirmation)) throw new IllegalArgumentException("The passwords do not match.");

        Properties accounts = loadProperties(accountFile());
        String key = accountKey(normalized);
        if (accounts.containsKey(key)) throw new IllegalArgumentException("That username is already in use.");
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = derivePasswordHash(password, salt);
        accounts.setProperty(key, Base64.getEncoder().encodeToString(salt)
                + ":" + Base64.getEncoder().encodeToString(hash));
        saveProperties(accountFile(), accounts);
    }

    private static byte[] derivePasswordHash(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PASSWORD_ITERATIONS, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    private static String normalizeUsername(String username) {
        String normalized = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z0-9_.-]{3,24}")) {
            throw new IllegalArgumentException("Username must be 3-24 characters: letters, numbers, dot, dash, underscore.");
        }
        return normalized;
    }

    private static String accountKey(String username) {
        return "account." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(username.getBytes(StandardCharsets.UTF_8));
    }

    private static Path dataDirectory() throws IOException {
        String appData = System.getenv("APPDATA");
        Path root = appData == null || appData.isBlank()
                ? Paths.get(System.getProperty("user.home"), ".junkbox")
                : Paths.get(appData, "JunkBox");
        Files.createDirectories(root);
        return root;
    }

    private static Path accountFile() throws IOException {
        return dataDirectory().resolve("accounts.properties");
    }

    private static Path settingsFile(String username) throws IOException {
        return dataDirectory().resolve("settings-" + accountKey(username).substring("account.".length()) + ".properties");
    }

    private static Properties loadProperties(Path path) throws IOException {
        Properties properties = new Properties();
        if (Files.exists(path)) {
            try (var input = Files.newInputStream(path)) {
                properties.load(input);
            }
        }
        return properties;
    }

    private static void saveProperties(Path path, Properties properties) throws IOException {
        Path temporary = Files.createTempFile(path.getParent(), "junkbox-", ".tmp");
        try {
            try (var output = Files.newOutputStream(temporary)) {
                properties.store(output, null);
            }
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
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

    private static void showDesktop(String username) {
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

        Properties settings;
        try {
            settings = loadProperties(settingsFile(username));
        } catch (IOException e) {
            showError("Could not load your settings: " + e.getMessage());
            settings = new Properties();
        }
        Properties userSettings = settings;
        Color initialColor = parseColor(userSettings.getProperty("background.rgb"), new Color(40, 70, 110));
        String wallpaperPath = userSettings.getProperty("wallpaper.path");
        boolean initialVideo = "video".equals(userSettings.getProperty("wallpaper.kind"));
        Image initialWallpaper = initialVideo ? null : loadWallpaper(wallpaperPath);

        JFrame desk = new JFrame("JunkBox");
        desk.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        applyDisplayPreset(desk, userSettings.getProperty("display.preset", "full"));

        WallpaperPane screen = new WallpaperPane(initialColor, initialWallpaper);
        if (initialVideo && wallpaperPath != null && !wallpaperPath.isBlank()) {
            screen.setVideoWallpaper(Paths.get(wallpaperPath));
        }
        boolean initialAdminMode = Boolean.parseBoolean(userSettings.getProperty("admin.mode", "true"));
        AnimatedGearButton gear = new AnimatedGearButton();
        StartScreenViews startViews = createStartScreen(
                desk, screen, username, userSettings, gear, initialAdminMode);
        JPanel home = startViews.home;
        screen.add(home, JLayeredPane.PALETTE_LAYER);
        boolean[] settingsOpen = { false };
        Timer[] drawerAnimation = { null };
        Runnable[] toggleSettings = { () -> { } };
        JPanel settingsPanel = createSettingsPanel(
                desk, screen, username, userSettings,
                initialAdminMode,
                enabled -> {
                    userSettings.setProperty("admin.mode", Boolean.toString(enabled));
                    saveUserSettings(username, userSettings);
                    startViews.setAdminMode(enabled);
                },
                () -> toggleSettings[0].run());
        settingsPanel.setVisible(false);
        screen.add(settingsPanel, JLayeredPane.POPUP_LAYER);
        toggleSettings[0] = () -> toggleSettingsDrawer(
                screen, settingsPanel, gear, settingsOpen, drawerAnimation);
        gear.addActionListener(e -> toggleSettings[0].run());
        screen.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                home.setBounds(0, 0, screen.getWidth(), screen.getHeight());
                int drawerWidth = settingsDrawerWidth(screen);
                settingsPanel.setBounds(
                        settingsOpen[0] ? screen.getWidth() - drawerWidth : screen.getWidth(),
                        0,
                        drawerWidth,
                        screen.getHeight());
            }
        });
        home.setBounds(0, 0, screen.getWidth(), screen.getHeight());
        settingsPanel.setBounds(screen.getWidth(), 0, settingsDrawerWidth(screen), screen.getHeight());

        JPanel taskbar = new JPanel(new BorderLayout());
        taskbar.setBackground(BACKGROUND);
        taskbar.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        taskbar.setPreferredSize(new Dimension(0, 54));

        JPanel apps = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
        apps.setOpaque(false);
        JButton filesButton = new JButton("Linux Files");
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

        JButton signOut = new JButton("Sign out");
        signOut.addActionListener(e -> {
            desk.dispose();
            showLogin();
        });
        apps.add(signOut);

        DateTimeFormatter format = DateTimeFormatter.ofPattern("HH:mm");
        JLabel clock = new JLabel(LocalTime.now().format(format));
        clock.setForeground(Color.WHITE);
        clock.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        clock.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 15));
        Timer clockTimer = new Timer(1000, e -> clock.setText(LocalTime.now().format(format)));
        clockTimer.start();

        taskbar.add(apps, BorderLayout.WEST);
        taskbar.add(clock, BorderLayout.EAST);
        desk.add(taskbar, BorderLayout.SOUTH);
        desk.add(screen, BorderLayout.CENTER);
        desk.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                clockTimer.stop();
                screen.stopVideoWallpaper();
            }
        });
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

    private static StartScreenViews createStartScreen(
            JFrame owner,
            WallpaperPane screen,
            String username,
            Properties settings,
            AnimatedGearButton gear,
            boolean adminMode) {
        JPanel home = new JPanel(new BorderLayout(20, 20));
        home.setOpaque(false);
        home.setBorder(BorderFactory.createEmptyBorder(32, 42, 28, 42));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel title = new JLabel("Good to see you, " + username);
        title.setFont(new Font("Segoe UI", Font.BOLD, 34));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Your apps, games, and workspace");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        subtitle.setForeground(new Color(225, 230, 240));
        JPanel titles = new JPanel(new GridBagLayout());
        titles.setOpaque(false);
        GridBagConstraints headingConstraints = new GridBagConstraints();
        headingConstraints.gridx = 0;
        headingConstraints.gridy = 0;
        headingConstraints.anchor = GridBagConstraints.LINE_START;
        titles.add(title, headingConstraints);
        headingConstraints.gridy = 1;
        titles.add(subtitle, headingConstraints);
        heading.add(titles, BorderLayout.WEST);
        gear.setToolTipText("Settings");
        gear.setForeground(Color.WHITE);
        heading.add(gear, BorderLayout.EAST);
        home.add(heading, BorderLayout.NORTH);

        JPanel tiles = new JPanel(new java.awt.GridLayout(0, 3, 14, 14));
        tiles.setOpaque(false);
        JPanel desktopIcons = new JPanel(null);
        desktopIcons.setOpaque(false);
        desktopIcons.setPreferredSize(new Dimension(960, 620));

        addLauncherTile(tiles, "Notepad", "Quick notes", () -> openNotepad(screen));
        addDesktopIcon(desktopIcons, "\uD83D\uDCDD", "Notepad", () -> openNotepad(screen));
        addLauncherTile(tiles, "Calculator", "Everyday calculations", () -> openCalculator(screen));
        addDesktopIcon(desktopIcons, "\uD83D\uDCA1", "Calculator", () -> openCalculator(screen));
        addLauncherTile(tiles, "Add app or game", "Choose an installed .exe or shortcut",
                () -> addAppShortcut(owner, username, settings, tiles, desktopIcons));
        addDesktopIcon(desktopIcons, "\u2795", "Add app or game",
                () -> addAppShortcut(owner, username, settings, tiles, desktopIcons));
        addLauncherTile(tiles, "Browser", "Choose Brave or DuckDuckGo", () -> openBrowserMenu(owner));
        addDesktopIcon(desktopIcons, "\uD83C\uDF10", "Browser", () -> openBrowserMenu(owner));
        addLauncherTile(tiles, "Steam Store", "Browse games in Steam", () -> openSteamStore());
        addDesktopIcon(desktopIcons, "\uD83C\uDFAE", "Steam Store", () -> openSteamStore());
        addLauncherTile(tiles, "Install with Steam", "Install using a Steam App ID", () -> installSteamGame(owner));
        addDesktopIcon(desktopIcons, "\uD83D\uDCE5", "Install with Steam", () -> installSteamGame(owner));

        addSavedShortcuts(tiles, desktopIcons, settings);

        JScrollPane tileScroll = new JScrollPane(tiles);
        tileScroll.setBorder(BorderFactory.createEmptyBorder());
        tileScroll.setOpaque(false);
        tileScroll.getViewport().setOpaque(false);
        tileScroll.getVerticalScrollBar().setUnitIncrement(18);
        JScrollPane desktopScroll = new JScrollPane(desktopIcons);
        desktopScroll.setBorder(BorderFactory.createEmptyBorder());
        desktopScroll.setOpaque(false);
        desktopScroll.getViewport().setOpaque(false);
        desktopScroll.getVerticalScrollBar().setUnitIncrement(18);

        CardLayout modeLayout = new CardLayout();
        JPanel modeCards = new JPanel(modeLayout);
        modeCards.setOpaque(false);
        modeCards.add(tileScroll, "admin");
        modeCards.add(desktopScroll, "desktop");
        modeLayout.show(modeCards, adminMode ? "admin" : "desktop");
        home.add(modeCards, BorderLayout.CENTER);

        JLabel footer = new JLabel(adminMode
                ? "Select a tile to open it. Add shortcuts for installed Windows apps and games."
                : "Drag icons to arrange your desktop. Double-click an icon to open it.");
        footer.setForeground(Color.WHITE);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        home.add(footer, BorderLayout.SOUTH);
        return new StartScreenViews(home, modeLayout, modeCards, footer, adminMode);
    }

    private static void addDesktopIcon(JPanel desktop, String symbol, String title, Runnable action) {
        JPanel icon = new JPanel(new BorderLayout(4, 4));
        icon.setOpaque(false);
        icon.setName(title);
        JLabel image = new JLabel(symbol, JLabel.CENTER);
        image.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 34));
        image.setForeground(Color.WHITE);
        JLabel caption = new JLabel(title, JLabel.CENTER);
        caption.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        caption.setForeground(Color.WHITE);
        icon.add(image, BorderLayout.CENTER);
        icon.add(caption, BorderLayout.SOUTH);
        icon.setBounds(24, 24, 118, 98);
        icon.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));

        MouseAdapter mouse = new MouseAdapter() {
            private int pressX;
            private int pressY;
            private int startX;
            private int startY;
            private boolean dragged;

            @Override
            public void mousePressed(MouseEvent event) {
                pressX = event.getXOnScreen();
                pressY = event.getYOnScreen();
                startX = icon.getX();
                startY = icon.getY();
                dragged = false;
                desktop.setComponentZOrder(icon, 0);
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                int dx = event.getXOnScreen() - pressX;
                int dy = event.getYOnScreen() - pressY;
                if (Math.abs(dx) + Math.abs(dy) > 4) dragged = true;
                if (dragged) {
                    int maxX = Math.max(0, desktop.getWidth() - icon.getWidth());
                    int maxY = Math.max(0, desktop.getHeight() - icon.getHeight());
                    icon.setLocation(
                            Math.max(0, Math.min(maxX, startX + dx)),
                            Math.max(0, Math.min(maxY, startY + dy)));
                }
            }

            @Override
            public void mouseClicked(MouseEvent event) {
                if (!dragged && event.getClickCount() >= 2) action.run();
            }
        };
        icon.addMouseListener(mouse);
        icon.addMouseMotionListener(mouse);
        image.addMouseListener(mouse);
        image.addMouseMotionListener(mouse);
        caption.addMouseListener(mouse);
        caption.addMouseMotionListener(mouse);
        desktop.add(icon);
        int index = desktop.getComponentCount() - 1;
        icon.setLocation(24 + (index % 6) * 142, 24 + (index / 6) * 122);
    }

    private static final class StartScreenViews {
        private final JPanel home;
        private final CardLayout modeLayout;
        private final JPanel modeCards;
        private final JLabel footer;

        private StartScreenViews(
                JPanel home, CardLayout modeLayout, JPanel modeCards, JLabel footer, boolean adminMode) {
            this.home = home;
            this.modeLayout = modeLayout;
            this.modeCards = modeCards;
            this.footer = footer;
            setAdminMode(adminMode);
        }

        private void setAdminMode(boolean enabled) {
            modeLayout.show(modeCards, enabled ? "admin" : "desktop");
            footer.setText(enabled
                    ? "Select a tile to open it. Add shortcuts for installed Windows apps and games."
                    : "Drag icons to arrange your desktop. Double-click an icon to open it.");
            modeCards.revalidate();
            modeCards.repaint();
        }
    }

    private static JPanel createSettingsPanel(
            JFrame owner,
            WallpaperPane screen,
            String username,
            Properties settings,
            boolean adminMode,
            Consumer<Boolean> modeChanged,
            Runnable closeAction) {
        JPanel drawer = new JPanel(new BorderLayout(0, 12));
        drawer.setBackground(new Color(22, 27, 41));
        drawer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(255, 255, 255, 90)),
                BorderFactory.createEmptyBorder(20, 20, 20, 20)));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel title = new JLabel("Settings");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        JButton close = new JButton("\u00d7");
        close.setToolTipText("Close settings");
        close.setFont(new Font("Segoe UI", Font.PLAIN, 24));
        close.addActionListener(e -> closeAction.run());
        heading.add(title, BorderLayout.WEST);
        heading.add(close, BorderLayout.EAST);
        drawer.add(heading, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));

        addSettingsSection(content, "DESKTOP MODE");
        JCheckBox adminModeToggle = new JCheckBox("Admin Mode (classic tile layout)", adminMode);
        adminModeToggle.setOpaque(false);
        adminModeToggle.setForeground(new Color(220, 226, 238));
        adminModeToggle.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        adminModeToggle.setToolTipText("Changes desktop appearance only; login bypass is controlled separately.");
        adminModeToggle.addActionListener(e -> modeChanged.accept(adminModeToggle.isSelected()));
        content.add(adminModeToggle);
        content.add(javax.swing.Box.createVerticalStrut(8));

        addSettingsSection(content, "APPEARANCE");
        JButton wallpaper = new JButton("Wallpaper and live wallpaper...");
        wallpaper.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        wallpaper.addActionListener(e -> chooseWallpaper(owner, screen, username, settings));
        content.add(wallpaper);
        content.add(javax.swing.Box.createVerticalStrut(8));
        JButton background = new JButton("Background color...");
        background.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        background.addActionListener(e -> chooseBackgroundColor(owner, screen, username, settings));
        content.add(background);

        addSettingsSection(content, "SCREEN SIZE");
        JComboBox<String> displayMode = new JComboBox<>(new String[] {
            "Fit to screen",
            "Low - 720p (1280 x 720)",
            "Medium - 1080p (1920 x 1080)"
        });
        String savedMode = settings.getProperty("display.preset", "full");
        displayMode.setSelectedIndex("low".equals(savedMode) ? 1 : "medium".equals(savedMode) ? 2 : 0);
        displayMode.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        content.add(displayMode);
        content.add(javax.swing.Box.createVerticalStrut(6));
        JButton applyDisplay = new JButton("Apply screen size");
        applyDisplay.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        applyDisplay.addActionListener(e -> {
            String selected = (String) displayMode.getSelectedItem();
            String preset = selected != null && selected.startsWith("Low") ? "low"
                    : selected != null && selected.startsWith("Medium") ? "medium" : "full";
            settings.setProperty("display.preset", preset);
            saveUserSettings(username, settings);
            applyDisplayPreset(owner, preset);
        });
        content.add(applyDisplay);

        addSettingsSection(content, "WI-FI AND BLUETOOTH");
        JLabel wifiStatus = settingsStatusLabel("Wi-Fi: status not checked");
        JLabel bluetoothStatus = settingsStatusLabel("Bluetooth adapter: status not checked");
        content.add(wifiStatus);
        content.add(bluetoothStatus);
        JButton refreshStatus = new JButton("Refresh status");
        refreshStatus.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        refreshStatus.addActionListener(e -> refreshWirelessStatus(wifiStatus, bluetoothStatus));
        content.add(refreshStatus);
        content.add(javax.swing.Box.createVerticalStrut(6));
        JButton wifiSettings = new JButton("Open Wi-Fi settings");
        wifiSettings.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        wifiSettings.addActionListener(e -> openWindowsSettings("ms-settings:network-wifi"));
        content.add(wifiSettings);
        JButton bluetoothSettings = new JButton("Open Bluetooth settings");
        bluetoothSettings.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        bluetoothSettings.addActionListener(e -> openWindowsSettings("ms-settings:bluetooth"));
        content.add(bluetoothSettings);

        addSettingsSection(content, "ABOUT THIS COMPUTER");
        JTextArea computerInfo = new JTextArea(computerInformation());
        computerInfo.setEditable(false);
        computerInfo.setFocusable(false);
        computerInfo.setOpaque(false);
        computerInfo.setForeground(new Color(220, 226, 238));
        computerInfo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        computerInfo.setLineWrap(true);
        computerInfo.setWrapStyleWord(true);
        computerInfo.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        content.add(computerInfo);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        drawer.add(scroll, BorderLayout.CENTER);
        return drawer;
    }

    private static void addSettingsSection(JPanel content, String text) {
        JLabel section = new JLabel(text);
        section.setForeground(new Color(155, 177, 215));
        section.setFont(new Font("Segoe UI", Font.BOLD, 12));
        section.setBorder(BorderFactory.createEmptyBorder(18, 0, 8, 0));
        section.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        content.add(section);
    }

    private static JLabel settingsStatusLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(new Color(220, 226, 238));
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        label.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        return label;
    }

    private static void refreshWirelessStatus(JLabel wifiStatus, JLabel bluetoothStatus) {
        wifiStatus.setText("Wi-Fi: checking...");
        bluetoothStatus.setText("Bluetooth adapter: checking...");
        Thread worker = new Thread(() -> {
            String wifi = queryWifiStatus();
            String bluetooth = queryBluetoothStatus();
            SwingUtilities.invokeLater(() -> {
                wifiStatus.setText(wifi);
                bluetoothStatus.setText(bluetooth);
            });
        }, "wireless-status");
        worker.setDaemon(true);
        worker.start();
    }

    private static String queryWifiStatus() {
        try {
            Process process = new ProcessBuilder("netsh.exe", "wlan", "show", "interfaces")
                    .redirectErrorStream(true)
                    .start();
            String output = new String(process.getInputStream().readAllBytes(), Charset.defaultCharset());
            int exitCode = process.waitFor();
            if (exitCode != 0) return "Wi-Fi: status unavailable";
            Matcher state = Pattern.compile("(?im)^\\s*State\\s*:\\s*(.+?)\\s*$").matcher(output);
            return state.find() ? "Wi-Fi: " + state.group(1) : "Wi-Fi: see Windows Settings";
        } catch (IOException e) {
            return "Wi-Fi: status unavailable";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "Wi-Fi: status check interrupted";
        }
    }

    private static String queryBluetoothStatus() {
        String script = "$devices = Get-PnpDevice -Class Bluetooth -ErrorAction SilentlyContinue; "
                + "if (-not $devices) { 'No adapter detected' } "
                + "elseif ($devices.Status -contains 'OK') { 'Adapter available' } "
                + "else { 'Adapter needs attention' }";
        try {
            Process process = new ProcessBuilder(
                    "powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script)
                    .redirectErrorStream(true)
                    .start();
            String output = new String(process.getInputStream().readAllBytes(), Charset.defaultCharset()).trim();
            int exitCode = process.waitFor();
            if (exitCode != 0 || output.isEmpty()) return "Bluetooth adapter: status unavailable";
            return "Bluetooth adapter: " + output;
        } catch (IOException e) {
            return "Bluetooth adapter: status unavailable";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "Bluetooth adapter: status check interrupted";
        }
    }

    private static String computerInformation() {
        Runtime runtime = Runtime.getRuntime();
        File userHome = new File(System.getProperty("user.home"));
        String memory = "not available";
        java.lang.management.OperatingSystemMXBean operatingSystem =
                ManagementFactory.getOperatingSystemMXBean();
        if (operatingSystem instanceof com.sun.management.OperatingSystemMXBean extended) {
            memory = formatBytes(extended.getTotalMemorySize()) + " total, "
                    + formatBytes(extended.getFreeMemorySize()) + " available";
        }
        return "OS: " + System.getProperty("os.name") + " " + System.getProperty("os.version")
                + "\nArchitecture: " + System.getProperty("os.arch")
                + "\nJava: " + System.getProperty("java.version")
                + "\nProcessor cores: " + runtime.availableProcessors()
                + "\nPhysical memory: " + memory
                + "\nFree disk: " + formatBytes(userHome.getUsableSpace());
    }

    private static String formatBytes(long bytes) {
        return String.format(Locale.ROOT, "%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private static int settingsDrawerWidth(WallpaperPane screen) {
        return Math.min(420, Math.max(0, screen.getWidth()));
    }

    private static void toggleSettingsDrawer(
            WallpaperPane screen,
            JPanel drawer,
            AnimatedGearButton gear,
            boolean[] openState,
            Timer[] animation) {
        boolean opening = !openState[0];
        openState[0] = opening;
        if (opening) drawer.setVisible(true);
        if (animation[0] != null) animation[0].stop();
        int targetAngle = opening ? 90 : 0;
        animation[0] = new Timer(15, e -> {
            int width = settingsDrawerWidth(screen);
            int targetX = opening ? screen.getWidth() - width : screen.getWidth();
            int difference = targetX - drawer.getX();
            if (Math.abs(difference) <= 5) {
                drawer.setBounds(targetX, 0, width, screen.getHeight());
            } else {
                drawer.setLocation(drawer.getX() + difference / 4, 0);
                drawer.setSize(width, screen.getHeight());
            }
            if (gear != null) gear.moveToward(targetAngle, 12);
            if (drawer.getX() == targetX) {
                ((Timer) e.getSource()).stop();
                if (!opening) drawer.setVisible(false);
            }
        });
        animation[0].start();
    }

    private static void applyDisplayPreset(JFrame frame, String preset) {
        if (!"low".equals(preset) && !"medium".equals(preset)) {
            frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            return;
        }
        int width = "low".equals(preset) ? 1280 : 1920;
        int height = "low".equals(preset) ? 720 : 1080;
        Rectangle available = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        frame.setExtendedState(JFrame.NORMAL);
        frame.setSize(Math.min(width, available.width), Math.min(height, available.height));
        frame.setLocationRelativeTo(null);
    }

    private static void openWindowsSettings(String settingsUri) {
        try {
            new ProcessBuilder("cmd.exe", "/c", "start", "", settingsUri).start();
        } catch (IOException e) {
            showError("Could not open Windows Settings: " + e.getMessage());
        }
    }

    private static void addLauncherTile(JPanel tiles, String title, String description, Runnable action) {
        String label = "<html><center><b>" + escapeHtml(title) + "</b><br><font size='3'>"
                + escapeHtml(description) + "</font></center></html>";
        JButton tile = new JButton(label);
        tile.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        tile.setForeground(new Color(24, 32, 48));
        tile.setBackground(new Color(245, 247, 252));
        tile.setFocusPainted(false);
        tile.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 255, 255, 180), 1, true),
                BorderFactory.createEmptyBorder(16, 14, 16, 14)));
        tile.setPreferredSize(new Dimension(205, 105));
        tile.addActionListener(e -> action.run());
        tiles.add(tile);
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static void addAppShortcut(
            JFrame owner, String username, Properties settings, JPanel tiles, JPanel desktopIcons) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose an installed app or game");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        chooser.setFileFilter(new FileNameExtensionFilter("Windows apps and shortcuts (*.exe, *.lnk)", "exe", "lnk"));
        if (chooser.showOpenDialog(owner) != JFileChooser.APPROVE_OPTION) return;
        File selected = chooser.getSelectedFile();
        if (!selected.isFile()) {
            showError("Choose an existing application or shortcut file.");
            return;
        }
        String extension = selected.getName().toLowerCase(Locale.ROOT);
        if (!extension.endsWith(".exe") && !extension.endsWith(".lnk")) {
            showError("Choose a Windows .exe or .lnk file.");
            return;
        }
        int count;
        try {
            count = Integer.parseInt(settings.getProperty("shortcut.count", "0"));
        } catch (NumberFormatException e) {
            showError("The saved shortcut list is invalid; no shortcut was added.");
            return;
        }
        settings.setProperty("shortcut." + count, selected.getAbsolutePath());
        settings.setProperty("shortcut.count", Integer.toString(count + 1));
        try {
            saveProperties(settingsFile(username), settings);
        } catch (IOException e) {
            showError("Could not save the shortcut: " + e.getMessage());
            settings.remove("shortcut." + count);
            settings.setProperty("shortcut.count", Integer.toString(count));
            return;
        }
        addShortcutTile(tiles, desktopIcons, selected);
        tiles.revalidate();
        tiles.repaint();
    }

    private static void addSavedShortcuts(JPanel tiles, JPanel desktopIcons, Properties settings) {
        int count;
        try {
            count = Integer.parseInt(settings.getProperty("shortcut.count", "0"));
        } catch (NumberFormatException e) {
            showError("The saved shortcut list is invalid.");
            return;
        }
        for (int i = 0; i < count; i++) {
            String path = settings.getProperty("shortcut." + i);
            if (path == null) continue;
            File app = new File(path);
            if (app.isFile()) {
                addShortcutTile(tiles, desktopIcons, app);
            } else {
                showError("A saved app shortcut no longer exists: " + app.getName());
            }
        }
    }

    private static void addShortcutTile(JPanel tiles, JPanel desktopIcons, File app) {
        addLauncherTile(tiles, app.getName(), app.getAbsolutePath(), () -> launchWindowsApp(app));
        addDesktopIcon(desktopIcons, "\uD83D\uDCC1", app.getName(), () -> launchWindowsApp(app));
    }

    private static void launchWindowsApp(File app) {
        try {
            if (app.getName().toLowerCase(Locale.ROOT).endsWith(".lnk")) {
                if (!Desktop.isDesktopSupported()) throw new IOException("Windows shortcut launching is unavailable.");
                Desktop.getDesktop().open(app);
            } else {
                new ProcessBuilder(app.getAbsolutePath())
                        .directory(app.getParentFile())
                        .start();
            }
        } catch (IOException | UnsupportedOperationException e) {
            showError("Could not launch " + app.getName() + ": " + e.getMessage());
        }
    }

    private static void openSteamStore() {
        openExternalUri(URI.create("https://store.steampowered.com/"));
    }

    private static void openBrowserMenu(JFrame owner) {
        Path brave = findBraveExecutable();
        if (brave == null) {
            int choice = JOptionPane.showConfirmDialog(
                    owner,
                    "Brave was not found in its usual install locations. Open DuckDuckGo in your default browser?",
                    "Browser",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                openExternalUri(URI.create("https://duckduckgo.com/"));
            }
            return;
        }

        Object[] options = { "Brave", "DuckDuckGo", "Cancel" };
        int choice = JOptionPane.showOptionDialog(
                owner,
                "Choose a browser destination.",
                "Open Browser",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE,
                null,
                options,
                options[0]);
        if (choice == 0) {
            try {
                new ProcessBuilder(brave.toString(), "https://search.brave.com/").start();
            } catch (IOException e) {
                showError("Could not launch Brave: " + e.getMessage());
            }
        } else if (choice == 1) {
            openExternalUri(URI.create("https://duckduckgo.com/"));
        }
    }

    private static Path findBraveExecutable() {
        String[] roots = {
            System.getenv("ProgramFiles"),
            System.getenv("ProgramFiles(x86)"),
            System.getenv("LOCALAPPDATA")
        };
        for (String root : roots) {
            if (root == null || root.isBlank()) continue;
            Path candidate = Paths.get(root, "BraveSoftware", "Brave-Browser", "Application", "brave.exe");
            if (Files.isRegularFile(candidate)) return candidate;
        }
        return null;
    }

    private static void installSteamGame(JFrame owner) {
        String appId = JOptionPane.showInputDialog(owner,
                "Enter the game's numeric Steam App ID. Steam will handle the download and installation.",
                "Install with Steam", JOptionPane.QUESTION_MESSAGE);
        if (appId == null) return;
        String normalized = appId.trim();
        if (!normalized.matches("[0-9]{1,12}")) {
            showError("Steam App ID must contain only digits.");
            return;
        }
        openExternalUri(URI.create("steam://install/" + normalized));
    }

    private static void openExternalUri(URI uri) {
        try {
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                throw new IOException("This system cannot open external links.");
            }
            Desktop.getDesktop().browse(uri);
        } catch (IOException | UnsupportedOperationException e) {
            showError("Could not open " + uri + ". Make sure Steam or a web browser is installed. " + e.getMessage());
        }
    }

    private static void chooseWallpaper(
            JFrame owner, WallpaperPane screen, String username, Properties settings) {
        Object[] options = { "Choose image or GIF", "Choose video", "Remove wallpaper", "Cancel" };
        int choice = JOptionPane.showOptionDialog(owner, "Change the desktop wallpaper.", "Wallpaper",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (choice == 3 || choice < 0) return;
        if (choice == 2) {
            screen.setWallpaper(null);
            settings.remove("wallpaper.path");
            settings.remove("wallpaper.kind");
            saveUserSettings(username, settings);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        boolean video = choice == 1;
        chooser.setDialogTitle(video ? "Choose an MP4 video wallpaper" : "Choose an image or GIF wallpaper");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(video
                ? new FileNameExtensionFilter("MP4 video files", "mp4", "m4v")
                : new FileNameExtensionFilter("Image and animated GIF files", "png", "jpg", "jpeg", "bmp", "gif"));
        if (chooser.showOpenDialog(owner) != JFileChooser.APPROVE_OPTION) return;
        File selected = chooser.getSelectedFile();
        try {
            if (!selected.isFile()) throw new IOException("Choose an existing file.");
            if (video) {
                screen.setVideoWallpaper(selected.toPath());
                settings.setProperty("wallpaper.kind", "video");
            } else {
                Image image = loadWallpaper(selected.getAbsolutePath());
                screen.setWallpaper(image);
                settings.setProperty("wallpaper.kind", "image");
            }
            settings.setProperty("wallpaper.path", selected.getAbsolutePath());
            saveUserSettings(username, settings);
        } catch (IOException e) {
            showError("Could not load the wallpaper: " + e.getMessage());
        }
    }

    private static Image loadWallpaper(String path) {
        if (path == null || path.isBlank()) return null;
        ImageIcon icon = new ImageIcon(path);
        if (icon.getIconWidth() <= 0 || icon.getIconHeight() <= 0) {
            showError("Could not load the saved wallpaper image.");
            return null;
        }
        return icon.getImage();
    }

    private static void chooseBackgroundColor(
            JFrame owner, WallpaperPane screen, String username, Properties settings) {
        Color selected = JColorChooser.showDialog(owner, "Choose desktop background color", screen.getThemeColor());
        if (selected == null) return;
        screen.setThemeColor(selected);
        settings.setProperty("background.rgb", Integer.toString(selected.getRGB()));
        saveUserSettings(username, settings);
    }

    private static Color parseColor(String value, Color fallback) {
        if (value == null) return fallback;
        try {
            return new Color(Integer.parseInt(value));
        } catch (NumberFormatException e) {
            showError("The saved background color is invalid; using the default.");
            return fallback;
        }
    }

    private static void saveUserSettings(String username, Properties settings) {
        try {
            saveProperties(settingsFile(username), settings);
        } catch (IOException e) {
            showError("Could not save your settings: " + e.getMessage());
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
        screen.add(note, JLayeredPane.PALETTE_LAYER);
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
        screen.add(calculator, JLayeredPane.PALETTE_LAYER);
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
        screen.add(terminal, JLayeredPane.PALETTE_LAYER);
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

    private static final class AnimatedGearButton extends JButton {
        private static final long serialVersionUID = 1L;
        private double angle;

        private AnimatedGearButton() {
            setPreferredSize(new Dimension(48, 48));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFont(new Font("Segoe UI Symbol", Font.PLAIN, 30));
        }

        private void moveToward(int target, int step) {
            if (angle < target) angle = Math.min(target, angle + step);
            else if (angle > target) angle = Math.max(target, angle - step);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getForeground());
                g.setFont(getFont());
                g.rotate(Math.toRadians(angle), getWidth() / 2.0, getHeight() / 2.0);
                String symbol = "\u2699";
                int x = (getWidth() - g.getFontMetrics().stringWidth(symbol)) / 2;
                int y = (getHeight() + g.getFontMetrics().getAscent()
                        - g.getFontMetrics().getDescent()) / 2;
                g.drawString(symbol, x, y);
            } finally {
                g.dispose();
            }
        }
    }

    private static final class VideoWallpaper extends JFXPanel {
        private static final long serialVersionUID = 1L;
        private MediaPlayer player;

        private VideoWallpaper(Path path) {
            setOpaque(true);
            setBackground(Color.BLACK);
            Platform.runLater(() -> {
                try {
                    Media media = new Media(path.toUri().toString());
                    MediaPlayer created = new MediaPlayer(media);
                    player = created;
                    created.setCycleCount(MediaPlayer.INDEFINITE);
                    created.setMute(true);
                    created.setOnError(() -> {
                        MediaException error = created.getError();
                        showError("Video wallpaper could not play: "
                                + (error == null ? "unsupported video or codec" : error.getMessage()));
                    });

                    MediaView view = new MediaView(created);
                    view.setPreserveRatio(true);
                    StackPane root = new StackPane(view);
                    root.setStyle("-fx-background-color: black;");
                    view.fitWidthProperty().bind(root.widthProperty());
                    view.fitHeightProperty().bind(root.heightProperty());
                    setScene(new Scene(root));
                    created.setOnReady(created::play);
                } catch (MediaException | IllegalArgumentException e) {
                    showError("Video wallpaper could not be opened: " + e.getMessage());
                }
            });
        }

        private void stopPlayback() {
            Platform.runLater(() -> {
                if (player != null) {
                    player.stop();
                    player.dispose();
                    player = null;
                }
            });
        }
    }

    private static final class WallpaperPane extends JDesktopPane {
        private static final long serialVersionUID = 1L;
        private Color themeColor;
        private transient Image wallpaper;
        private VideoWallpaper videoWallpaper;
        private TintOverlay videoTint;

        private WallpaperPane(Color themeColor, Image wallpaper) {
            this.themeColor = themeColor;
            this.wallpaper = wallpaper;
            setBackground(themeColor);
            setOpaque(true);
            setLayout(null);
            addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    if (videoWallpaper != null) {
                        videoWallpaper.setBounds(0, 0, getWidth(), getHeight());
                        videoTint.setBounds(0, 0, getWidth(), getHeight());
                    }
                }
            });
        }

        private Color getThemeColor() {
            return themeColor;
        }

        private void setThemeColor(Color color) {
            themeColor = color;
            setBackground(color);
            if (videoTint != null) videoTint.setColor(color);
            repaint();
        }

        private void setWallpaper(Image image) {
            stopVideoWallpaper();
            wallpaper = image;
            repaint();
        }

        private void setVideoWallpaper(Path path) {
            stopVideoWallpaper();
            wallpaper = null;
            videoWallpaper = new VideoWallpaper(path);
            videoTint = new TintOverlay(themeColor);
            videoWallpaper.setBounds(0, 0, getWidth(), getHeight());
            videoTint.setBounds(0, 0, getWidth(), getHeight());
            add(videoWallpaper, JLayeredPane.DEFAULT_LAYER);
            add(videoTint, JLayeredPane.DEFAULT_LAYER);
            setPosition(videoTint, 0);
            setPosition(videoWallpaper, 1);
            revalidate();
            repaint();
        }

        private void stopVideoWallpaper() {
            if (videoWallpaper == null) return;
            VideoWallpaper current = videoWallpaper;
            TintOverlay currentTint = videoTint;
            videoWallpaper = null;
            videoTint = null;
            remove(current);
            remove(currentTint);
            current.stopPlayback();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                if (wallpaper == null) {
                    g.setColor(themeColor);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    return;
                }
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                double scale = Math.max(
                        (double) getWidth() / wallpaper.getWidth(this),
                        (double) getHeight() / wallpaper.getHeight(this));
                int width = (int) Math.ceil(wallpaper.getWidth(this) * scale);
                int height = (int) Math.ceil(wallpaper.getHeight(this) * scale);
                int x = (getWidth() - width) / 2;
                int y = (getHeight() - height) / 2;
                g.drawImage(wallpaper, x, y, width, height, this);
                g.setColor(new Color(themeColor.getRed(), themeColor.getGreen(), themeColor.getBlue(), 72));
                g.fillRect(0, 0, getWidth(), getHeight());
            } finally {
                g.dispose();
            }
        }

        private static final class TintOverlay extends JPanel {
            private static final long serialVersionUID = 1L;
            private Color color;

            private TintOverlay(Color color) {
                this.color = color;
                setOpaque(false);
            }

            private void setColor(Color color) {
                this.color = color;
                repaint();
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 72));
                    g.fillRect(0, 0, getWidth(), getHeight());
                } finally {
                    g.dispose();
                }
            }
        }
    }
}
