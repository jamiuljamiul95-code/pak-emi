package fotostudio.halaman;

import Entity.Booking;
import Entity.Booking.StatusBooking;
import Entity.Booking.StatusPembayaran;
import Entity.Pembayaran;
import Entity.Refund;
import Imple.BookingImple;
import Imple.PelangganImple;
import Imple.PembayaranImple;
import Imple.RefundImple;
import Interface.BookingInterface;
import Interface.PembayaranInterface;
import Interface.RefundInterface;
import Interface.RefundInterface.RefundItem;
import Koneksi.Koneksi;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.RoundedButton;
import fotostudio.komponen.StudioTheme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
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
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.text.DefaultCaret;
import javax.swing.text.View;

/**
 * Panel Cek Booking Pelanggan (kartu {@code CEK_BOOKING} di {@link MainFrame}) dengan tema
 * <b>Modern Elegant</b>. Memvalidasi kode booking dan nomor HP ter-normalisasi secara bersamaan
 * sehingga pelanggan tidak dapat melihat booking milik pelanggan lain.
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Panel ini ditulis secara programatik
 * (belum memiliki metadata XML {@code .form}).</p>
 */
public class CekBookingPage extends JPanel {

    private static final String MSG_NOT_FOUND =
            "Data booking tidak ditemukan. Periksa kembali kode booking dan nomor HP Anda.";
    private static final String MSG_PLACEHOLDER =
            "Silakan masukkan kode booking dan nomor HP untuk menampilkan detail pesanan Anda.";

    private static final Color COLOR_ERROR = new Color(0xB8, 0x4A, 0x4A);
    private static final Color COLOR_ERROR_BG = new Color(0xFB, 0xEE, 0xEE);
    private static final Color COLOR_SUCCESS = new Color(0x3E, 0x7A, 0x57);
    private static final Color COLOR_SUCCESS_BG = new Color(0xED, 0xF6, 0xF0);
    private static final Color COLOR_WARN_BG = new Color(0xFB, 0xF3, 0xE6);
    private static final Color COLOR_WARN_TEXT = new Color(0x8A, 0x5A, 0x1E);

    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMAT_DATETIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WITA'");

    private final JFrame hostFrame;
    private final BookingInterface bookingDao;
    private final PembayaranInterface pembayaranDao;
    private final RefundInterface refundDao;
    private final Runnable onBack;
    private final Consumer<Booking> paymentNavigator;

    private final JScrollPane scrollPane;
    private final JTextField txtKodeBooking;
    private final JTextField txtNoHp;
    private final RoundedButton btnCari;
    private final RoundedButton btnKembali;
    private final JLabel lblPesan;
    private final JPanel resultContainer;

    private final AtomicLong searchGeneration = new AtomicLong(0L);
    private String lastKode = "";
    private String lastNoHp = "";

    public CekBookingPage() {
        this(null, new BookingImple(), new PembayaranImple(), new RefundImple(), null, null);
    }

    public CekBookingPage(JFrame halamanSebelumnya) {
        this(halamanSebelumnya, new BookingImple(), new PembayaranImple(), new RefundImple(), null, null);
    }

    public CekBookingPage(JFrame halamanSebelumnya, BookingInterface bookingDao, PembayaranInterface pembayaranDao) {
        this(halamanSebelumnya, bookingDao, pembayaranDao, new RefundImple(), null, null);
    }

    public CekBookingPage(JFrame halamanSebelumnya, BookingInterface bookingDao,
                          PembayaranInterface pembayaranDao, RefundInterface refundDao) {
        this(halamanSebelumnya, bookingDao, pembayaranDao, refundDao, null, null);
    }

    public CekBookingPage(JFrame hostFrame, BookingInterface bookingDao, PembayaranInterface pembayaranDao,
                          RefundInterface refundDao, Runnable onBack, Consumer<Booking> paymentNavigator) {
        this.hostFrame = hostFrame;
        this.bookingDao = bookingDao != null ? bookingDao : new BookingImple();
        this.pembayaranDao = pembayaranDao != null ? pembayaranDao : new PembayaranImple();
        this.refundDao = refundDao != null ? refundDao : new RefundImple();
        this.onBack = onBack;
        this.paymentNavigator = paymentNavigator;

        setLayout(new BorderLayout());
        setBackground(CardPaket.COLOR_CREAM);

        // Konten utama mengikuti lebar viewport agar responsif di MainFrame
        ScrollableContentPanel content = new ScrollableContentPanel();
        content.setLayout(new BorderLayout(0, 18));
        content.setBackground(CardPaket.COLOR_CREAM);
        content.setBorder(new EmptyBorder(24, 28, 30, 28));

        JPanel introRow = new JPanel(new BorderLayout(16, 8));
        introRow.setOpaque(false);

        JPanel intro = new JPanel();
        intro.setOpaque(false);
        intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Cek Status Booking");
        title.setFont(new Font("Serif", Font.BOLD, 28));
        title.setForeground(CardPaket.COLOR_DARK_TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Masukkan kode booking dan nomor HP yang dipakai saat memesan.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(CardPaket.COLOR_MUTED_TEXT);
        title.setAlignmentX(CENTER_ALIGNMENT);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);

        intro.add(title);
        intro.add(Box.createVerticalStrut(4));
        intro.add(subtitle);
        introRow.add(intro, BorderLayout.CENTER);

        btnKembali = StudioTheme.createSecondaryButton("← Kembali ke Beranda");
        btnKembali.setPreferredSize(new Dimension(180, 38));
        btnKembali.addActionListener(e -> kembali());
        btnKembali.setVisible(onBack != null || hostFrame != null);

        JPanel backWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        backWrap.setOpaque(false);
        backWrap.add(btnKembali);

        content.add(introRow, BorderLayout.NORTH);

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

        btnCari = new RoundedButton("Cari Booking", StudioTheme.COLOR_CHARCOAL, Color.WHITE, StudioTheme.COLOR_CHARCOAL);
        btnCari.setArc(40);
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
        renderPlaceholder(MSG_PLACEHOLDER);
        centerStack.add(resultContainer);

        JPanel topAlign = new JPanel(new BorderLayout());
        topAlign.setOpaque(false);
        topAlign.add(centerStack, BorderLayout.NORTH);
        content.add(topAlign, BorderLayout.CENTER);

        JLabel bantuan = new JLabel("Lupa kode booking? Hubungi studio lewat WhatsApp.", JLabel.CENTER);
        bantuan.setFont(new Font("SansSerif", Font.PLAIN, 12));
        bantuan.setForeground(CardPaket.COLOR_MUTED_TEXT);
        content.add(bantuan, BorderLayout.SOUTH);

        // Kolom isi tetap di tengah, maksimal sekitar 860 px.
        content.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int sisi = Math.max(28, (content.getWidth() - 860) / 2);
                content.setBorder(new EmptyBorder(40, sisi, 30, sisi));
                content.revalidate();
            }
        });

        scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(CardPaket.COLOR_CREAM);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(scrollPane, BorderLayout.CENTER);
    }

    /**
     * Mengosongkan input, hasil pencarian, status validasi, dan pesan saat halaman dibuka ulang dari navbar.
     */
    public void resetState() {
        searchGeneration.incrementAndGet();
        lastKode = "";
        lastNoHp = "";
        txtKodeBooking.setText("");
        txtNoHp.setText("");
        btnCari.setEnabled(true);
        btnCari.setText("Cari Booking");
        lblPesan.setForeground(COLOR_ERROR);
        lblPesan.setText(" ");
        renderPlaceholder(MSG_PLACEHOLDER);
        scrollToTop();
    }

    /** Menggulirkan tampilan Cek Booking kembali ke posisi paling atas. */
    public void scrollToTop() {
        SwingUtilities.invokeLater(() -> {
            scrollPane.getViewport().setViewPosition(new Point(0, 0));
            scrollPane.getVerticalScrollBar().setValue(0);
        });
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
        final long currentGen = searchGeneration.incrementAndGet();
        btnCari.setEnabled(false);
        btnCari.setText("Mencari...");
        lblPesan.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblPesan.setText("Memeriksa data booking...");

        SwingWorker<SearchResult, Void> worker = new SwingWorker<>() {
            @Override
            protected SearchResult doInBackground() throws SQLException {
                // Pastikan booking BELUM_DIBAYAR / DITOLAK yang melewati batas waktu segera ditandai kedaluwarsa
                bookingDao.prosesBookingKedaluwarsa();
                Optional<Booking> opt = bookingDao.findByKodeBookingAndNoHp(kodeBooking, normalizedHp);
                if (opt.isEmpty()) {
                    return new SearchResult(null, null, Collections.emptyList());
                }
                Booking booking = opt.get();
                Pembayaran latest = pembayaranDao.findLatestByBooking(booking.getIdBooking()).orElse(null);
                List<RefundItem> refunds = refundDao.findByBooking(booking.getIdBooking());
                return new SearchResult(booking, latest, refunds);
            }

            @Override
            protected void done() {
                if (currentGen != searchGeneration.get()) {
                    return;
                }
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
                        renderBookingResult(res.booking, res.latestPembayaran, res.refunds);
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

    private void renderBookingResult(Booking booking, Pembayaran latestPembayaran, List<RefundItem> refunds) {
        resultContainer.removeAll();

        RoundedCardPanel card = new RoundedCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(24, 26, 24, 26));

        Refund latestRefund = (refunds != null && !refunds.isEmpty()) ? refunds.get(0).getRefund() : null;

        // Baris atas: Kode booking + badge status
        JPanel topRow = new JPanel(new BorderLayout(12, 0));
        topRow.setOpaque(false);
        topRow.setAlignmentX(LEFT_ALIGNMENT);
        topRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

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
        if (latestRefund != null && latestRefund.getStatusRefund() != null) {
            statusBadges.add(createStatusBadge(
                    "Refund: " + latestRefund.getStatusRefund().getLabel(),
                    getRefundBadgeBg(latestRefund.getStatusRefund()),
                    getRefundBadgeFg(latestRefund.getStatusRefund())
            ));
        }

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
        BigDecimal sisa = (booking.getStatusPembayaran() == StatusPembayaran.LUNAS
                || booking.getStatusPembayaran() == StatusPembayaran.REFUND_DIPROSES
                || booking.getStatusPembayaran() == StatusPembayaran.REFUND_SELESAI)
                ? BigDecimal.ZERO
                : total.subtract(dp).max(BigDecimal.ZERO);

        int gridRow = 0;
        addDetailPair(detailGrid, gridRow++, "Nama Pelanggan", booking.getNamaPelanggan(),
                "Jumlah Orang", booking.getJumlahOrang() + " orang");
        addDetailPair(detailGrid, gridRow++, "Paket Foto", booking.getNamaPaket(),
                "Konsep Foto", booking.getNamaKonsep() != null ? booking.getNamaKonsep() : "-");
        addDetailPair(detailGrid, gridRow++, "Tanggal Sesi", tanggalText, "Jam Sesi", jamText);
        addDetailPair(detailGrid, gridRow++, "Total Harga", CardPaket.formatRupiah(total),
                "Nominal DP Wajib", CardPaket.formatRupiah(dp));
        addDetailPair(detailGrid, gridRow++, "Sisa Pembayaran", CardPaket.formatRupiah(sisa),
                "Batas Waktu Bayar",
                booking.getBatasWaktuBayar() != null ? booking.getBatasWaktuBayar().format(FORMAT_DATETIME) : "-");

        // Tampilkan informasi refund jika booking memiliki data refund
        if (latestRefund != null) {
            String statusRefundText = latestRefund.getStatusRefund() != null
                    ? latestRefund.getStatusRefund().getLabel() : "-";
            String nominalRefundText = CardPaket.formatRupiah(latestRefund.getNominalRefund())
                    + (latestRefund.getPersentaseRefund() != null
                    ? " (" + latestRefund.getPersentaseRefund().stripTrailingZeros().toPlainString() + "%)"
                    : "");
            addDetailPair(detailGrid, gridRow++, "Status Refund", statusRefundText,
                    "Nominal Refund", nominalRefundText);
        }

        card.add(detailGrid);

        // Tampilkan alasan pembatalan secara jelas bila tersedia
        if (booking.getAlasanPembatalan() != null && !booking.getAlasanPembatalan().isBlank()) {
            card.add(Box.createVerticalStrut(6));
            card.add(createNoticeBanner(
                    "Alasan Pembatalan: " + booking.getAlasanPembatalan().trim(),
                    COLOR_WARN_BG, COLOR_WARN_TEXT
            ));
        }

        card.add(Box.createVerticalStrut(16));
        card.add(createDivider());
        card.add(Box.createVerticalStrut(16));

        // Panel info & tombol aksi pembayaran / pengajuan pembatalan sesuai status
        StatusBooking sb = booking.getStatusBooking();
        StatusPembayaran sp = booking.getStatusPembayaran();
        boolean bookingNonAktif = sb == StatusBooking.KEDALUWARSA
                || sb == StatusBooking.DIBATALKAN
                || sb == StatusBooking.DITOLAK
                || sb == StatusBooking.SELESAI;
        boolean bisaAjukanBatal = sb == StatusBooking.MENUNGGU_KONFIRMASI || sb == StatusBooking.DITERIMA;
        boolean melewatiBatasWaktu = booking.getBatasWaktuBayar() != null
                && !LocalDateTime.now(Koneksi.APP_ZONE).isBefore(booking.getBatasWaktuBayar());

        String primaryLabel = null;
        Runnable primaryAction = null;

        if (bookingNonAktif) {
            String alasanTolak = (booking.getAlasanPenolakan() != null && !booking.getAlasanPenolakan().isBlank()
                    && sb == StatusBooking.DITOLAK)
                    ? " Alasan: " + booking.getAlasanPenolakan() : "";
            String pesanNonAktif = switch (sb) {
                case KEDALUWARSA -> "Booking ini telah kedaluwarsa karena melewati batas waktu pembayaran DP. Pembayaran tidak dapat dilanjutkan; silakan buat booking baru bila masih memerlukan jadwal.";
                case DIBATALKAN -> "Booking ini telah dibatalkan. Pembayaran tidak dapat dilanjutkan."
                        + (latestRefund != null
                        ? " Status pengembalian dana: " + latestRefund.getStatusRefund().getLabel()
                        + " (" + CardPaket.formatRupiah(latestRefund.getNominalRefund()) + ")."
                        : "");
                case DITOLAK -> "Booking ini telah ditolak oleh admin. Pembayaran tidak dapat dilanjutkan." + alasanTolak
                        + (latestRefund != null
                        ? " Status pengembalian dana: " + latestRefund.getStatusRefund().getLabel()
                        + " (" + CardPaket.formatRupiah(latestRefund.getNominalRefund()) + ")."
                        : "");
                case SELESAI -> "Sesi pemotretan untuk booking ini telah selesai. Terima kasih telah menggunakan jasa FotoStudio.";
                default -> "Booking ini tidak dapat dilanjutkan ke pembayaran.";
            };
            card.add(createNoticeBanner(pesanNonAktif,
                    sb == StatusBooking.SELESAI ? COLOR_SUCCESS_BG : COLOR_ERROR_BG,
                    sb == StatusBooking.SELESAI ? COLOR_SUCCESS : COLOR_ERROR));
        } else if (sb == StatusBooking.MENUNGGU_PEMBATALAN) {
            card.add(createNoticeBanner(
                    "Pengajuan pembatalan Anda telah diterima dan sedang menunggu keputusan admin. "
                            + "Selama proses peninjauan, slot jadwal tetap terkunci dan pengajuan ganda tidak diperlukan.",
                    COLOR_WARN_BG, COLOR_WARN_TEXT
            ));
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
                primaryLabel = "Lanjutkan Pembayaran";
                primaryAction = () -> bukaPembayaran(booking);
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
                booking.setAlasanPenolakan(alasan);
                primaryLabel = "Upload Ulang Bukti";
                primaryAction = () -> bukaPembayaran(booking);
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

        if (primaryLabel != null || bisaAjukanBatal) {
            card.add(Box.createVerticalStrut(14));
            card.add(createActionButtonsRow(
                    bisaAjukanBatal ? "Ajukan Pembatalan" : null,
                    bisaAjukanBatal ? () -> bukaDialogAjukanPembatalan(booking) : null,
                    primaryLabel,
                    primaryAction
            ));
        }

        resultContainer.add(card, BorderLayout.CENTER);
        resultContainer.revalidate();
        resultContainer.repaint();
    }

    private void bukaDialogAjukanPembatalan(Booking booking) {
        JFrame owner = resolveHostFrame();
        JDialog dialog = new JDialog(owner, "Ajukan Pembatalan Booking", true);
        dialog.setSize(490, 340);
        dialog.setLocationRelativeTo(owner != null ? owner : this);
        dialog.setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(CardPaket.COLOR_CREAM);
        root.setBorder(new EmptyBorder(22, 24, 20, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Ajukan Pembatalan " + booking.getKodeBooking());
        title.setFont(new Font("Serif", Font.BOLD, 21));
        title.setForeground(CardPaket.COLOR_DARK_TEXT);

        JLabel desc = new JLabel(
                "<html><div style='width:420px;'>Pengajuan akan ditinjau oleh admin. "
                        + "Selama menunggu keputusan, slot jadwal Anda tetap terkunci. "
                        + "Jika disetujui, perhitungan refund mengikuti kebijakan studio.</div></html>"
        );
        desc.setFont(new Font("SansSerif", Font.PLAIN, 12));
        desc.setForeground(CardPaket.COLOR_MUTED_TEXT);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(desc);
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new BorderLayout(0, 6));
        form.setOpaque(false);
        JLabel lblAlasan = new JLabel("Alasan Pembatalan *");
        lblAlasan.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblAlasan.setForeground(CardPaket.COLOR_DARK_TEXT);

        JTextArea txtAlasan = new JTextArea(4, 30);
        txtAlasan.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtAlasan.setLineWrap(true);
        txtAlasan.setWrapStyleWord(true);
        txtAlasan.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane scroll = new JScrollPane(txtAlasan);
        scroll.setBorder(BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true));

        JLabel lblErr = new JLabel(" ");
        lblErr.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblErr.setForeground(COLOR_ERROR);

        form.add(lblAlasan, BorderLayout.NORTH);
        form.add(scroll, BorderLayout.CENTER);
        form.add(lblErr, BorderLayout.SOUTH);
        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);

        RoundedButton btnTutup = new RoundedButton("Batal", CardPaket.COLOR_WHITE, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_BORDER);
        btnTutup.setPreferredSize(new Dimension(110, 38));
        btnTutup.addActionListener(e -> dialog.dispose());

        RoundedButton btnKirim = new RoundedButton("Kirim Pengajuan", CardPaket.COLOR_DUSTY_PINK, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_DUSTY_PINK);
        btnKirim.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btnKirim.setHoverForeground(Color.WHITE);
        btnKirim.setPreferredSize(new Dimension(160, 38));
        btnKirim.addActionListener(e -> {
            String alasan = txtAlasan.getText() != null ? txtAlasan.getText().trim() : "";
            if (alasan.isEmpty()) {
                lblErr.setText("Alasan pengajuan pembatalan wajib diisi.");
                txtAlasan.requestFocusInWindow();
                return;
            }
            btnKirim.setEnabled(false);
            btnTutup.setEnabled(false);
            btnKirim.setText("Mengirim...");
            lblErr.setForeground(CardPaket.COLOR_MUTED_TEXT);
            lblErr.setText("Menyimpan pengajuan pembatalan...");

            SwingWorker<Booking, Void> worker = new SwingWorker<>() {
                @Override
                protected Booking doInBackground() throws SQLException {
                    return bookingDao.ajukanPembatalanPelanggan(lastKode, lastNoHp, alasan);
                }

                @Override
                protected void done() {
                    try {
                        get();
                        dialog.dispose();
                        JOptionPane.showMessageDialog(
                                resolveDialogParent(),
                                "Pengajuan pembatalan untuk booking " + booking.getKodeBooking()
                                        + " berhasil dikirim dan sedang menunggu keputusan admin.\n"
                                        + "Slot jadwal Anda tetap terkunci selama proses peninjauan.",
                                "Pengajuan Terkirim",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                        muatUlangPencarian();
                    } catch (Exception ex) {
                        btnKirim.setEnabled(true);
                        btnTutup.setEnabled(true);
                        btnKirim.setText("Kirim Pengajuan");
                        lblErr.setForeground(COLOR_ERROR);
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        if (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException) {
                            lblErr.setText(cause.getMessage());
                        } else {
                            lblErr.setText("Gagal mengirim pengajuan pembatalan. Silakan coba lagi.");
                        }
                    }
                }
            };
            worker.execute();
        });

        buttons.add(btnTutup);
        buttons.add(btnKirim);
        root.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void bukaPembayaran(Booking booking) {
        if (paymentNavigator != null) {
            paymentNavigator.accept(booking);
            return;
        }
        JFrame owner = resolveHostFrame();
        PembayaranPage page = new PembayaranPage(booking, owner);
        if (owner != null) {
            owner.setVisible(false);
        }
        page.setVisible(true);
    }

    private void kembali() {
        if (onBack != null) {
            onBack.run();
            return;
        }
        JFrame owner = resolveHostFrame();
        if (owner instanceof MainFrame frame) {
            frame.showBeranda();
        } else if (owner != null) {
            owner.setVisible(true);
        }
    }

    private JFrame resolveHostFrame() {
        if (hostFrame != null) {
            return hostFrame;
        }
        Window win = SwingUtilities.getWindowAncestor(this);
        return win instanceof JFrame jf ? jf : null;
    }

    private Component resolveDialogParent() {
        JFrame owner = resolveHostFrame();
        return owner != null ? owner : this;
    }

    private JPanel createActionButtonsRow(String secondaryLabel, Runnable secondaryAction,
                                          String primaryLabel, Runnable primaryAction) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        if (secondaryLabel != null && secondaryAction != null) {
            RoundedButton btnSec = new RoundedButton(
                    secondaryLabel,
                    CardPaket.COLOR_WHITE,
                    COLOR_ERROR,
                    new Color(0xDF, 0xB3, 0xB3)
            );
            btnSec.setHoverBackground(COLOR_ERROR_BG);
            btnSec.setHoverForeground(COLOR_ERROR);
            btnSec.setPreferredSize(new Dimension(190, 42));
            btnSec.addActionListener(e -> secondaryAction.run());
            row.add(btnSec);
        }
        if (primaryLabel != null && primaryAction != null) {
            RoundedButton btn = new RoundedButton(
                    primaryLabel,
                    CardPaket.COLOR_DUSTY_PINK,
                    CardPaket.COLOR_DARK_TEXT,
                    CardPaket.COLOR_DUSTY_PINK
            );
            btn.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
            btn.setHoverForeground(Color.WHITE);
            btn.setPreferredSize(new Dimension(210, 42));
            btn.addActionListener(e -> primaryAction.run());
            row.add(btn);
        }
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

        JTextArea area = createWrappedArea(message, new Font("SansSerif", Font.BOLD, 13), fg);
        box.add(area, BorderLayout.CENTER);
        return box;
    }

    private JTextArea createWrappedArea(String text, Font font, Color color) {
        WrappedTextArea area = new WrappedTextArea(240);
        if (area.getCaret() instanceof DefaultCaret caret) {
            caret.setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
        }
        area.setText(text != null ? text : "");
        area.setFont(font);
        area.setForeground(color);
        return area;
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

    private Color getRefundBadgeBg(Refund.StatusRefund status) {
        return switch (status) {
            case SELESAI -> COLOR_SUCCESS_BG;
            case DITOLAK -> COLOR_ERROR_BG;
            default -> COLOR_WARN_BG;
        };
    }

    private Color getRefundBadgeFg(Refund.StatusRefund status) {
        return switch (status) {
            case SELESAI -> COLOR_SUCCESS;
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
        final List<RefundItem> refunds;

        SearchResult(Booking booking, Pembayaran latestPembayaran, List<RefundItem> refunds) {
            this.booking = booking;
            this.latestPembayaran = latestPembayaran;
            this.refunds = refunds != null ? refunds : Collections.emptyList();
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

    private static final class WrappedTextArea extends JTextArea {

        private final int defaultWrapWidth;
        private int lastMeasuredWidth = -1;
        private boolean measuring = false;
        private boolean revalidateScheduled = false;

        WrappedTextArea(int defaultWrapWidth) {
            super();
            this.defaultWrapWidth = Math.max(80, defaultWrapWidth);
            setOpaque(false);
            setEditable(false);
            setFocusable(false);
            setLineWrap(true);
            setWrapStyleWord(true);
            setBorder(null);
            setAlignmentX(LEFT_ALIGNMENT);
        }

        @Override
        public void revalidate() {
            if (!measuring) {
                super.revalidate();
            }
        }

        @Override
        public Dimension getPreferredSize() {
            int targetW = getWidth() > 0 ? getWidth() : defaultWrapWidth;
            Insets ins = getInsets();
            float innerW = Math.max(40f, (float) (targetW - ins.left - ins.right));

            FontMetrics fm = getFontMetrics(getFont());
            int minLineH = fm != null ? fm.getHeight() : 16;
            int prefH;

            measuring = true;
            try {
                View rootView = getUI().getRootView(this);
                rootView.setSize(innerW, Float.MAX_VALUE);
                prefH = (int) Math.ceil(rootView.getPreferredSpan(View.Y_AXIS)) + ins.top + ins.bottom + 2;
            } finally {
                measuring = false;
            }

            prefH = Math.max(prefH, minLineH + ins.top + ins.bottom);
            return new Dimension(Math.min(targetW, defaultWrapWidth), prefH);
        }

        @Override
        public Dimension getMinimumSize() {
            Dimension pref = getPreferredSize();
            return new Dimension(Math.min(40, pref.width), pref.height);
        }

        @Override
        public Dimension getMaximumSize() {
            Dimension pref = getPreferredSize();
            return new Dimension(Integer.MAX_VALUE, pref.height);
        }

        @Override
        public void setBounds(int x, int y, int width, int height) {
            super.setBounds(x, y, width, height);
            if (width > 0 && width != lastMeasuredWidth) {
                lastMeasuredWidth = width;
                if (!revalidateScheduled) {
                    revalidateScheduled = true;
                    SwingUtilities.invokeLater(() -> {
                        revalidateScheduled = false;
                        Container parent = getParent();
                        if (parent != null) {
                            revalidate();
                        }
                    });
                }
            }
        }
    }

    private static final class ScrollableContentPanel extends JPanel implements Scrollable {

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(48, visibleRect.height - 32);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}