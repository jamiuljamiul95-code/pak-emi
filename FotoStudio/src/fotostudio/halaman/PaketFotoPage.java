package fotostudio.halaman;

import Entity.PaketFoto;
import Imple.PaketFotoImple;
import Interface.PaketFotoInterface;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.ImagePanel;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import fotostudio.komponen.ImageCacheUtil;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Halaman Daftar Paket Foto untuk pelanggan dengan tema Soft Elegant.
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Form ini dibuat secara programatik
 * (belum memiliki metadata XML {@code .form} NetBeans), sehingga belum dapat
 * diedit langsung melalui tab <i>Design</i> NetBeans sebelum dibuat ulang
 * sebagai JFrame Form melalui GUI Builder.</p>
 */
public class PaketFotoPage extends JFrame {

    private final PaketFotoInterface paketDao;
    private final Consumer<PaketFoto> bookingNavigator;

    private final JPanel gridContainer;
    private final JScrollPane scrollPane;
    private final JLabel lblStatus;
    private final RoundedButton btnRefresh;

    private List<PaketFoto> currentPackages = new ArrayList<>();
    private int lastColumnCount = -1;

    public PaketFotoPage() {
        this(new PaketFotoImple(), null);
    }

    /**
     * Konstruktor dengan opsi injeksi DAO dan callback navigasi ke halaman booking.
     */
    public PaketFotoPage(PaketFotoInterface paketDao, Consumer<PaketFoto> bookingNavigator) {
        this.paketDao = paketDao != null ? paketDao : new PaketFotoImple();
        this.bookingNavigator = bookingNavigator;

        setTitle("FotoStudio — Daftar Paket Foto");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(760, 620));
        setSize(1120, 740);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(CardPaket.COLOR_CREAM);
        setContentPane(root);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(CardPaket.COLOR_WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, CardPaket.COLOR_BORDER),
                new EmptyBorder(16, 28, 16, 28)
        ));

        header.add(CardPaket.createLogoBadge(), BorderLayout.WEST);

        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerActions.setOpaque(false);

        lblStatus = new JLabel("Memuat paket...");
        lblStatus.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblStatus.setForeground(CardPaket.COLOR_MUTED_TEXT);

        btnRefresh = new RoundedButton("Muat Ulang", CardPaket.COLOR_CREAM, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_BORDER);
        btnRefresh.setPreferredSize(new Dimension(104, 36));
        btnRefresh.addActionListener(e -> loadActivePackages());

        RoundedButton btnGaleri = new RoundedButton("Galeri", CardPaket.COLOR_WHITE, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_BORDER);
        btnGaleri.setHoverBackground(CardPaket.COLOR_CREAM);
        btnGaleri.setHoverForeground(CardPaket.COLOR_DARK_TEXT);
        btnGaleri.setPreferredSize(new Dimension(80, 36));
        btnGaleri.addActionListener(e -> {
            GaleriPage page = new GaleriPage(this);
            setVisible(false);
            page.setVisible(true);
        });

        RoundedButton btnCekBooking = new RoundedButton("Cek Booking", CardPaket.COLOR_DUSTY_PINK, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_DUSTY_PINK);
        btnCekBooking.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btnCekBooking.setHoverForeground(Color.WHITE);
        btnCekBooking.setPreferredSize(new Dimension(114, 36));
        btnCekBooking.addActionListener(e -> {
            CekBookingPage page = new CekBookingPage(this);
            setVisible(false);
            page.setVisible(true);
        });

        RoundedButton btnAdmin = new RoundedButton("Admin", CardPaket.COLOR_WHITE, CardPaket.COLOR_MUTED_TEXT, CardPaket.COLOR_BORDER);
        btnAdmin.setPreferredSize(new Dimension(74, 36));
        btnAdmin.addActionListener(e -> {
            LoginAdmin login = new LoginAdmin(this);
            setVisible(false);
            login.setVisible(true);
        });

        headerActions.add(lblStatus);
        headerActions.add(btnRefresh);
        headerActions.add(btnGaleri);
        headerActions.add(btnCekBooking);
        headerActions.add(btnAdmin);
        header.add(headerActions, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Area konten utama yang bisa di-scroll
        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setBackground(CardPaket.COLOR_CREAM);
        content.setBorder(new EmptyBorder(26, 28, 32, 28));

        JPanel intro = new JPanel();
        intro.setOpaque(false);
        intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Pilihan Paket Fotografi");
        title.setFont(new Font("Serif", Font.BOLD, 30));
        title.setForeground(CardPaket.COLOR_DARK_TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Pilih paket sesuai kebutuhan sesi Anda. Harga dan fasilitas dapat diperbarui admin kapan saja.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(CardPaket.COLOR_MUTED_TEXT);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        intro.add(title);
        intro.add(Box.createVerticalStrut(6));
        intro.add(subtitle);
        content.add(intro, BorderLayout.NORTH);

        gridContainer = new JPanel(new GridBagLayout());
        gridContainer.setOpaque(false);

        JPanel gridAlignTop = new JPanel(new BorderLayout());
        gridAlignTop.setOpaque(false);
        gridAlignTop.add(gridContainer, BorderLayout.NORTH);

        content.add(gridAlignTop, BorderLayout.CENTER);

        scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(CardPaket.COLOR_CREAM);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(scrollPane, BorderLayout.CENTER);

        // Footer sederhana
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footer.setBackground(CardPaket.COLOR_CREAM);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, CardPaket.COLOR_BORDER));
        JLabel footerText = new JLabel("FotoStudio  •  Menampilkan hanya paket foto berstatus aktif");
        footerText.setFont(new Font("SansSerif", Font.PLAIN, 12));
        footerText.setForeground(CardPaket.COLOR_MUTED_TEXT);
        footer.add(footerText);
        root.add(footer, BorderLayout.SOUTH);

        // Reflow kolom kartu secara responsif ketika ukuran jendela berubah
        scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int cols = computeColumnCount();
                if (cols != lastColumnCount) {
                    renderPackages(currentPackages);
                }
            }
        });

        loadActivePackages();
    }

    /**
     * Mengambil hanya paket foto berstatus aktif dari database melalui {@link PaketFotoImple}.
     */
    public final void loadActivePackages() {
        btnRefresh.setEnabled(false);
        lblStatus.setText("Memuat paket...");

        SwingWorker<List<PaketFoto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<PaketFoto> doInBackground() throws SQLException {
                return paketDao.findActive();
            }

            @Override
            protected void done() {
                btnRefresh.setEnabled(true);
                try {
                    currentPackages = get();
                    lblStatus.setText(currentPackages.size() + " paket aktif");
                    renderPackages(currentPackages);
                } catch (Exception ex) {
                    currentPackages = new ArrayList<>();
                    lblStatus.setText("Gagal memuat data");
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    renderMessageState(
                            "Gagal Memuat Paket Foto",
                            "Tidak dapat mengambil data dari database. Pastikan MySQL aktif dan tabel paket_foto tersedia.\nDetail: "
                                    + cause.getMessage()
                    );
                }
            }
        };
        worker.execute();
    }

    private int computeColumnCount() {
        int viewportWidth = scrollPane.getViewport().getWidth();
        if (viewportWidth <= 0) {
            viewportWidth = getWidth();
        }
        int available = Math.max(300, viewportWidth - 56);
        if (available >= 980) {
            return 3;
        }
        if (available >= 660) {
            return 2;
        }
        return 1;
    }

    private void renderPackages(List<PaketFoto> packages) {
        gridContainer.removeAll();
        if (packages == null || packages.isEmpty()) {
            lastColumnCount = 0;
            renderMessageState(
                    "Belum Ada Paket Aktif",
                    "Saat ini belum ada paket foto berstatus aktif. Silakan aktifkan paket melalui database atau dashboard admin."
            );
            return;
        }

        int cols = computeColumnCount();
        lastColumnCount = cols;

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0 / cols;
        gbc.weighty = 0;
        gbc.anchor = GridBagConstraints.NORTH;

        for (int i = 0; i < packages.size(); i++) {
            PaketFoto paket = packages.get(i);
            CardPaket card = new CardPaket(paket, this::showDetailDialog, this::navigateToBooking);

            int col = i % cols;
            int row = i / cols;
            gbc.gridx = col;
            gbc.gridy = row;
            gbc.insets = new Insets(
                    row == 0 ? 0 : 10,
                    col == 0 ? 0 : 10,
                    10,
                    col == cols - 1 ? 0 : 10
            );
            gridContainer.add(card, gbc);
        }

        // Isi kolom kosong pada baris terakhir agar ukuran kartu tetap seimbang
        int remainder = packages.size() % cols;
        if (remainder != 0) {
            int lastRow = packages.size() / cols;
            for (int c = remainder; c < cols; c++) {
                JPanel spacer = new JPanel();
                spacer.setOpaque(false);
                gbc.gridx = c;
                gbc.gridy = lastRow;
                gbc.insets = new Insets(lastRow == 0 ? 0 : 10, 10, 10, c == cols - 1 ? 0 : 10);
                gridContainer.add(spacer, gbc);
            }
        }

        gridContainer.revalidate();
        gridContainer.repaint();
    }

    private void renderMessageState(String heading, String message) {
        gridContainer.removeAll();
        JPanel box = new JPanel();
        box.setBackground(CardPaket.COLOR_WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(40, 36, 40, 36)
        ));
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel lblHeading = new JLabel(heading, SwingConstants.CENTER);
        lblHeading.setFont(new Font("Serif", Font.BOLD, 22));
        lblHeading.setForeground(CardPaket.COLOR_DARK_TEXT);
        lblHeading.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblMsg = new JLabel(
                "<html><div style='text-align:center; width:420px;'>"
                        + CardPaket.escapeHtml(message).replace("\n", "<br>")
                        + "</div></html>",
                SwingConstants.CENTER
        );
        lblMsg.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblMsg.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblMsg.setAlignmentX(CENTER_ALIGNMENT);

        box.add(lblHeading);
        box.add(Box.createVerticalStrut(10));
        box.add(lblMsg);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gridContainer.add(box, gbc);

        gridContainer.revalidate();
        gridContainer.repaint();
    }

    /**
     * Menampilkan dialog detail lengkap paket foto.
     */
    private void showDetailDialog(PaketFoto paket) {
        JDialog dialog = new JDialog(this, "Detail Paket — " + paket.getNamaPaket(), true);
        dialog.setSize(600, 620);
        dialog.setMinimumSize(new Dimension(480, 500));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(CardPaket.COLOR_CREAM);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        ImagePanel imgPanel = new ImagePanel(paket.getNamaPaket());
        imgPanel.setPreferredSize(new Dimension(540, 230));
        ImageCacheUtil.loadIntoImagePanel(paket.getGambarPath(), 720, 340, imgPanel);
        root.add(imgPanel, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setBackground(CardPaket.COLOR_WHITE);
        body.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(18, 20, 18, 20)
        ));
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JLabel lblNama = new JLabel(paket.getNamaPaket());
        lblNama.setFont(new Font("Serif", Font.BOLD, 24));
        lblNama.setForeground(CardPaket.COLOR_DARK_TEXT);
        lblNama.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblHarga = new JLabel(CardPaket.formatRupiah(paket.getHarga()));
        lblHarga.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblHarga.setForeground(CardPaket.COLOR_DUSTY_PINK_DARK);
        lblHarga.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblMeta = new JLabel("Durasi: " + paket.getDurasiMenit() + " menit   •   Kapasitas: Maks. " + paket.getMaksOrang() + " orang");
        lblMeta.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblMeta.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblMeta.setAlignmentX(LEFT_ALIGNMENT);

        body.add(lblNama);
        body.add(Box.createVerticalStrut(4));
        body.add(lblHarga);
        body.add(Box.createVerticalStrut(8));
        body.add(lblMeta);

        if (paket.getDeskripsi() != null && !paket.getDeskripsi().isBlank()) {
            body.add(Box.createVerticalStrut(12));
            JLabel lblDeskTitle = new JLabel("Deskripsi");
            lblDeskTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
            lblDeskTitle.setForeground(CardPaket.COLOR_DARK_TEXT);
            lblDeskTitle.setAlignmentX(LEFT_ALIGNMENT);

            JLabel lblDesk = new JLabel("<html><body style='width:460px;'>"
                    + CardPaket.escapeHtml(paket.getDeskripsi()) + "</body></html>");
            lblDesk.setFont(new Font("SansSerif", Font.PLAIN, 13));
            lblDesk.setForeground(CardPaket.COLOR_DARK_TEXT);
            lblDesk.setAlignmentX(LEFT_ALIGNMENT);

            body.add(lblDeskTitle);
            body.add(Box.createVerticalStrut(4));
            body.add(lblDesk);
        }

        body.add(Box.createVerticalStrut(12));
        JLabel lblFasTitle = new JLabel("Fasilitas Termasuk");
        lblFasTitle.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblFasTitle.setForeground(CardPaket.COLOR_DARK_TEXT);
        lblFasTitle.setAlignmentX(LEFT_ALIGNMENT);
        body.add(lblFasTitle);
        body.add(Box.createVerticalStrut(6));

        for (String item : CardPaket.splitFasilitas(paket.getFasilitas())) {
            JLabel lblItem = new JLabel("<html><body style='width:460px;'>• "
                    + CardPaket.escapeHtml(item) + "</body></html>");
            lblItem.setFont(new Font("SansSerif", Font.PLAIN, 13));
            lblItem.setForeground(CardPaket.COLOR_DARK_TEXT);
            lblItem.setAlignmentX(LEFT_ALIGNMENT);
            body.add(lblItem);
            body.add(Box.createVerticalStrut(4));
        }

        JScrollPane bodyScroll = new JScrollPane(body);
        bodyScroll.setBorder(null);
        bodyScroll.getVerticalScrollBar().setUnitIncrement(14);
        root.add(bodyScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);

        RoundedButton btnTutup = new RoundedButton("Tutup", CardPaket.COLOR_WHITE, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_BORDER);
        btnTutup.addActionListener(e -> dialog.dispose());

        RoundedButton btnBooking = new RoundedButton("Lanjut ke Booking", CardPaket.COLOR_DUSTY_PINK, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_DUSTY_PINK);
        btnBooking.setPreferredSize(new Dimension(170, 38));
        btnBooking.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btnBooking.setHoverForeground(Color.WHITE);
        btnBooking.addActionListener(e -> {
            dialog.dispose();
            navigateToBooking(paket);
        });

        footer.add(btnTutup);
        footer.add(btnBooking);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    /**
     * Navigasi menuju halaman form booking untuk paket yang dipilih pelanggan.
     */
    private void navigateToBooking(PaketFoto paket) {
        if (bookingNavigator != null) {
            bookingNavigator.accept(paket);
            return;
        }
        BookingPage bookingPage = new BookingPage(paket, this);
        setVisible(false);
        bookingPage.setVisible(true);
    }
}
