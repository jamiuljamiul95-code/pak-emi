package fotostudio.halaman;

import Entity.Booking;
import Entity.Booking.StatusBooking;
import Entity.Booking.StatusPembayaran;
import Entity.Pembayaran;
import Imple.BookingImple;
import Imple.PelangganImple;
import Imple.PembayaranImple;
import Interface.BookingInterface;
import Interface.PembayaranInterface;
import Koneksi.Koneksi;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Halaman Cek Booking Pelanggan dengan tema Soft Elegant.
 * Memvalidasi kode booking dan nomor HP ter-normalisasi secara bersamaan
 * sehingga pelanggan tidak dapat melihat booking milik pelanggan lain.
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Form ini ditulis secara programatik
 * (belum memiliki metadata XML {@code .form}), sehingga belum dapat diedit
 * langsung melalui tab <i>Design</i> NetBeans.</p>
 */
public class CekBookingPage extends JFrame {

    private static final String MSG_NOT_FOUND =
            "Data booking tidak ditemukan. Periksa kembali kode booking dan nomor HP Anda.";

    private static final Color COLOR_ERROR = new Color(0xB8, 0x4A, 0x4A);
    private static final Color COLOR_ERROR_BG = new Color(0xFB, 0xEE, 0xEE);
    private static final Color COLOR_SUCCESS = new Color(0x3E, 0x7A, 0x57);
    private static final Color COLOR_SUCCESS_BG = new Color(0xED, 0xF6, 0xF0);
    private static final Color COLOR_WARN_BG = new Color(0xFB, 0xF3, 0xE6);
    private static final Color COLOR_WARN_TEXT = new Color(0x8A, 0x5A, 0x1E);

    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMAT_DATETIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WITA'");

    private final JFrame halamanSebelumnya;
    private final BookingInterface bookingDao;
    private final PembayaranInterface pembayaranDao;

    private final JTextField txtKodeBooking;
    private final JTextField txtNoHp;
    private final RoundedButton btnCari;
    private final JLabel lblPesan;
    private final JPanel resultContainer;

    private String lastKode = "";
    private String lastNoHp = "";

    public CekBookingPage() {
        this(null, new BookingImple(), new PembayaranImple());
    }

    public CekBookingPage(JFrame halamanSebelumnya) {
        this(halamanSebelumnya, new BookingImple(), new PembayaranImple());
    }

    public CekBookingPage(JFrame halamanSebelumnya, BookingInterface bookingDao, PembayaranInterface pembayaranDao) {
        this.halamanSebelumnya = halamanSebelumnya;
        this.bookingDao = bookingDao != null ? bookingDao : new BookingImple();
        this.pembayaranDao = pembayaranDao != null ? pembayaranDao : new PembayaranImple();

        setTitle("FotoStudio — Cek Status Booking");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(740, 620));
        setSize(980, 740);
        setLocationRelativeTo(halamanSebelumnya);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                kembali();
            }
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(CardPaket.COLOR_CREAM);
        setContentPane(root);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(CardPaket.COLOR_WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, CardPaket.COLOR_BORDER),
                new EmptyBorder(14, 28, 14, 28)
        ));
        header.add(CardPaket.createLogoBadge(), BorderLayout.WEST);

        RoundedButton btnKembali = new RoundedButton(
                "← Kembali ke Daftar Paket",
                CardPaket.COLOR_CREAM,
                CardPaket.COLOR_DARK_TEXT,
                CardPaket.COLOR_BORDER
        );
        btnKembali.setPreferredSize(new Dimension(210, 36));
        btnKembali.addActionListener(e -> kembali());
        header.add(btnKembali, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Konten utama
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBackground(CardPaket.COLOR_CREAM);
        content.setBorder(new EmptyBorder(24, 28, 30, 28));

        JPanel intro = new JPanel();
        intro.setOpaque(false);
        intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Cek Status Booking");
        title.setFont(new Font("Serif", Font.BOLD, 28));
        title.setForeground(CardPaket.COLOR_DARK_TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Masukkan kode booking dan nomor HP yang digunakan saat memesan untuk melihat status atau melanjutkan pembayaran DP."
        );
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(CardPaket.COLOR_MUTED_TEXT);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        intro.add(title);
        intro.add(Box.createVerticalStrut(4));
        intro.add(subtitle);
        content.add(intro, BorderLayout.NORTH);

        JPanel centerStack = new JPanel();
        centerStack.setOpaque(false);
        centerStack.setLayout(new BoxLayout(centerStack, BoxLayout.Y_AXIS));

        // Kartu Form Pencarian
        RoundedCardPanel searchCard = new RoundedCardPanel();
        searchCard.setLayout(new GridBagLayout());
        searchCard.setBorder(new EmptyBorder(20, 22, 20, 22));
        searchCard.setAlignmentX(LEFT_ALIGNMENT);
        searchCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 6, 12);

        JLabel lblKode = new JLabel("Kode Booking");
        lblKode.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblKode.setForeground(CardPaket.COLOR_DARK_TEXT);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.42;
        searchCard.add(lblKode, gbc);

        JLabel lblHp = new JLabel("Nomor HP");
        lblHp.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblHp.setForeground(CardPaket.COLOR_DARK_TEXT);
        gbc.gridx = 1;
        gbc.weightx = 0.42;
        searchCard.add(lblHp, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.16;
        gbc.insets = new Insets(0, 0, 6, 0);
        searchCard.add(new JLabel(" "), gbc);

        txtKodeBooking = createInputField("Contoh: FS-2027-0001");
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.42;
        gbc.insets = new Insets(0, 0, 0, 12);
        searchCard.add(txtKodeBooking, gbc);

        txtNoHp = createInputField("Contoh: 0812 3456 0001");
        gbc.gridx = 1;
        gbc.weightx = 0.42;
        searchCard.add(txtNoHp, gbc);

        btnCari = new RoundedButton("Cari Booking", CardPaket.COLOR_DUSTY_PINK, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_DUSTY_PINK);
        btnCari.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btnCari.setHoverForeground(Color.WHITE);
        btnCari.setPreferredSize(new Dimension(150, 40));
        btnCari.addActionListener(e -> cariBooking());
        gbc.gridx = 2;
        gbc.weightx = 0.16;
        gbc.insets = new Insets(0, 0, 0, 0);
        searchCard.add(btnCari, gbc);

        lblPesan = new JLabel(" ");
        lblPesan.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblPesan.setForeground(COLOR_ERROR);
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 3;
        gbc.insets = new Insets(10, 0, 0, 0);
        searchCard.add(lblPesan, gbc);

        txtKodeBooking.addActionListener(e -> cariBooking());
        txtNoHp.addActionListener(e -> cariBooking());

        centerStack.add(searchCard);
        centerStack.add(Box.createVerticalStrut(18));

        // Container hasil pencarian
        resultContainer = new JPanel(new BorderLayout());
        resultContainer.setOpaque(false);
        resultContainer.setAlignmentX(LEFT_ALIGNMENT);
        renderPlaceholder("Silakan masukkan kode booking dan nomor HP untuk menampilkan detail pesanan Anda.");
        centerStack.add(resultContainer);

        JPanel topAlign = new JPanel(new BorderLayout());
        topAlign.setOpaque(false);
        topAlign.add(centerStack, BorderLayout.NORTH);
        content.add(topAlign, BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(CardPaket.COLOR_CREAM);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(scrollPane, BorderLayout.CENTER);
    }

    /**
     * Memuat ulang pencarian terakhir (dipanggil otomatis saat kembali dari {@link PembayaranPage}).
     */
    public void muatUlangPencarian() {
        if (!lastKode.isBlank() && !lastNoHp.isBlank()) {
            txtKodeBooking.setText(lastKode);
            txtNoHp.setText(lastNoHp);
            jalankanPencarian(lastKode, lastNoHp);
        }
    }

    private void cariBooking() {
        String rawKode = txtKodeBooking.getText() != null ? txtKodeBooking.getText().trim().toUpperCase() : "";
        String rawHp = txtNoHp.getText() != null ? txtNoHp.getText().trim() : "";

        if (rawKode.isEmpty() || rawHp.isEmpty()) {
            lblPesan.setForeground(COLOR_ERROR);
            lblPesan.setText("Kode booking dan nomor HP wajib diisi.");
            return;
        }

        String normalizedHp = PelangganImple.normalizeNoHp(rawHp);
        if (normalizedHp == null || !normalizedHp.matches("^0[0-9]{8,14}$")) {
            lblPesan.setForeground(COLOR_ERROR);
            lblPesan.setText("Format nomor HP tidak valid. Gunakan awalan 0, 62, atau +62.");
            return;
        }

        lastKode = rawKode;
        lastNoHp = normalizedHp;
        jalankanPencarian(rawKode, normalizedHp);
    }

    private void jalankanPencarian(String kodeBooking, String normalizedHp) {
        btnCari.setEnabled(false);
        btnCari.setText("Mencari...");
        lblPesan.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblPesan.setText("Memeriksa data booking...");

        SwingWorker<SearchResult, Void> worker = new SwingWorker<>() {
            @Override
            protected SearchResult doInBackground() throws SQLException {
                // Pastikan booking BELUM_DIBAYAR yang melewati batas waktu segera ditandai kedaluwarsa
                bookingDao.prosesBookingKedaluwarsa();
                Optional<Booking> opt = bookingDao.findByKodeBookingAndNoHp(kodeBooking, normalizedHp);
                if (opt.isEmpty()) {
                    return new SearchResult(null, null);
                }
                Booking booking = opt.get();
                Pembayaran latest = pembayaranDao.findLatestByBooking(booking.getIdBooking()).orElse(null);
                return new SearchResult(booking, latest);
            }

            @Override
            protected void done() {
                btnCari.setEnabled(true);
                btnCari.setText("Cari Booking");
                try {
                    SearchResult res = get();
                    if (res.booking == null) {
                        lblPesan.setForeground(COLOR_ERROR);
                        lblPesan.setText(MSG_NOT_FOUND);
                        renderPlaceholder(MSG_NOT_FOUND);
                    } else {
                        lblPesan.setForeground(COLOR_SUCCESS);
                        lblPesan.setText("Data booking ditemukan.");
                        renderBookingResult(res.booking, res.latestPembayaran);
                    }
                } catch (Exception ex) {
                    lblPesan.setForeground(COLOR_ERROR);
                    lblPesan.setText("Gagal mengakses database. Pastikan MySQL aktif dan coba lagi.");
                    renderPlaceholder("Terjadi gangguan saat mengambil data booking dari server.");
                }
            }
        };
        worker.execute();
    }

    private void renderPlaceholder(String text) {
        resultContainer.removeAll();
        RoundedCardPanel card = new RoundedCardPanel();
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(36, 28, 36, 28));

        JLabel lbl = new JLabel(
                "<html><div style='text-align:center; width:480px;'>"
                        + CardPaket.escapeHtml(text) + "</div></html>",
                SwingConstants.CENTER
        );
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 14));
        lbl.setForeground(CardPaket.COLOR_MUTED_TEXT);
        card.add(lbl, BorderLayout.CENTER);

        resultContainer.add(card, BorderLayout.CENTER);
        resultContainer.revalidate();
        resultContainer.repaint();
    }

    private void renderBookingResult(Booking booking, Pembayaran latestPembayaran) {
        resultContainer.removeAll();

        RoundedCardPanel card = new RoundedCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 26, 24, 26));

        // Baris atas: Kode booking + badge status
        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(LEFT_ALIGNMENT);
        topRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

        JPanel codeBox = new JPanel();
        codeBox.setOpaque(false);
        codeBox.setLayout(new BoxLayout(codeBox, BoxLayout.Y_AXIS));

        JLabel lblTag = new JLabel("Kode Booking");
        lblTag.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblTag.setForeground(CardPaket.COLOR_MUTED_TEXT);

        JLabel lblKode = new JLabel(booking.getKodeBooking());
        lblKode.setFont(new Font("Serif", Font.BOLD, 26));
        lblKode.setForeground(CardPaket.COLOR_DARK_TEXT);

        codeBox.add(lblTag);
        codeBox.add(lblKode);

        JPanel statusBadges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        statusBadges.setOpaque(false);
        statusBadges.add(createStatusBadge(
                "Booking: " + booking.getStatusBooking().getLabel(),
                getBookingBadgeBg(booking.getStatusBooking()),
                getBookingBadgeFg(booking.getStatusBooking())
        ));
        statusBadges.add(createStatusBadge(
                "Pembayaran: " + booking.getStatusPembayaran().getLabel(),
                getPaymentBadgeBg(booking.getStatusPembayaran()),
                getPaymentBadgeFg(booking.getStatusPembayaran())
        ));

        topRow.add(codeBox, BorderLayout.WEST);
        topRow.add(statusBadges, BorderLayout.EAST);
        card.add(topRow);
        card.add(Box.createVerticalStrut(14));
        card.add(createDivider());
        card.add(Box.createVerticalStrut(14));

        // Detail grid dua kolom
        JPanel detailGrid = new JPanel(new GridBagLayout());
        detailGrid.setOpaque(false);
        detailGrid.setAlignmentX(LEFT_ALIGNMENT);

        String tanggalText = booking.getTanggalPemotretan() != null
                ? booking.getTanggalPemotretan().format(FORMAT_TANGGAL) : "-";
        String jamText = (booking.getJamMulai() != null && booking.getJamSelesai() != null)
                ? booking.getJamMulai().format(FORMAT_JAM) + " - " + booking.getJamSelesai().format(FORMAT_JAM) + " WITA"
                : "-";

        BigDecimal total = booking.getTotalHarga() != null ? booking.getTotalHarga() : BigDecimal.ZERO;
        BigDecimal dp = booking.getNominalDpWajib() != null ? booking.getNominalDpWajib() : BigDecimal.ZERO;
        BigDecimal sisa = booking.getStatusPembayaran() == StatusPembayaran.LUNAS
                ? BigDecimal.ZERO
                : total.subtract(dp).max(BigDecimal.ZERO);

        addDetailPair(detailGrid, 0, "Nama Pelanggan", booking.getNamaPelanggan(), "Jumlah Orang", booking.getJumlahOrang() + " orang");
        addDetailPair(detailGrid, 1, "Paket Foto", booking.getNamaPaket(), "Konsep Foto",
                booking.getNamaKonsep() != null ? booking.getNamaKonsep() : "-");
        addDetailPair(detailGrid, 2, "Tanggal Sesi", tanggalText, "Jam Sesi", jamText);
        addDetailPair(detailGrid, 3, "Total Harga", CardPaket.formatRupiah(total), "Nominal DP Wajib", CardPaket.formatRupiah(dp));
        addDetailPair(detailGrid, 4, "Sisa Pembayaran", CardPaket.formatRupiah(sisa), "Batas Waktu Bayar",
                booking.getBatasWaktuBayar() != null ? booking.getBatasWaktuBayar().format(FORMAT_DATETIME) : "-");

        card.add(detailGrid);
        card.add(Box.createVerticalStrut(16));
        card.add(createDivider());
        card.add(Box.createVerticalStrut(16));

        // Panel info & tombol aksi pembayaran sesuai status
        StatusBooking sb = booking.getStatusBooking();
        StatusPembayaran sp = booking.getStatusPembayaran();
        boolean bookingNonAktif = sb == StatusBooking.KEDALUWARSA
                || sb == StatusBooking.DIBATALKAN
                || sb == StatusBooking.DITOLAK
                || sb == StatusBooking.SELESAI;
        boolean melewatiBatasWaktu = booking.getBatasWaktuBayar() != null
                && !LocalDateTime.now(Koneksi.APP_ZONE).isBefore(booking.getBatasWaktuBayar());

        if (bookingNonAktif) {
            String alasan = booking.getAlasanPenolakan() != null && !booking.getAlasanPenolakan().isBlank()
                    ? " Alasan: " + booking.getAlasanPenolakan()
                    : (booking.getAlasanPembatalan() != null && !booking.getAlasanPembatalan().isBlank()
                    ? " Alasan: " + booking.getAlasanPembatalan() : "");
            String pesanNonAktif = switch (sb) {
                case KEDALUWARSA -> "Booking ini telah kedaluwarsa karena melewati batas waktu pembayaran DP. Pembayaran tidak dapat dilanjutkan; silakan buat booking baru bila masih memerlukan jadwal.";
                case DIBATALKAN -> "Booking ini telah dibatalkan. Pembayaran tidak dapat dilanjutkan." + alasan;
                case DITOLAK -> "Booking ini telah ditolak oleh admin. Pembayaran tidak dapat dilanjutkan." + alasan;
                case SELESAI -> "Sesi pemotretan untuk booking ini telah selesai. Terima kasih telah menggunakan jasa FotoStudio.";
                default -> "Booking ini tidak dapat dilanjutkan ke pembayaran.";
            };
            card.add(createNoticeBanner(pesanNonAktif, COLOR_ERROR_BG, COLOR_ERROR));
        } else if (sp == StatusPembayaran.BELUM_DIBAYAR) {
            if (melewatiBatasWaktu) {
                card.add(createNoticeBanner(
                        "Batas waktu pembayaran DP telah berakhir. Booking ini tidak dapat dibayar lagi.",
                        COLOR_ERROR_BG, COLOR_ERROR
                ));
            } else {
                card.add(createNoticeBanner(
                        "Booking Anda tercatat dan menunggu pembayaran DP sebesar " + CardPaket.formatRupiah(dp)
                                + ". Silakan lanjutkan pembayaran sebelum batas waktu berakhir.",
                        COLOR_WARN_BG, COLOR_WARN_TEXT
                ));
                card.add(Box.createVerticalStrut(14));
                card.add(createActionRow("Lanjutkan Pembayaran", () -> bukaPembayaran(booking)));
            }
        } else if (sp == StatusPembayaran.DITOLAK) {
            String alasan = (latestPembayaran != null && latestPembayaran.getAlasanPenolakan() != null
                    && !latestPembayaran.getAlasanPenolakan().isBlank())
                    ? latestPembayaran.getAlasanPenolakan()
                    : (booking.getAlasanPenolakan() != null ? booking.getAlasanPenolakan() : "Bukti pembayaran belum sesuai.");
            card.add(createNoticeBanner(
                    "Bukti pembayaran Anda ditolak oleh admin.\nAlasan penolakan: " + alasan
                            + "\nSilakan unggah ulang bukti pembayaran yang valid agar booking Anda dapat diverifikasi.",
                    COLOR_ERROR_BG, COLOR_ERROR
            ));
            if (!melewatiBatasWaktu) {
                card.add(Box.createVerticalStrut(14));
                booking.setAlasanPenolakan(alasan);
                card.add(createActionRow("Upload Ulang Bukti", () -> bukaPembayaran(booking)));
            } else {
                card.add(Box.createVerticalStrut(10));
                card.add(createNoticeBanner(
                        "Batas waktu pembayaran telah berakhir sehingga unggah ulang tidak tersedia.",
                        COLOR_WARN_BG, COLOR_WARN_TEXT
                ));
            }
        } else if (sp == StatusPembayaran.MENUNGGU_VERIFIKASI) {
            card.add(createNoticeBanner(
                    "Bukti pembayaran Anda sudah diterima dan sedang diperiksa oleh admin. Mohon menunggu hasil verifikasi.",
                    COLOR_WARN_BG, COLOR_WARN_TEXT
            ));
        } else if (sp == StatusPembayaran.DP_TERVERIFIKASI) {
            card.add(createNoticeBanner(
                    "Pembayaran DP telah diverifikasi dan booking Anda aktif. Sisa pembayaran sebesar "
                            + CardPaket.formatRupiah(sisa) + " dapat diselesaikan saat sesi pemotretan.",
                    COLOR_SUCCESS_BG, COLOR_SUCCESS
            ));
        } else if (sp == StatusPembayaran.LUNAS) {
            card.add(createNoticeBanner(
                    "Pembayaran sudah selesai (Lunas). Terima kasih telah mempercayakan momen Anda kepada FotoStudio.",
                    COLOR_SUCCESS_BG, COLOR_SUCCESS
            ));
        } else {
            card.add(createNoticeBanner(
                    "Status pembayaran saat ini: " + sp.getLabel() + ".",
                    COLOR_WARN_BG, COLOR_WARN_TEXT
            ));
        }

        resultContainer.add(card, BorderLayout.CENTER);
        resultContainer.revalidate();
        resultContainer.repaint();
    }

    private void bukaPembayaran(Booking booking) {
        PembayaranPage page = new PembayaranPage(booking, this);
        setVisible(false);
        page.setVisible(true);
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

    private JPanel createActionRow(String label, Runnable action) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        RoundedButton btn = new RoundedButton(
                label,
                CardPaket.COLOR_DUSTY_PINK,
                CardPaket.COLOR_DARK_TEXT,
                CardPaket.COLOR_DUSTY_PINK
        );
        btn.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btn.setHoverForeground(Color.WHITE);
        btn.setPreferredSize(new Dimension(210, 42));
        btn.addActionListener(e -> action.run());
        row.add(btn);
        return row;
    }

    private JPanel createNoticeBanner(String message, Color bg, Color fg) {
        JPanel box = new JPanel(new BorderLayout());
        box.setBackground(bg);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(fg.brighter(), 1, true),
                new EmptyBorder(12, 16, 12, 16)
        ));
        box.setAlignmentX(LEFT_ALIGNMENT);
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JLabel lbl = new JLabel(
                "<html><body style='width:620px;'>"
                        + CardPaket.escapeHtml(message).replace("\n", "<br>")
                        + "</body></html>"
        );
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(fg);
        box.add(lbl, BorderLayout.CENTER);
        return box;
    }

    private void addDetailPair(JPanel grid, int row, String k1, String v1, String k2, String v2) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(4, 0, 10, 18);

        gbc.gridx = 0;
        gbc.weightx = 0.5;
        grid.add(createDetailCell(k1, v1), gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(4, 18, 10, 0);
        grid.add(createDetailCell(k2, v2), gbc);
    }

    private JPanel createDetailCell(String key, String value) {
        JPanel cell = new JPanel();
        cell.setOpaque(false);
        cell.setLayout(new BoxLayout(cell, BoxLayout.Y_AXIS));

        JLabel lblK = new JLabel(key);
        lblK.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblK.setForeground(CardPaket.COLOR_MUTED_TEXT);

        JLabel lblV = new JLabel(value != null ? value : "-");
        lblV.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblV.setForeground(CardPaket.COLOR_DARK_TEXT);

        cell.add(lblK);
        cell.add(Box.createVerticalStrut(2));
        cell.add(lblV);
        return cell;
    }

    private JLabel createStatusBadge(String text, Color bg, Color fg) {
        JLabel badge = new JLabel(text);
        badge.setOpaque(true);
        badge.setBackground(bg);
        badge.setForeground(fg);
        badge.setFont(new Font("SansSerif", Font.BOLD, 11));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(fg.brighter(), 1, true),
                new EmptyBorder(5, 10, 5, 10)
        ));
        return badge;
    }

    private Color getBookingBadgeBg(StatusBooking status) {
        return switch (status) {
            case DITERIMA, SELESAI -> COLOR_SUCCESS_BG;
            case DITOLAK, DIBATALKAN, KEDALUWARSA -> COLOR_ERROR_BG;
            default -> COLOR_WARN_BG;
        };
    }

    private Color getBookingBadgeFg(StatusBooking status) {
        return switch (status) {
            case DITERIMA, SELESAI -> COLOR_SUCCESS;
            case DITOLAK, DIBATALKAN, KEDALUWARSA -> COLOR_ERROR;
            default -> COLOR_WARN_TEXT;
        };
    }

    private Color getPaymentBadgeBg(StatusPembayaran status) {
        return switch (status) {
            case DP_TERVERIFIKASI, LUNAS -> COLOR_SUCCESS_BG;
            case DITOLAK -> COLOR_ERROR_BG;
            default -> COLOR_WARN_BG;
        };
    }

    private Color getPaymentBadgeFg(StatusPembayaran status) {
        return switch (status) {
            case DP_TERVERIFIKASI, LUNAS -> COLOR_SUCCESS;
            case DITOLAK -> COLOR_ERROR;
            default -> COLOR_WARN_TEXT;
        };
    }

    private JTextField createInputField(String tooltip) {
        JTextField tf = new JTextField();
        tf.setFont(new Font("SansSerif", Font.PLAIN, 14));
        tf.setForeground(CardPaket.COLOR_DARK_TEXT);
        tf.setBackground(CardPaket.COLOR_WHITE);
        tf.setPreferredSize(new Dimension(200, 40));
        tf.setToolTipText(tooltip);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        return tf;
    }

    private JPanel createDivider() {
        JPanel line = new JPanel();
        line.setBackground(CardPaket.COLOR_BORDER);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(100, 1));
        line.setAlignmentX(LEFT_ALIGNMENT);
        return line;
    }

    private static final class SearchResult {
        final Booking booking;
        final Pembayaran latestPembayaran;

        SearchResult(Booking booking, Pembayaran latestPembayaran) {
            this.booking = booking;
            this.latestPembayaran = latestPembayaran;
        }
    }

    private static class RoundedCardPanel extends JPanel {
        public RoundedCardPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D rect = new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 16, 16);
                g2.setColor(CardPaket.COLOR_WHITE);
                g2.fill(rect);
                g2.setColor(CardPaket.COLOR_BORDER);
                g2.draw(rect);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
