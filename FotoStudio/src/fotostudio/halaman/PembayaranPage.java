package fotostudio.halaman;

import Entity.Booking;
import Entity.Booking.StatusPembayaran;
import Entity.Pembayaran;
import Entity.Pembayaran.MetodePembayaran;
import Imple.PembayaranImple;
import Interface.PembayaranInterface;
import Interface.PembayaranInterface.InfoRekening;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Halaman Pembayaran DP untuk pelanggan dengan tema Soft Elegant.
 * Mendukung metode Transfer Bank dan QRIS Simulasi beserta upload bukti
 * (JPG, JPEG, PNG, PDF, maks. 5 MB).
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Form ini ditulis secara programatik
 * (belum memiliki metadata XML {@code .form}), sehingga belum dapat diedit
 * langsung melalui tab <i>Design</i> NetBeans.</p>
 */
public class PembayaranPage extends JFrame {

    private static final String CARD_TRANSFER = "TRANSFER_BANK";
    private static final String CARD_QRIS = "QRIS_SIMULASI";
    private static final Color COLOR_ERROR = new Color(0xB8, 0x4A, 0x4A);
    private static final Color COLOR_SUCCESS = new Color(0x3E, 0x7A, 0x57);
    private static final Color COLOR_SOFT_WARN_BG = new Color(0xFB, 0xF3, 0xE6);

    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMAT_DATETIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WITA'");

    private final Booking booking;
    private final JFrame halamanDaftarPaket;
    private final PembayaranInterface pembayaranDao;

    private final JPanel mainColumnsPanel;
    private final RoundedCardPanel summaryCard;
    private final RoundedCardPanel paymentCard;

    private final JLabel lblStatusBayar;
    private final JLabel lblStatusBooking;
    private final JLabel lblNamaBank;
    private final JLabel lblNoRekening;
    private final JLabel lblAtasNama;
    private final JLabel lblSelectedFile;
    private final JLabel lblFeedback;

    private final JRadioButton rbTransfer;
    private final JRadioButton rbQris;
    private final CardLayout methodCardLayout;
    private final JPanel methodCardPanel;
    private final RoundedButton btnPilihFile;
    private final RoundedButton btnKirimBukti;
    private final RoundedButton btnSelesai;

    private Path selectedProofFile = null;
    private boolean sudahDikirim = false;
    private boolean isStackedLayout = false;

    public PembayaranPage(Booking booking, JFrame halamanDaftarPaket) {
        this(booking, halamanDaftarPaket, new PembayaranImple());
    }

    public PembayaranPage(Booking booking, JFrame halamanDaftarPaket, PembayaranInterface pembayaranDao) {
        if (booking == null) {
            throw new IllegalArgumentException("Data booking wajib tersedia untuk halaman pembayaran.");
        }
        this.booking = booking;
        this.halamanDaftarPaket = halamanDaftarPaket;
        this.pembayaranDao = pembayaranDao != null ? pembayaranDao : new PembayaranImple();

        setTitle("FotoStudio — Pembayaran DP (" + booking.getKodeBooking() + ")");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(760, 650));
        setSize(1120, 770);
        setLocationRelativeTo(halamanDaftarPaket);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                kembaliKeDaftarPaket();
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

        boolean fromCekBooking = (halamanDaftarPaket instanceof MainFrame mf
                && MainFrame.CARD_CEK_BOOKING.equals(mf.getCurrentCard()));
        String labelKembali = fromCekBooking
                ? "← Kembali ke Cek Booking"
                : "← Kembali ke Daftar Paket";
        RoundedButton btnKembaliHeader = new RoundedButton(
                labelKembali,
                CardPaket.COLOR_CREAM,
                CardPaket.COLOR_DARK_TEXT,
                CardPaket.COLOR_BORDER
        );
        btnKembaliHeader.setPreferredSize(new Dimension(215, 36));
        btnKembaliHeader.addActionListener(e -> kembaliKeDaftarPaket());
        header.add(btnKembaliHeader, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Konten scrollable
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBackground(CardPaket.COLOR_CREAM);
        content.setBorder(new EmptyBorder(22, 28, 28, 28));

        JPanel intro = new JPanel();
        intro.setOpaque(false);
        intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Pembayaran Uang Muka (DP)");
        title.setFont(new Font("Serif", Font.BOLD, 28));
        title.setForeground(CardPaket.COLOR_DARK_TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Selesaikan pembayaran DP untuk kode booking " + booking.getKodeBooking()
                        + " lalu unggah bukti pembayaran Anda."
        );
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(CardPaket.COLOR_MUTED_TEXT);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        intro.add(title);
        intro.add(Box.createVerticalStrut(4));
        intro.add(subtitle);
        content.add(intro, BorderLayout.NORTH);

        mainColumnsPanel = new JPanel(new GridBagLayout());
        mainColumnsPanel.setOpaque(false);

        // ---- KARTU RINGKASAN BOOKING (KIRI) ----
        summaryCard = new RoundedCardPanel();
        summaryCard.setLayout(new BoxLayout(summaryCard, BoxLayout.Y_AXIS));
        summaryCard.setBorder(new EmptyBorder(22, 22, 22, 22));

        summaryCard.add(createSectionLabel("Detail Booking"));
        summaryCard.add(Box.createVerticalStrut(6));

        JLabel lblKode = new JLabel(booking.getKodeBooking());
        lblKode.setFont(new Font("Serif", Font.BOLD, 26));
        lblKode.setForeground(CardPaket.COLOR_DARK_TEXT);
        lblKode.setAlignmentX(LEFT_ALIGNMENT);
        summaryCard.add(lblKode);
        summaryCard.add(Box.createVerticalStrut(12));

        summaryCard.add(createDivider());
        summaryCard.add(Box.createVerticalStrut(12));

        summaryCard.add(createInfoRow("Nama Pelanggan", booking.getNamaPelanggan()));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createInfoRow("Nomor HP", booking.getNoHpPelanggan()));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createInfoRow("Paket Foto", booking.getNamaPaket()));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createInfoRow("Konsep", booking.getNamaKonsep() != null ? booking.getNamaKonsep() : "-"));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createInfoRow("Tanggal", booking.getTanggalPemotretan().format(FORMAT_TANGGAL)));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createInfoRow("Jam Sesi", booking.getJamMulai().format(FORMAT_JAM) + " - " + booking.getJamSelesai().format(FORMAT_JAM)));
        summaryCard.add(Box.createVerticalStrut(12));

        summaryCard.add(createDivider());
        summaryCard.add(Box.createVerticalStrut(12));

        BigDecimal total = booking.getTotalHarga() != null ? booking.getTotalHarga() : BigDecimal.ZERO;
        BigDecimal dp = booking.getNominalDpWajib() != null ? booking.getNominalDpWajib() : BigDecimal.ZERO;
        BigDecimal sisa = total.subtract(dp).max(BigDecimal.ZERO);

        summaryCard.add(createInfoRow("Total Harga Paket", CardPaket.formatRupiah(total)));
        summaryCard.add(Box.createVerticalStrut(8));

        JLabel lblDpValue = new JLabel(CardPaket.formatRupiah(dp));
        lblDpValue.setFont(new Font("SansSerif", Font.BOLD, 17));
        lblDpValue.setForeground(CardPaket.COLOR_DUSTY_PINK_DARK);
        summaryCard.add(createCustomRow("Nominal DP Wajib", lblDpValue));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createInfoRow("Sisa Pembayaran", CardPaket.formatRupiah(sisa)));
        summaryCard.add(Box.createVerticalStrut(12));

        summaryCard.add(createDivider());
        summaryCard.add(Box.createVerticalStrut(12));

        lblStatusBooking = new JLabel(booking.getStatusBooking().getLabel());
        lblStatusBooking.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblStatusBooking.setForeground(CardPaket.COLOR_DARK_TEXT);

        lblStatusBayar = new JLabel(booking.getStatusPembayaran().getLabel());
        lblStatusBayar.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblStatusBayar.setForeground(CardPaket.COLOR_DUSTY_PINK_DARK);

        summaryCard.add(createCustomRow("Status Booking", lblStatusBooking));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createCustomRow("Status Pembayaran", lblStatusBayar));

        if (booking.getBatasWaktuBayar() != null) {
            summaryCard.add(Box.createVerticalStrut(14));
            JLabel lblBatas = new JLabel(
                    "<html><body style='width:270px;'>Batas waktu pembayaran DP:<br><b>"
                            + booking.getBatasWaktuBayar().format(FORMAT_DATETIME) + "</b></body></html>"
            );
            lblBatas.setFont(new Font("SansSerif", Font.PLAIN, 12));
            lblBatas.setForeground(CardPaket.COLOR_DARK_TEXT);
            lblBatas.setOpaque(true);
            lblBatas.setBackground(COLOR_SOFT_WARN_BG);
            lblBatas.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                    new EmptyBorder(10, 12, 10, 12)
            ));
            lblBatas.setAlignmentX(LEFT_ALIGNMENT);
            summaryCard.add(lblBatas);
        }

        if (booking.getStatusPembayaran() == StatusPembayaran.DITOLAK) {
            summaryCard.add(Box.createVerticalStrut(12));
            String alasanTolak = (booking.getAlasanPenolakan() != null && !booking.getAlasanPenolakan().isBlank())
                    ? booking.getAlasanPenolakan()
                    : "Bukti sebelumnya belum sesuai. Silakan unggah ulang bukti yang valid.";
            JLabel lblTolak = new JLabel(
                    "<html><body style='width:270px;'><b>Bukti Sebelumnya Ditolak</b><br>"
                            + CardPaket.escapeHtml(alasanTolak) + "</body></html>"
            );
            lblTolak.setFont(new Font("SansSerif", Font.PLAIN, 12));
            lblTolak.setForeground(COLOR_ERROR);
            lblTolak.setOpaque(true);
            lblTolak.setBackground(new Color(0xFB, 0xEE, 0xEE));
            lblTolak.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(COLOR_ERROR, 1, true),
                    new EmptyBorder(10, 12, 10, 12)
            ));
            lblTolak.setAlignmentX(LEFT_ALIGNMENT);
            summaryCard.add(lblTolak);
        }

        // ---- KARTU METODE & UPLOAD BUKTI (KANAN) ----
        paymentCard = new RoundedCardPanel();
        paymentCard.setLayout(new BoxLayout(paymentCard, BoxLayout.Y_AXIS));
        paymentCard.setBorder(new EmptyBorder(22, 24, 24, 24));

        paymentCard.add(createSectionLabel("Pilih Metode Pembayaran"));
        paymentCard.add(Box.createVerticalStrut(10));

        JPanel radioRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        radioRow.setOpaque(false);
        radioRow.setAlignmentX(LEFT_ALIGNMENT);

        rbTransfer = createMethodRadio("Transfer Bank", true);
        rbQris = createMethodRadio("QRIS Simulasi", false);

        ButtonGroup group = new ButtonGroup();
        group.add(rbTransfer);
        group.add(rbQris);
        radioRow.add(rbTransfer);
        radioRow.add(rbQris);
        paymentCard.add(radioRow);
        paymentCard.add(Box.createVerticalStrut(12));

        methodCardLayout = new CardLayout();
        methodCardPanel = new JPanel(methodCardLayout);
        methodCardPanel.setOpaque(false);
        methodCardPanel.setAlignmentX(LEFT_ALIGNMENT);
        methodCardPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));

        // Panel Transfer Bank
        JPanel transferPanel = new JPanel();
        transferPanel.setBackground(CardPaket.COLOR_CREAM);
        transferPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(16, 18, 16, 18)
        ));
        transferPanel.setLayout(new BoxLayout(transferPanel, BoxLayout.Y_AXIS));

        JLabel transferTitle = new JLabel("Instruksi Transfer Bank");
        transferTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        transferTitle.setForeground(CardPaket.COLOR_DARK_TEXT);
        transferTitle.setAlignmentX(LEFT_ALIGNMENT);

        lblNamaBank = new JLabel("Memuat...");
        lblNoRekening = new JLabel("Memuat...");
        lblAtasNama = new JLabel("Memuat...");
        lblNoRekening.setFont(new Font("Monospaced", Font.BOLD, 18));

        transferPanel.add(transferTitle);
        transferPanel.add(Box.createVerticalStrut(10));
        transferPanel.add(createCustomRow("Bank", lblNamaBank));
        transferPanel.add(Box.createVerticalStrut(6));
        transferPanel.add(createCustomRow("Nomor Rekening", lblNoRekening));
        transferPanel.add(Box.createVerticalStrut(6));
        transferPanel.add(createCustomRow("Atas Nama", lblAtasNama));
        transferPanel.add(Box.createVerticalStrut(10));
        JLabel transferNote = new JLabel("Transfer tepat sebesar " + CardPaket.formatRupiah(dp) + " lalu unggah bukti di bawah.");
        transferNote.setFont(new Font("SansSerif", Font.PLAIN, 12));
        transferNote.setForeground(CardPaket.COLOR_MUTED_TEXT);
        transferNote.setAlignmentX(LEFT_ALIGNMENT);
        transferPanel.add(transferNote);

        // Panel QRIS Simulasi
        JPanel qrisPanel = new JPanel(new BorderLayout(16, 0));
        qrisPanel.setBackground(CardPaket.COLOR_CREAM);
        qrisPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(16, 18, 16, 18)
        ));

        QrisPlaceholderPanel qrBox = new QrisPlaceholderPanel();
        qrBox.setPreferredSize(new Dimension(148, 148));
        qrisPanel.add(qrBox, BorderLayout.WEST);

        JPanel qrisInfo = new JPanel();
        qrisInfo.setOpaque(false);
        qrisInfo.setLayout(new BoxLayout(qrisInfo, BoxLayout.Y_AXIS));

        JLabel qrisTitle = new JLabel("QRIS Simulasi FotoStudio");
        qrisTitle.setFont(new Font("SansSerif", Font.BOLD, 15));
        qrisTitle.setForeground(CardPaket.COLOR_DARK_TEXT);
        qrisTitle.setAlignmentX(LEFT_ALIGNMENT);

        JLabel qrisBadge = new JLabel("SIMULASI — Bukan Pembayaran Sungguhan");
        qrisBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        qrisBadge.setForeground(COLOR_ERROR);
        qrisBadge.setAlignmentX(LEFT_ALIGNMENT);

        JLabel qrisDesc = new JLabel(
                "<html><body style='width:240px;'>Kode QR ini hanya digunakan untuk demonstrasi proyek. "
                        + "Nominal DP: <b>" + CardPaket.formatRupiah(dp) + "</b>. "
                        + "Silakan unggah gambar/PDF bukti simulasi di bawah.</body></html>"
        );
        qrisDesc.setFont(new Font("SansSerif", Font.PLAIN, 12));
        qrisDesc.setForeground(CardPaket.COLOR_MUTED_TEXT);
        qrisDesc.setAlignmentX(LEFT_ALIGNMENT);

        qrisInfo.add(qrisTitle);
        qrisInfo.add(Box.createVerticalStrut(4));
        qrisInfo.add(qrisBadge);
        qrisInfo.add(Box.createVerticalStrut(10));
        qrisInfo.add(qrisDesc);
        qrisPanel.add(qrisInfo, BorderLayout.CENTER);

        methodCardPanel.add(transferPanel, CARD_TRANSFER);
        methodCardPanel.add(qrisPanel, CARD_QRIS);
        paymentCard.add(methodCardPanel);

        rbTransfer.addActionListener(e -> methodCardLayout.show(methodCardPanel, CARD_TRANSFER));
        rbQris.addActionListener(e -> methodCardLayout.show(methodCardPanel, CARD_QRIS));

        paymentCard.add(Box.createVerticalStrut(20));
        paymentCard.add(createSectionLabel("Upload Bukti Pembayaran"));
        paymentCard.add(Box.createVerticalStrut(6));

        JLabel uploadRule = new JLabel("Format diperbolehkan: JPG, JPEG, PNG, atau PDF  •  Maksimal 5 MB.");
        uploadRule.setFont(new Font("SansSerif", Font.PLAIN, 12));
        uploadRule.setForeground(CardPaket.COLOR_MUTED_TEXT);
        uploadRule.setAlignmentX(LEFT_ALIGNMENT);
        paymentCard.add(uploadRule);
        paymentCard.add(Box.createVerticalStrut(10));

        JPanel fileBox = new JPanel(new BorderLayout(12, 0));
        fileBox.setBackground(CardPaket.COLOR_WHITE);
        fileBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));
        fileBox.setAlignmentX(LEFT_ALIGNMENT);
        fileBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        lblSelectedFile = new JLabel("Belum ada file bukti pembayaran yang dipilih.");
        lblSelectedFile.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblSelectedFile.setForeground(CardPaket.COLOR_MUTED_TEXT);

        btnPilihFile = new RoundedButton("Pilih File", CardPaket.COLOR_CREAM, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_BORDER);
        btnPilihFile.setPreferredSize(new Dimension(115, 36));
        btnPilihFile.addActionListener(e -> pilihFileBukti());

        fileBox.add(lblSelectedFile, BorderLayout.CENTER);
        fileBox.add(btnPilihFile, BorderLayout.EAST);
        paymentCard.add(fileBox);
        paymentCard.add(Box.createVerticalStrut(12));

        lblFeedback = new JLabel(" ");
        lblFeedback.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblFeedback.setForeground(COLOR_ERROR);
        lblFeedback.setAlignmentX(LEFT_ALIGNMENT);
        paymentCard.add(lblFeedback);
        paymentCard.add(Box.createVerticalStrut(14));

        JPanel infoVerif = new JPanel(new BorderLayout());
        infoVerif.setBackground(CardPaket.COLOR_CREAM);
        infoVerif.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));
        infoVerif.setAlignmentX(LEFT_ALIGNMENT);
        infoVerif.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        JLabel lblNote = new JLabel(
                "<html><body style='width:420px;'>Setelah bukti diunggah, status pembayaran menjadi <b>Menunggu Verifikasi</b>. "
                        + "Booking tidak otomatis diterima dan pembayaran tidak otomatis dianggap lunas sebelum diperiksa admin.</body></html>"
        );
        lblNote.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblNote.setForeground(CardPaket.COLOR_MUTED_TEXT);
        infoVerif.add(lblNote, BorderLayout.CENTER);
        paymentCard.add(infoVerif);
        paymentCard.add(Box.createVerticalStrut(18));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(LEFT_ALIGNMENT);

        boolean fromCekBooking = (halamanDaftarPaket instanceof MainFrame mf
                && MainFrame.CARD_CEK_BOOKING.equals(mf.getCurrentCard()));
        String labelSelesai = fromCekBooking
                ? "Kembali ke Cek Booking"
                : "Kembali ke Daftar Paket";
        btnSelesai = new RoundedButton(labelSelesai, CardPaket.COLOR_WHITE, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_BORDER);
        btnSelesai.setPreferredSize(new Dimension(195, 42));
        btnSelesai.addActionListener(e -> kembaliKeDaftarPaket());

        String labelKirim = (booking.getStatusPembayaran() == StatusPembayaran.DITOLAK)
                ? "Kirim Ulang Bukti"
                : "Kirim Bukti Pembayaran";
        btnKirimBukti = new RoundedButton(labelKirim, CardPaket.COLOR_DUSTY_PINK, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_DUSTY_PINK);
        btnKirimBukti.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btnKirimBukti.setHoverForeground(Color.WHITE);
        btnKirimBukti.setPreferredSize(new Dimension(210, 42));
        btnKirimBukti.addActionListener(e -> kirimPembayaran());

        actions.add(btnSelesai);
        actions.add(btnKirimBukti);
        paymentCard.add(actions);

        layoutColumns(false);

        JPanel topAlign = new JPanel(new BorderLayout());
        topAlign.setOpaque(false);
        topAlign.add(mainColumnsPanel, BorderLayout.NORTH);
        content.add(topAlign, BorderLayout.CENTER);

        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(CardPaket.COLOR_CREAM);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(scrollPane, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                boolean stack = getWidth() < 920;
                if (stack != isStackedLayout) {
                    layoutColumns(stack);
                }
            }
        });

        loadInfoRekening();
    }

    private void layoutColumns(boolean stack) {
        this.isStackedLayout = stack;
        mainColumnsPanel.removeAll();
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTH;

        if (stack) {
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 1.0;
            gbc.insets = new Insets(0, 0, 18, 0);
            mainColumnsPanel.add(summaryCard, gbc);

            gbc.gridy = 1;
            gbc.insets = new Insets(0, 0, 0, 0);
            mainColumnsPanel.add(paymentCard, gbc);
        } else {
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.42;
            gbc.insets = new Insets(0, 0, 0, 12);
            mainColumnsPanel.add(summaryCard, gbc);

            gbc.gridx = 1;
            gbc.weightx = 0.58;
            gbc.insets = new Insets(0, 12, 0, 0);
            mainColumnsPanel.add(paymentCard, gbc);
        }
        mainColumnsPanel.revalidate();
        mainColumnsPanel.repaint();
    }

    private void loadInfoRekening() {
        SwingWorker<InfoRekening, Void> worker = new SwingWorker<>() {
            @Override
            protected InfoRekening doInBackground() throws SQLException {
                return pembayaranDao.getInfoRekening();
            }

            @Override
            protected void done() {
                try {
                    InfoRekening info = get();
                    lblNamaBank.setText(info.getNamaBank());
                    lblNoRekening.setText(info.getNoRekening());
                    lblAtasNama.setText(info.getAtasNama());
                } catch (Exception ex) {
                    lblNamaBank.setText("Gagal memuat info bank");
                    lblNoRekening.setText("-");
                    lblAtasNama.setText("-");
                }
            }
        };
        worker.execute();
    }

    private void pilihFileBukti() {
        if (sudahDikirim) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih Bukti Pembayaran (JPG, JPEG, PNG, PDF)");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Bukti Pembayaran (JPG, JPEG, PNG, PDF)", "jpg", "jpeg", "png", "pdf"
        ));

        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        Path path = file.toPath();
        try {
            PembayaranImple.validateBuktiFile(path);
            long sizeKb = Math.max(1, Files.size(path) / 1024);
            selectedProofFile = path;
            lblSelectedFile.setText(file.getName() + " (" + formatSize(sizeKb) + ")");
            lblSelectedFile.setForeground(CardPaket.COLOR_DARK_TEXT);
            lblFeedback.setText("File siap dikirim.");
            lblFeedback.setForeground(COLOR_SUCCESS);
        } catch (Exception ex) {
            selectedProofFile = null;
            lblSelectedFile.setText("Belum ada file bukti pembayaran yang dipilih.");
            lblSelectedFile.setForeground(CardPaket.COLOR_MUTED_TEXT);
            lblFeedback.setText("<html><body style='width:420px;'>" + CardPaket.escapeHtml(ex.getMessage()) + "</body></html>");
            lblFeedback.setForeground(COLOR_ERROR);
        }
    }

    private void kirimPembayaran() {
        if (sudahDikirim) {
            return;
        }
        if (selectedProofFile == null) {
            lblFeedback.setText("Silakan pilih file bukti pembayaran terlebih dahulu (JPG, JPEG, PNG, atau PDF).");
            lblFeedback.setForeground(COLOR_ERROR);
            return;
        }

        MetodePembayaran metode = rbQris.isSelected()
                ? MetodePembayaran.QRIS_SIMULASI
                : MetodePembayaran.TRANSFER_BANK;

        btnKirimBukti.setEnabled(false);
        btnPilihFile.setEnabled(false);
        btnKirimBukti.setText("Mengirim...");
        lblFeedback.setText("Menyimpan bukti pembayaran...");
        lblFeedback.setForeground(CardPaket.COLOR_MUTED_TEXT);

        SwingWorker<Pembayaran, Void> worker = new SwingWorker<>() {
            @Override
            protected Pembayaran doInBackground() throws SQLException {
                return pembayaranDao.kirimPembayaranDp(booking.getIdBooking(), metode, selectedProofFile);
            }

            @Override
            protected void done() {
                try {
                    Pembayaran saved = get();
                    sudahDikirim = true;
                    booking.setStatusPembayaran(StatusPembayaran.MENUNGGU_VERIFIKASI);
                    lblStatusBayar.setText(StatusPembayaran.MENUNGGU_VERIFIKASI.getLabel());
                    lblStatusBayar.setForeground(COLOR_SUCCESS);
                    btnKirimBukti.setText("Menunggu Verifikasi");
                    rbTransfer.setEnabled(false);
                    rbQris.setEnabled(false);
                    lblFeedback.setText("Bukti pembayaran berhasil dikirim dan sedang menunggu pemeriksaan admin.");
                    lblFeedback.setForeground(COLOR_SUCCESS);
                    btnSelesai.setText("Selesai & Kembali");

                    JOptionPane.showMessageDialog(
                            PembayaranPage.this,
                            "Bukti pembayaran DP berhasil dikirim!\n\n"
                                    + "Kode Booking      : " + booking.getKodeBooking() + "\n"
                                    + "Metode            : " + saved.getMetodePembayaran().getLabel() + "\n"
                                    + "Nominal DP        : " + CardPaket.formatRupiah(saved.getNominalDibayar()) + "\n"
                                    + "Status Pembayaran : Menunggu Verifikasi\n"
                                    + "Status Booking    : " + booking.getStatusBooking().getLabel() + "\n\n"
                                    + "Admin akan memeriksa bukti pembayaran Anda secara manual. "
                                    + "Booking belum otomatis diterima hingga diverifikasi admin.",
                            "Bukti Pembayaran Dikirim",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    btnKirimBukti.setEnabled(true);
                    btnPilihFile.setEnabled(true);
                    btnKirimBukti.setText("Kirim Bukti Pembayaran");
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String msg = cause.getMessage() != null ? cause.getMessage() : "Gagal mengirim bukti pembayaran.";
                    lblFeedback.setText("<html><body style='width:420px;'>" + CardPaket.escapeHtml(msg) + "</body></html>");
                    lblFeedback.setForeground(COLOR_ERROR);
                    JOptionPane.showMessageDialog(
                            PembayaranPage.this,
                            msg,
                            "Gagal Mengirim Bukti",
                            JOptionPane.WARNING_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void kembaliKeDaftarPaket() {
        if (halamanDaftarPaket != null) {
            halamanDaftarPaket.setVisible(true);
            if (halamanDaftarPaket instanceof MainFrame frame) {
                if (MainFrame.CARD_CEK_BOOKING.equals(frame.getCurrentCard())) {
                    frame.getCekBookingPage().muatUlangPencarian();
                } else {
                    frame.refreshActivePackages();
                }
            }
        } else {
            new MainFrame().setVisible(true);
        }
        dispose();
    }

    private String formatSize(long kb) {
        if (kb >= 1024) {
            return String.format("%.2f MB", kb / 1024.0);
        }
        return kb + " KB";
    }

    private JRadioButton createMethodRadio(String text, boolean selected) {
        JRadioButton rb = new JRadioButton(text, selected);
        rb.setOpaque(false);
        rb.setFont(new Font("SansSerif", Font.BOLD, 14));
        rb.setForeground(CardPaket.COLOR_DARK_TEXT);
        rb.setFocusPainted(false);
        rb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return rb;
    }

    private JLabel createSectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Serif", Font.BOLD, 18));
        label.setForeground(CardPaket.COLOR_DARK_TEXT);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JPanel createInfoRow(String key, String value) {
        JLabel val = new JLabel("<html><div style='text-align:right; width:190px;'>"
                + CardPaket.escapeHtml(value) + "</div></html>");
        val.setFont(new Font("SansSerif", Font.BOLD, 13));
        val.setForeground(CardPaket.COLOR_DARK_TEXT);
        return createCustomRow(key, val);
    }

    private JPanel createCustomRow(String key, JLabel val) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

        JLabel k = new JLabel(key);
        k.setFont(new Font("SansSerif", Font.PLAIN, 13));
        k.setForeground(CardPaket.COLOR_MUTED_TEXT);

        val.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(k, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        return row;
    }

    private JPanel createDivider() {
        JPanel line = new JPanel();
        line.setBackground(CardPaket.COLOR_BORDER);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(100, 1));
        line.setAlignmentX(LEFT_ALIGNMENT);
        return line;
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

    /**
     * Ilustrasi pola QR simulasi deterministik (bukan QRIS pembayaran sungguhan).
     */
    private static class QrisPlaceholderPanel extends JPanel {
        private static final int GRID = 15;

        public QrisPlaceholderPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                g2.setColor(CardPaket.COLOR_WHITE);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
                g2.setColor(CardPaket.COLOR_BORDER);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);

                int pad = 12;
                int cell = Math.max(4, (Math.min(w, h) - pad * 2) / GRID);
                int startX = (w - cell * GRID) / 2;
                int startY = (h - cell * GRID) / 2;

                g2.setColor(CardPaket.COLOR_DARK_TEXT);
                for (int r = 0; r < GRID; r++) {
                    for (int c = 0; c < GRID; c++) {
                        boolean inCorner = (r < 4 && c < 4) || (r < 4 && c >= GRID - 4) || (r >= GRID - 4 && c < 4);
                        boolean draw;
                        if (inCorner) {
                            int lr = r >= GRID - 4 ? r - (GRID - 4) : r;
                            int lc = c >= GRID - 4 ? c - (GRID - 4) : c;
                            draw = lr == 0 || lr == 3 || lc == 0 || lc == 3 || (lr == 1 && lc == 1) || (lr == 2 && lc == 2);
                        } else {
                            draw = ((r * 7 + c * 11 + r * c) % 3) == 0;
                        }
                        if (draw) {
                            g2.fillRect(startX + c * cell, startY + r * cell, cell - 1, cell - 1);
                        }
                    }
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
