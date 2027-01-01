package fotostudio.halaman;

import Entity.Admin;
import Entity.Booking;
import Entity.Booking.StatusBooking;
import Entity.Booking.StatusPembayaran;
import Entity.Pembayaran;
import Entity.Pembayaran.MetodePembayaran;
import Entity.Pembayaran.StatusVerifikasi;
import Entity.Refund;
import Entity.Refund.StatusRefund;
import Entity.Transaksi;
import Imple.AdminImple;
import Imple.BookingImple;
import Imple.DashboardImple;
import Imple.PembayaranImple;
import Imple.RefundImple;
import Interface.AdminInterface;
import Interface.BookingInterface;
import Interface.DashboardInterface;
import Interface.DashboardInterface.AktivitasItem;
import Interface.DashboardInterface.AntreanPembayaranItem;
import Interface.DashboardInterface.HasilPembatalan;
import Interface.DashboardInterface.PenyebabPembatalan;
import Interface.DashboardInterface.StatistikDashboard;
import Interface.DashboardInterface.TitikBookingBulan;
import Interface.DashboardInterface.TitikPendapatanBulan;
import Interface.PembayaranInterface;
import Interface.RefundInterface;
import Interface.RefundInterface.RefundItem;
import fotostudio.AdminSession;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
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
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JTabbedPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Dashboard Admin FotoStudio dengan tema Dark Elegant:
 * Background {@code #171719}, Sidebar {@code #202024}, Card {@code #29292E},
 * White {@code #FFFFFF}, Dusty Pink {@code #D8A7A7}, Secondary {@code #AAA6A6}.
 *
 * <p>Halaman ini dilindungi oleh pemeriksaan autentikasi {@link AdminSession} dan
 * tidak dapat diakses tanpa login admin terlebih dahulu.</p>
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Form ini ditulis secara programatik
 * (belum memiliki metadata XML {@code .form}), sehingga belum dapat diedit
 * langsung melalui tab <i>Design</i> NetBeans.</p>
 */
public class DashboardAdmin extends JFrame {

    private static final Color COLOR_BG = new Color(0x17, 0x17, 0x19);
    private static final Color COLOR_SIDEBAR = new Color(0x20, 0x20, 0x24);
    private static final Color COLOR_CARD = new Color(0x29, 0x29, 0x2E);
    private static final Color COLOR_CARD_ALT = new Color(0x23, 0x23, 0x28);
    private static final Color COLOR_BORDER = new Color(0x36, 0x36, 0x3F);
    private static final Color COLOR_WHITE = new Color(0xFF, 0xFF, 0xFF);
    private static final Color COLOR_PINK = new Color(0xD8, 0xA7, 0xA7);
    private static final Color COLOR_PINK_DARK = new Color(0xC2, 0x8A, 0x8A);
    private static final Color COLOR_MUTED = new Color(0xAA, 0xA6, 0xA6);
    private static final Color COLOR_SUCCESS = new Color(0x6D, 0xC4, 0x93);
    private static final Color COLOR_ERROR = new Color(0xE8, 0x7A, 0x7A);
    private static final Color COLOR_WARN = new Color(0xE5, 0xBA, 0x6F);

    private static final String VIEW_RINGKASAN = "RINGKASAN";
    private static final String VIEW_BOOKING = "BOOKING";
    private static final String VIEW_PEMBAYARAN = "PEMBAYARAN";
    private static final String VIEW_REFUND = "REFUND";
    private static final String VIEW_PAKET = "PAKET";
    private static final String VIEW_KONSEP = "KONSEP";
    private static final String VIEW_JADWAL = "JADWAL";
    private static final String VIEW_GALERI = "GALERI";
    private static final String VIEW_LAPORAN = "LAPORAN";
    private static final String VIEW_AKTIVITAS = "AKTIVITAS";

    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter FMT_TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FMT_DT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private final boolean authorized;
    private final Admin currentAdmin;
    private final JFrame halamanPublik;
    private final DashboardInterface dashboardDao;
    private final PembayaranInterface pembayaranDao;
    private final BookingInterface bookingDao;
    private final RefundInterface refundDao;
    private final AdminInterface adminDao;

    // Navigasi & header
    private CardLayout contentCardLayout;
    private JPanel contentCards;
    private JLabel lblHeaderTitle;
    private JLabel lblHeaderSubtitle;
    private RoundedButton btnRefresh;
    private SidebarNavButton navRingkasan;
    private SidebarNavButton navBooking;
    private SidebarNavButton navPembayaran;
    private SidebarNavButton navRefund;
    private SidebarNavButton navPaket;
    private SidebarNavButton navKonsep;
    private SidebarNavButton navJadwal;
    private SidebarNavButton navGaleri;
    private SidebarNavButton navLaporan;
    private SidebarNavButton navAktivitas;

    // Panel manajemen katalog, jadwal, galeri & laporan
    private PanelManajemenPaket panelPaket;
    private PanelManajemenKonsep panelKonsep;
    private PanelManajemenJadwal panelJadwal;
    private PanelGaleriAdmin panelGaleri;
    private PanelLaporanAdmin panelLaporan;

    // KPI values
    private JPanel kpiGrid;
    private JLabel lblKpiTotalBooking;
    private JLabel lblKpiMenungguKonfirmasi;
    private JLabel lblKpiDiterima;
    private JLabel lblKpiTotalPelanggan;
    private JLabel lblKpiPendapatan;
    private JLabel lblKpiPendapatanSub;
    private JLabel lblKpiMenungguVerif;

    // Charts & overview lists
    private JPanel chartsRow;
    private JPanel bottomOverviewRow;
    private RevenueBarChartPanel revenueChart;
    private BookingLineChartPanel bookingChart;
    private DefaultTableModel modelBookingTerbaru;
    private DefaultTableModel modelAktivitasRingkas;

    // Manajemen Booking
    private JTextField txtCariBooking;
    private DefaultTableModel modelDaftarBooking;
    private JTable tblDaftarBooking;
    private List<Booking> cacheDaftarBooking = new ArrayList<>();
    private RoundedButton btnDetailBooking;
    private RoundedButton btnLihatBuktiBooking;
    private RoundedButton btnTerimaBuktiBooking;
    private RoundedButton btnTolakBuktiBooking;
    private RoundedButton btnCatatPelunasan;
    private RoundedButton btnTandaiSelesai;
    private RoundedButton btnBatalkanBooking;
    private RoundedButton btnTolakBooking;
    private RoundedButton btnSetujuiBatal;
    private RoundedButton btnTolakPengajuanBatal;

    // Verifikasi Pembayaran
    private JCheckBox chkHanyaMenunggu;
    private DefaultTableModel modelPembayaran;
    private JTable tblPembayaran;
    private List<AntreanPembayaranItem> cachePembayaran = new ArrayList<>();
    private RoundedButton btnLihatBuktiPay;
    private RoundedButton btnTerimaPay;
    private RoundedButton btnTolakPay;

    // Pengelolaan Refund
    private JTextField txtCariRefund;
    private JComboBox<String> cmbFilterStatusRefund;
    private JLabel lblSummaryRefundDiproses;
    private JLabel lblSummaryRefundSelesai;
    private DefaultTableModel modelRefund;
    private JTable tblRefund;
    private List<RefundItem> cacheRefund = new ArrayList<>();
    private RoundedButton btnDetailRefund;
    private RoundedButton btnSelesaikanRefund;

    // Aktivitas Admin
    private DefaultTableModel modelAktivitasFull;

    private boolean actionInFlight = false;

    /** Konstruktor default yang tetap memeriksa autentikasi aktif. */
    public DashboardAdmin() {
        this(AdminSession.getCurrentAdmin(), null);
    }

    public DashboardAdmin(Admin admin, JFrame halamanPublik) {
        this(admin, halamanPublik, new DashboardImple(), new PembayaranImple(),
                new BookingImple(), new RefundImple(), new AdminImple());
    }

    public DashboardAdmin(Admin admin, JFrame halamanPublik,
                          DashboardInterface dashboardDao,
                          PembayaranInterface pembayaranDao,
                          BookingInterface bookingDao,
                          AdminInterface adminDao) {
        this(admin, halamanPublik, dashboardDao, pembayaranDao, bookingDao, new RefundImple(), adminDao);
    }

    public DashboardAdmin(Admin admin, JFrame halamanPublik,
                          DashboardInterface dashboardDao,
                          PembayaranInterface pembayaranDao,
                          BookingInterface bookingDao,
                          RefundInterface refundDao,
                          AdminInterface adminDao) {
        this.halamanPublik = halamanPublik;
        this.dashboardDao = dashboardDao != null ? dashboardDao : new DashboardImple();
        this.pembayaranDao = pembayaranDao != null ? pembayaranDao : new PembayaranImple();
        this.bookingDao = bookingDao != null ? bookingDao : new BookingImple();
        this.refundDao = refundDao != null ? refundDao : new RefundImple();
        this.adminDao = adminDao != null ? adminDao : new AdminImple();

        // Guard keamanan: dashboard tidak dapat diakses tanpa autentikasi admin yang sah
        if (!AdminSession.isAuthenticated() || !AdminSession.isCurrentAdmin(admin)) {
            this.authorized = false;
            this.currentAdmin = null;
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(
                        null,
                        "Akses ditolak. Silakan login sebagai admin terlebih dahulu.",
                        "FotoStudio — Autentikasi Diperlukan",
                        JOptionPane.WARNING_MESSAGE
                );
                new LoginAdmin(this.halamanPublik).setVisible(true);
                dispose();
            });
            return;
        }

        this.authorized = true;
        this.currentAdmin = AdminSession.getCurrentAdmin();

        setTitle("FotoStudio — Dashboard Admin");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(980, 660));
        setSize(1280, 800);
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                konfirmasiKeluar();
            }
        });

        buildUi();
        switchView(VIEW_RINGKASAN);
        muatSemuaData();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(COLOR_BG);
        setContentPane(root);

        // ---- SIDEBAR KIRI ----
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(COLOR_SIDEBAR);
        sidebar.setPreferredSize(new Dimension(236, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, COLOR_BORDER));

        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
        brandBox.setBorder(new EmptyBorder(22, 20, 18, 20));

        JPanel logoRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        logoRow.setOpaque(false);
        logoRow.setAlignmentX(LEFT_ALIGNMENT);

        JLabel monogram = new JLabel("FS", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(COLOR_PINK);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        monogram.setFont(new Font("Serif", Font.BOLD, 17));
        monogram.setForeground(COLOR_BG);
        monogram.setPreferredSize(new Dimension(38, 38));

        JLabel brandName = new JLabel("FotoStudio");
        brandName.setFont(new Font("Serif", Font.BOLD, 21));
        brandName.setForeground(COLOR_WHITE);

        logoRow.add(monogram);
        logoRow.add(brandName);

        JLabel roleLabel = new JLabel("ADMIN DASHBOARD");
        roleLabel.setFont(new Font("SansSerif", Font.BOLD, 10));
        roleLabel.setForeground(COLOR_PINK);
        roleLabel.setBorder(new EmptyBorder(8, 2, 0, 0));
        roleLabel.setAlignmentX(LEFT_ALIGNMENT);

        brandBox.add(logoRow);
        brandBox.add(roleLabel);

        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(8, 12, 8, 12));

        navRingkasan = new SidebarNavButton("Ringkasan");
        navBooking = new SidebarNavButton("Daftar Booking");
        navPembayaran = new SidebarNavButton("Verifikasi DP");
        navRefund = new SidebarNavButton("Kelola Refund");
        navPaket = new SidebarNavButton("Paket Foto");
        navKonsep = new SidebarNavButton("Konsep Foto");
        navJadwal = new SidebarNavButton("Jadwal Studio");
        navGaleri = new SidebarNavButton("Galeri Foto");
        navLaporan = new SidebarNavButton("Laporan");
        navAktivitas = new SidebarNavButton("Aktivitas Admin");

        navRingkasan.addActionListener(e -> switchView(VIEW_RINGKASAN));
        navBooking.addActionListener(e -> switchView(VIEW_BOOKING));
        navPembayaran.addActionListener(e -> switchView(VIEW_PEMBAYARAN));
        navRefund.addActionListener(e -> switchView(VIEW_REFUND));
        navPaket.addActionListener(e -> switchView(VIEW_PAKET));
        navKonsep.addActionListener(e -> switchView(VIEW_KONSEP));
        navJadwal.addActionListener(e -> switchView(VIEW_JADWAL));
        navGaleri.addActionListener(e -> switchView(VIEW_GALERI));
        navLaporan.addActionListener(e -> switchView(VIEW_LAPORAN));
        navAktivitas.addActionListener(e -> switchView(VIEW_AKTIVITAS));

        navList.add(navRingkasan);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navBooking);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navPembayaran);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navRefund);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navPaket);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navKonsep);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navJadwal);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navGaleri);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navLaporan);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navAktivitas);

        JPanel sidebarFooter = new JPanel();
        sidebarFooter.setOpaque(false);
        sidebarFooter.setLayout(new BoxLayout(sidebarFooter, BoxLayout.Y_AXIS));
        sidebarFooter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER),
                new EmptyBorder(14, 16, 18, 16)
        ));

        JLabel lblAdminName = new JLabel(currentAdmin.getNamaLengkap() != null ? currentAdmin.getNamaLengkap() : currentAdmin.getUsername());
        lblAdminName.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblAdminName.setForeground(COLOR_WHITE);
        lblAdminName.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblAdminUser = new JLabel("@" + currentAdmin.getUsername());
        lblAdminUser.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblAdminUser.setForeground(COLOR_MUTED);
        lblAdminUser.setAlignmentX(LEFT_ALIGNMENT);

        RoundedButton btnLogout = new RoundedButton("Logout", COLOR_CARD, COLOR_PINK, COLOR_BORDER);
        btnLogout.setHoverBackground(COLOR_ERROR);
        btnLogout.setHoverForeground(COLOR_BG);
        btnLogout.setAlignmentX(LEFT_ALIGNMENT);
        btnLogout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnLogout.addActionListener(e -> prosesLogout());

        sidebarFooter.add(lblAdminName);
        sidebarFooter.add(Box.createVerticalStrut(2));
        sidebarFooter.add(lblAdminUser);
        sidebarFooter.add(Box.createVerticalStrut(12));
        sidebarFooter.add(btnLogout);

        JPanel sidebarTop = new JPanel(new BorderLayout());
        sidebarTop.setOpaque(false);
        sidebarTop.add(brandBox, BorderLayout.NORTH);
        sidebarTop.add(navList, BorderLayout.CENTER);

        sidebar.add(sidebarTop, BorderLayout.CENTER);
        sidebar.add(sidebarFooter, BorderLayout.SOUTH);
        root.add(sidebar, BorderLayout.WEST);

        // ---- AREA KANAN (HEADER + KONTEN) ----
        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(COLOR_BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(COLOR_SIDEBAR);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER),
                new EmptyBorder(16, 26, 16, 26)
        ));

        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));

        lblHeaderTitle = new JLabel("Ringkasan Dashboard");
        lblHeaderTitle.setFont(new Font("Serif", Font.BOLD, 24));
        lblHeaderTitle.setForeground(COLOR_WHITE);

        lblHeaderSubtitle = new JLabel("Statistik booking, pembayaran, dan aktivitas terkini dari database");
        lblHeaderSubtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblHeaderSubtitle.setForeground(COLOR_MUTED);

        titleStack.add(lblHeaderTitle);
        titleStack.add(Box.createVerticalStrut(2));
        titleStack.add(lblHeaderSubtitle);

        btnRefresh = new RoundedButton("Muat Ulang", COLOR_CARD, COLOR_WHITE, COLOR_BORDER);
        btnRefresh.setHoverBackground(COLOR_PINK);
        btnRefresh.setHoverForeground(COLOR_BG);
        btnRefresh.setPreferredSize(new Dimension(122, 36));
        btnRefresh.addActionListener(e -> muatSemuaData());

        header.add(titleStack, BorderLayout.WEST);
        header.add(btnRefresh, BorderLayout.EAST);
        mainArea.add(header, BorderLayout.NORTH);

        contentCardLayout = new CardLayout();
        contentCards = new JPanel(contentCardLayout);
        contentCards.setBackground(COLOR_BG);

        panelPaket = new PanelManajemenPaket();
        panelKonsep = new PanelManajemenKonsep();
        panelJadwal = new PanelManajemenJadwal();
        panelGaleri = new PanelGaleriAdmin();
        panelLaporan = new PanelLaporanAdmin();

        contentCards.add(buildRingkasanView(), VIEW_RINGKASAN);
        contentCards.add(buildBookingView(), VIEW_BOOKING);
        contentCards.add(buildPembayaranView(), VIEW_PEMBAYARAN);
        contentCards.add(buildRefundView(), VIEW_REFUND);
        contentCards.add(panelPaket, VIEW_PAKET);
        contentCards.add(panelKonsep, VIEW_KONSEP);
        contentCards.add(panelJadwal, VIEW_JADWAL);
        contentCards.add(panelGaleri, VIEW_GALERI);
        contentCards.add(panelLaporan, VIEW_LAPORAN);
        contentCards.add(buildAktivitasView(), VIEW_AKTIVITAS);

        mainArea.add(contentCards, BorderLayout.CENTER);
        root.add(mainArea, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                adjustResponsiveGrids();
            }
        });
    }

    private JScrollPane buildRingkasanView() {
        JPanel container = new JPanel();
        container.setBackground(COLOR_BG);
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBorder(new EmptyBorder(22, 24, 28, 24));

        // 6 Kartu Statistik
        kpiGrid = new JPanel(new GridLayout(2, 3, 14, 14));
        kpiGrid.setOpaque(false);
        kpiGrid.setAlignmentX(LEFT_ALIGNMENT);
        kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 230));

        lblKpiTotalBooking = createKpiValueLabel("0");
        lblKpiMenungguKonfirmasi = createKpiValueLabel("0");
        lblKpiDiterima = createKpiValueLabel("0");
        lblKpiTotalPelanggan = createKpiValueLabel("0");
        lblKpiPendapatan = createKpiValueLabel("Rp 0");
        lblKpiMenungguVerif = createKpiValueLabel("0");

        lblKpiPendapatanSub = new JLabel("Masuk - Refund Selesai");
        lblKpiPendapatanSub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblKpiPendapatanSub.setForeground(COLOR_MUTED);

        kpiGrid.add(createKpiCard("Total Booking", lblKpiTotalBooking, "Seluruh pesanan tercatat", COLOR_WHITE));
        kpiGrid.add(createKpiCard("Menunggu Konfirmasi", lblKpiMenungguKonfirmasi, "Perlu tindak lanjut admin", COLOR_WARN));
        kpiGrid.add(createKpiCard("Booking Diterima", lblKpiDiterima, "Jadwal aktif terkonfirmasi", COLOR_SUCCESS));
        kpiGrid.add(createKpiCard("Total Pelanggan", lblKpiTotalPelanggan, "Data pelanggan unik", COLOR_WHITE));
        kpiGrid.add(createKpiCardCustomSub("Pendapatan Bersih", lblKpiPendapatan, lblKpiPendapatanSub, COLOR_PINK));
        kpiGrid.add(createKpiCard("Menunggu Verifikasi", lblKpiMenungguVerif, "Bukti pembayaran belum diperiksa", COLOR_ERROR));

        container.add(kpiGrid);
        container.add(Box.createVerticalStrut(18));

        // 2 Grafik Bulanan
        chartsRow = new JPanel(new GridLayout(1, 2, 16, 16));
        chartsRow.setOpaque(false);
        chartsRow.setAlignmentX(LEFT_ALIGNMENT);
        chartsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 270));
        chartsRow.setPreferredSize(new Dimension(800, 260));

        revenueChart = new RevenueBarChartPanel();
        bookingChart = new BookingLineChartPanel();
        chartsRow.add(wrapChartCard("Grafik Pendapatan (6 Bulan Terakhir)", revenueChart));
        chartsRow.add(wrapChartCard("Grafik Jumlah Booking (6 Bulan Terakhir)", bookingChart));

        container.add(chartsRow);
        container.add(Box.createVerticalStrut(18));

        // Booking Terbaru & Aktivitas Terbaru
        bottomOverviewRow = new JPanel(new GridBagLayout());
        bottomOverviewRow.setOpaque(false);
        bottomOverviewRow.setAlignmentX(LEFT_ALIGNMENT);

        modelBookingTerbaru = createReadOnlyModel(new String[] {
            "Kode", "Pelanggan", "Paket", "Tanggal", "Status Booking", "Pembayaran"
        });
        JTable tblTerbaru = createDarkTable(modelBookingTerbaru);
        JScrollPane spTerbaru = createDarkScrollPane(tblTerbaru);
        spTerbaru.setPreferredSize(new Dimension(520, 220));

        modelAktivitasRingkas = createReadOnlyModel(new String[] {
            "Waktu", "Admin", "Aksi", "Target"
        });
        JTable tblAktivitasMini = createDarkTable(modelAktivitasRingkas);
        JScrollPane spAktivitasMini = createDarkScrollPane(tblAktivitasMini);
        spAktivitasMini.setPreferredSize(new Dimension(340, 220));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.62;
        gbc.insets = new Insets(0, 0, 0, 8);
        bottomOverviewRow.add(wrapSectionCard("Booking Terbaru", spTerbaru, "Kelola Semua", () -> switchView(VIEW_BOOKING)), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.38;
        gbc.insets = new Insets(0, 8, 0, 0);
        bottomOverviewRow.add(wrapSectionCard("Aktivitas Terbaru", spAktivitasMini, "Lihat Log", () -> switchView(VIEW_AKTIVITAS)), gbc);

        container.add(bottomOverviewRow);

        JScrollPane scroll = new JScrollPane(container);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(COLOR_BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private JPanel buildBookingView() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(COLOR_BG);
        panel.setBorder(new EmptyBorder(20, 24, 22, 24));

        // Toolbar pencarian
        DarkCardPanel toolbar = new DarkCardPanel();
        toolbar.setLayout(new BorderLayout(12, 0));
        toolbar.setBorder(new EmptyBorder(12, 16, 12, 16));

        txtCariBooking = new JTextField();
        txtCariBooking.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtCariBooking.setBackground(COLOR_SIDEBAR);
        txtCariBooking.setForeground(COLOR_WHITE);
        txtCariBooking.setCaretColor(COLOR_PINK);
        txtCariBooking.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        txtCariBooking.setToolTipText("Cari berdasarkan kode booking atau nama pelanggan");
        txtCariBooking.addActionListener(e -> muatDaftarBooking());

        JPanel searchBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchBtns.setOpaque(false);

        RoundedButton btnCari = new RoundedButton("Cari", COLOR_PINK, COLOR_BG, COLOR_PINK);
        btnCari.setHoverBackground(COLOR_PINK_DARK);
        btnCari.setHoverForeground(COLOR_BG);
        btnCari.setPreferredSize(new Dimension(92, 34));
        btnCari.addActionListener(e -> muatDaftarBooking());

        RoundedButton btnReset = new RoundedButton("Reset", COLOR_SIDEBAR, COLOR_MUTED, COLOR_BORDER);
        btnReset.setHoverBackground(COLOR_BORDER);
        btnReset.setHoverForeground(COLOR_WHITE);
        btnReset.setPreferredSize(new Dimension(84, 34));
        btnReset.addActionListener(e -> {
            txtCariBooking.setText("");
            muatDaftarBooking();
        });

        searchBtns.add(btnCari);
        searchBtns.add(btnReset);

        JLabel lblSearch = new JLabel("Cari Kode / Nama:");
        lblSearch.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblSearch.setForeground(COLOR_MUTED);

        toolbar.add(lblSearch, BorderLayout.WEST);
        toolbar.add(txtCariBooking, BorderLayout.CENTER);
        toolbar.add(searchBtns, BorderLayout.EAST);
        panel.add(toolbar, BorderLayout.NORTH);

        // Tabel booking
        modelDaftarBooking = createReadOnlyModel(new String[] {
            "Kode Booking", "Pelanggan", "No. HP", "Paket", "Tanggal Sesi", "Jam", "Total", "DP Wajib", "Status Booking", "Status Pembayaran"
        });
        tblDaftarBooking = createDarkTable(modelDaftarBooking);
        tblDaftarBooking.getSelectionModel().addListSelectionListener(e -> updateBookingActionButtons());
        panel.add(createDarkScrollPane(tblDaftarBooking), BorderLayout.CENTER);

        // Bar tombol aksi
        DarkCardPanel actionBar = new DarkCardPanel();
        actionBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        actionBar.setBorder(new EmptyBorder(10, 14, 10, 14));

        btnDetailBooking = createActionBtn("Detail Booking", COLOR_SIDEBAR, COLOR_WHITE);
        btnLihatBuktiBooking = createActionBtn("Lihat Bukti DP", COLOR_SIDEBAR, COLOR_WHITE);
        btnTerimaBuktiBooking = createActionBtn("Terima Bukti DP", COLOR_PINK, COLOR_BG);
        btnTolakBuktiBooking = createActionBtn("Tolak Bukti DP", COLOR_SIDEBAR, COLOR_ERROR);
        btnCatatPelunasan = createActionBtn("Catat Pelunasan", COLOR_PINK, COLOR_BG);
        btnTandaiSelesai = createActionBtn("Tandai Selesai", COLOR_SUCCESS, COLOR_BG);
        btnBatalkanBooking = createActionBtn("Batalkan Booking", COLOR_WARN, COLOR_BG);
        btnTolakBooking = createActionBtn("Tolak Booking", COLOR_ERROR, COLOR_BG);
        btnSetujuiBatal = createActionBtn("Setujui Pembatalan", COLOR_WARN, COLOR_BG);
        btnTolakPengajuanBatal = createActionBtn("Tolak Pengajuan Batal", COLOR_SIDEBAR, COLOR_PINK);

        btnDetailBooking.addActionListener(e -> aksiDetailBookingTerpilih());
        btnLihatBuktiBooking.addActionListener(e -> aksiLihatBuktiDariBooking());
        btnTerimaBuktiBooking.addActionListener(e -> aksiVerifikasiDariBooking(true));
        btnTolakBuktiBooking.addActionListener(e -> aksiVerifikasiDariBooking(false));
        btnCatatPelunasan.addActionListener(e -> aksiCatatPelunasanTerpilih());
        btnTandaiSelesai.addActionListener(e -> aksiTandaiSelesaiTerpilih());
        btnBatalkanBooking.addActionListener(e -> aksiBatalkanBooking());
        btnTolakBooking.addActionListener(e -> aksiTolakBooking());
        btnSetujuiBatal.addActionListener(e -> aksiSetujuiPembatalanTerpilih());
        btnTolakPengajuanBatal.addActionListener(e -> aksiTolakPengajuanBatalTerpilih());

        actionBar.add(btnDetailBooking);
        actionBar.add(btnLihatBuktiBooking);
        actionBar.add(btnTerimaBuktiBooking);
        actionBar.add(btnTolakBuktiBooking);
        actionBar.add(btnCatatPelunasan);
        actionBar.add(btnTandaiSelesai);
        actionBar.add(btnSetujuiBatal);
        actionBar.add(btnTolakPengajuanBatal);
        actionBar.add(btnBatalkanBooking);
        actionBar.add(btnTolakBooking);
        panel.add(actionBar, BorderLayout.SOUTH);

        updateBookingActionButtons();
        return panel;
    }

    private JPanel buildPembayaranView() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(COLOR_BG);
        panel.setBorder(new EmptyBorder(20, 24, 22, 24));

        DarkCardPanel toolbar = new DarkCardPanel();
        toolbar.setLayout(new BorderLayout());
        toolbar.setBorder(new EmptyBorder(12, 16, 12, 16));

        JLabel info = new JLabel("Periksa bukti transfer atau QRIS simulasi sebelum menyetujui atau menolak pembayaran.");
        info.setFont(new Font("SansSerif", Font.PLAIN, 13));
        info.setForeground(COLOR_MUTED);

        chkHanyaMenunggu = new JCheckBox("Tampilkan hanya yang menunggu verifikasi", true);
        chkHanyaMenunggu.setOpaque(false);
        chkHanyaMenunggu.setForeground(COLOR_WHITE);
        chkHanyaMenunggu.setFont(new Font("SansSerif", Font.BOLD, 12));
        chkHanyaMenunggu.setFocusPainted(false);
        chkHanyaMenunggu.addActionListener(e -> muatDaftarPembayaran());

        toolbar.add(info, BorderLayout.WEST);
        toolbar.add(chkHanyaMenunggu, BorderLayout.EAST);
        panel.add(toolbar, BorderLayout.NORTH);

        modelPembayaran = createReadOnlyModel(new String[] {
            "ID", "Kode Booking", "Pelanggan", "Paket", "Jenis", "Metode", "Nominal", "Status Verifikasi", "Tanggal Upload", "Alasan Penolakan"
        });
        tblPembayaran = createDarkTable(modelPembayaran);
        tblPembayaran.getSelectionModel().addListSelectionListener(e -> updatePaymentActionButtons());
        panel.add(createDarkScrollPane(tblPembayaran), BorderLayout.CENTER);

        DarkCardPanel actionBar = new DarkCardPanel();
        actionBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        actionBar.setBorder(new EmptyBorder(10, 14, 10, 14));

        btnLihatBuktiPay = createActionBtn("Lihat Bukti", COLOR_SIDEBAR, COLOR_WHITE);
        btnTerimaPay = createActionBtn("Terima Pembayaran", COLOR_PINK, COLOR_BG);
        btnTolakPay = createActionBtn("Tolak Pembayaran", COLOR_ERROR, COLOR_BG);

        btnLihatBuktiPay.addActionListener(e -> aksiLihatBuktiDariAntrean());
        btnTerimaPay.addActionListener(e -> aksiVerifikasiDariAntrean(true));
        btnTolakPay.addActionListener(e -> aksiVerifikasiDariAntrean(false));

        actionBar.add(btnLihatBuktiPay);
        actionBar.add(btnTerimaPay);
        actionBar.add(btnTolakPay);
        panel.add(actionBar, BorderLayout.SOUTH);

        updatePaymentActionButtons();
        return panel;
    }

    private JPanel buildRefundView() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(COLOR_BG);
        panel.setBorder(new EmptyBorder(20, 24, 22, 24));

        JPanel topStack = new JPanel();
        topStack.setOpaque(false);
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));

        // Ringkasan refund
        JPanel summaryRow = new JPanel(new GridLayout(1, 2, 14, 0));
        summaryRow.setOpaque(false);
        summaryRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        lblSummaryRefundDiproses = createKpiValueLabel("0");
        lblSummaryRefundSelesai = createKpiValueLabel("Rp 0");
        summaryRow.add(createKpiCard("Refund Diproses", lblSummaryRefundDiproses,
                "Belum mengurangi pendapatan aktual", COLOR_WARN));
        summaryRow.add(createKpiCard("Total Refund Selesai", lblSummaryRefundSelesai,
                "Sudah dikurangkan dari pendapatan bersih", COLOR_PINK));

        // Toolbar filter refund
        DarkCardPanel toolbar = new DarkCardPanel();
        toolbar.setLayout(new BorderLayout(12, 0));
        toolbar.setBorder(new EmptyBorder(12, 16, 12, 16));

        txtCariRefund = new JTextField();
        txtCariRefund.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtCariRefund.setBackground(COLOR_SIDEBAR);
        txtCariRefund.setForeground(COLOR_WHITE);
        txtCariRefund.setCaretColor(COLOR_PINK);
        txtCariRefund.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        txtCariRefund.setToolTipText("Cari berdasarkan kode booking atau nama pelanggan");
        txtCariRefund.addActionListener(e -> muatDaftarRefund());

        cmbFilterStatusRefund = new JComboBox<>(new String[] {
            "Semua Status", "DIPROSES", "MENUNGGU", "SELESAI", "DITOLAK"
        });
        cmbFilterStatusRefund.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cmbFilterStatusRefund.addActionListener(e -> muatDaftarRefund());

        RoundedButton btnCariRefund = new RoundedButton("Cari", COLOR_PINK, COLOR_BG, COLOR_PINK);
        btnCariRefund.setHoverBackground(COLOR_PINK_DARK);
        btnCariRefund.setHoverForeground(COLOR_BG);
        btnCariRefund.setPreferredSize(new Dimension(84, 34));
        btnCariRefund.addActionListener(e -> muatDaftarRefund());

        RoundedButton btnResetRefund = new RoundedButton("Reset", COLOR_SIDEBAR, COLOR_MUTED, COLOR_BORDER);
        btnResetRefund.setPreferredSize(new Dimension(76, 34));
        btnResetRefund.addActionListener(e -> {
            txtCariRefund.setText("");
            cmbFilterStatusRefund.setSelectedIndex(0);
            muatDaftarRefund();
        });

        JPanel rightFilter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightFilter.setOpaque(false);
        rightFilter.add(cmbFilterStatusRefund);
        rightFilter.add(btnCariRefund);
        rightFilter.add(btnResetRefund);

        JLabel lblCari = new JLabel("Cari Kode / Nama:");
        lblCari.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblCari.setForeground(COLOR_MUTED);

        toolbar.add(lblCari, BorderLayout.WEST);
        toolbar.add(txtCariRefund, BorderLayout.CENTER);
        toolbar.add(rightFilter, BorderLayout.EAST);

        topStack.add(summaryRow);
        topStack.add(Box.createVerticalStrut(12));
        topStack.add(toolbar);
        panel.add(topStack, BorderLayout.NORTH);

        modelRefund = createReadOnlyModel(new String[] {
            "ID", "Kode Booking", "Pelanggan", "Paket", "Total Diterima", "Persen", "Nominal Refund", "Status", "Alasan", "Kode Transaksi", "Tanggal"
        });
        tblRefund = createDarkTable(modelRefund);
        tblRefund.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer());
        tblRefund.getSelectionModel().addListSelectionListener(e -> updateRefundActionButtons());
        panel.add(createDarkScrollPane(tblRefund), BorderLayout.CENTER);

        DarkCardPanel actionBar = new DarkCardPanel();
        actionBar.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));
        actionBar.setBorder(new EmptyBorder(10, 14, 10, 14));

        btnDetailRefund = createActionBtn("Detail Refund", COLOR_SIDEBAR, COLOR_WHITE);
        btnSelesaikanRefund = createActionBtn("Tandai Refund Selesai", COLOR_SUCCESS, COLOR_BG);

        btnDetailRefund.addActionListener(e -> aksiDetailRefundTerpilih());
        btnSelesaikanRefund.addActionListener(e -> aksiSelesaikanRefundTerpilih());

        actionBar.add(btnDetailRefund);
        actionBar.add(btnSelesaikanRefund);
        panel.add(actionBar, BorderLayout.SOUTH);

        updateRefundActionButtons();
        return panel;
    }

    private JPanel buildAktivitasView() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(COLOR_BG);
        panel.setBorder(new EmptyBorder(20, 24, 22, 24));

        modelAktivitasFull = createReadOnlyModel(new String[] {
            "Waktu", "Admin", "Modul", "Aksi", "Target", "Keterangan"
        });
        JTable table = createDarkTable(modelAktivitasFull);
        panel.add(createDarkScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void switchView(String view) {
        contentCardLayout.show(contentCards, view);
        navRingkasan.setActive(VIEW_RINGKASAN.equals(view));
        navBooking.setActive(VIEW_BOOKING.equals(view));
        navPembayaran.setActive(VIEW_PEMBAYARAN.equals(view));
        navRefund.setActive(VIEW_REFUND.equals(view));
        navPaket.setActive(VIEW_PAKET.equals(view));
        navKonsep.setActive(VIEW_KONSEP.equals(view));
        navJadwal.setActive(VIEW_JADWAL.equals(view));
        navGaleri.setActive(VIEW_GALERI.equals(view));
        navLaporan.setActive(VIEW_LAPORAN.equals(view));
        navAktivitas.setActive(VIEW_AKTIVITAS.equals(view));

        switch (view) {
            case VIEW_RINGKASAN -> {
                lblHeaderTitle.setText("Ringkasan Dashboard");
                lblHeaderSubtitle.setText("Statistik booking, pendapatan bersih, refund, dan aktivitas terkini");
            }
            case VIEW_BOOKING -> {
                lblHeaderTitle.setText("Manajemen Booking");
                lblHeaderSubtitle.setText("Kelola detail booking, pengajuan pembatalan pelanggan, pelunasan, refund, dan penyelesaian");
            }
            case VIEW_PEMBAYARAN -> {
                lblHeaderTitle.setText("Verifikasi Pembayaran DP");
                lblHeaderSubtitle.setText("Persetujuan DP otomatis menerima booking dalam satu transaksi JDBC");
            }
            case VIEW_REFUND -> {
                lblHeaderTitle.setText("Pengelolaan Refund");
                lblHeaderSubtitle.setText("Pantau refund yang sedang diproses dan tandai selesai setelah dana dikembalikan");
            }
            case VIEW_PAKET -> {
                lblHeaderTitle.setText("Manajemen Paket Foto");
                lblHeaderSubtitle.setText("Tambah, edit, aktifkan/nonaktifkan paket, serta lindungi riwayat booking");
                if (panelPaket != null) {
                    panelPaket.muatData();
                }
            }
            case VIEW_KONSEP -> {
                lblHeaderTitle.setText("Manajemen Konsep Foto");
                lblHeaderSubtitle.setText("Kelola katalog konsep/background dan unggah gambar aman ke uploads/konsep/");
                if (panelKonsep != null) {
                    panelKonsep.muatData();
                }
            }
            case VIEW_JADWAL -> {
                lblHeaderTitle.setText("Manajemen Jadwal Studio");
                lblHeaderSubtitle.setText("Pantau slot per jam (09:00–17:00 WITA), tutup slot kosong, atau buka kembali slot tertutup");
                if (panelJadwal != null) {
                    panelJadwal.muatData();
                }
            }
            case VIEW_GALERI -> {
                lblHeaderTitle.setText("Galeri Foto Studio");
                lblHeaderSubtitle.setText("Kelola tampilan grid foto, unggah gambar aman ke uploads/galeri/, edit metadata, dan hapus aman");
                if (panelGaleri != null) {
                    panelGaleri.muatData();
                }
            }
            case VIEW_LAPORAN -> {
                lblHeaderTitle.setText("Laporan Booking & Pendapatan");
                lblHeaderSubtitle.setText("Rekap jumlah booking, pembayaran terverifikasi, refund selesai, dan pendapatan bersih per periode");
                if (panelLaporan != null) {
                    panelLaporan.muatData();
                }
            }
            case VIEW_AKTIVITAS -> {
                lblHeaderTitle.setText("Log Aktivitas Admin");
                lblHeaderSubtitle.setText("Catatan login, verifikasi pembayaran, pengajuan batal, pembatalan, dan refund");
            }
            default -> {
            }
        }
    }

    private void adjustResponsiveGrids() {
        if (!authorized || kpiGrid == null || chartsRow == null) {
            return;
        }
        int w = getWidth();
        if (w < 1080) {
            kpiGrid.setLayout(new GridLayout(3, 2, 12, 12));
            kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));
            chartsRow.setLayout(new GridLayout(2, 1, 14, 14));
            chartsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 460));
            chartsRow.setPreferredSize(new Dimension(600, 440));
        } else {
            kpiGrid.setLayout(new GridLayout(2, 3, 14, 14));
            kpiGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 230));
            chartsRow.setLayout(new GridLayout(1, 2, 16, 16));
            chartsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 270));
            chartsRow.setPreferredSize(new Dimension(800, 260));
        }
        kpiGrid.revalidate();
        chartsRow.revalidate();
    }

    private void muatSemuaData() {
        if (!authorized) {
            return;
        }
        btnRefresh.setEnabled(false);
        btnRefresh.setText("Memuat...");

        String keyword = txtCariBooking != null ? txtCariBooking.getText() : "";
        boolean hanyaMenunggu = chkHanyaMenunggu == null || chkHanyaMenunggu.isSelected();
        String refundKeyword = txtCariRefund != null ? txtCariRefund.getText() : "";
        StatusRefund refundStatus = getSelectedRefundStatusFilter();

        SwingWorker<DashboardSnapshot, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardSnapshot doInBackground() throws SQLException {
                bookingDao.prosesBookingKedaluwarsa();
                StatistikDashboard stats = dashboardDao.getStatistik();
                List<TitikPendapatanBulan> revSeries = dashboardDao.getGrafikPendapatanBulanan(6);
                List<TitikBookingBulan> bookSeries = dashboardDao.getGrafikBookingBulanan(6);
                List<Booking> bookings = dashboardDao.getDaftarBooking(keyword, 100);
                List<AntreanPembayaranItem> payments = dashboardDao.getDaftarPembayaran(hanyaMenunggu);
                List<RefundItem> refunds = refundDao.getDaftarRefund(refundKeyword, refundStatus);
                List<AktivitasItem> logs = dashboardDao.getAktivitasTerbaru(50);
                return new DashboardSnapshot(stats, revSeries, bookSeries, bookings, payments, refunds, logs);
            }

            @Override
            protected void done() {
                btnRefresh.setEnabled(true);
                btnRefresh.setText("Muat Ulang");
                try {
                    DashboardSnapshot snap = get();
                    applyStats(snap.stats);
                    revenueChart.setData(snap.revSeries);
                    bookingChart.setData(snap.bookSeries);
                    applyBookings(snap.bookings);
                    applyPayments(snap.payments);
                    applyRefunds(snap.refunds);
                    applyLogs(snap.logs);
                    if (panelPaket != null) {
                        panelPaket.muatData();
                    }
                    if (panelKonsep != null) {
                        panelKonsep.muatData();
                    }
                    if (panelJadwal != null) {
                        panelJadwal.muatData();
                    }
                    if (panelGaleri != null) {
                        panelGaleri.muatData();
                    }
                    if (panelLaporan != null) {
                        panelLaporan.muatData();
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            DashboardAdmin.this,
                            formatUserError(ex, "Gagal memuat data dashboard dari database. Pastikan koneksi database aktif."),
                            "Kesalahan Database",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private StatusRefund getSelectedRefundStatusFilter() {
        if (cmbFilterStatusRefund == null) {
            return null;
        }
        Object sel = cmbFilterStatusRefund.getSelectedItem();
        if (sel == null) {
            return null;
        }
        String text = sel.toString();
        if ("Semua Status".equals(text)) {
            return null;
        }
        try {
            return StatusRefund.valueOf(text);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private void muatDaftarBooking() {
        if (!authorized) {
            return;
        }
        String keyword = txtCariBooking.getText();
        SwingWorker<List<Booking>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Booking> doInBackground() throws SQLException {
                return dashboardDao.getDaftarBooking(keyword, 150);
            }

            @Override
            protected void done() {
                try {
                    applyBookings(get());
                } catch (Exception ex) {
                    showWarning("Gagal memuat daftar booking.");
                }
            }
        };
        worker.execute();
    }

    private void muatDaftarPembayaran() {
        if (!authorized) {
            return;
        }
        boolean hanyaMenunggu = chkHanyaMenunggu.isSelected();
        SwingWorker<List<AntreanPembayaranItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<AntreanPembayaranItem> doInBackground() throws SQLException {
                return dashboardDao.getDaftarPembayaran(hanyaMenunggu);
            }

            @Override
            protected void done() {
                try {
                    applyPayments(get());
                } catch (Exception ex) {
                    showWarning("Gagal memuat antrean pembayaran.");
                }
            }
        };
        worker.execute();
    }

    private void muatDaftarRefund() {
        if (!authorized) {
            return;
        }
        String keyword = txtCariRefund != null ? txtCariRefund.getText() : "";
        StatusRefund status = getSelectedRefundStatusFilter();
        SwingWorker<List<RefundItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<RefundItem> doInBackground() throws SQLException {
                return refundDao.getDaftarRefund(keyword, status);
            }

            @Override
            protected void done() {
                try {
                    applyRefunds(get());
                } catch (Exception ex) {
                    showWarning("Gagal memuat daftar refund.");
                }
            }
        };
        worker.execute();
    }

    private void applyStats(StatistikDashboard s) {
        lblKpiTotalBooking.setText(String.valueOf(s.getTotalBooking()));
        lblKpiMenungguKonfirmasi.setText(String.valueOf(s.getBookingMenungguKonfirmasi()));
        lblKpiDiterima.setText(String.valueOf(s.getBookingDiterima()));
        lblKpiTotalPelanggan.setText(String.valueOf(s.getTotalPelanggan()));
        lblKpiPendapatan.setText(CardPaket.formatRupiah(s.getTotalPendapatan()));
        lblKpiPendapatanSub.setText(
                "Masuk " + CardPaket.formatRupiah(s.getTotalPembayaranMasuk())
                        + " - Refund " + CardPaket.formatRupiah(s.getTotalRefundSelesai())
        );
        lblKpiPendapatan.setToolTipText(
                "Total Pembayaran Terverifikasi: " + CardPaket.formatRupiah(s.getTotalPembayaranMasuk())
                        + " | Total Refund Selesai: " + CardPaket.formatRupiah(s.getTotalRefundSelesai())
        );
        lblKpiMenungguVerif.setText(String.valueOf(s.getPembayaranMenungguVerifikasi()));

        if (lblSummaryRefundDiproses != null) {
            lblSummaryRefundDiproses.setText(String.valueOf(s.getRefundDiproses()));
        }
        if (lblSummaryRefundSelesai != null) {
            lblSummaryRefundSelesai.setText(CardPaket.formatRupiah(s.getTotalRefundSelesai()));
        }

        if (s.getBookingMenungguPembatalan() > 0) {
            navBooking.setText("Daftar Booking (" + s.getBookingMenungguPembatalan() + ")");
        } else {
            navBooking.setText("Daftar Booking");
        }

        if (s.getPembayaranMenungguVerifikasi() > 0) {
            navPembayaran.setText("Verifikasi DP (" + s.getPembayaranMenungguVerifikasi() + ")");
        } else {
            navPembayaran.setText("Verifikasi DP");
        }

        if (s.getRefundDiproses() > 0) {
            navRefund.setText("Kelola Refund (" + s.getRefundDiproses() + ")");
        } else {
            navRefund.setText("Kelola Refund");
        }
    }

    private void applyBookings(List<Booking> bookings) {
        cacheDaftarBooking = bookings != null ? bookings : new ArrayList<>();
        modelDaftarBooking.setRowCount(0);
        modelBookingTerbaru.setRowCount(0);

        for (int i = 0; i < cacheDaftarBooking.size(); i++) {
            Booking b = cacheDaftarBooking.get(i);
            String tgl = b.getTanggalPemotretan() != null ? b.getTanggalPemotretan().format(FMT_DATE) : "-";
            String jam = (b.getJamMulai() != null && b.getJamSelesai() != null)
                    ? b.getJamMulai().format(FMT_TIME) + "-" + b.getJamSelesai().format(FMT_TIME)
                    : "-";
            modelDaftarBooking.addRow(new Object[] {
                b.getKodeBooking(),
                b.getNamaPelanggan(),
                b.getNoHpPelanggan(),
                b.getNamaPaket(),
                tgl,
                jam,
                CardPaket.formatRupiah(b.getTotalHarga()),
                CardPaket.formatRupiah(b.getNominalDpWajib()),
                b.getStatusBooking().getLabel(),
                b.getStatusPembayaran().getLabel()
            });
            if (i < 8) {
                modelBookingTerbaru.addRow(new Object[] {
                    b.getKodeBooking(),
                    b.getNamaPelanggan(),
                    b.getNamaPaket(),
                    tgl,
                    b.getStatusBooking().getLabel(),
                    b.getStatusPembayaran().getLabel()
                });
            }
        }
        updateBookingActionButtons();
    }

    private void applyPayments(List<AntreanPembayaranItem> items) {
        cachePembayaran = items != null ? items : new ArrayList<>();
        modelPembayaran.setRowCount(0);
        for (AntreanPembayaranItem item : cachePembayaran) {
            Pembayaran pb = item.getPembayaran();
            String upload = pb.getTanggalUpload() != null ? pb.getTanggalUpload().format(FMT_DT) : "-";
            modelPembayaran.addRow(new Object[] {
                pb.getIdPembayaran(),
                item.getKodeBooking(),
                item.getNamaPelanggan(),
                item.getNamaPaket(),
                pb.getJenisPembayaran().name(),
                pb.getMetodePembayaran().getLabel(),
                CardPaket.formatRupiah(pb.getNominalDibayar()),
                pb.getStatusVerifikasi().getLabel(),
                upload,
                pb.getAlasanPenolakan() != null ? pb.getAlasanPenolakan() : "-"
            });
        }
        updatePaymentActionButtons();
    }

    private void applyRefunds(List<RefundItem> items) {
        cacheRefund = items != null ? items : new ArrayList<>();
        if (modelRefund == null) {
            return;
        }
        modelRefund.setRowCount(0);
        for (RefundItem item : cacheRefund) {
            Refund r = item.getRefund();
            String tgl = r.getCreatedAt() != null ? r.getCreatedAt().format(FMT_DT) : "-";
            String persen = r.getPersentaseRefund() != null
                    ? r.getPersentaseRefund().stripTrailingZeros().toPlainString() + "%"
                    : "0%";
            modelRefund.addRow(new Object[] {
                r.getIdRefund(),
                item.getKodeBooking(),
                item.getNamaPelanggan(),
                item.getNamaPaket(),
                CardPaket.formatRupiah(r.getTotalTerbayar()),
                persen,
                CardPaket.formatRupiah(r.getNominalRefund()),
                r.getStatusRefund().name(),
                r.getAlasan() != null ? r.getAlasan() : "-",
                item.getKodeTransaksi() != null ? item.getKodeTransaksi() : "-",
                tgl
            });
        }
        updateRefundActionButtons();
    }

    private void applyLogs(List<AktivitasItem> logs) {
        modelAktivitasFull.setRowCount(0);
        modelAktivitasRingkas.setRowCount(0);
        if (logs == null) {
            return;
        }
        for (int i = 0; i < logs.size(); i++) {
            AktivitasItem log = logs.get(i);
            String waktu = log.getCreatedAt() != null ? log.getCreatedAt().format(FMT_DT) : "-";
            modelAktivitasFull.addRow(new Object[] {
                waktu,
                log.getNamaAdmin(),
                log.getModul(),
                log.getAksi(),
                log.getTargetKode() != null ? log.getTargetKode() : "-",
                log.getKeterangan() != null ? log.getKeterangan() : "-"
            });
            if (i < 8) {
                modelAktivitasRingkas.addRow(new Object[] {
                    waktu,
                    log.getNamaAdmin(),
                    log.getAksi(),
                    log.getTargetKode() != null ? log.getTargetKode() : "-"
                });
            }
        }
    }

    private Booking getSelectedBooking() {
        int row = tblDaftarBooking.getSelectedRow();
        if (row < 0 || row >= cacheDaftarBooking.size()) {
            return null;
        }
        return cacheDaftarBooking.get(row);
    }

    private AntreanPembayaranItem getSelectedPayment() {
        int row = tblPembayaran.getSelectedRow();
        if (row < 0 || row >= cachePembayaran.size()) {
            return null;
        }
        return cachePembayaran.get(row);
    }

    private RefundItem getSelectedRefund() {
        if (tblRefund == null) {
            return null;
        }
        int row = tblRefund.getSelectedRow();
        if (row < 0 || row >= cacheRefund.size()) {
            return null;
        }
        return cacheRefund.get(row);
    }

    private void updateBookingActionButtons() {
        Booking b = getSelectedBooking();
        boolean has = b != null && !actionInFlight;
        btnDetailBooking.setEnabled(has);
        btnLihatBuktiBooking.setEnabled(has);
        if (!has) {
            btnTerimaBuktiBooking.setEnabled(false);
            btnTolakBuktiBooking.setEnabled(false);
            btnCatatPelunasan.setEnabled(false);
            btnTandaiSelesai.setEnabled(false);
            btnBatalkanBooking.setEnabled(false);
            btnTolakBooking.setEnabled(false);
            btnSetujuiBatal.setEnabled(false);
            btnTolakPengajuanBatal.setEnabled(false);
            return;
        }
        StatusBooking sb = b.getStatusBooking();
        StatusPembayaran sp = b.getStatusPembayaran();
        boolean finalState = sb == StatusBooking.DIBATALKAN
                || sb == StatusBooking.DITOLAK
                || sb == StatusBooking.KEDALUWARSA
                || sb == StatusBooking.SELESAI;

        boolean waitingPay = sp == StatusPembayaran.MENUNGGU_VERIFIKASI && !finalState;
        boolean waitingCancel = sb == StatusBooking.MENUNGGU_PEMBATALAN;

        btnTerimaBuktiBooking.setEnabled(waitingPay);
        btnTolakBuktiBooking.setEnabled(waitingPay);
        btnCatatPelunasan.setEnabled(!finalState && sp == StatusPembayaran.DP_TERVERIFIKASI);
        btnTandaiSelesai.setEnabled(sb == StatusBooking.DITERIMA && sp == StatusPembayaran.LUNAS);
        btnSetujuiBatal.setEnabled(waitingCancel);
        btnTolakPengajuanBatal.setEnabled(waitingCancel);
        btnBatalkanBooking.setEnabled(!finalState && !waitingCancel);
        btnTolakBooking.setEnabled(sb == StatusBooking.MENUNGGU_KONFIRMASI);
    }

    private void updatePaymentActionButtons() {
        AntreanPembayaranItem item = getSelectedPayment();
        boolean has = item != null && !actionInFlight;
        btnLihatBuktiPay.setEnabled(has);
        boolean canVerify = has && item.getPembayaran().getStatusVerifikasi() == StatusVerifikasi.MENUNGGU_VERIFIKASI;
        btnTerimaPay.setEnabled(canVerify);
        btnTolakPay.setEnabled(canVerify);
    }

    private void updateRefundActionButtons() {
        if (btnDetailRefund == null || btnSelesaikanRefund == null) {
            return;
        }
        RefundItem item = getSelectedRefund();
        boolean has = item != null && !actionInFlight;
        btnDetailRefund.setEnabled(has);
        btnSelesaikanRefund.setEnabled(has && item.getRefund().getStatusRefund() == StatusRefund.DIPROSES);
    }

    private void aksiDetailBookingTerpilih() {
        Booking b = getSelectedBooking();
        if (b == null) {
            return;
        }
        bukaDetailBookingDialog(b.getIdBooking());
    }

    private void bukaDetailBookingDialog(int idBooking) {
        SwingWorker<DetailBookingData, Void> worker = new SwingWorker<>() {
            @Override
            protected DetailBookingData doInBackground() throws SQLException {
                Booking fresh = bookingDao.findById(idBooking)
                        .orElseThrow(() -> new IllegalStateException("Data booking tidak ditemukan."));
                List<Pembayaran> payments = pembayaranDao.findByBooking(idBooking);
                List<Transaksi> transaksi = pembayaranDao.findTransaksiByBooking(idBooking);
                List<RefundItem> refunds = refundDao.findByBooking(idBooking);
                BigDecimal totalTerbayar = pembayaranDao.getTotalTerbayarTerverifikasi(idBooking);
                return new DetailBookingData(fresh, payments, transaksi, refunds, totalTerbayar);
            }

            @Override
            protected void done() {
                try {
                    DetailBookingData data = get();
                    showDetailBookingModal(data);
                } catch (Exception ex) {
                    showWarning(formatUserError(ex, "Gagal memuat detail booking."));
                }
            }
        };
        worker.execute();
    }

    private void showDetailBookingModal(DetailBookingData data) {
        Booking b = data.booking;
        BigDecimal total = b.getTotalHarga() != null ? b.getTotalHarga() : BigDecimal.ZERO;
        BigDecimal terbayar = data.totalTerbayar != null ? data.totalTerbayar : BigDecimal.ZERO;
        BigDecimal sisa = total.subtract(terbayar).max(BigDecimal.ZERO);

        JDialog dialog = new JDialog(this, "Detail Booking — " + b.getKodeBooking(), true);
        dialog.setSize(940, 720);
        dialog.setMinimumSize(new Dimension(780, 600));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(COLOR_BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        // ---- HEADER INFO & RINGKASAN FINANSIAL ----
        JPanel topStack = new JPanel();
        topStack.setOpaque(false);
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));

        DarkCardPanel infoCard = new DarkCardPanel();
        infoCard.setLayout(new BorderLayout(0, 12));
        infoCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel headRow = new JPanel(new BorderLayout(10, 0));
        headRow.setOpaque(false);

        JLabel lblKode = new JLabel(b.getKodeBooking() + "  •  " + b.getNamaPelanggan());
        lblKode.setFont(new Font("Serif", Font.BOLD, 21));
        lblKode.setForeground(COLOR_WHITE);

        JLabel lblStatus = new JLabel(
                "Booking: " + b.getStatusBooking().getLabel()
                        + "   |   Pembayaran: " + b.getStatusPembayaran().getLabel()
        );
        lblStatus.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblStatus.setForeground(COLOR_PINK);

        headRow.add(lblKode, BorderLayout.WEST);
        headRow.add(lblStatus, BorderLayout.EAST);

        String tgl = b.getTanggalPemotretan() != null ? b.getTanggalPemotretan().format(FMT_DATE) : "-";
        String jam = (b.getJamMulai() != null && b.getJamSelesai() != null)
                ? b.getJamMulai().format(FMT_TIME) + " - " + b.getJamSelesai().format(FMT_TIME) + " WITA" : "-";
        JPanel metaGrid = new JPanel(new GridLayout(2, 4, 14, 10));
        metaGrid.setOpaque(false);
        metaGrid.add(createMetaItem("Nomor HP", b.getNoHpPelanggan()));
        metaGrid.add(createMetaItem("Paket Foto", b.getNamaPaket()));
        metaGrid.add(createMetaItem("Konsep", b.getNamaKonsep() != null ? b.getNamaKonsep() : "-"));
        metaGrid.add(createMetaItem("Jumlah Orang", b.getJumlahOrang() + " orang"));
        metaGrid.add(createMetaItem("Tanggal Sesi", tgl));
        metaGrid.add(createMetaItem("Jam Sesi", jam));
        metaGrid.add(createMetaItem("Batas Bayar", b.getBatasWaktuBayar() != null ? b.getBatasWaktuBayar().format(FMT_DT) + " WITA" : "-"));
        metaGrid.add(createMetaItem("Catatan", b.getCatatanPelanggan() != null ? b.getCatatanPelanggan() : "-"));

        infoCard.add(headRow, BorderLayout.NORTH);
        infoCard.add(metaGrid, BorderLayout.CENTER);

        boolean hasTolak = b.getAlasanPenolakan() != null && !b.getAlasanPenolakan().isBlank();
        boolean hasBatal = b.getAlasanPembatalan() != null && !b.getAlasanPembatalan().isBlank();
        if (hasTolak || hasBatal) {
            StringBuilder reasonHtml = new StringBuilder("<html><body style='width:800px;'>");
            if (hasTolak) {
                reasonHtml.append("<b>Alasan Penolakan:</b> ").append(CardPaket.escapeHtml(b.getAlasanPenolakan()));
            }
            if (hasTolak && hasBatal) {
                reasonHtml.append("<br>");
            }
            if (hasBatal) {
                reasonHtml.append("<b>Alasan Pembatalan:</b> ").append(CardPaket.escapeHtml(b.getAlasanPembatalan()));
            }
            reasonHtml.append("</body></html>");
            JLabel lblAlasan = new JLabel(reasonHtml.toString());
            lblAlasan.setFont(new Font("SansSerif", Font.BOLD, 12));
            lblAlasan.setForeground(COLOR_ERROR);
            lblAlasan.setBorder(new EmptyBorder(6, 0, 0, 0));
            infoCard.add(lblAlasan, BorderLayout.SOUTH);
        }

        topStack.add(infoCard);
        topStack.add(Box.createVerticalStrut(12));

        // Financial summary 3 cards
        JPanel finGrid = new JPanel(new GridLayout(1, 3, 12, 0));
        finGrid.setOpaque(false);
        finGrid.add(createMiniFinCard("Total Harga Paket", CardPaket.formatRupiah(total), COLOR_WHITE));
        finGrid.add(createMiniFinCard("Sudah Terbayar (Terverifikasi)", CardPaket.formatRupiah(terbayar), COLOR_SUCCESS));
        finGrid.add(createMiniFinCard("Sisa Pembayaran", CardPaket.formatRupiah(sisa), sisa.compareTo(BigDecimal.ZERO) > 0 ? COLOR_PINK : COLOR_SUCCESS));
        topStack.add(finGrid);
        root.add(topStack, BorderLayout.NORTH);

        // ---- TABS RIWAYAT PEMBAYARAN & RIWAYAT TRANSAKSI ----
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(COLOR_CARD);
        tabs.setForeground(COLOR_BG);
        tabs.setFont(new Font("SansSerif", Font.BOLD, 12));

        DefaultTableModel payHistModel = createReadOnlyModel(new String[] {
            "ID", "Jenis", "Metode", "Nominal", "Status Verifikasi", "Tanggal Upload", "Verifikasi", "Bukti / Alasan"
        });
        for (Pembayaran pb : data.payments) {
            String note = pb.getAlasanPenolakan() != null && !pb.getAlasanPenolakan().isBlank()
                    ? pb.getAlasanPenolakan()
                    : (PembayaranImple.BUKTI_DICATAT_ADMIN.equals(pb.getBuktiPath()) ? "Dicatat admin" : pb.getBuktiPath());
            payHistModel.addRow(new Object[] {
                pb.getIdPembayaran(),
                pb.getJenisPembayaran().name(),
                pb.getMetodePembayaran().getLabel(),
                CardPaket.formatRupiah(pb.getNominalDibayar()),
                pb.getStatusVerifikasi().getLabel(),
                pb.getTanggalUpload() != null ? pb.getTanggalUpload().format(FMT_DT) : "-",
                pb.getTanggalVerifikasi() != null ? pb.getTanggalVerifikasi().format(FMT_DT) : "-",
                note != null ? note : "-"
            });
        }
        JTable tblPayHist = createDarkTable(payHistModel);
        tabs.addTab("Riwayat Pembayaran (" + data.payments.size() + ")", createDarkScrollPane(tblPayHist));

        DefaultTableModel trxHistModel = createReadOnlyModel(new String[] {
            "Kode Transaksi", "Jenis", "Metode", "Nominal", "Status", "Keterangan", "Tanggal"
        });
        for (Transaksi t : data.transaksi) {
            trxHistModel.addRow(new Object[] {
                t.getKodeTransaksi(),
                t.getJenisTransaksi().name(),
                t.getMetode(),
                CardPaket.formatRupiah(t.getNominal()),
                t.getStatus().name(),
                t.getKeterangan() != null ? t.getKeterangan() : "-",
                t.getTanggalTransaksi() != null ? t.getTanggalTransaksi().format(FMT_DT) : "-"
            });
        }
        JTable tblTrxHist = createDarkTable(trxHistModel);
        tabs.addTab("Riwayat Transaksi (" + data.transaksi.size() + ")", createDarkScrollPane(tblTrxHist));

        DefaultTableModel refundHistModel = createReadOnlyModel(new String[] {
            "ID", "Total Diterima", "Persen", "Nominal Refund", "Status", "Kode Transaksi", "Alasan", "Diproses"
        });
        for (RefundItem ri : data.refunds) {
            Refund r = ri.getRefund();
            String persen = r.getPersentaseRefund() != null
                    ? r.getPersentaseRefund().stripTrailingZeros().toPlainString() + "%" : "0%";
            refundHistModel.addRow(new Object[] {
                r.getIdRefund(),
                CardPaket.formatRupiah(r.getTotalTerbayar()),
                persen,
                CardPaket.formatRupiah(r.getNominalRefund()),
                r.getStatusRefund().name(),
                ri.getKodeTransaksi() != null ? ri.getKodeTransaksi() : "-",
                r.getAlasan() != null ? r.getAlasan() : "-",
                r.getProcessedAt() != null ? r.getProcessedAt().format(FMT_DT) : "-"
            });
        }
        JTable tblRefundHist = createDarkTable(refundHistModel);
        tblRefundHist.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
        tabs.addTab("Riwayat Refund (" + data.refunds.size() + ")", createDarkScrollPane(tblRefundHist));
        root.add(tabs, BorderLayout.CENTER);

        // ---- FOOTER TOMBOL AKSI KONTEKSTUAL ----
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        footer.setOpaque(false);

        StatusBooking sb = b.getStatusBooking();
        StatusPembayaran sp = b.getStatusPembayaran();
        boolean finalState = sb == StatusBooking.DIBATALKAN
                || sb == StatusBooking.DITOLAK
                || sb == StatusBooking.KEDALUWARSA
                || sb == StatusBooking.SELESAI;
        Pembayaran latest = data.payments.isEmpty() ? null : data.payments.get(0);

        if (latest != null) {
            RoundedButton btnLihat = createActionBtn("Lihat Bukti DP", COLOR_CARD, COLOR_WHITE);
            btnLihat.addActionListener(e -> {
                int selRow = tblPayHist.getSelectedRow();
                Pembayaran target = (selRow >= 0 && selRow < data.payments.size()) ? data.payments.get(selRow) : latest;
                showBuktiDialog(b.getKodeBooking(), b.getNamaPelanggan(), target);
            });
            footer.add(btnLihat);
        }

        if (!finalState && latest != null && latest.getStatusVerifikasi() == StatusVerifikasi.MENUNGGU_VERIFIKASI) {
            RoundedButton btnTolakDp = createActionBtn("Tolak Bukti DP", COLOR_ERROR, COLOR_BG);
            btnTolakDp.addActionListener(e -> {
                dialog.dispose();
                jalankanVerifikasiPembayaran(latest, b.getKodeBooking(), false);
            });
            RoundedButton btnTerimaDp = createActionBtn("Terima Bukti DP", COLOR_PINK, COLOR_BG);
            btnTerimaDp.addActionListener(e -> {
                dialog.dispose();
                jalankanVerifikasiPembayaran(latest, b.getKodeBooking(), true);
            });
            footer.add(btnTolakDp);
            footer.add(btnTerimaDp);
        }

        if (!finalState && sp == StatusPembayaran.DP_TERVERIFIKASI && sisa.compareTo(BigDecimal.ZERO) > 0) {
            RoundedButton btnLunas = createActionBtn("Catat Pelunasan", COLOR_PINK, COLOR_BG);
            btnLunas.addActionListener(e -> {
                dialog.dispose();
                bukaDialogPelunasan(b, terbayar, sisa);
            });
            footer.add(btnLunas);
        }

        if (sb == StatusBooking.DITERIMA && sp == StatusPembayaran.LUNAS) {
            RoundedButton btnSelesai = createActionBtn("Tandai Selesai", COLOR_SUCCESS, COLOR_BG);
            btnSelesai.addActionListener(e -> {
                dialog.dispose();
                jalankanTandaiSelesai(b);
            });
            footer.add(btnSelesai);
        }

        if (sb == StatusBooking.MENUNGGU_PEMBATALAN) {
            RoundedButton btnSetujui = createActionBtn("Setujui Pembatalan", COLOR_WARN, COLOR_BG);
            btnSetujui.addActionListener(e -> {
                dialog.dispose();
                siapkanDialogTolakAtauBatal(b, true);
            });
            RoundedButton btnTolakReq = createActionBtn("Tolak Pengajuan Batal", COLOR_SIDEBAR, COLOR_PINK);
            btnTolakReq.addActionListener(e -> {
                dialog.dispose();
                bukaDialogTolakPengajuanBatal(b);
            });
            footer.add(btnTolakReq);
            footer.add(btnSetujui);
        } else if (!finalState) {
            RoundedButton btnBatalBook = createActionBtn("Batalkan Booking", COLOR_WARN, COLOR_BG);
            btnBatalBook.addActionListener(e -> {
                dialog.dispose();
                siapkanDialogTolakAtauBatal(b, true);
            });
            footer.add(btnBatalBook);
        }

        if (sb == StatusBooking.MENUNGGU_KONFIRMASI) {
            RoundedButton btnTolakBook = createActionBtn("Tolak Booking", COLOR_CARD, COLOR_ERROR);
            btnTolakBook.addActionListener(e -> {
                dialog.dispose();
                siapkanDialogTolakAtauBatal(b, false);
            });
            footer.add(btnTolakBook);
        }

        RoundedButton btnTutup = createActionBtn("Tutup", COLOR_CARD, COLOR_WHITE);
        btnTutup.addActionListener(e -> dialog.dispose());
        footer.add(btnTutup);

        root.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private JPanel createMiniFinCard(String label, String value, Color accent) {
        DarkCardPanel card = new DarkCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel k = new JLabel(label);
        k.setFont(new Font("SansSerif", Font.BOLD, 11));
        k.setForeground(COLOR_MUTED);
        JLabel v = new JLabel(value);
        v.setFont(new Font("Serif", Font.BOLD, 20));
        v.setForeground(accent);
        card.add(k);
        card.add(Box.createVerticalStrut(4));
        card.add(v);
        return card;
    }

    private void aksiLihatBuktiDariBooking() {
        Booking b = getSelectedBooking();
        if (b == null) {
            return;
        }
        SwingWorker<Pembayaran, Void> worker = new SwingWorker<>() {
            @Override
            protected Pembayaran doInBackground() throws SQLException {
                return pembayaranDao.findLatestByBooking(b.getIdBooking()).orElse(null);
            }

            @Override
            protected void done() {
                try {
                    Pembayaran pb = get();
                    if (pb == null) {
                        showWarning("Belum ada bukti pembayaran yang diunggah untuk booking " + b.getKodeBooking() + ".");
                        return;
                    }
                    showBuktiDialog(b.getKodeBooking(), b.getNamaPelanggan(), pb);
                } catch (Exception ex) {
                    showWarning("Gagal memuat data bukti pembayaran.");
                }
            }
        };
        worker.execute();
    }

    private void aksiLihatBuktiDariAntrean() {
        AntreanPembayaranItem item = getSelectedPayment();
        if (item == null) {
            return;
        }
        showBuktiDialog(item.getKodeBooking(), item.getNamaPelanggan(), item.getPembayaran());
    }

    private void aksiVerifikasiDariBooking(boolean setujui) {
        Booking b = getSelectedBooking();
        if (b == null || actionInFlight) {
            return;
        }
        setActionInFlight(true);
        SwingWorker<Pembayaran, Void> loader = new SwingWorker<>() {
            @Override
            protected Pembayaran doInBackground() throws SQLException {
                return pembayaranDao.findLatestByBooking(b.getIdBooking()).orElse(null);
            }

            @Override
            protected void done() {
                setActionInFlight(false);
                try {
                    Pembayaran pb = get();
                    if (pb == null) {
                        showWarning("Belum ada bukti pembayaran yang dapat diverifikasi untuk booking " + b.getKodeBooking() + ".");
                        return;
                    }
                    jalankanVerifikasiPembayaran(pb, b.getKodeBooking(), setujui);
                } catch (Exception ex) {
                    showWarning("Gagal memeriksa data pembayaran.");
                }
            }
        };
        loader.execute();
    }

    private void aksiVerifikasiDariAntrean(boolean setujui) {
        AntreanPembayaranItem item = getSelectedPayment();
        if (item == null || actionInFlight) {
            return;
        }
        jalankanVerifikasiPembayaran(item.getPembayaran(), item.getKodeBooking(), setujui);
    }

    private void jalankanVerifikasiPembayaran(Pembayaran pb, String kodeBooking, boolean setujui) {
        if (pb.getStatusVerifikasi() != StatusVerifikasi.MENUNGGU_VERIFIKASI) {
            showWarning("Bukti pembayaran ini sudah diproses (" + pb.getStatusVerifikasi().getLabel() + ").");
            return;
        }

        String alasan = null;
        if (setujui) {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Setujui bukti pembayaran " + pb.getJenisPembayaran().name() + " untuk " + kodeBooking + "?\n"
                            + "Nominal: " + CardPaket.formatRupiah(pb.getNominalDibayar()) + "\n"
                            + "Metode : " + pb.getMetodePembayaran().getLabel() + "\n\n"
                            + "Status booking akan berubah menjadi Diterima dan transaksi akan dicatat secara atomik.",
                    "Konfirmasi Terima Pembayaran",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        } else {
            alasan = promptAlasanWajib("Tolak Bukti Pembayaran — " + kodeBooking,
                    "Masukkan alasan penolakan bukti pembayaran (wajib diisi):");
            if (alasan == null) {
                return;
            }
        }

        final String finalAlasan = alasan;
        setActionInFlight(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws SQLException {
                if (setujui) {
                    pembayaranDao.verifikasiSetujuiDp(pb.getIdPembayaran(), currentAdmin.getIdAdmin());
                } else {
                    pembayaranDao.verifikasiTolakDp(pb.getIdPembayaran(), currentAdmin.getIdAdmin(), finalAlasan);
                }
                return null;
            }

            @Override
            protected void done() {
                setActionInFlight(false);
                try {
                    get();
                    String msg = setujui
                            ? "Pembayaran untuk " + kodeBooking + " berhasil disetujui.\nBooking diterima dan transaksi telah dicatat."
                            : "Bukti pembayaran untuk " + kodeBooking + " ditolak.\nPelanggan dapat mengunggah ulang melalui menu Cek Booking.";
                    JOptionPane.showMessageDialog(DashboardAdmin.this, msg, "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                    muatSemuaData();
                } catch (Exception ex) {
                    showWarning(formatUserError(ex, "Gagal memproses verifikasi pembayaran."));
                    muatSemuaData();
                }
            }
        };
        worker.execute();
    }

    private void aksiCatatPelunasanTerpilih() {
        Booking b = getSelectedBooking();
        if (b == null || actionInFlight) {
            return;
        }
        setActionInFlight(true);
        SwingWorker<BigDecimal, Void> worker = new SwingWorker<>() {
            @Override
            protected BigDecimal doInBackground() throws SQLException {
                return pembayaranDao.getTotalTerbayarTerverifikasi(b.getIdBooking());
            }

            @Override
            protected void done() {
                setActionInFlight(false);
                try {
                    BigDecimal terbayar = get();
                    BigDecimal total = b.getTotalHarga() != null ? b.getTotalHarga() : BigDecimal.ZERO;
                    BigDecimal sisa = total.subtract(terbayar).max(BigDecimal.ZERO);
                    bukaDialogPelunasan(b, terbayar, sisa);
                } catch (Exception ex) {
                    showWarning("Gagal menghitung sisa pembayaran dari database.");
                }
            }
        };
        worker.execute();
    }

    private void bukaDialogPelunasan(Booking b, BigDecimal totalTerbayar, BigDecimal sisa) {
        if (b.getStatusPembayaran() == StatusPembayaran.LUNAS) {
            showWarning("Pembayaran untuk booking " + b.getKodeBooking() + " sudah Lunas.");
            return;
        }
        if (b.getStatusPembayaran() != StatusPembayaran.DP_TERVERIFIKASI) {
            showWarning("Pelunasan hanya dapat dicatat setelah pembayaran DP diverifikasi.");
            return;
        }
        if (sisa.compareTo(BigDecimal.ZERO) <= 0) {
            showWarning("Tidak ada sisa pembayaran untuk booking " + b.getKodeBooking() + ".");
            return;
        }

        JDialog dialog = new JDialog(this, "Catat Pelunasan — " + b.getKodeBooking(), true);
        dialog.setSize(480, 400);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(COLOR_BG);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        DarkCardPanel card = new DarkCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Catat Pelunasan Pembayaran");
        title.setFont(new Font("Serif", Font.BOLD, 20));
        title.setForeground(COLOR_WHITE);
        title.setAlignmentX(LEFT_ALIGNMENT);

        BigDecimal total = b.getTotalHarga() != null ? b.getTotalHarga() : BigDecimal.ZERO;
        JPanel summary = new JPanel(new GridLayout(4, 1, 0, 6));
        summary.setOpaque(false);
        summary.setAlignmentX(LEFT_ALIGNMENT);
        summary.add(createMetaItem("Kode / Pelanggan", b.getKodeBooking() + " — " + b.getNamaPelanggan()));
        summary.add(createMetaItem("Total Harga Paket", CardPaket.formatRupiah(total)));
        summary.add(createMetaItem("Sudah Terbayar (Terverifikasi)", CardPaket.formatRupiah(totalTerbayar)));
        summary.add(createMetaItem("Sisa Pembayaran (Nominal Pelunasan)", CardPaket.formatRupiah(sisa)));

        JLabel lblMetode = new JLabel("Metode Pembayaran:");
        lblMetode.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblMetode.setForeground(COLOR_MUTED);
        lblMetode.setAlignmentX(LEFT_ALIGNMENT);

        JComboBox<MetodePembayaran> cmbMetode = new JComboBox<>(MetodePembayaran.values());
        cmbMetode.setFont(new Font("SansSerif", Font.PLAIN, 13));
        cmbMetode.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        cmbMetode.setAlignmentX(LEFT_ALIGNMENT);

        JLabel note = new JLabel(
                "<html><body style='width:380px;'>Metode mengikuti opsi pada skema database saat ini "
                        + "(Transfer Bank / QRIS Simulasi). Nominal pelunasan akan dicatat dalam satu transaksi JDBC.</body></html>"
        );
        note.setFont(new Font("SansSerif", Font.PLAIN, 11));
        note.setForeground(COLOR_MUTED);
        note.setAlignmentX(LEFT_ALIGNMENT);

        card.add(title);
        card.add(Box.createVerticalStrut(12));
        card.add(summary);
        card.add(Box.createVerticalStrut(12));
        card.add(lblMetode);
        card.add(Box.createVerticalStrut(6));
        card.add(cmbMetode);
        card.add(Box.createVerticalStrut(10));
        card.add(note);
        root.add(card, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);

        RoundedButton btnBatal = createActionBtn("Batal", COLOR_CARD, COLOR_WHITE);
        btnBatal.addActionListener(e -> dialog.dispose());

        RoundedButton btnSimpan = createActionBtn("Konfirmasi Pelunasan", COLOR_PINK, COLOR_BG);
        btnSimpan.addActionListener(e -> {
            MetodePembayaran metode = (MetodePembayaran) cmbMetode.getSelectedItem();
            if (metode == null) {
                return;
            }
            int ok = JOptionPane.showConfirmDialog(
                    dialog,
                    "Catat pelunasan sebesar " + CardPaket.formatRupiah(sisa)
                            + " via " + metode.getLabel()
                            + " untuk booking " + b.getKodeBooking() + "?\nStatus pembayaran akan berubah menjadi LUNAS.",
                    "Konfirmasi Akhir Pelunasan",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );
            if (ok != JOptionPane.YES_OPTION) {
                return;
            }
            btnSimpan.setEnabled(false);
            btnBatal.setEnabled(false);
            dialog.dispose();
            jalankanCatatPelunasan(b, metode, sisa);
        });

        footer.add(btnBatal);
        footer.add(btnSimpan);
        root.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void jalankanCatatPelunasan(Booking b, MetodePembayaran metode, BigDecimal nominal) {
        if (actionInFlight) {
            return;
        }
        setActionInFlight(true);
        SwingWorker<Pembayaran, Void> worker = new SwingWorker<>() {
            @Override
            protected Pembayaran doInBackground() throws SQLException {
                return pembayaranDao.catatPelunasan(b.getIdBooking(), currentAdmin.getIdAdmin(), metode, nominal);
            }

            @Override
            protected void done() {
                setActionInFlight(false);
                try {
                    Pembayaran saved = get();
                    JOptionPane.showMessageDialog(
                            DashboardAdmin.this,
                            "Pelunasan berhasil dicatat!\n\n"
                                    + "Kode Booking : " + b.getKodeBooking() + "\n"
                                    + "Metode       : " + saved.getMetodePembayaran().getLabel() + "\n"
                                    + "Nominal      : " + CardPaket.formatRupiah(saved.getNominalDibayar()) + "\n"
                                    + "Status       : LUNAS",
                            "Pelunasan Tercatat",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatSemuaData();
                    bukaDetailBookingDialog(b.getIdBooking());
                } catch (Exception ex) {
                    showWarning(formatUserError(ex, "Gagal mencatat pelunasan."));
                    muatSemuaData();
                }
            }
        };
        worker.execute();
    }

    private void aksiTandaiSelesaiTerpilih() {
        Booking b = getSelectedBooking();
        if (b == null || actionInFlight) {
            return;
        }
        jalankanTandaiSelesai(b);
    }

    private void jalankanTandaiSelesai(Booking b) {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Tandai booking " + b.getKodeBooking() + " atas nama " + b.getNamaPelanggan()
                        + " sebagai SELESAI?\nSetelah selesai, booking tidak dapat diubah kembali sebagai booking aktif.",
                "Konfirmasi Selesaikan Booking",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        setActionInFlight(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws SQLException {
                dashboardDao.tandaiBookingSelesai(b.getIdBooking(), currentAdmin.getIdAdmin());
                return null;
            }

            @Override
            protected void done() {
                setActionInFlight(false);
                try {
                    get();
                    JOptionPane.showMessageDialog(
                            DashboardAdmin.this,
                            "Booking " + b.getKodeBooking() + " telah ditandai SELESAI.",
                            "Berhasil",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatSemuaData();
                } catch (Exception ex) {
                    showWarning(formatUserError(ex, "Gagal menyelesaikan booking."));
                    muatSemuaData();
                }
            }
        };
        worker.execute();
    }

    private void aksiBatalkanBooking() {
        Booking b = getSelectedBooking();
        if (b == null || actionInFlight) {
            return;
        }
        siapkanDialogTolakAtauBatal(b, true);
    }

    private void aksiSetujuiPembatalanTerpilih() {
        Booking b = getSelectedBooking();
        if (b == null || actionInFlight || b.getStatusBooking() != StatusBooking.MENUNGGU_PEMBATALAN) {
            return;
        }
        siapkanDialogTolakAtauBatal(b, true);
    }

    private void aksiTolakPengajuanBatalTerpilih() {
        Booking b = getSelectedBooking();
        if (b == null || actionInFlight || b.getStatusBooking() != StatusBooking.MENUNGGU_PEMBATALAN) {
            return;
        }
        bukaDialogTolakPengajuanBatal(b);
    }

    private void aksiTolakBooking() {
        Booking b = getSelectedBooking();
        if (b == null || actionInFlight) {
            return;
        }
        siapkanDialogTolakAtauBatal(b, false);
    }

    private void bukaDialogTolakPengajuanBatal(Booking b) {
        String alasanPelanggan = b.getAlasanPembatalan() != null && !b.getAlasanPembatalan().isBlank()
                ? b.getAlasanPembatalan().trim() : "(tidak tercatat)";
        String catatan = JOptionPane.showInputDialog(
                this,
                "Tolak pengajuan pembatalan booking " + b.getKodeBooking() + "?\n"
                        + "Alasan pelanggan: " + alasanPelanggan + "\n\n"
                        + "Status booking akan dikembalikan ke status aktif dan slot jadwal tetap terkunci.\n"
                        + "Masukkan alasan penolakan pengajuan (wajib):",
                "Tolak Pengajuan Pembatalan",
                JOptionPane.QUESTION_MESSAGE
        );
        if (catatan == null) {
            return;
        }
        String catatanBersih = catatan.trim();
        if (catatanBersih.isEmpty()) {
            showWarning("Alasan penolakan pengajuan pembatalan wajib diisi.");
            return;
        }
        setActionInFlight(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws SQLException {
                dashboardDao.tolakPengajuanPembatalan(b.getIdBooking(), currentAdmin.getIdAdmin(), catatanBersih);
                return null;
            }

            @Override
            protected void done() {
                setActionInFlight(false);
                try {
                    get();
                    JOptionPane.showMessageDialog(
                            DashboardAdmin.this,
                            "Pengajuan pembatalan booking " + b.getKodeBooking() + " telah ditolak.\n"
                                    + "Status booking dikembalikan ke status aktif dan slot jadwal tetap terkunci.",
                            "Pengajuan Ditolak",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatSemuaData();
                } catch (Exception ex) {
                    showWarning(formatUserError(ex, "Gagal menolak pengajuan pembatalan."));
                    muatSemuaData();
                }
            }
        };
        worker.execute();
    }

    private void siapkanDialogTolakAtauBatal(Booking b, boolean isCancel) {
        if (actionInFlight) {
            return;
        }
        setActionInFlight(true);
        SwingWorker<BigDecimal[], Void> loader = new SwingWorker<>() {
            @Override
            protected BigDecimal[] doInBackground() throws SQLException {
                BigDecimal totalTerbayar = pembayaranDao.getTotalTerbayarTerverifikasi(b.getIdBooking());
                BigDecimal defaultPersen = refundDao.getPersentaseRefundDefault();
                return new BigDecimal[] { totalTerbayar, defaultPersen };
            }

            @Override
            protected void done() {
                setActionInFlight(false);
                try {
                    BigDecimal[] info = get();
                    tampilkanDialogKonfirmasiBatalAtauTolak(b, info[0], info[1], isCancel);
                } catch (Exception ex) {
                    showWarning(formatUserError(ex, "Gagal memeriksa total pembayaran booking dari database."));
                }
            }
        };
        loader.execute();
    }

    private void tampilkanDialogKonfirmasiBatalAtauTolak(Booking b, BigDecimal totalTerbayar,
                                                         BigDecimal defaultPersen, boolean isCancel) {
        boolean dariPengajuanPelanggan = b.getStatusBooking() == StatusBooking.MENUNGGU_PEMBATALAN;
        String aksiJudul = dariPengajuanPelanggan
                ? "Setujui Pembatalan Booking"
                : (isCancel ? "Batalkan Booking" : "Tolak Booking");
        String aksiLabel = isCancel ? "pembatalan" : "penolakan";
        boolean butuhRefund = totalTerbayar != null && totalTerbayar.compareTo(BigDecimal.ZERO) > 0;
        BigDecimal paid = totalTerbayar != null ? totalTerbayar : BigDecimal.ZERO;
        BigDecimal pctDefault = defaultPersen != null ? defaultPersen : RefundImple.DEFAULT_PERSENTASE_REFUND;
        String pctPelangganLabel = pctDefault.stripTrailingZeros().toPlainString() + "%";

        JDialog dialog = new JDialog(this, aksiJudul + " — " + b.getKodeBooking(), true);
        dialog.setSize(600, butuhRefund ? 660 : 560);
        dialog.setMinimumSize(new Dimension(520, 480));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(COLOR_BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        DarkCardPanel card = new DarkCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel(aksiJudul + " — " + b.getKodeBooking());
        title.setFont(new Font("Serif", Font.BOLD, 20));
        title.setForeground(COLOR_WHITE);
        title.setAlignmentX(LEFT_ALIGNMENT);

        String tgl = b.getTanggalPemotretan() != null ? b.getTanggalPemotretan().format(FMT_DATE) : "-";
        String jam = (b.getJamMulai() != null && b.getJamSelesai() != null)
                ? b.getJamMulai().format(FMT_TIME) + " - " + b.getJamSelesai().format(FMT_TIME) + " WITA" : "-";

        JPanel infoGrid = new JPanel(new GridLayout(3, 2, 12, 8));
        infoGrid.setOpaque(false);
        infoGrid.setAlignmentX(LEFT_ALIGNMENT);
        infoGrid.add(createMetaItem("Kode Booking", b.getKodeBooking()));
        infoGrid.add(createMetaItem("Nama Pelanggan", b.getNamaPelanggan()));
        infoGrid.add(createMetaItem("Paket Foto", b.getNamaPaket()));
        infoGrid.add(createMetaItem("Jadwal Sesi", tgl + ", " + jam));
        infoGrid.add(createMetaItem("Status Booking", b.getStatusBooking().getLabel()));
        infoGrid.add(createMetaItem("Status Pembayaran", b.getStatusPembayaran().getLabel()));

        JPanel payBanner = new JPanel(new BorderLayout(8, 4));
        payBanner.setBackground(COLOR_SIDEBAR);
        payBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(butuhRefund ? COLOR_WARN : COLOR_BORDER, 1, true),
                new EmptyBorder(10, 12, 10, 12)
        ));
        payBanner.setAlignmentX(LEFT_ALIGNMENT);
        payBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));

        JLabel lblPaidInfo = new JLabel(
                "Total Pembayaran Terverifikasi: " + CardPaket.formatRupiah(paid)
        );
        lblPaidInfo.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblPaidInfo.setForeground(COLOR_WHITE);

        JLabel lblRefundFlag = new JLabel(
                butuhRefund
                        ? "<html>Tindakan ini <b>WAJIB membuat catatan refund</b> (status awal: DIPROSES). Persentase mengikuti penyebab pembatalan.</html>"
                        : "<html>Belum ada pembayaran terverifikasi. Booking akan dihentikan <b>tanpa membuat refund</b> dan slot dilepaskan.</html>"
        );
        lblRefundFlag.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblRefundFlag.setForeground(butuhRefund ? COLOR_WARN : COLOR_MUTED);

        payBanner.add(lblPaidInfo, BorderLayout.NORTH);
        payBanner.add(lblRefundFlag, BorderLayout.CENTER);

        card.add(title);
        card.add(Box.createVerticalStrut(12));
        card.add(infoGrid);
        card.add(Box.createVerticalStrut(12));
        card.add(payBanner);

        // Pilihan penyebab pembatalan (wajib dipilih oleh admin)
        card.add(Box.createVerticalStrut(12));
        JLabel lblPenyebab = new JLabel("Penyebab Pembatalan (wajib dipilih):");
        lblPenyebab.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblPenyebab.setForeground(COLOR_MUTED);
        lblPenyebab.setAlignmentX(LEFT_ALIGNMENT);

        String placeholderPenyebab = "-- Pilih Penyebab Pembatalan --";
        JComboBox<Object> cmbPenyebab = new JComboBox<>(new Object[] {
            placeholderPenyebab,
            PenyebabPembatalan.PIHAK_STUDIO,
            PenyebabPembatalan.PERMINTAAN_PELANGGAN
        });
        cmbPenyebab.setBackground(COLOR_SIDEBAR);
        cmbPenyebab.setForeground(COLOR_WHITE);
        cmbPenyebab.setFont(new Font("SansSerif", Font.BOLD, 12));
        cmbPenyebab.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        cmbPenyebab.setAlignmentX(LEFT_ALIGNMENT);

        card.add(lblPenyebab);
        card.add(Box.createVerticalStrut(6));
        card.add(cmbPenyebab);

        JLabel lblAturanPreview = new JLabel("Pilih penyebab untuk melihat persentase refund.");
        lblAturanPreview.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblAturanPreview.setForeground(COLOR_MUTED);

        JLabel lblNominalPreview = new JLabel("-");
        lblNominalPreview.setFont(new Font("Serif", Font.BOLD, 18));
        lblNominalPreview.setForeground(COLOR_PINK);

        if (butuhRefund) {
            card.add(Box.createVerticalStrut(10));
            JPanel refundBox = new JPanel(new GridLayout(2, 2, 10, 6));
            refundBox.setOpaque(false);
            refundBox.setAlignmentX(LEFT_ALIGNMENT);
            refundBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

            JLabel lblPctTitle = new JLabel("Aturan Persentase Refund:");
            lblPctTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
            lblPctTitle.setForeground(COLOR_MUTED);

            JLabel lblNomTitle = new JLabel("Nominal Refund Sebelum Konfirmasi:");
            lblNomTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
            lblNomTitle.setForeground(COLOR_MUTED);

            refundBox.add(lblPctTitle);
            refundBox.add(lblAturanPreview);
            refundBox.add(lblNomTitle);
            refundBox.add(lblNominalPreview);
            card.add(refundBox);
        }

        Runnable updatePreview = () -> {
            Object sel = cmbPenyebab.getSelectedItem();
            if (sel instanceof PenyebabPembatalan p) {
                BigDecimal pct = p == PenyebabPembatalan.PIHAK_STUDIO
                        ? BigDecimal.valueOf(100)
                        : pctDefault;
                BigDecimal nom = paid.multiply(pct).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                lblAturanPreview.setText(p == PenyebabPembatalan.PIHAK_STUDIO
                        ? "100% (Kesalahan / kebijakan studio)"
                        : pctPelangganLabel + " (Pengaturan aplikasi)");
                lblAturanPreview.setForeground(COLOR_WHITE);
                lblNominalPreview.setText(CardPaket.formatRupiah(nom));
                lblNominalPreview.setForeground(COLOR_PINK);
            } else {
                lblAturanPreview.setText("Belum dipilih");
                lblAturanPreview.setForeground(COLOR_WARN);
                lblNominalPreview.setText("-");
                lblNominalPreview.setForeground(COLOR_MUTED);
            }
        };
        cmbPenyebab.addActionListener(e -> updatePreview.run());
        if (dariPengajuanPelanggan) {
            cmbPenyebab.setSelectedItem(PenyebabPembatalan.PERMINTAAN_PELANGGAN);
        } else {
            updatePreview.run();
        }

        card.add(Box.createVerticalStrut(12));
        JLabel lblAlasan = new JLabel("Alasan " + aksiLabel + " (wajib diisi):");
        lblAlasan.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblAlasan.setForeground(COLOR_MUTED);
        lblAlasan.setAlignmentX(LEFT_ALIGNMENT);

        JTextArea areaAlasan = new JTextArea(4, 34);
        areaAlasan.setLineWrap(true);
        areaAlasan.setWrapStyleWord(true);
        areaAlasan.setFont(new Font("SansSerif", Font.PLAIN, 13));
        areaAlasan.setBackground(COLOR_SIDEBAR);
        areaAlasan.setForeground(COLOR_WHITE);
        areaAlasan.setCaretColor(COLOR_PINK);
        areaAlasan.setBorder(new EmptyBorder(8, 10, 8, 10));
        if (dariPengajuanPelanggan && b.getAlasanPembatalan() != null && !b.getAlasanPembatalan().isBlank()) {
            areaAlasan.setText("Disetujui sesuai pengajuan pelanggan: " + b.getAlasanPembatalan().trim());
        }

        JScrollPane spAlasan = new JScrollPane(areaAlasan);
        spAlasan.setAlignmentX(LEFT_ALIGNMENT);
        spAlasan.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));

        card.add(lblAlasan);
        card.add(Box.createVerticalStrut(6));
        card.add(spAlasan);
        root.add(card, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);

        RoundedButton btnTutup = createActionBtn("Tutup", COLOR_CARD, COLOR_WHITE);
        btnTutup.addActionListener(e -> dialog.dispose());

        RoundedButton btnKonfirm = createActionBtn(
                isCancel ? "Konfirmasi Pembatalan" : "Konfirmasi Penolakan",
                isCancel ? COLOR_WARN : COLOR_ERROR,
                COLOR_BG
        );
        btnKonfirm.addActionListener(e -> {
            Object selPenyebab = cmbPenyebab.getSelectedItem();
            if (!(selPenyebab instanceof PenyebabPembatalan penyebab)) {
                JOptionPane.showMessageDialog(
                        dialog,
                        "Penyebab pembatalan wajib dipilih sebelum melanjutkan.",
                        "Validasi Penyebab",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }
            String alasan = areaAlasan.getText() != null ? areaAlasan.getText().trim() : "";
            if (alasan.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Alasan " + aksiLabel + " wajib diisi.", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            BigDecimal persenFinal = penyebab == PenyebabPembatalan.PIHAK_STUDIO
                    ? BigDecimal.valueOf(100)
                    : pctDefault;
            BigDecimal nominalFinal = butuhRefund
                    ? paid.multiply(persenFinal).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            String konfMsg = (isCancel ? "Batalkan booking " : "Tolak booking ") + b.getKodeBooking() + "?\n"
                    + "Pelanggan : " + b.getNamaPelanggan() + "\n"
                    + "Penyebab  : " + penyebab.getLabel() + "\n"
                    + "Alasan    : " + alasan + "\n"
                    + (butuhRefund
                    ? "\nRefund akan dibuat (DIPROSES): " + CardPaket.formatRupiah(nominalFinal)
                    + " (" + persenFinal.stripTrailingZeros().toPlainString() + "% dari "
                    + CardPaket.formatRupiah(paid) + ")."
                    : "\nTidak ada refund yang dibuat karena belum ada pembayaran terverifikasi.");
            int ok = JOptionPane.showConfirmDialog(
                    dialog, konfMsg, "Konfirmasi Akhir — " + aksiJudul,
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE
            );
            if (ok != JOptionPane.YES_OPTION) {
                return;
            }
            btnKonfirm.setEnabled(false);
            btnTutup.setEnabled(false);
            dialog.dispose();
            jalankanTolakAtauBatal(b, alasan, penyebab, isCancel);
        });

        footer.add(btnTutup);
        footer.add(btnKonfirm);
        root.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void jalankanTolakAtauBatal(Booking b, String alasan, PenyebabPembatalan penyebab, boolean isCancel) {
        if (actionInFlight) {
            return;
        }
        setActionInFlight(true);
        SwingWorker<HasilPembatalan, Void> worker = new SwingWorker<>() {
            @Override
            protected HasilPembatalan doInBackground() throws SQLException {
                if (isCancel) {
                    return dashboardDao.batalkanBooking(b.getIdBooking(), currentAdmin.getIdAdmin(), alasan, penyebab);
                }
                return dashboardDao.tolakBooking(b.getIdBooking(), currentAdmin.getIdAdmin(), alasan, penyebab);
            }

            @Override
            protected void done() {
                setActionInFlight(false);
                try {
                    HasilPembatalan hasil = get();
                    StringBuilder msg = new StringBuilder();
                    msg.append("Booking ").append(b.getKodeBooking())
                            .append(isCancel ? " berhasil dibatalkan." : " berhasil ditolak.")
                            .append("\nPenyebab       : ").append(penyebab.getLabel())
                            .append("\nSlot jadwal telah dilepaskan dan kembali tersedia.");
                    if (hasil.isAdaRefund()) {
                        msg.append("\n\nCatatan Refund Dibuat:")
                                .append("\nID Refund      : #").append(hasil.getIdRefund())
                                .append("\nStatus Refund  : ").append(hasil.getStatusRefund())
                                .append("\nNominal Refund : ").append(CardPaket.formatRupiah(hasil.getNominalRefund()))
                                .append(" (").append(hasil.getPersentaseRefund().stripTrailingZeros().toPlainString()).append("%)")
                                .append("\n\nSelesaikan pengembalian dana melalui menu Kelola Refund.");
                    } else {
                        msg.append("\n\nTidak ada refund yang dibuat (belum ada pembayaran terverifikasi).");
                    }
                    JOptionPane.showMessageDialog(
                            DashboardAdmin.this,
                            msg.toString(),
                            isCancel ? "Pembatalan Berhasil" : "Penolakan Berhasil",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatSemuaData();
                } catch (Exception ex) {
                    showWarning(formatUserError(ex, isCancel ? "Gagal membatalkan booking." : "Gagal menolak booking."));
                    muatSemuaData();
                }
            }
        };
        worker.execute();
    }

    private void aksiDetailRefundTerpilih() {
        RefundItem item = getSelectedRefund();
        if (item == null) {
            return;
        }
        showDetailRefundModal(item);
    }

    private void showDetailRefundModal(RefundItem item) {
        Refund r = item.getRefund();
        JDialog dialog = new JDialog(this, "Detail Refund #" + r.getIdRefund() + " — " + item.getKodeBooking(), true);
        dialog.setSize(620, 500);
        dialog.setMinimumSize(new Dimension(520, 420));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(COLOR_BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        DarkCardPanel card = new DarkCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("Refund #" + r.getIdRefund() + "  •  " + item.getKodeBooking());
        title.setFont(new Font("Serif", Font.BOLD, 21));
        title.setForeground(COLOR_WHITE);

        JLabel statusBadge = new JLabel(r.getStatusRefund().name());
        statusBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusBadge.setForeground(getStatusColor(r.getStatusRefund().name()));

        head.add(title, BorderLayout.WEST);
        head.add(statusBadge, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(4, 2, 14, 10));
        grid.setOpaque(false);
        grid.setAlignmentX(LEFT_ALIGNMENT);
        grid.add(createMetaItem("Nama Pelanggan", item.getNamaPelanggan()));
        grid.add(createMetaItem("Nomor HP", item.getNoHpPelanggan() != null ? item.getNoHpPelanggan() : "-"));
        grid.add(createMetaItem("Paket Foto", item.getNamaPaket()));
        grid.add(createMetaItem("Status Booking / Bayar", item.getStatusBooking() + " / " + item.getStatusPembayaranBooking()));
        grid.add(createMetaItem("Total Pembayaran Diterima", CardPaket.formatRupiah(r.getTotalTerbayar())));
        String persen = r.getPersentaseRefund() != null ? r.getPersentaseRefund().stripTrailingZeros().toPlainString() + "%" : "0%";
        grid.add(createMetaItem("Nominal Refund (" + persen + ")", CardPaket.formatRupiah(r.getNominalRefund())));
        grid.add(createMetaItem("Kode Transaksi Refund", item.getKodeTransaksi() != null ? item.getKodeTransaksi() : "Belum ada"));
        grid.add(createMetaItem("Diproses Oleh", item.getNamaAdmin() != null ? item.getNamaAdmin() : "-"));
        grid.add(createMetaItem("Dibuat Pada", r.getCreatedAt() != null ? r.getCreatedAt().format(FMT_DT) + " WITA" : "-"));
        grid.add(createMetaItem("Selesai Diproses", r.getProcessedAt() != null ? r.getProcessedAt().format(FMT_DT) + " WITA" : "-"));

        JLabel lblAlasan = new JLabel(
                "<html><body style='width:500px;'><b>Alasan Refund:</b> "
                        + CardPaket.escapeHtml(r.getAlasan() != null ? r.getAlasan() : "-")
                        + "<br><b>Catatan Admin:</b> "
                        + CardPaket.escapeHtml(r.getCatatanAdmin() != null ? r.getCatatanAdmin() : "-")
                        + "</body></html>"
        );
        lblAlasan.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblAlasan.setForeground(COLOR_MUTED);
        lblAlasan.setAlignmentX(LEFT_ALIGNMENT);

        card.add(head);
        card.add(Box.createVerticalStrut(14));
        card.add(grid);
        card.add(Box.createVerticalStrut(14));
        card.add(lblAlasan);
        root.add(card, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);

        if (r.getStatusRefund() == StatusRefund.DIPROSES) {
            RoundedButton btnSelesai = createActionBtn("Tandai Refund Selesai", COLOR_SUCCESS, COLOR_BG);
            btnSelesai.addActionListener(e -> {
                dialog.dispose();
                bukaDialogSelesaikanRefund(item);
            });
            footer.add(btnSelesai);
        }

        RoundedButton btnTutup = createActionBtn("Tutup", COLOR_CARD, COLOR_WHITE);
        btnTutup.addActionListener(e -> dialog.dispose());
        footer.add(btnTutup);

        root.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void aksiSelesaikanRefundTerpilih() {
        RefundItem item = getSelectedRefund();
        if (item == null || actionInFlight) {
            return;
        }
        bukaDialogSelesaikanRefund(item);
    }

    private void bukaDialogSelesaikanRefund(RefundItem item) {
        Refund r = item.getRefund();
        if (r.getStatusRefund() != StatusRefund.DIPROSES) {
            showWarning("Refund ini sudah berstatus " + r.getStatusRefund().name() + " dan tidak dapat diproses ulang.");
            return;
        }

        JDialog dialog = new JDialog(this, "Selesaikan Refund #" + r.getIdRefund(), true);
        dialog.setSize(490, 420);
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(COLOR_BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        DarkCardPanel card = new DarkCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel title = new JLabel("Konfirmasi Penyelesaian Refund");
        title.setFont(new Font("Serif", Font.BOLD, 20));
        title.setForeground(COLOR_WHITE);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JPanel sum = new JPanel(new GridLayout(3, 1, 0, 6));
        sum.setOpaque(false);
        sum.setAlignmentX(LEFT_ALIGNMENT);
        sum.add(createMetaItem("Kode Booking / Pelanggan", item.getKodeBooking() + " — " + item.getNamaPelanggan()));
        sum.add(createMetaItem("Nominal yang Dikembalikan", CardPaket.formatRupiah(r.getNominalRefund())));
        sum.add(createMetaItem("Alasan Refund", r.getAlasan() != null ? r.getAlasan() : "-"));

        JLabel lblMetode = new JLabel("Metode Pengembalian Dana:");
        lblMetode.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblMetode.setForeground(COLOR_MUTED);
        lblMetode.setAlignmentX(LEFT_ALIGNMENT);

        JComboBox<String> cmbMetode = new JComboBox<>(new String[] {
            "TRANSFER_BANK", "QRIS_SIMULASI", "TUNAI"
        });
        cmbMetode.setFont(new Font("SansSerif", Font.PLAIN, 13));
        cmbMetode.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        cmbMetode.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblCatatan = new JLabel("Catatan Admin (opsional):");
        lblCatatan.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblCatatan.setForeground(COLOR_MUTED);
        lblCatatan.setAlignmentX(LEFT_ALIGNMENT);

        JTextArea areaCatatan = new JTextArea(3, 30);
        areaCatatan.setLineWrap(true);
        areaCatatan.setWrapStyleWord(true);
        areaCatatan.setFont(new Font("SansSerif", Font.PLAIN, 13));
        areaCatatan.setBackground(COLOR_SIDEBAR);
        areaCatatan.setForeground(COLOR_WHITE);
        areaCatatan.setCaretColor(COLOR_PINK);
        areaCatatan.setBorder(new EmptyBorder(6, 10, 6, 10));
        JScrollPane spCat = new JScrollPane(areaCatatan);
        spCat.setAlignmentX(LEFT_ALIGNMENT);
        spCat.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));

        card.add(title);
        card.add(Box.createVerticalStrut(10));
        card.add(sum);
        card.add(Box.createVerticalStrut(10));
        card.add(lblMetode);
        card.add(Box.createVerticalStrut(4));
        card.add(cmbMetode);
        card.add(Box.createVerticalStrut(10));
        card.add(lblCatatan);
        card.add(Box.createVerticalStrut(4));
        card.add(spCat);
        root.add(card, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);

        RoundedButton btnBatal = createActionBtn("Batal", COLOR_CARD, COLOR_WHITE);
        btnBatal.addActionListener(e -> dialog.dispose());

        RoundedButton btnSelesai = createActionBtn("Tandai Refund Selesai", COLOR_SUCCESS, COLOR_BG);
        btnSelesai.addActionListener(e -> {
            String metode = (String) cmbMetode.getSelectedItem();
            String catatan = areaCatatan.getText() != null ? areaCatatan.getText().trim() : "";
            int ok = JOptionPane.showConfirmDialog(
                    dialog,
                    "Pastikan dana sebesar " + CardPaket.formatRupiah(r.getNominalRefund())
                            + " benar-benar sudah dikembalikan ke " + item.getNamaPelanggan() + ".\n\n"
                            + "Setelah ditandai SELESAI, pendapatan dashboard akan dikurangi sebesar nominal refund "
                            + "dan aksi ini tidak dapat dibatalkan.",
                    "Konfirmasi Akhir Refund",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (ok != JOptionPane.YES_OPTION) {
                return;
            }
            btnSelesai.setEnabled(false);
            btnBatal.setEnabled(false);
            dialog.dispose();
            jalankanSelesaikanRefund(r.getIdRefund(), item.getKodeBooking(), metode, catatan);
        });

        footer.add(btnBatal);
        footer.add(btnSelesai);
        root.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void jalankanSelesaikanRefund(int idRefund, String kodeBooking, String metode, String catatan) {
        if (actionInFlight) {
            return;
        }
        setActionInFlight(true);
        SwingWorker<RefundItem, Void> worker = new SwingWorker<>() {
            @Override
            protected RefundItem doInBackground() throws SQLException {
                return refundDao.selesaikanRefund(idRefund, currentAdmin.getIdAdmin(), metode, catatan);
            }

            @Override
            protected void done() {
                setActionInFlight(false);
                try {
                    RefundItem updated = get();
                    JOptionPane.showMessageDialog(
                            DashboardAdmin.this,
                            "Refund #" + idRefund + " untuk booking " + kodeBooking + " berhasil diselesaikan!\n\n"
                                    + "Kode Transaksi : " + updated.getKodeTransaksi() + "\n"
                                    + "Nominal Refund : " + CardPaket.formatRupiah(updated.getRefund().getNominalRefund()) + "\n"
                                    + "Status Refund  : SELESAI\n\n"
                                    + "Pendapatan bersih dashboard telah diperbarui.",
                            "Refund Selesai",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatSemuaData();
                } catch (Exception ex) {
                    showWarning(formatUserError(ex, "Gagal menyelesaikan refund."));
                    muatSemuaData();
                }
            }
        };
        worker.execute();
    }

    private void setActionInFlight(boolean busy) {
        this.actionInFlight = busy;
        updateBookingActionButtons();
        updatePaymentActionButtons();
        updateRefundActionButtons();
    }

    private String formatUserError(Throwable ex, String fallback) {
        Throwable cause = ex;
        while (cause.getCause() != null && cause != cause.getCause()) {
            if (cause instanceof IllegalStateException || cause instanceof IllegalArgumentException) {
                break;
            }
            cause = cause.getCause();
        }
        if (cause instanceof IllegalStateException || cause instanceof IllegalArgumentException) {
            String msg = cause.getMessage();
            if (msg != null && !msg.isBlank()) {
                return msg;
            }
        }
        return fallback;
    }

    private String promptAlasanWajib(String title, String prompt) {
        JTextArea area = new JTextArea(4, 34);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        JLabel lbl = new JLabel(prompt);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
        panel.add(lbl, BorderLayout.NORTH);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);

        int res = JOptionPane.showConfirmDialog(this, panel, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return null;
        }
        String text = area.getText() != null ? area.getText().trim() : "";
        if (text.isEmpty()) {
            showWarning("Alasan penolakan wajib diisi.");
            return null;
        }
        return text;
    }

    private void showBuktiDialog(String kodeBooking, String namaPelanggan, Pembayaran pb) {
        JDialog dialog = new JDialog(this, "Bukti Pembayaran — " + kodeBooking, true);
        dialog.setSize(680, 620);
        dialog.setMinimumSize(new Dimension(500, 440));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(COLOR_BG);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        // Metadata
        DarkCardPanel meta = new DarkCardPanel();
        meta.setLayout(new GridLayout(2, 3, 12, 6));
        meta.setBorder(new EmptyBorder(12, 16, 12, 16));
        meta.add(createMetaItem("Kode Booking", kodeBooking));
        meta.add(createMetaItem("Pelanggan", namaPelanggan));
        meta.add(createMetaItem("Nominal", CardPaket.formatRupiah(pb.getNominalDibayar())));
        meta.add(createMetaItem("Metode", pb.getMetodePembayaran().getLabel()));
        meta.add(createMetaItem("Status", pb.getStatusVerifikasi().getLabel()));
        meta.add(createMetaItem("Upload", pb.getTanggalUpload() != null ? pb.getTanggalUpload().format(FMT_DT) : "-"));
        root.add(meta, BorderLayout.NORTH);

        // Preview area
        DarkCardPanel previewCard = new DarkCardPanel();
        previewCard.setLayout(new BorderLayout());
        previewCard.setBorder(new EmptyBorder(12, 12, 12, 12));

        if (PembayaranImple.BUKTI_DICATAT_ADMIN.equals(pb.getBuktiPath())) {
            JLabel adminNote = new JLabel(
                    "<html><div style='text-align:center;'>Pembayaran pelunasan ini dicatat langsung oleh admin<br>"
                            + "(tidak memerlukan file unggahan bukti baru).</div></html>",
                    SwingConstants.CENTER
            );
            adminNote.setFont(new Font("SansSerif", Font.BOLD, 13));
            adminNote.setForeground(COLOR_PINK);
            previewCard.add(adminNote, BorderLayout.CENTER);
        } else {
            Path resolved = PembayaranImple.resolveBuktiFile(pb.getBuktiPath());
            if (resolved == null) {
                JLabel missing = new JLabel(
                        "<html><div style='text-align:center;'>File bukti tidak ditemukan atau berada di luar direktori yang diizinkan.<br>Path: "
                                + CardPaket.escapeHtml(pb.getBuktiPath()) + "</div></html>",
                        SwingConstants.CENTER
                );
                missing.setForeground(COLOR_ERROR);
                previewCard.add(missing, BorderLayout.CENTER);
            } else {
                String lower = resolved.getFileName().toString().toLowerCase();
                if (lower.endsWith(".pdf")) {
                    JPanel pdfBox = new JPanel();
                    pdfBox.setOpaque(false);
                    pdfBox.setLayout(new BoxLayout(pdfBox, BoxLayout.Y_AXIS));

                    JLabel lblPdf = new JLabel("Dokumen PDF: " + resolved.getFileName());
                    lblPdf.setFont(new Font("SansSerif", Font.BOLD, 15));
                    lblPdf.setForeground(COLOR_WHITE);
                    lblPdf.setAlignmentX(CENTER_ALIGNMENT);

                    RoundedButton btnOpen = new RoundedButton("Buka PDF", COLOR_PINK, COLOR_BG, COLOR_PINK);
                    btnOpen.setPreferredSize(new Dimension(140, 38));
                    btnOpen.setMaximumSize(new Dimension(160, 38));
                    btnOpen.setAlignmentX(CENTER_ALIGNMENT);
                    btnOpen.addActionListener(e -> {
                        try {
                            if (Desktop.isDesktopSupported()) {
                                Desktop.getDesktop().open(resolved.toFile());
                            } else {
                                showWarning("Sistem operasi tidak mendukung pembukaan PDF otomatis.");
                            }
                        } catch (IOException ex) {
                            showWarning("Gagal membuka file PDF.");
                        }
                    });

                    pdfBox.add(Box.createVerticalGlue());
                    pdfBox.add(lblPdf);
                    pdfBox.add(Box.createVerticalStrut(14));
                    pdfBox.add(btnOpen);
                    pdfBox.add(Box.createVerticalGlue());
                    previewCard.add(pdfBox, BorderLayout.CENTER);
                } else {
                    BufferedImage img = null;
                    try {
                        img = ImageIO.read(resolved.toFile());
                    } catch (IOException ignored) {
                        img = null;
                    }
                    if (img != null) {
                        final BufferedImage finalImg = img;
                        JPanel canvas = new JPanel() {
                            @Override
                            protected void paintComponent(Graphics g) {
                                super.paintComponent(g);
                                Graphics2D g2 = (Graphics2D) g.create();
                                try {
                                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                                    int w = getWidth();
                                    int h = getHeight();
                                    double scale = Math.min((double) w / finalImg.getWidth(), (double) h / finalImg.getHeight());
                                    int dw = (int) Math.round(finalImg.getWidth() * scale);
                                    int dh = (int) Math.round(finalImg.getHeight() * scale);
                                    g2.drawImage(finalImg, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
                                } finally {
                                    g2.dispose();
                                }
                            }
                        };
                        canvas.setOpaque(false);
                        previewCard.add(canvas, BorderLayout.CENTER);
                    } else {
                        JLabel unreadable = new JLabel("File gambar tidak dapat dibaca.", SwingConstants.CENTER);
                        unreadable.setForeground(COLOR_ERROR);
                        previewCard.add(unreadable, BorderLayout.CENTER);
                    }
                }
            }
        }
        root.add(previewCard, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);

        if (pb.getStatusVerifikasi() == StatusVerifikasi.MENUNGGU_VERIFIKASI) {
            RoundedButton btnTolak = createActionBtn("Tolak Bukti", COLOR_ERROR, COLOR_BG);
            btnTolak.addActionListener(e -> {
                dialog.dispose();
                jalankanVerifikasiPembayaran(pb, kodeBooking, false);
            });
            RoundedButton btnTerima = createActionBtn("Terima Bukti", COLOR_PINK, COLOR_BG);
            btnTerima.addActionListener(e -> {
                dialog.dispose();
                jalankanVerifikasiPembayaran(pb, kodeBooking, true);
            });
            footer.add(btnTolak);
            footer.add(btnTerima);
        }

        RoundedButton btnTutup = createActionBtn("Tutup", COLOR_CARD, COLOR_WHITE);
        btnTutup.addActionListener(e -> dialog.dispose());
        footer.add(btnTutup);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void prosesLogout() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Keluar dari Dashboard Admin?",
                "Konfirmasi Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        final int adminId = currentAdmin.getIdAdmin();
        final String username = currentAdmin.getUsername();
        AdminSession.logout();

        SwingWorker<Void, Void> logWorker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                adminDao.logActivity(adminId, "LOGOUT_ADMIN", "AUTH", username, "Admin " + username + " keluar dari dashboard.");
                return null;
            }
        };
        logWorker.execute();

        new LoginAdmin(halamanPublik).setVisible(true);
        dispose();
    }

    private void konfirmasiKeluar() {
        prosesLogout();
    }

    private void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "Informasi", JOptionPane.WARNING_MESSAGE);
    }

    private JLabel createKpiValueLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Serif", Font.BOLD, 28));
        lbl.setForeground(COLOR_WHITE);
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        return lbl;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, String hint, Color accentColor) {
        JLabel lblHint = new JLabel(hint);
        lblHint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblHint.setForeground(COLOR_MUTED);
        lblHint.setAlignmentX(LEFT_ALIGNMENT);
        return createKpiCardCustomSub(title, valueLabel, lblHint, accentColor);
    }

    private JPanel createKpiCardCustomSub(String title, JLabel valueLabel, JLabel lblHint, Color accentColor) {
        DarkCardPanel card = new DarkCardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTitle.setForeground(COLOR_MUTED);
        lblTitle.setAlignmentX(LEFT_ALIGNMENT);

        valueLabel.setForeground(accentColor);
        lblHint.setAlignmentX(LEFT_ALIGNMENT);

        card.add(lblTitle);
        card.add(Box.createVerticalStrut(6));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(lblHint);
        return card;
    }

    private JPanel wrapChartCard(String title, JPanel chart) {
        DarkCardPanel card = new DarkCardPanel();
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Serif", Font.BOLD, 16));
        lbl.setForeground(COLOR_WHITE);

        card.add(lbl, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JPanel wrapSectionCard(String title, Component content, String linkLabel, Runnable onLink) {
        DarkCardPanel card = new DarkCardPanel();
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);

        JLabel lbl = new JLabel(title);
        lbl.setFont(new Font("Serif", Font.BOLD, 16));
        lbl.setForeground(COLOR_WHITE);

        RoundedButton btn = new RoundedButton(linkLabel, COLOR_SIDEBAR, COLOR_PINK, COLOR_BORDER);
        btn.setHoverBackground(COLOR_PINK);
        btn.setHoverForeground(COLOR_BG);
        btn.setPreferredSize(new Dimension(112, 28));
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.addActionListener(e -> onLink.run());

        head.add(lbl, BorderLayout.WEST);
        head.add(btn, BorderLayout.EAST);

        card.add(head, BorderLayout.NORTH);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel createMetaItem(String key, String value) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel k = new JLabel(key);
        k.setFont(new Font("SansSerif", Font.PLAIN, 11));
        k.setForeground(COLOR_MUTED);
        JLabel v = new JLabel(value != null ? value : "-");
        v.setFont(new Font("SansSerif", Font.BOLD, 13));
        v.setForeground(COLOR_WHITE);
        p.add(k);
        p.add(v);
        return p;
    }

    private RoundedButton createActionBtn(String text, Color bg, Color fg) {
        RoundedButton btn = new RoundedButton(text, bg, fg, COLOR_BORDER);
        btn.setHoverBackground(COLOR_PINK_DARK);
        btn.setHoverForeground(COLOR_BG);
        btn.setPreferredSize(new Dimension(Math.max(124, text.length() * 8 + 24), 36));
        return btn;
    }

    private DefaultTableModel createReadOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable createDarkTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setBackground(COLOR_CARD);
        table.setForeground(COLOR_WHITE);
        table.setGridColor(COLOR_BORDER);
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(0x4A, 0x38, 0x3B));
        table.setSelectionForeground(COLOR_WHITE);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setBackground(COLOR_SIDEBAR);
        header.setForeground(COLOR_PINK);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setPreferredSize(new Dimension(0, 34));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean selected,
                                                           boolean focus, int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, val, selected, focus, row, col);
                if (!selected) {
                    c.setBackground(row % 2 == 0 ? COLOR_CARD : COLOR_CARD_ALT);
                    c.setForeground(COLOR_WHITE);
                }
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
        return table;
    }

    private JScrollPane createDarkScrollPane(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        sp.getViewport().setBackground(COLOR_CARD);
        sp.getVerticalScrollBar().setUnitIncrement(14);
        return sp;
    }

    private static final class DetailBookingData {
        final Booking booking;
        final List<Pembayaran> payments;
        final List<Transaksi> transaksi;
        final List<RefundItem> refunds;
        final BigDecimal totalTerbayar;

        DetailBookingData(Booking booking, List<Pembayaran> payments,
                          List<Transaksi> transaksi, List<RefundItem> refunds,
                          BigDecimal totalTerbayar) {
            this.booking = booking;
            this.payments = payments;
            this.transaksi = transaksi;
            this.refunds = refunds;
            this.totalTerbayar = totalTerbayar;
        }
    }

    private static final class DashboardSnapshot {
        final StatistikDashboard stats;
        final List<TitikPendapatanBulan> revSeries;
        final List<TitikBookingBulan> bookSeries;
        final List<Booking> bookings;
        final List<AntreanPembayaranItem> payments;
        final List<RefundItem> refunds;
        final List<AktivitasItem> logs;

        DashboardSnapshot(StatistikDashboard stats, List<TitikPendapatanBulan> revSeries,
                          List<TitikBookingBulan> bookSeries, List<Booking> bookings,
                          List<AntreanPembayaranItem> payments, List<RefundItem> refunds,
                          List<AktivitasItem> logs) {
            this.stats = stats;
            this.revSeries = revSeries;
            this.bookSeries = bookSeries;
            this.bookings = bookings;
            this.payments = payments;
            this.refunds = refunds;
            this.logs = logs;
        }
    }

    private static Color getStatusColor(String status) {
        if (status == null) {
            return COLOR_MUTED;
        }
        return switch (status) {
            case "SELESAI", "DISETUJUI", "LUNAS", "DITERIMA" -> COLOR_SUCCESS;
            case "DIPROSES", "MENUNGGU_VERIFIKASI", "MENUNGGU_KONFIRMASI" -> COLOR_WARN;
            case "DITOLAK", "DIBATALKAN", "KEDALUWARSA" -> COLOR_ERROR;
            case "MENUNGGU" -> COLOR_PINK;
            default -> COLOR_MUTED;
        };
    }

    private static class StatusBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
            lbl.setOpaque(true);
            String val = value != null ? value.toString() : "";
            if (isSelected) {
                lbl.setBackground(new Color(0x3D, 0x32, 0x35));
            } else {
                lbl.setBackground(row % 2 == 0 ? COLOR_CARD : COLOR_CARD_ALT);
            }
            lbl.setForeground(getStatusColor(val));
            lbl.setBorder(new EmptyBorder(0, 6, 0, 6));
            return lbl;
        }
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
                RoundRectangle2D shape = new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 14, 14);
                g2.setColor(COLOR_CARD);
                g2.fill(shape);
                g2.setColor(COLOR_BORDER);
                g2.draw(shape);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    private static class SidebarNavButton extends JButton {
        private boolean active = false;
        private boolean hovered = false;

        public SidebarNavButton(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setForeground(COLOR_MUTED);
            setBorder(new EmptyBorder(10, 14, 10, 12));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setAlignmentX(LEFT_ALIGNMENT);

            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        public void setActive(boolean active) {
            this.active = active;
            setForeground(active ? COLOR_BG : COLOR_MUTED);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (active) {
                    g2.setColor(COLOR_PINK);
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                } else if (hovered) {
                    g2.setColor(COLOR_CARD);
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /** Grafik batang pendapatan bulanan (Java2D murni, tanpa library eksternal). */
    private static class RevenueBarChartPanel extends JPanel {
        private List<TitikPendapatanBulan> data = new ArrayList<>();

        public RevenueBarChartPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(360, 190));
        }

        public void setData(List<TitikPendapatanBulan> data) {
            this.data = data != null ? data : new ArrayList<>();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int padLeft = 56;
                int padRight = 16;
                int padTop = 18;
                int padBottom = 30;
                int plotW = Math.max(40, w - padLeft - padRight);
                int plotH = Math.max(40, h - padTop - padBottom);

                double maxAbs = 0;
                for (TitikPendapatanBulan d : data) {
                    maxAbs = Math.max(maxAbs, Math.abs(d.getNominal().doubleValue()));
                }
                if (data.isEmpty() || maxAbs <= 0) {
                    drawEmptyChart(g2, w, h, "Belum ada transaksi pendapatan pada periode ini");
                    return;
                }

                // Garis bantu horizontal (mendukung nilai negatif bila refund melampaui penerimaan bulan tersebut)
                boolean hasNegative = false;
                for (TitikPendapatanBulan d : data) {
                    if (d.getNominal().doubleValue() < 0) {
                        hasNegative = true;
                        break;
                    }
                }
                int baselineY = hasNegative ? padTop + plotH / 2 : padTop + plotH;
                int scaleH = hasNegative ? plotH / 2 : plotH;

                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                int tickCount = hasNegative ? 2 : 3;
                for (int i = 0; i <= tickCount; i++) {
                    int y = baselineY - (int) Math.round(scaleH * (i / (double) tickCount));
                    g2.setColor(COLOR_BORDER);
                    g2.drawLine(padLeft, y, padLeft + plotW, y);
                    double tickVal = maxAbs * (i / (double) tickCount);
                    g2.setColor(COLOR_MUTED);
                    g2.drawString(formatCompactRp(tickVal), 4, y + 4);
                }
                if (hasNegative) {
                    int yNeg = baselineY + scaleH;
                    g2.setColor(COLOR_BORDER);
                    g2.drawLine(padLeft, yNeg, padLeft + plotW, yNeg);
                    g2.setColor(COLOR_ERROR);
                    g2.drawString("-" + formatCompactRp(maxAbs), 2, yNeg + 4);
                }

                int count = data.size();
                int slotW = plotW / Math.max(count, 1);
                int barW = Math.max(16, Math.min(44, slotW - 18));

                FontMetrics fm = g2.getFontMetrics();
                for (int i = 0; i < count; i++) {
                    TitikPendapatanBulan d = data.get(i);
                    double val = d.getNominal().doubleValue();
                    double ratio = Math.abs(val) / maxAbs;
                    int barH = Math.max(val != 0 ? 4 : 0, (int) Math.round(ratio * scaleH));
                    int x = padLeft + i * slotW + (slotW - barW) / 2;
                    int y = val >= 0 ? baselineY - barH : baselineY;

                    g2.setColor(val >= 0 ? COLOR_PINK : COLOR_ERROR);
                    g2.fillRoundRect(x, y, barW, barH, 8, 8);

                    String label = d.getLabelBulan();
                    g2.setColor(COLOR_MUTED);
                    g2.drawString(label, x + (barW - fm.stringWidth(label)) / 2, h - 10);
                }
            } finally {
                g2.dispose();
            }
        }

        private String formatCompactRp(double v) {
            if (v >= 1_000_000) {
                return String.format("%.1fjt", v / 1_000_000.0);
            }
            if (v >= 1_000) {
                return Math.round(v / 1_000.0) + "rb";
            }
            return String.valueOf(Math.round(v));
        }
    }

    /** Grafik garis jumlah booking bulanan (Java2D murni). */
    private static class BookingLineChartPanel extends JPanel {
        private List<TitikBookingBulan> data = new ArrayList<>();

        public BookingLineChartPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(360, 190));
        }

        public void setData(List<TitikBookingBulan> data) {
            this.data = data != null ? data : new ArrayList<>();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                int padLeft = 36;
                int padRight = 20;
                int padTop = 20;
                int padBottom = 30;
                int plotW = Math.max(40, w - padLeft - padRight);
                int plotH = Math.max(40, h - padTop - padBottom);

                int maxVal = 0;
                for (TitikBookingBulan d : data) {
                    maxVal = Math.max(maxVal, d.getJumlah());
                }
                if (data.isEmpty() || maxVal <= 0) {
                    drawEmptyChart(g2, w, h, "Belum ada booking tercatat pada periode ini");
                    return;
                }

                g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
                int steps = Math.min(maxVal, 4);
                for (int i = 0; i <= steps; i++) {
                    int y = padTop + plotH - (int) Math.round(plotH * (i / (double) Math.max(steps, 1)));
                    g2.setColor(COLOR_BORDER);
                    g2.drawLine(padLeft, y, padLeft + plotW, y);
                    int tick = (int) Math.round(maxVal * (i / (double) Math.max(steps, 1)));
                    g2.setColor(COLOR_MUTED);
                    g2.drawString(String.valueOf(tick), 10, y + 4);
                }

                int count = data.size();
                int[] xs = new int[count];
                int[] ys = new int[count];
                for (int i = 0; i < count; i++) {
                    xs[i] = count == 1
                            ? padLeft + plotW / 2
                            : padLeft + (int) Math.round(plotW * (i / (double) (count - 1)));
                    double ratio = data.get(i).getJumlah() / (double) maxVal;
                    ys[i] = padTop + plotH - (int) Math.round(ratio * plotH);
                }

                if (count > 1) {
                    Path2D line = new Path2D.Double();
                    line.moveTo(xs[0], ys[0]);
                    for (int i = 1; i < count; i++) {
                        line.lineTo(xs[i], ys[i]);
                    }
                    g2.setColor(COLOR_PINK);
                    g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(line);
                }

                FontMetrics fm = g2.getFontMetrics();
                for (int i = 0; i < count; i++) {
                    g2.setColor(COLOR_WHITE);
                    g2.fillOval(xs[i] - 4, ys[i] - 4, 8, 8);
                    g2.setColor(COLOR_PINK);
                    g2.drawOval(xs[i] - 4, ys[i] - 4, 8, 8);

                    String valStr = String.valueOf(data.get(i).getJumlah());
                    g2.setColor(COLOR_WHITE);
                    g2.drawString(valStr, xs[i] - fm.stringWidth(valStr) / 2, ys[i] - 9);

                    String label = data.get(i).getLabelBulan();
                    g2.setColor(COLOR_MUTED);
                    g2.drawString(label, xs[i] - fm.stringWidth(label) / 2, h - 10);
                }
            } finally {
                g2.dispose();
            }
        }
    }

    private static void drawEmptyChart(Graphics2D g2, int w, int h, String message) {
        g2.setColor(COLOR_MUTED);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(message, Math.max(8, (w - fm.stringWidth(message)) / 2), h / 2);
    }
}
