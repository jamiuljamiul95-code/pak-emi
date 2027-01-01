package fotostudio.halaman;

import Entity.Booking;
import Entity.PaketFoto;
import Imple.BookingImple;
import Imple.GaleriImple;
import Imple.PaketFotoImple;
import Imple.PembayaranImple;
import Imple.RefundImple;
import Interface.GaleriInterface;
import Interface.PaketFotoInterface;
import fotostudio.komponen.CardPaket.RoundedButton;
import fotostudio.komponen.StudioTheme;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Jendela utama aplikasi pelanggan FotoStudio berbasis {@link CardLayout} dengan tiga kartu:
 * {@code BERANDA} ({@link PaketFotoPage}), {@code GALERI} ({@link GaleriPage}),
 * dan {@code CEK_BOOKING} ({@link CekBookingPage}).
 *
 * <p>Bertanggung jawab mengelola Navbar Charcoal persisten, perpindahan kartu, ukuran dan
 * status maximized jendela, serta menjaga siklus hidup jendela lama ({@link BookingPage},
 * {@link PembayaranPage}, {@link LoginAdmin}) tanpa membuat ulang {@code MainFrame}.</p>
 */
public class MainFrame extends JFrame {

    public static final String CARD_BERANDA = "BERANDA";
    public static final String CARD_GALERI = "GALERI";
    public static final String CARD_CEK_BOOKING = "CEK_BOOKING";

    private final Consumer<PaketFoto> bookingNavigator;
    private final JPanel navbar;
    private final NavTabButton navBeranda;
    private final NavTabButton navPaket;
    private final NavTabButton navGaleri;
    private final NavTabButton navCekBooking;
    private final RoundedButton btnAdmin;

    private final CardLayout cardLayout;
    private final JPanel cardContainer;
    private final PaketFotoPage berandaPage;
    private final GaleriPage galeriPage;
    private final CekBookingPage cekBookingPage;

    private String currentCard = CARD_BERANDA;
    private boolean lastWideNavbar = true;

    public MainFrame() {
        this(new PaketFotoImple(), new GaleriImple(), null);
    }

    /**
     * Konstruktor dengan opsi injeksi DAO dan callback navigasi booking.
     */
    public MainFrame(PaketFotoInterface paketDao, GaleriInterface galeriDao,
                     Consumer<PaketFoto> bookingNavigator) {
        this.bookingNavigator = bookingNavigator;

        setTitle("FotoStudio — Beranda");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setSize(1280, 800);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(StudioTheme.COLOR_CREAM);
        setContentPane(root);

        // === NAVBAR CHARCOAL PERSISTEN ===
        navbar = new JPanel(new BorderLayout(16, 0));
        navbar.setBackground(StudioTheme.COLOR_CHARCOAL);
        navbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                new EmptyBorder(12, 28, 12, 28)
        ));

        JPanel logoWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        logoWrap.setOpaque(false);
        logoWrap.add(StudioTheme.createLogoBadge(true, "Capture Your Moment"));
        navbar.add(logoWrap, BorderLayout.WEST);

        JPanel navCenter = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        navCenter.setOpaque(false);

        navBeranda = new NavTabButton("Beranda");
        navBeranda.setActive(true);
        navBeranda.addActionListener(e -> showBeranda());

        navPaket = new NavTabButton("Paket");
        navPaket.addActionListener(e -> showPaketSection());

        navGaleri = new NavTabButton("Galeri");
        navGaleri.addActionListener(e -> showGaleri());

        navCekBooking = new NavTabButton("Cek Booking");
        navCekBooking.addActionListener(e -> showCekBooking());

        navCenter.add(navBeranda);
        navCenter.add(navPaket);
        navCenter.add(navGaleri);
        navCenter.add(navCekBooking);
        navbar.add(navCenter, BorderLayout.CENTER);

        JPanel navRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        navRight.setOpaque(false);
        btnAdmin = new RoundedButton(
                "Admin",
                StudioTheme.COLOR_CHARCOAL_SOFT,
                StudioTheme.COLOR_TEXT_ON_DARK,
                StudioTheme.COLOR_CHARCOAL_BORDER
        );
        btnAdmin.setHoverBackground(StudioTheme.COLOR_DUSTY_PINK);
        btnAdmin.setHoverForeground(StudioTheme.COLOR_CHARCOAL);
        btnAdmin.setFont(StudioTheme.fontBodyBold(13));
        btnAdmin.setPreferredSize(new Dimension(94, 36));
        btnAdmin.addActionListener(e -> bukaLoginAdmin());
        navRight.add(btnAdmin);
        navbar.add(navRight, BorderLayout.EAST);

        root.add(navbar, BorderLayout.NORTH);

        // === CONTAINER CARDLAYOUT (BERANDA, GALERI, CEK_BOOKING) ===
        cardLayout = new CardLayout();
        cardContainer = new JPanel(cardLayout);
        cardContainer.setBackground(StudioTheme.COLOR_CREAM);

        berandaPage = new PaketFotoPage(
                this,
                paketDao != null ? paketDao : new PaketFotoImple(),
                this::openBookingForPaket
        );
        galeriPage = new GaleriPage(
                this,
                galeriDao != null ? galeriDao : new GaleriImple(),
                this::showBeranda
        );
        cekBookingPage = new CekBookingPage(
                this,
                new BookingImple(),
                new PembayaranImple(),
                new RefundImple(),
                this::showBeranda,
                this::openPembayaranFromCekBooking
        );

        cardContainer.add(berandaPage, CARD_BERANDA);
        cardContainer.add(galeriPage, CARD_GALERI);
        cardContainer.add(cekBookingPage, CARD_CEK_BOOKING);
        root.add(cardContainer, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyNavbarPadding();
            }
        });

        cardLayout.show(cardContainer, CARD_BERANDA);
        applyNavbarPadding();
    }

    /**
     * Menampilkan kartu Beranda, menandai menu Beranda aktif, dan menggulirkan ke posisi paling atas.
     */
    public void showBeranda() {
        currentCard = CARD_BERANDA;
        setTitle("FotoStudio — Beranda");
        setActiveNav(navBeranda);
        cardLayout.show(cardContainer, CARD_BERANDA);
        berandaPage.scrollToTop();
    }

    /**
     * Menampilkan kartu Beranda, menandai menu Paket aktif, lalu menggulirkan tepat ke bagian Paket Foto.
     */
    public void showPaketSection() {
        currentCard = CARD_BERANDA;
        setTitle("FotoStudio — Paket Foto");
        setActiveNav(navPaket);
        cardLayout.show(cardContainer, CARD_BERANDA);
        SwingUtilities.invokeLater(berandaPage::scrollToPaketSection);
    }

    /**
     * Menampilkan kartu Galeri, menggulirkan ke paling atas, dan memuat ulang data terbaru secara asinkron.
     */
    public void showGaleri() {
        currentCard = CARD_GALERI;
        setTitle("FotoStudio — Galeri Foto");
        setActiveNav(navGaleri);
        cardLayout.show(cardContainer, CARD_GALERI);
        galeriPage.scrollToTop();
        galeriPage.loadGalleryData();
    }

    /**
     * Menampilkan kartu Cek Booking, membersihkan input/hasil pencarian sebelumnya,
     * dan menggulirkan halaman ke posisi paling atas.
     */
    public void showCekBooking() {
        currentCard = CARD_CEK_BOOKING;
        setTitle("FotoStudio — Cek Status Booking");
        setActiveNav(navCekBooking);
        cekBookingPage.resetState();
        cardLayout.show(cardContainer, CARD_CEK_BOOKING);
        cekBookingPage.scrollToTop();
    }

    /**
     * Memuat ulang daftar paket foto aktif pada kartu Beranda.
     */
    public void refreshActivePackages() {
        berandaPage.loadActivePackages();
    }

    /**
     * Membuka halaman {@link BookingPage} sebagai JFrame lama sembari menyembunyikan
     * {@code MainFrame} tanpa men-dispose agar instance {@code MainFrame} tetap utuh.
     */
    public void openBookingForPaket(PaketFoto paket) {
        if (bookingNavigator != null) {
            bookingNavigator.accept(paket);
            return;
        }
        BookingPage bookingPage = new BookingPage(paket, this);
        setVisible(false);
        bookingPage.setVisible(true);
    }

    /**
     * Membuka halaman {@link PembayaranPage} dari panel Cek Booking sambil menjaga
     * {@code MainFrame} tetap utuh pada kartu {@code CEK_BOOKING}.
     */
    public void openPembayaranFromCekBooking(Booking booking) {
        if (booking == null) {
            return;
        }
        currentCard = CARD_CEK_BOOKING;
        PembayaranPage page = new PembayaranPage(booking, this);
        setVisible(false);
        page.setVisible(true);
    }

    public PaketFotoPage getBerandaPage() {
        return berandaPage;
    }

    public GaleriPage getGaleriPage() {
        return galeriPage;
    }

    public CekBookingPage getCekBookingPage() {
        return cekBookingPage;
    }

    public String getCurrentCard() {
        return currentCard;
    }

    private void bukaLoginAdmin() {
        LoginAdmin login = new LoginAdmin(this);
        setVisible(false);
        login.setVisible(true);
    }

    private void setActiveNav(NavTabButton selected) {
        navBeranda.setActive(selected == navBeranda);
        navPaket.setActive(selected == navPaket);
        navGaleri.setActive(selected == navGaleri);
        navCekBooking.setActive(selected == navCekBooking);
    }

    private void applyNavbarPadding() {
        int w = getWidth() > 0 ? getWidth() : 1280;
        boolean wide = w >= StudioTheme.BREAKPOINT_LARGE;
        if (wide != lastWideNavbar) {
            lastWideNavbar = wide;
            int sidePad = wide ? 28 : 20;
            navbar.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                    new EmptyBorder(12, sidePad, 12, sidePad)
            ));
            navbar.revalidate();
        }
    }

    /**
     * Tombol menu navbar bergaya minimalis dengan garis indikator bawah Dusty Rose saat aktif.
     */
    private static final class NavTabButton extends JButton {

        private boolean active = false;
        private boolean hovered = false;

        NavTabButton(String text) {
            super(text);
            setFont(StudioTheme.fontBodyBold(13));
            setForeground(StudioTheme.COLOR_TEXT_ON_DARK);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 14, 10, 14));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? StudioTheme.COLOR_DUSTY_PINK : StudioTheme.COLOR_TEXT_ON_DARK);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                if (hovered && !active) {
                    g2.setColor(StudioTheme.COLOR_CHARCOAL_SOFT);
                    g2.fillRoundRect(2, 2, w - 4, h - 4, 8, 8);
                }
                if (active) {
                    g2.setColor(StudioTheme.COLOR_DUSTY_PINK);
                    g2.fillRoundRect(12, h - 4, Math.max(12, w - 24), 3, 3, 3);
                    setForeground(StudioTheme.COLOR_DUSTY_PINK);
                } else {
                    setForeground(hovered ? StudioTheme.COLOR_WHITE : StudioTheme.COLOR_TEXT_MUTED_ON_DARK);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
