package fotostudio.halaman;

import Entity.Booking;
import Entity.KonsepFoto;
import Entity.PaketFoto;
import Entity.Pelanggan;
import Imple.BookingImple;
import Imple.KonsepFotoImple;
import Imple.PelangganImple;
import Interface.BookingInterface;
import Interface.BookingInterface.BigDecimalHolder;
import Interface.BookingInterface.BookingRequest;
import Interface.BookingInterface.SlotJamInfo;
import Interface.KonsepFotoInterface;
import Koneksi.Koneksi;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.ImagePanel;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Halaman Formulir Booking Foto untuk pelanggan dengan tema Soft Elegant.
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Form ini ditulis secara programatik
 * menggunakan layout manager Java Swing (belum memiliki metadata XML {@code .form}),
 * sehingga belum dapat diedit langsung melalui tab <i>Design</i> NetBeans sebelum
 * dibuat ulang sebagai JFrame Form di dalam NetBeans.</p>
 */
public class BookingPage extends JFrame {

    private static final Color COLOR_SELECTED_BG = new Color(0xF1, 0xDF, 0xDF);
    private static final Color COLOR_DISABLED_BG = new Color(0xF2, 0xEE, 0xEA);
    private static final Color COLOR_DISABLED_TEXT = new Color(0xA4, 0x9C, 0x99);
    private static final Color COLOR_ERROR = new Color(0xB8, 0x4A, 0x4A);
    private static final Color COLOR_SUCCESS = new Color(0x3E, 0x7A, 0x57);

    private static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter FORMAT_JAM = DateTimeFormatter.ofPattern("HH:mm");

    private final PaketFoto paketTerpilih;
    private final JFrame halamanSebelumnya;
    private final BookingInterface bookingDao;
    private final KonsepFotoInterface konsepDao;

    private final JPanel mainColumnsPanel;
    private final JPanel formCard;
    private final JPanel summaryCard;

    private final JTextField txtNama;
    private final JTextField txtNoHp;
    private final JLabel lblPhoneHint;
    private final JComboBox<KonsepFoto> cmbKonsep;
    private final JLabel lblKonsepDesk;
    private final JPanel konsepPreviewHost;
    private final JSpinner spnTanggal;
    private final JLabel lblTanggalHint;
    private final JPanel slotGridPanel;
    private final JLabel lblSlotInfo;
    private final RoundedButton btnCekJadwal;
    private final JSpinner spnJumlahOrang;
    private final JTextArea txtCatatan;
    private final JLabel lblFormError;

    private final JLabel lblSumKonsep;
    private final JLabel lblSumTanggal;
    private final JLabel lblSumJam;
    private final JLabel lblSumOrang;
    private final JLabel lblSumHarga;
    private final JLabel lblSumDp;
    private final RoundedButton btnKonfirmasi;
    private final RoundedButton btnKembaliBawah;

    private LocalTime selectedJamMulai = null;
    private LocalTime selectedJamSelesai = null;
    private BigDecimal persentaseDp = new BigDecimal("30");
    private int durasiSesiMenit = 60;
    private List<SlotJamInfo> currentSlots = new ArrayList<>();
    private final List<SlotButton> slotButtons = new ArrayList<>();
    private boolean isStackedLayout = false;

    public BookingPage(PaketFoto paketTerpilih, JFrame halamanSebelumnya) {
        this(paketTerpilih, halamanSebelumnya, new BookingImple(), new KonsepFotoImple());
    }

    public BookingPage(PaketFoto paketTerpilih, JFrame halamanSebelumnya,
                       BookingInterface bookingDao, KonsepFotoInterface konsepDao) {
        if (paketTerpilih == null) {
            throw new IllegalArgumentException("Paket foto wajib dipilih sebelum membuka halaman booking.");
        }
        this.paketTerpilih = paketTerpilih;
        this.halamanSebelumnya = halamanSebelumnya;
        this.bookingDao = bookingDao != null ? bookingDao : new BookingImple();
        this.konsepDao = konsepDao != null ? konsepDao : new KonsepFotoImple();

        setTitle("FotoStudio — Booking Paket " + paketTerpilih.getNamaPaket());
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(760, 650));
        setSize(1160, 790);
        setLocationRelativeTo(halamanSebelumnya);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                kembaliKeDaftarPaket(false);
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

        RoundedButton btnKembaliHeader = new RoundedButton(
                "← Kembali ke Daftar Paket",
                CardPaket.COLOR_CREAM,
                CardPaket.COLOR_DARK_TEXT,
                CardPaket.COLOR_BORDER
        );
        btnKembaliHeader.setPreferredSize(new Dimension(210, 36));
        btnKembaliHeader.addActionListener(e -> kembaliKeDaftarPaket(false));
        header.add(btnKembaliHeader, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Konten Scrollable
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setBackground(CardPaket.COLOR_CREAM);
        content.setBorder(new EmptyBorder(22, 28, 28, 28));

        JPanel intro = new JPanel();
        intro.setOpaque(false);
        intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Formulir Booking Sesi");
        title.setFont(new Font("Serif", Font.BOLD, 28));
        title.setForeground(CardPaket.COLOR_DARK_TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "Lengkapi detail pemesanan Anda untuk paket " + paketTerpilih.getNamaPaket()
                        + ". Jadwal akan dicek langsung ke database."
        );
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(CardPaket.COLOR_MUTED_TEXT);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        intro.add(title);
        intro.add(Box.createVerticalStrut(4));
        intro.add(subtitle);
        content.add(intro, BorderLayout.NORTH);

        // Panel dua kolom responsif
        mainColumnsPanel = new JPanel(new GridBagLayout());
        mainColumnsPanel.setOpaque(false);

        // ---- KARTU FORM (KIRI) ----
        formCard = new RoundedCardPanel();
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBorder(new EmptyBorder(22, 24, 24, 24));

        // 1. Nama Pelanggan
        formCard.add(createSectionLabel("Data Pelanggan"));
        formCard.add(Box.createVerticalStrut(10));
        formCard.add(createFieldLabel("Nama Lengkap *"));
        txtNama = createStyledTextField();
        formCard.add(Box.createVerticalStrut(4));
        formCard.add(txtNama);
        formCard.add(Box.createVerticalStrut(12));

        // 2. Nomor HP
        formCard.add(createFieldLabel("Nomor HP *"));
        txtNoHp = createStyledTextField();
        lblPhoneHint = new JLabel("Contoh: 0812 3456 7890, 62812..., atau +62 812-3456-7890");
        lblPhoneHint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblPhoneHint.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblPhoneHint.setAlignmentX(LEFT_ALIGNMENT);

        txtNoHp.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updatePhoneHint();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updatePhoneHint();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updatePhoneHint();
            }
        });

        formCard.add(Box.createVerticalStrut(4));
        formCard.add(txtNoHp);
        formCard.add(Box.createVerticalStrut(4));
        formCard.add(lblPhoneHint);
        formCard.add(Box.createVerticalStrut(18));

        // 3. Konsep Foto
        formCard.add(createSectionLabel("Konsep & Background Foto"));
        formCard.add(Box.createVerticalStrut(8));
        formCard.add(createFieldLabel("Pilih Konsep Foto *"));

        cmbKonsep = new JComboBox<>();
        cmbKonsep.setFont(new Font("SansSerif", Font.PLAIN, 14));
        cmbKonsep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        cmbKonsep.setAlignmentX(LEFT_ALIGNMENT);
        cmbKonsep.setBackground(CardPaket.COLOR_WHITE);
        cmbKonsep.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof KonsepFoto k) {
                    setText(k.getNamaKonsep());
                }
                return this;
            }
        });
        cmbKonsep.addActionListener(e -> updateKonsepPreview());

        JPanel konsepDetailRow = new JPanel(new BorderLayout(12, 0));
        konsepDetailRow.setOpaque(false);
        konsepDetailRow.setAlignmentX(LEFT_ALIGNMENT);
        konsepDetailRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));

        konsepPreviewHost = new JPanel(new BorderLayout());
        konsepPreviewHost.setOpaque(false);
        konsepPreviewHost.setPreferredSize(new Dimension(96, 68));

        lblKonsepDesk = new JLabel("Memuat daftar konsep foto...");
        lblKonsepDesk.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblKonsepDesk.setForeground(CardPaket.COLOR_MUTED_TEXT);
        konsepDetailRow.add(konsepPreviewHost, BorderLayout.WEST);
        konsepDetailRow.add(lblKonsepDesk, BorderLayout.CENTER);

        formCard.add(Box.createVerticalStrut(4));
        formCard.add(cmbKonsep);
        formCard.add(Box.createVerticalStrut(8));
        formCard.add(konsepDetailRow);
        formCard.add(Box.createVerticalStrut(18));

        // 4. Tanggal & Jam Sesi
        formCard.add(createSectionLabel("Jadwal Pemotretan"));
        formCard.add(Box.createVerticalStrut(8));

        LocalDate besok = LocalDate.now(Koneksi.APP_ZONE).plusDays(BookingImple.MIN_HARI_BOOKING);
        LocalDate maxTanggal = LocalDate.now(Koneksi.APP_ZONE).plusDays(BookingImple.MAX_HARI_BOOKING);

        JPanel tanggalRow = new JPanel(new BorderLayout(10, 0));
        tanggalRow.setOpaque(false);
        tanggalRow.setAlignmentX(LEFT_ALIGNMENT);
        tanggalRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        Date initialDate = Date.from(besok.atStartOfDay(Koneksi.APP_ZONE).toInstant());
        SpinnerDateModel dateModel = new SpinnerDateModel(initialDate, null, null, Calendar.DAY_OF_MONTH);
        spnTanggal = new JSpinner(dateModel);
        spnTanggal.setEditor(new JSpinner.DateEditor(spnTanggal, "yyyy-MM-dd"));
        spnTanggal.setFont(new Font("SansSerif", Font.PLAIN, 14));
        spnTanggal.addChangeListener(e -> {
            selectedJamMulai = null;
            selectedJamSelesai = null;
            validateTanggalHint();
            updateSummary();
            loadSlotsForSelectedDate();
        });

        btnCekJadwal = new RoundedButton("Cek Jadwal", CardPaket.COLOR_CREAM, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_BORDER);
        btnCekJadwal.setPreferredSize(new Dimension(120, 36));
        btnCekJadwal.addActionListener(e -> loadSlotsForSelectedDate());

        tanggalRow.add(spnTanggal, BorderLayout.CENTER);
        tanggalRow.add(btnCekJadwal, BorderLayout.EAST);

        lblTanggalHint = new JLabel(
                "Tersedia: " + besok.format(FORMAT_TANGGAL) + " s.d. " + maxTanggal.format(FORMAT_TANGGAL)
                        + " (minimal H-1, maksimal 30 hari)."
        );
        lblTanggalHint.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblTanggalHint.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblTanggalHint.setAlignmentX(LEFT_ALIGNMENT);

        formCard.add(createFieldLabel("Tanggal Pemotretan *"));
        formCard.add(Box.createVerticalStrut(4));
        formCard.add(tanggalRow);
        formCard.add(Box.createVerticalStrut(4));
        formCard.add(lblTanggalHint);
        formCard.add(Box.createVerticalStrut(12));

        // 5. Slot Jam 09.00 - 17.00
        formCard.add(createFieldLabel("Pilih Jam Sesi (1 jam, operasional 09:00 - 17:00) *"));
        lblSlotInfo = new JLabel("Memuat ketersediaan jadwal...");
        lblSlotInfo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSlotInfo.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblSlotInfo.setAlignmentX(LEFT_ALIGNMENT);

        slotGridPanel = new JPanel(new GridLayout(0, 2, 8, 8));
        slotGridPanel.setOpaque(false);
        slotGridPanel.setAlignmentX(LEFT_ALIGNMENT);
        slotGridPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 240));

        formCard.add(Box.createVerticalStrut(4));
        formCard.add(lblSlotInfo);
        formCard.add(Box.createVerticalStrut(8));
        formCard.add(slotGridPanel);
        formCard.add(Box.createVerticalStrut(16));

        // 6. Jumlah Orang
        formCard.add(createFieldLabel("Jumlah Orang * (Maks. " + paketTerpilih.getMaksOrang() + " orang)"));
        spnJumlahOrang = new JSpinner(new SpinnerNumberModel(1, 1, Math.max(1, paketTerpilih.getMaksOrang()), 1));
        spnJumlahOrang.setFont(new Font("SansSerif", Font.PLAIN, 14));
        spnJumlahOrang.setMaximumSize(new Dimension(180, 36));
        spnJumlahOrang.setAlignmentX(LEFT_ALIGNMENT);
        spnJumlahOrang.addChangeListener(e -> updateSummary());

        formCard.add(Box.createVerticalStrut(4));
        formCard.add(spnJumlahOrang);
        formCard.add(Box.createVerticalStrut(14));

        // 7. Catatan Tambahan
        formCard.add(createFieldLabel("Catatan Tambahan (Opsional)"));
        txtCatatan = new JTextArea(3, 20);
        txtCatatan.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtCatatan.setLineWrap(true);
        txtCatatan.setWrapStyleWord(true);
        txtCatatan.setForeground(CardPaket.COLOR_DARK_TEXT);
        txtCatatan.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane catatanScroll = new JScrollPane(txtCatatan);
        catatanScroll.setBorder(BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true));
        catatanScroll.setAlignmentX(LEFT_ALIGNMENT);
        catatanScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));

        formCard.add(Box.createVerticalStrut(4));
        formCard.add(catatanScroll);
        formCard.add(Box.createVerticalStrut(12));

        // Area pesan error form
        lblFormError = new JLabel(" ");
        lblFormError.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblFormError.setForeground(COLOR_ERROR);
        lblFormError.setAlignmentX(LEFT_ALIGNMENT);
        formCard.add(lblFormError);

        // ---- KARTU RINGKASAN (KANAN) ----
        summaryCard = new RoundedCardPanel();
        summaryCard.setLayout(new BoxLayout(summaryCard, BoxLayout.Y_AXIS));
        summaryCard.setBorder(new EmptyBorder(20, 20, 22, 20));

        BufferedImage imgPaket = CardPaket.loadImage(paketTerpilih.getGambarPath());
        ImagePanel paketImgPanel = new ImagePanel(imgPaket, paketTerpilih.getNamaPaket());
        paketImgPanel.setPreferredSize(new Dimension(300, 175));
        paketImgPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 175));
        paketImgPanel.setAlignmentX(LEFT_ALIGNMENT);
        summaryCard.add(paketImgPanel);
        summaryCard.add(Box.createVerticalStrut(14));

        JLabel lblSumTitle = new JLabel("Ringkasan Pemesanan");
        lblSumTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblSumTitle.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblSumTitle.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblPaketNama = new JLabel("Paket " + paketTerpilih.getNamaPaket());
        lblPaketNama.setFont(new Font("Serif", Font.BOLD, 22));
        lblPaketNama.setForeground(CardPaket.COLOR_DARK_TEXT);
        lblPaketNama.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblPaketMeta = new JLabel(paketTerpilih.getDurasiMenit() + " menit  •  Maks. " + paketTerpilih.getMaksOrang() + " orang");
        lblPaketMeta.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblPaketMeta.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblPaketMeta.setAlignmentX(LEFT_ALIGNMENT);

        summaryCard.add(lblSumTitle);
        summaryCard.add(Box.createVerticalStrut(4));
        summaryCard.add(lblPaketNama);
        summaryCard.add(Box.createVerticalStrut(2));
        summaryCard.add(lblPaketMeta);
        summaryCard.add(Box.createVerticalStrut(14));

        JPanel divider1 = createDivider();
        summaryCard.add(divider1);
        summaryCard.add(Box.createVerticalStrut(12));

        lblSumKonsep = new JLabel("-");
        lblSumTanggal = new JLabel("-");
        lblSumJam = new JLabel("Belum dipilih");
        lblSumOrang = new JLabel("1 orang");

        summaryCard.add(createSummaryRow("Konsep", lblSumKonsep));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createSummaryRow("Tanggal", lblSumTanggal));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createSummaryRow("Jam Sesi", lblSumJam));
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(createSummaryRow("Jumlah", lblSumOrang));
        summaryCard.add(Box.createVerticalStrut(12));

        summaryCard.add(createDivider());
        summaryCard.add(Box.createVerticalStrut(12));

        lblSumHarga = new JLabel(CardPaket.formatRupiah(paketTerpilih.getHarga()));
        lblSumHarga.setFont(new Font("SansSerif", Font.BOLD, 20));
        lblSumHarga.setForeground(CardPaket.COLOR_DARK_TEXT);

        lblSumDp = new JLabel("Estimasi DP (30%): " + CardPaket.formatRupiah(hitungDp(paketTerpilih.getHarga())));
        lblSumDp.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSumDp.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblSumDp.setAlignmentX(LEFT_ALIGNMENT);

        summaryCard.add(createSummaryRow("Harga Paket", lblSumHarga));
        summaryCard.add(Box.createVerticalStrut(4));
        summaryCard.add(lblSumDp);
        summaryCard.add(Box.createVerticalStrut(12));

        JLabel lblNoteTahap = new JLabel(
                "<html><body style='width:255px;'>Status awal booking adalah <b>Menunggu Konfirmasi</b>. "
                        + "Setelah konfirmasi, Anda akan diarahkan ke halaman pembayaran DP.</body></html>"
        );
        lblNoteTahap.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblNoteTahap.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblNoteTahap.setAlignmentX(LEFT_ALIGNMENT);
        lblNoteTahap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));
        lblNoteTahap.setOpaque(true);
        lblNoteTahap.setBackground(CardPaket.COLOR_CREAM);
        summaryCard.add(lblNoteTahap);
        summaryCard.add(Box.createVerticalStrut(18));

        btnKonfirmasi = new RoundedButton(
                "Konfirmasi Booking",
                CardPaket.COLOR_DUSTY_PINK,
                CardPaket.COLOR_DARK_TEXT,
                CardPaket.COLOR_DUSTY_PINK
        );
        btnKonfirmasi.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btnKonfirmasi.setHoverForeground(Color.WHITE);
        btnKonfirmasi.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnKonfirmasi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btnKonfirmasi.setPreferredSize(new Dimension(280, 44));
        btnKonfirmasi.setAlignmentX(LEFT_ALIGNMENT);
        btnKonfirmasi.addActionListener(e -> submitBooking());

        btnKembaliBawah = new RoundedButton(
                "Kembali",
                CardPaket.COLOR_WHITE,
                CardPaket.COLOR_DARK_TEXT,
                CardPaket.COLOR_BORDER
        );
        btnKembaliBawah.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btnKembaliBawah.setPreferredSize(new Dimension(280, 40));
        btnKembaliBawah.setAlignmentX(LEFT_ALIGNMENT);
        btnKembaliBawah.addActionListener(e -> kembaliKeDaftarPaket(false));

        summaryCard.add(btnKonfirmasi);
        summaryCard.add(Box.createVerticalStrut(8));
        summaryCard.add(btnKembaliBawah);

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
                boolean shouldStack = getWidth() < 920;
                if (shouldStack != isStackedLayout) {
                    layoutColumns(shouldStack);
                }
            }
        });

        updateSummary();
        loadInitialData();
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
            mainColumnsPanel.add(formCard, gbc);

            gbc.gridy = 1;
            gbc.insets = new Insets(0, 0, 0, 0);
            mainColumnsPanel.add(summaryCard, gbc);
        } else {
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.62;
            gbc.insets = new Insets(0, 0, 0, 12);
            mainColumnsPanel.add(formCard, gbc);

            gbc.gridx = 1;
            gbc.weightx = 0.38;
            gbc.insets = new Insets(0, 12, 0, 0);
            mainColumnsPanel.add(summaryCard, gbc);
        }
        mainColumnsPanel.revalidate();
        mainColumnsPanel.repaint();
    }

    private void loadInitialData() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private List<KonsepFoto> konsepList = new ArrayList<>();
            private BigDecimalHolder config;
            private Exception error;

            @Override
            protected Void doInBackground() {
                try {
                    konsepList = konsepDao.findActive();
                    config = bookingDao.getPengaturanRingkas();
                } catch (SQLException ex) {
                    error = ex;
                }
                return null;
            }

            @Override
            protected void done() {
                if (error != null) {
                    lblKonsepDesk.setText("Gagal memuat konsep: " + error.getMessage());
                    setFormError("Gagal memuat konfigurasi booking dari database.");
                } else {
                    DefaultComboBoxModel<KonsepFoto> model = new DefaultComboBoxModel<>();
                    for (KonsepFoto k : konsepList) {
                        model.addElement(k);
                    }
                    cmbKonsep.setModel(model);
                    updateKonsepPreview();

                    if (config != null) {
                        persentaseDp = config.getPersentaseDp();
                        durasiSesiMenit = config.getDurasiSesiMenit();
                        lblSumDp.setText("Estimasi DP (" + persentaseDp.stripTrailingZeros().toPlainString() + "%): "
                                + CardPaket.formatRupiah(hitungDp(paketTerpilih.getHarga())));
                    }
                }
                updateSummary();
                loadSlotsForSelectedDate();
            }
        };
        worker.execute();
    }

    private void loadSlotsForSelectedDate() {
        LocalDate tanggal = getSelectedDate();
        validateTanggalHint();

        btnCekJadwal.setEnabled(false);
        lblSlotInfo.setText("Memeriksa jadwal tersedia...");
        lblSlotInfo.setForeground(CardPaket.COLOR_MUTED_TEXT);

        SwingWorker<List<SlotJamInfo>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<SlotJamInfo> doInBackground() throws SQLException {
                return bookingDao.getDaftarSlotOperasional(tanggal);
            }

            @Override
            protected void done() {
                btnCekJadwal.setEnabled(true);
                try {
                    currentSlots = get();
                    renderSlots(tanggal, currentSlots);
                } catch (Exception ex) {
                    slotGridPanel.removeAll();
                    slotButtons.clear();
                    selectedJamMulai = null;
                    selectedJamSelesai = null;
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    lblSlotInfo.setText("Gagal memuat jadwal: " + cause.getMessage());
                    lblSlotInfo.setForeground(COLOR_ERROR);
                    slotGridPanel.revalidate();
                    slotGridPanel.repaint();
                    updateSummary();
                }
            }
        };
        worker.execute();
    }

    private void renderSlots(LocalDate tanggal, List<SlotJamInfo> slots) {
        slotGridPanel.removeAll();
        slotButtons.clear();

        LocalDate minTgl = LocalDate.now(Koneksi.APP_ZONE).plusDays(BookingImple.MIN_HARI_BOOKING);
        LocalDate maxTgl = LocalDate.now(Koneksi.APP_ZONE).plusDays(BookingImple.MAX_HARI_BOOKING);
        boolean tanggalValid = !tanggal.isBefore(minTgl) && !tanggal.isAfter(maxTgl);

        int tersediaCount = 0;
        boolean selectionStillAvailable = false;

        for (SlotJamInfo info : slots) {
            boolean clickable = tanggalValid && info.isTersedia();
            if (clickable) {
                tersediaCount++;
            }
            boolean isSelected = clickable && info.getJamMulai().equals(selectedJamMulai);
            if (isSelected) {
                selectionStillAvailable = true;
            }

            String text = info.getJamMulai().format(FORMAT_JAM) + " - " + info.getJamSelesai().format(FORMAT_JAM)
                    + (info.isTersedia() ? "" : "  (" + info.getLabelStatus() + ")");
            SlotButton btn = new SlotButton(text, info, isSelected);
            btn.setEnabled(clickable);
            btn.addActionListener(e -> {
                selectedJamMulai = info.getJamMulai();
                selectedJamSelesai = info.getJamSelesai();
                for (SlotButton sb : slotButtons) {
                    sb.setSelectedSlot(sb == btn);
                }
                clearFormError();
                updateSummary();
            });
            slotButtons.add(btn);
            slotGridPanel.add(btn);
        }

        if (!selectionStillAvailable) {
            selectedJamMulai = null;
            selectedJamSelesai = null;
        }

        if (!tanggalValid) {
            lblSlotInfo.setText("Pilih tanggal antara H+1 sampai H+30 agar slot dapat dipesan.");
            lblSlotInfo.setForeground(COLOR_ERROR);
        } else if (tersediaCount == 0) {
            lblSlotInfo.setText("Semua slot pada tanggal ini sudah penuh atau ditutup.");
            lblSlotInfo.setForeground(COLOR_ERROR);
        } else {
            lblSlotInfo.setText(tersediaCount + " dari " + slots.size() + " slot tersedia pada "
                    + tanggal.format(FORMAT_TANGGAL) + ".");
            lblSlotInfo.setForeground(COLOR_SUCCESS);
        }

        slotGridPanel.revalidate();
        slotGridPanel.repaint();
        updateSummary();
    }

    private void submitBooking() {
        clearFormError();

        String nama = txtNama.getText().trim();
        String rawPhone = txtNoHp.getText().trim();
        KonsepFoto konsep = (KonsepFoto) cmbKonsep.getSelectedItem();
        LocalDate tanggal = getSelectedDate();
        int jumlahOrang = ((Number) spnJumlahOrang.getValue()).intValue();
        String catatan = txtCatatan.getText().trim();

        if (nama.isEmpty()) {
            setFormError("Nama lengkap pelanggan wajib diisi.");
            txtNama.requestFocusInWindow();
            return;
        }

        String normalizedPhone = PelangganImple.normalizeNoHp(rawPhone);
        if (normalizedPhone == null || !normalizedPhone.matches("^0[0-9]{8,14}$")) {
            setFormError("Nomor HP tidak valid. Gunakan format 08..., 62..., atau +62... (9-15 digit).");
            txtNoHp.requestFocusInWindow();
            return;
        }

        if (konsep == null) {
            setFormError("Silakan pilih konsep/background foto terlebih dahulu.");
            cmbKonsep.requestFocusInWindow();
            return;
        }

        LocalDate today = LocalDate.now(Koneksi.APP_ZONE);
        LocalDate minTgl = today.plusDays(BookingImple.MIN_HARI_BOOKING);
        LocalDate maxTgl = today.plusDays(BookingImple.MAX_HARI_BOOKING);
        if (tanggal.isBefore(today)) {
            setFormError("Tanggal pemotretan tidak boleh di masa lalu.");
            return;
        }
        if (tanggal.isBefore(minTgl)) {
            setFormError("Booking minimal 1 hari sebelum tanggal pemotretan (paling cepat " + minTgl.format(FORMAT_TANGGAL) + ").");
            return;
        }
        if (tanggal.isAfter(maxTgl)) {
            setFormError("Booking maksimal 30 hari ke depan (paling lambat " + maxTgl.format(FORMAT_TANGGAL) + ").");
            return;
        }

        if (selectedJamMulai == null) {
            setFormError("Silakan pilih salah satu slot jam yang tersedia.");
            return;
        }

        if (jumlahOrang < 1 || jumlahOrang > paketTerpilih.getMaksOrang()) {
            setFormError("Jumlah orang harus antara 1 dan " + paketTerpilih.getMaksOrang() + " orang.");
            return;
        }

        final LocalTime jamMulaiFinal = selectedJamMulai;
        final LocalTime jamSelesaiFinal = selectedJamSelesai != null
                ? selectedJamSelesai
                : selectedJamMulai.plusMinutes(durasiSesiMenit);

        btnKonfirmasi.setEnabled(false);
        btnKonfirmasi.setText("Memeriksa...");

        // Tahap 1: Cek apakah nomor HP sudah terdaftar atas nama berbeda sebelum menyimpan booking
        SwingWorker<Optional<Pelanggan>, Void> checkWorker = new SwingWorker<>() {
            @Override
            protected Optional<Pelanggan> doInBackground() throws SQLException {
                return bookingDao.cekPelangganTerdaftar(rawPhone);
            }

            @Override
            protected void done() {
                try {
                    Optional<Pelanggan> existingOpt = get();
                    boolean gunakanDataLama = false;
                    if (existingOpt.isPresent()) {
                        Pelanggan existing = existingOpt.get();
                        boolean sameName = existing.getNamaLengkap() != null
                                && existing.getNamaLengkap().trim().equalsIgnoreCase(nama);
                        if (!sameName) {
                            btnKonfirmasi.setEnabled(true);
                            btnKonfirmasi.setText("Konfirmasi Booking");

                            Object[] options = new Object[] {
                                "Gunakan data pelanggan yang terdaftar",
                                "Kembali dan periksa data"
                            };
                            int choice = JOptionPane.showOptionDialog(
                                    BookingPage.this,
                                    "Nomor HP ini sudah terdaftar atas nama " + existing.getNamaLengkap()
                                            + ". Apakah Anda ingin menggunakan data pelanggan tersebut?",
                                    "Konfirmasi Data Pelanggan",
                                    JOptionPane.YES_NO_OPTION,
                                    JOptionPane.QUESTION_MESSAGE,
                                    null,
                                    options,
                                    options[1]
                            );
                            if (choice != JOptionPane.YES_OPTION) {
                                txtNama.requestFocusInWindow();
                                return;
                            }
                            gunakanDataLama = true;
                        }
                    }

                    eksekusiSimpanBooking(nama, rawPhone, konsep, tanggal,
                            jamMulaiFinal, jamSelesaiFinal, jumlahOrang, catatan, gunakanDataLama);
                } catch (Exception ex) {
                    btnKonfirmasi.setEnabled(true);
                    btnKonfirmasi.setText("Konfirmasi Booking");
                    setFormError("Gagal memeriksa data pelanggan. Silakan coba kembali.");
                }
            }
        };
        checkWorker.execute();
    }

    private void eksekusiSimpanBooking(String nama, String rawPhone, KonsepFoto konsep,
                                       LocalDate tanggal, LocalTime jamMulaiFinal, LocalTime jamSelesaiFinal,
                                       int jumlahOrang, String catatan, boolean gunakanDataLama) {
        BookingRequest request = new BookingRequest(
                nama,
                rawPhone,
                paketTerpilih.getIdPaket(),
                konsep.getIdKonsep(),
                tanggal,
                jamMulaiFinal,
                jumlahOrang,
                catatan,
                gunakanDataLama
        );

        btnKonfirmasi.setEnabled(false);
        btnKonfirmasi.setText("Memproses...");

        SwingWorker<Booking, Void> worker = new SwingWorker<>() {
            @Override
            protected Booking doInBackground() throws SQLException {
                if (!bookingDao.cekKetersediaanJadwal(tanggal, jamMulaiFinal, jamSelesaiFinal)) {
                    throw new SQLException(BookingImple.MSG_SLOT_CONFLICT);
                }
                return bookingDao.buatBooking(request);
            }

            @Override
            protected void done() {
                btnKonfirmasi.setEnabled(true);
                btnKonfirmasi.setText("Konfirmasi Booking");
                try {
                    Booking saved = get();
                    showSuccessDialog(saved);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String msg = (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException)
                            ? cause.getMessage()
                            : (BookingImple.MSG_SLOT_CONFLICT.equals(cause.getMessage())
                                    ? BookingImple.MSG_SLOT_CONFLICT
                                    : "Terjadi kendala saat menyimpan booking. Silakan coba kembali.");
                    setFormError(msg);
                    JOptionPane.showMessageDialog(
                            BookingPage.this,
                            msg,
                            "Booking Tidak Dapat Disimpan",
                            JOptionPane.WARNING_MESSAGE
                    );
                    loadSlotsForSelectedDate();
                }
            }
        };
        worker.execute();
    }

    private void showSuccessDialog(Booking booking) {
        JDialog dialog = new JDialog(this, "Booking Berhasil — " + booking.getKodeBooking(), true);
        dialog.setSize(520, 560);
        dialog.setMinimumSize(new Dimension(440, 480));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(CardPaket.COLOR_CREAM);
        root.setBorder(new EmptyBorder(24, 24, 22, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel lblOk = new JLabel("BOOKING BERHASIL DIBUAT");
        lblOk.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblOk.setForeground(COLOR_SUCCESS);
        lblOk.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblKode = new JLabel(booking.getKodeBooking());
        lblKode.setFont(new Font("Serif", Font.BOLD, 30));
        lblKode.setForeground(CardPaket.COLOR_DARK_TEXT);
        lblKode.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblSub = new JLabel("Simpan kode booking ini untuk cek status atau verifikasi studio.");
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSub.setForeground(CardPaket.COLOR_MUTED_TEXT);
        lblSub.setAlignmentX(CENTER_ALIGNMENT);

        header.add(lblOk);
        header.add(Box.createVerticalStrut(6));
        header.add(lblKode);
        header.add(Box.createVerticalStrut(4));
        header.add(lblSub);
        root.add(header, BorderLayout.NORTH);

        RoundedCardPanel card = new RoundedCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        card.add(createDialogRow("Nama Pelanggan", booking.getNamaPelanggan()));
        card.add(Box.createVerticalStrut(8));
        card.add(createDialogRow("Nomor HP", booking.getNoHpPelanggan()));
        card.add(Box.createVerticalStrut(8));
        card.add(createDialogRow("Paket Foto", booking.getNamaPaket()));
        card.add(Box.createVerticalStrut(8));
        card.add(createDialogRow("Konsep Foto", booking.getNamaKonsep() != null ? booking.getNamaKonsep() : "-"));
        card.add(Box.createVerticalStrut(8));
        card.add(createDialogRow("Tanggal", booking.getTanggalPemotretan().format(FORMAT_TANGGAL)));
        card.add(Box.createVerticalStrut(8));
        card.add(createDialogRow("Jam Sesi", booking.getJamMulai().format(FORMAT_JAM) + " - " + booking.getJamSelesai().format(FORMAT_JAM)));
        card.add(Box.createVerticalStrut(8));
        card.add(createDialogRow("Jumlah Orang", booking.getJumlahOrang() + " orang"));
        card.add(Box.createVerticalStrut(10));
        card.add(createDivider());
        card.add(Box.createVerticalStrut(10));
        card.add(createDialogRow("Total Harga", CardPaket.formatRupiah(booking.getTotalHarga())));
        card.add(Box.createVerticalStrut(8));
        card.add(createDialogRow("DP Wajib", CardPaket.formatRupiah(booking.getNominalDpWajib())));
        card.add(Box.createVerticalStrut(8));
        card.add(createDialogRow("Status Booking", booking.getStatusBooking().getLabel()));
        card.add(Box.createVerticalStrut(8));
        card.add(createDialogRow("Status Pembayaran", booking.getStatusPembayaran().getLabel()));

        if (booking.getCatatanPelanggan() != null && !booking.getCatatanPelanggan().isBlank()) {
            card.add(Box.createVerticalStrut(10));
            card.add(createDialogRow("Catatan", booking.getCatatanPelanggan()));
        }

        JScrollPane dialogScroll = new JScrollPane(card);
        dialogScroll.setBorder(null);
        dialogScroll.getViewport().setBackground(CardPaket.COLOR_CREAM);
        root.add(dialogScroll, BorderLayout.CENTER);

        RoundedButton btnBayar = new RoundedButton(
                "Lanjut ke Pembayaran DP",
                CardPaket.COLOR_DUSTY_PINK,
                CardPaket.COLOR_DARK_TEXT,
                CardPaket.COLOR_DUSTY_PINK
        );
        btnBayar.setPreferredSize(new Dimension(230, 42));
        btnBayar.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btnBayar.setHoverForeground(Color.WHITE);
        btnBayar.addActionListener(e -> {
            dialog.dispose();
            PembayaranPage halamanBayar = new PembayaranPage(booking, halamanSebelumnya);
            halamanBayar.setVisible(true);
            // Tutup BookingPage agar tombol kembali tidak menyebabkan booking tersimpan ulang
            dispose();
        });

        RoundedButton btnNanti = new RoundedButton(
                "Kembali ke Paket",
                CardPaket.COLOR_WHITE,
                CardPaket.COLOR_DARK_TEXT,
                CardPaket.COLOR_BORDER
        );
        btnNanti.setPreferredSize(new Dimension(160, 42));
        btnNanti.addActionListener(e -> {
            dialog.dispose();
            kembaliKeDaftarPaket(true);
        });

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        footer.setOpaque(false);
        footer.add(btnNanti);
        footer.add(btnBayar);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void kembaliKeDaftarPaket(boolean reload) {
        if (halamanSebelumnya != null) {
            halamanSebelumnya.setVisible(true);
            if (reload && halamanSebelumnya instanceof MainFrame frame) {
                frame.refreshActivePackages();
            }
        }
        dispose();
    }

    private void updatePhoneHint() {
        String raw = txtNoHp.getText();
        if (raw == null || raw.isBlank()) {
            lblPhoneHint.setText("Contoh: 0812 3456 7890, 62812..., atau +62 812-3456-7890");
            lblPhoneHint.setForeground(CardPaket.COLOR_MUTED_TEXT);
            return;
        }
        String normalized = PelangganImple.normalizeNoHp(raw);
        if (normalized != null && normalized.matches("^0[0-9]{8,14}$")) {
            lblPhoneHint.setText("Tersimpan sebagai: " + normalized);
            lblPhoneHint.setForeground(COLOR_SUCCESS);
        } else {
            lblPhoneHint.setText("Format harus 9-15 digit (awalan 0, 62, atau +62).");
            lblPhoneHint.setForeground(COLOR_ERROR);
        }
    }

    private void validateTanggalHint() {
        LocalDate tgl = getSelectedDate();
        LocalDate today = LocalDate.now(Koneksi.APP_ZONE);
        LocalDate minTgl = today.plusDays(BookingImple.MIN_HARI_BOOKING);
        LocalDate maxTgl = today.plusDays(BookingImple.MAX_HARI_BOOKING);

        if (tgl.isBefore(today)) {
            lblTanggalHint.setText("Tanggal tidak boleh di masa lalu.");
            lblTanggalHint.setForeground(COLOR_ERROR);
        } else if (tgl.isBefore(minTgl)) {
            lblTanggalHint.setText("Minimal H-1 sebelum sesi (paling cepat " + minTgl.format(FORMAT_TANGGAL) + ").");
            lblTanggalHint.setForeground(COLOR_ERROR);
        } else if (tgl.isAfter(maxTgl)) {
            lblTanggalHint.setText("Maksimal 30 hari ke depan (s.d. " + maxTgl.format(FORMAT_TANGGAL) + ").");
            lblTanggalHint.setForeground(COLOR_ERROR);
        } else {
            lblTanggalHint.setText("Tanggal valid (" + tgl.format(FORMAT_TANGGAL) + ").");
            lblTanggalHint.setForeground(COLOR_SUCCESS);
        }
    }

    private void updateKonsepPreview() {
        KonsepFoto k = (KonsepFoto) cmbKonsep.getSelectedItem();
        konsepPreviewHost.removeAll();
        if (k == null) {
            lblKonsepDesk.setText("Belum ada konsep foto aktif.");
        } else {
            BufferedImage img = CardPaket.loadImage(k.getGambarPath());
            ImagePanel thumb = new ImagePanel(img, k.getNamaKonsep());
            thumb.setPreferredSize(new Dimension(96, 68));
            konsepPreviewHost.add(thumb, BorderLayout.CENTER);
            String desk = k.getDeskripsi() != null && !k.getDeskripsi().isBlank()
                    ? k.getDeskripsi()
                    : "Konsep background studio aktif.";
            lblKonsepDesk.setText("<html><body style='width:280px;'>" + CardPaket.escapeHtml(desk) + "</body></html>");
        }
        konsepPreviewHost.revalidate();
        konsepPreviewHost.repaint();
        updateSummary();
    }

    private void updateSummary() {
        KonsepFoto k = (KonsepFoto) cmbKonsep.getSelectedItem();
        lblSumKonsep.setText(k != null ? k.getNamaKonsep() : "-");
        lblSumTanggal.setText(getSelectedDate().format(FORMAT_TANGGAL));
        if (selectedJamMulai != null && selectedJamSelesai != null) {
            lblSumJam.setText(selectedJamMulai.format(FORMAT_JAM) + " - " + selectedJamSelesai.format(FORMAT_JAM));
        } else {
            lblSumJam.setText("Belum dipilih");
        }
        lblSumOrang.setText(spnJumlahOrang.getValue() + " orang");
    }

    private LocalDate getSelectedDate() {
        Date d = (Date) spnTanggal.getValue();
        return d.toInstant().atZone(Koneksi.APP_ZONE).toLocalDate();
    }

    private BigDecimal hitungDp(BigDecimal harga) {
        BigDecimal safeHarga = harga != null ? harga : BigDecimal.ZERO;
        return safeHarga.multiply(persentaseDp).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    private void setFormError(String message) {
        lblFormError.setText("<html><body style='width:420px;'>" + CardPaket.escapeHtml(message) + "</body></html>");
    }

    private void clearFormError() {
        lblFormError.setText(" ");
    }

    private JLabel createSectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Serif", Font.BOLD, 18));
        label.setForeground(CardPaket.COLOR_DARK_TEXT);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 13));
        label.setForeground(CardPaket.COLOR_DARK_TEXT);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JTextField createStyledTextField() {
        JTextField tf = new JTextField();
        tf.setFont(new Font("SansSerif", Font.PLAIN, 14));
        tf.setForeground(CardPaket.COLOR_DARK_TEXT);
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        tf.setAlignmentX(LEFT_ALIGNMENT);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        return tf;
    }

    private JPanel createSummaryRow(String key, JLabel valueLabel) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JLabel k = new JLabel(key);
        k.setFont(new Font("SansSerif", Font.PLAIN, 13));
        k.setForeground(CardPaket.COLOR_MUTED_TEXT);

        valueLabel.setFont(valueLabel == lblSumHarga
                ? new Font("SansSerif", Font.BOLD, 19)
                : new Font("SansSerif", Font.BOLD, 13));
        valueLabel.setForeground(CardPaket.COLOR_DARK_TEXT);
        valueLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        row.add(k, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.EAST);
        return row;
    }

    private JPanel createDialogRow(String key, String value) {
        JLabel val = new JLabel("<html><div style='text-align:right; width:210px;'>"
                + CardPaket.escapeHtml(value) + "</div></html>");
        return createSummaryRow(key, val);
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

    private static class SlotButton extends JButton {
        private final SlotJamInfo slotInfo;
        private boolean selectedSlot;

        public SlotButton(String text, SlotJamInfo slotInfo, boolean selectedSlot) {
            super(text);
            this.slotInfo = slotInfo;
            this.selectedSlot = selectedSlot;
            setFont(new Font("SansSerif", Font.BOLD, 12));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setPreferredSize(new Dimension(160, 38));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        public void setSelectedSlot(boolean selectedSlot) {
            this.selectedSlot = selectedSlot;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                if (!isEnabled() || !slotInfo.isTersedia()) {
                    g2.setColor(COLOR_DISABLED_BG);
                    g2.fill(shape);
                    g2.setColor(CardPaket.COLOR_BORDER);
                    g2.draw(shape);
                    setForeground(COLOR_DISABLED_TEXT);
                } else if (selectedSlot) {
                    g2.setColor(COLOR_SELECTED_BG);
                    g2.fill(shape);
                    g2.setColor(CardPaket.COLOR_DUSTY_PINK_DARK);
                    g2.draw(shape);
                    setForeground(CardPaket.COLOR_DARK_TEXT);
                } else {
                    g2.setColor(getModel().isRollover() ? CardPaket.COLOR_CREAM : CardPaket.COLOR_WHITE);
                    g2.fill(shape);
                    g2.setColor(CardPaket.COLOR_BORDER);
                    g2.draw(shape);
                    setForeground(CardPaket.COLOR_DARK_TEXT);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
