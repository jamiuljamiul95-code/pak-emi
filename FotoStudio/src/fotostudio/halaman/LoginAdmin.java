package fotostudio.halaman;

import Entity.Admin;
import Imple.AdminImple;
import Interface.AdminInterface;
import fotostudio.AdminSession;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Halaman Login Admin dengan tema Dark Elegant.
 * Memverifikasi username & password terhadap tabel {@code admin}
 * menggunakan {@code PasswordUtil} (PBKDF2WithHmacSHA256).
 *
 * <p>Tidak menyediakan registrasi admin publik.</p>
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Form ini ditulis secara programatik
 * (belum memiliki metadata XML {@code .form}), sehingga belum dapat diedit
 * langsung melalui tab <i>Design</i> NetBeans.</p>
 */
public class LoginAdmin extends JFrame {

    public static final Color DARK_BG = new Color(0x17, 0x17, 0x19);
    public static final Color DARK_SIDEBAR = new Color(0x20, 0x20, 0x24);
    public static final Color DARK_CARD = new Color(0x29, 0x29, 0x2E);
    public static final Color DARK_BORDER = new Color(0x3A, 0x3A, 0x42);
    public static final Color DARK_WHITE = new Color(0xFF, 0xFF, 0xFF);
    public static final Color DARK_PINK = new Color(0xD8, 0xA7, 0xA7);
    public static final Color DARK_PINK_HOVER = new Color(0xC6, 0x8F, 0x8F);
    public static final Color DARK_MUTED = new Color(0xAA, 0xA6, 0xA6);
    public static final Color DARK_ERROR = new Color(0xE8, 0x7A, 0x7A);

    private final JFrame halamanSebelumnya;
    private final AdminInterface adminDao;

    private final JTextField txtUsername;
    private final JPasswordField txtPassword;
    private final JLabel lblError;
    private final RoundedButton btnLogin;
    private final RoundedButton btnKembali;

    public LoginAdmin() {
        this(null, new AdminImple());
    }

    public LoginAdmin(JFrame halamanSebelumnya) {
        this(halamanSebelumnya, new AdminImple());
    }

    public LoginAdmin(JFrame halamanSebelumnya, AdminInterface adminDao) {
        this.halamanSebelumnya = halamanSebelumnya;
        this.adminDao = adminDao != null ? adminDao : new AdminImple();

        setTitle("FotoStudio — Login Admin");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(540, 560));
        setSize(680, 620);
        setLocationRelativeTo(halamanSebelumnya);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                kembali();
            }
        });

        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(DARK_BG);
        setContentPane(root);

        DarkCardPanel card = new DarkCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(34, 36, 32, 36));
        card.setPreferredSize(new Dimension(420, 480));
        card.setMaximumSize(new Dimension(420, 520));

        // Monogram FS
        JLabel monogram = new JLabel("FS", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(DARK_PINK);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        monogram.setFont(new Font("Serif", Font.BOLD, 22));
        monogram.setForeground(DARK_BG);
        monogram.setPreferredSize(new Dimension(54, 54));
        monogram.setMaximumSize(new Dimension(54, 54));
        monogram.setAlignmentX(CENTER_ALIGNMENT);

        JLabel title = new JLabel("Login Admin");
        title.setFont(new Font("Serif", Font.BOLD, 26));
        title.setForeground(DARK_WHITE);
        title.setAlignmentX(CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Masuk untuk mengelola booking dan verifikasi pembayaran");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(DARK_MUTED);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);

        card.add(monogram);
        card.add(Box.createVerticalStrut(14));
        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(26));

        JLabel lblUser = createFieldLabel("Username");
        txtUsername = new JTextField();
        styleDarkField(txtUsername);

        JLabel lblPass = createFieldLabel("Password");
        txtPassword = new JPasswordField();
        styleDarkField(txtPassword);

        char defaultEcho = txtPassword.getEchoChar();
        JCheckBox chkShowPass = new JCheckBox("Tampilkan password");
        chkShowPass.setOpaque(false);
        chkShowPass.setFont(new Font("SansSerif", Font.PLAIN, 12));
        chkShowPass.setForeground(DARK_MUTED);
        chkShowPass.setFocusPainted(false);
        chkShowPass.setAlignmentX(LEFT_ALIGNMENT);
        chkShowPass.addActionListener(e ->
                txtPassword.setEchoChar(chkShowPass.isSelected() ? (char) 0 : defaultEcho)
        );

        lblError = new JLabel(" ");
        lblError.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblError.setForeground(DARK_ERROR);
        lblError.setAlignmentX(LEFT_ALIGNMENT);

        btnLogin = new RoundedButton("Masuk ke Dashboard", DARK_PINK, DARK_BG, DARK_PINK);
        btnLogin.setHoverBackground(DARK_PINK_HOVER);
        btnLogin.setHoverForeground(DARK_BG);
        btnLogin.setAlignmentX(LEFT_ALIGNMENT);
        btnLogin.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnLogin.setPreferredSize(new Dimension(340, 42));
        btnLogin.addActionListener(e -> prosesLogin());

        btnKembali = new RoundedButton("← Kembali", DARK_SIDEBAR, DARK_MUTED, DARK_BORDER);
        btnKembali.setHoverBackground(DARK_BORDER);
        btnKembali.setHoverForeground(DARK_WHITE);
        btnKembali.setAlignmentX(LEFT_ALIGNMENT);
        btnKembali.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnKembali.setPreferredSize(new Dimension(340, 38));
        btnKembali.addActionListener(e -> kembali());

        txtUsername.addActionListener(e -> txtPassword.requestFocusInWindow());
        txtPassword.addActionListener(e -> prosesLogin());

        card.add(lblUser);
        card.add(Box.createVerticalStrut(6));
        card.add(txtUsername);
        card.add(Box.createVerticalStrut(14));
        card.add(lblPass);
        card.add(Box.createVerticalStrut(6));
        card.add(txtPassword);
        card.add(Box.createVerticalStrut(8));
        card.add(chkShowPass);
        card.add(Box.createVerticalStrut(10));
        card.add(lblError);
        card.add(Box.createVerticalStrut(12));
        card.add(btnLogin);
        card.add(Box.createVerticalStrut(10));
        card.add(btnKembali);

        root.add(card);
    }

    private void prosesLogin() {
        String username = txtUsername.getText() != null ? txtUsername.getText().trim() : "";
        char[] passwordChars = txtPassword.getPassword();

        if (username.isEmpty() || passwordChars == null || passwordChars.length == 0) {
            if (passwordChars != null) {
                Arrays.fill(passwordChars, '\0');
            }
            lblError.setText("Username dan password wajib diisi.");
            return;
        }

        String plainPassword = new String(passwordChars);
        Arrays.fill(passwordChars, '\0');

        btnLogin.setEnabled(false);
        btnKembali.setEnabled(false);
        btnLogin.setText("Memverifikasi...");
        lblError.setText(" ");

        SwingWorker<Optional<Admin>, Void> worker = new SwingWorker<>() {
            @Override
            protected Optional<Admin> doInBackground() throws SQLException {
                Optional<Admin> opt = adminDao.authenticate(username, plainPassword);
                if (opt.isPresent()) {
                    Admin admin = opt.get();
                    adminDao.logActivity(
                            admin.getIdAdmin(),
                            "LOGIN_ADMIN",
                            "AUTH",
                            admin.getUsername(),
                            "Admin " + admin.getUsername() + " berhasil masuk ke dashboard."
                    );
                }
                return opt;
            }

            @Override
            protected void done() {
                btnLogin.setEnabled(true);
                btnKembali.setEnabled(true);
                btnLogin.setText("Masuk ke Dashboard");
                try {
                    Optional<Admin> result = get();
                    if (result.isEmpty()) {
                        txtPassword.setText("");
                        lblError.setText("Username atau password salah.");
                        txtPassword.requestFocusInWindow();
                        return;
                    }
                    Admin admin = result.get();
                    AdminSession.login(admin);
                    txtPassword.setText("");

                    DashboardAdmin dashboard = new DashboardAdmin(admin, halamanSebelumnya);
                    dashboard.setVisible(true);
                    dispose();
                } catch (Exception ex) {
                    lblError.setText("Tidak dapat terhubung ke server database. Coba lagi.");
                }
            }
        };
        worker.execute();
    }

    private void kembali() {
        if (halamanSebelumnya != null) {
            halamanSebelumnya.setVisible(true);
            if (halamanSebelumnya instanceof PaketFotoPage page) {
                page.loadActivePackages();
            }
        } else {
            new PaketFotoPage().setVisible(true);
        }
        dispose();
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        label.setForeground(DARK_WHITE);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private void styleDarkField(JTextField field) {
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        field.setBackground(DARK_SIDEBAR);
        field.setForeground(DARK_WHITE);
        field.setCaretColor(DARK_PINK);
        field.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        field.setPreferredSize(new Dimension(340, 40));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DARK_BORDER, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
    }

    private static class DarkCardPanel extends JPanel {
        public DarkCardPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D shape = new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 18, 18);
                g2.setColor(DARK_CARD);
                g2.fill(shape);
                g2.setColor(DARK_BORDER);
                g2.draw(shape);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
