package fotostudio.halaman;

import Entity.PaketFoto;
import Imple.PaketFotoImple;
import Interface.PaketFotoInterface;
import Koneksi.Koneksi;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.ImagePanel;
import fotostudio.komponen.CardPaket.RoundedButton;
import fotostudio.komponen.ImageCacheUtil;
import fotostudio.komponen.StudioTheme;
import java.awt.BasicStroke;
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
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.lang.ref.WeakReference;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultCaret;
import javax.swing.text.JTextComponent;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.text.View;

/**
 * Panel Beranda FotoStudio (kartu {@code BERANDA} di {@link MainFrame}) bergaya <b>Modern Elegant</b>:
 * Hero dua sisi, Katalog Paket Foto dinamis dari database, Panduan Cara Booking 4 langkah,
 * dan Footer Studio.
 *
 * <p>Menggunakan komponen sistem desain Tahap A ({@link StudioTheme}, {@link ImageCacheUtil},
 * {@link CardPaket}) serta menjaga seluruh constructor publik dan callback navigasi lama.</p>
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Panel ini ditulis secara programatik
 * (belum memiliki file {@code .form} resmi dari NetBeans Form Editor).</p>
 */
public class PaketFotoPage extends JPanel {

    private static final String HERO_IMAGE_PATH = "assets/hero.jpg";
    private static final int HERO_DECODE_WIDTH = 960;
    private static final int HERO_DECODE_HEIGHT = 600;
    private static final String TEXT_UNAVAILABLE = "Belum tersedia";

    private final JFrame hostFrame;
    private final PaketFotoInterface paketDao;
    private final Consumer<PaketFoto> bookingNavigator;

    private final ScrollableContentPanel contentPanel;
    private final JScrollPane scrollPane;

    // Section Hero
    private final JPanel heroSectionWrap;
    private final JPanel heroCard;
    private final JTextPane txtHeroHeadline;
    private final JTextArea txtHeroDesc;
    private final HeroPhotoPanel heroPhotoPanel;

    // Section Paket Foto
    private final JPanel paketSectionWrap;
    private final JPanel gridContainer;

    // Section Cara Booking
    private final JPanel caraBookingWrap;
    private final JPanel stepsGridPanel;

    // Section Footer
    private final JPanel footerPanel;
    private final JPanel footerGridPanel;
    private final JLabel lblFooterBrand;
    private final JTextArea txtFooterAlamat;
    private final JTextArea txtFooterWhatsapp;
    private final JTextArea txtFooterJam;

    private List<PaketFoto> currentPackages = new ArrayList<>();
    private final List<CardPaket> cachedCards = new ArrayList<>();
    private int lastColumnCount = -1;
    private boolean lastWideLayout = true;
    private boolean keepTopOnInitialLoad = true;
    private boolean packagesBusy = false;
    private boolean pendingPackagesReload = false;

    public PaketFotoPage() {
        this(null, new PaketFotoImple(), null);
    }

    /**
     * Konstruktor dengan opsi injeksi DAO dan callback navigasi ke halaman booking.
     */
    public PaketFotoPage(PaketFotoInterface paketDao, Consumer<PaketFoto> bookingNavigator) {
        this(null, paketDao, bookingNavigator);
    }

    /**
     * Konstruktor utama untuk menyematkan panel Beranda ke dalam {@link MainFrame}.
     */
    public PaketFotoPage(JFrame hostFrame, PaketFotoInterface paketDao, Consumer<PaketFoto> bookingNavigator) {
        this.hostFrame = hostFrame;
        this.paketDao = paketDao != null ? paketDao : new PaketFotoImple();
        this.bookingNavigator = bookingNavigator;

        setLayout(new BorderLayout());
        setBackground(StudioTheme.COLOR_CREAM);

        // === AREA KONTEN BERANDA SCROLLABLE ===
        contentPanel = new ScrollableContentPanel();
        contentPanel.setLayout(new GridBagLayout());
        contentPanel.setBackground(StudioTheme.COLOR_CREAM);

        // === B. HERO SECTION (DUA SISI) ===
        heroSectionWrap = new JPanel(new BorderLayout());
        heroSectionWrap.setOpaque(false);
        heroSectionWrap.setBorder(new EmptyBorder(24, 32, 16, 32));

        heroCard = StudioTheme.createCardPanel(new GridBagLayout(), new Insets(26, 30, 26, 30));

        JPanel heroLeft = new JPanel();
        heroLeft.setOpaque(false);
        heroLeft.setLayout(new BoxLayout(heroLeft, BoxLayout.Y_AXIS));

        JLabel lblHeroEyebrow = new JLabel("STUDIO FOTOGRAFI MODERN");
        lblHeroEyebrow.setFont(StudioTheme.fontBodyBold(11));
        lblHeroEyebrow.setForeground(StudioTheme.COLOR_DUSTY_PINK_DARK);
        lblHeroEyebrow.setAlignmentX(LEFT_ALIGNMENT);

        txtHeroHeadline = createHeroHeadlinePane(32);
        txtHeroDesc = createWrappedArea(
                "Abadikan momen berharga Anda dengan sesi foto terstruktur, pilihan konsep estetik, "
                        + "dan jadwal studio yang mudah dipesan kapan saja.",
                StudioTheme.fontBody(14),
                StudioTheme.COLOR_TEXT_MUTED
        );

        JPanel heroCtaRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        heroCtaRow.setOpaque(false);
        heroCtaRow.setAlignmentX(LEFT_ALIGNMENT);

        RoundedButton btnPesanSekarang = StudioTheme.createAccentButton("Pesan Sekarang");
        btnPesanSekarang.setPreferredSize(new Dimension(176, 42));
        btnPesanSekarang.setFont(StudioTheme.fontBodyBold(14));
        btnPesanSekarang.addActionListener(e -> handleHeroBookingClick());
        heroCtaRow.add(btnPesanSekarang);

        heroLeft.add(lblHeroEyebrow);
        heroLeft.add(Box.createVerticalStrut(8));
        heroLeft.add(txtHeroHeadline);
        heroLeft.add(Box.createVerticalStrut(10));
        heroLeft.add(txtHeroDesc);
        heroLeft.add(Box.createVerticalStrut(18));
        heroLeft.add(heroCtaRow);

        heroPhotoPanel = new HeroPhotoPanel();
        heroPhotoPanel.setPreferredSize(new Dimension(440, 270));
        heroPhotoPanel.setMinimumSize(new Dimension(300, 220));
        heroPhotoPanel.loadHeroImage(HERO_IMAGE_PATH);

        GridBagConstraints hGbc = new GridBagConstraints();
        hGbc.gridy = 0;
        hGbc.fill = GridBagConstraints.BOTH;
        hGbc.anchor = GridBagConstraints.CENTER;

        hGbc.gridx = 0;
        hGbc.weightx = 0.54;
        hGbc.weighty = 1.0;
        hGbc.insets = new Insets(0, 0, 0, 26);
        heroCard.add(heroLeft, hGbc);

        hGbc.gridx = 1;
        hGbc.weightx = 0.46;
        hGbc.insets = new Insets(0, 0, 0, 0);
        heroCard.add(heroPhotoPanel, hGbc);

        heroSectionWrap.add(heroCard, BorderLayout.CENTER);

        // === C. SECTION PAKET FOTO ===
        paketSectionWrap = new JPanel(new BorderLayout(0, 14));
        paketSectionWrap.setOpaque(false);
        paketSectionWrap.setBorder(new EmptyBorder(12, 32, 20, 32));

        JPanel paketHeader = new JPanel(new BorderLayout(0, 4));
        paketHeader.setOpaque(false);
        paketHeader.add(StudioTheme.createSectionTitle("Pilihan Paket Foto"), BorderLayout.NORTH);
        JTextArea txtPaketSub = createWrappedArea(
                "Pilih paket foto aktif sesuai durasi dan kapasitas sesi yang Anda butuhkan.",
                StudioTheme.fontBody(13),
                StudioTheme.COLOR_TEXT_MUTED
        );
        paketHeader.add(txtPaketSub, BorderLayout.CENTER);
        paketSectionWrap.add(paketHeader, BorderLayout.NORTH);

        gridContainer = new JPanel(new GridBagLayout());
        gridContainer.setOpaque(false);
        paketSectionWrap.add(gridContainer, BorderLayout.CENTER);

        // === D. SECTION CARA BOOKING (4 LANGKAH) ===
        caraBookingWrap = new JPanel(new BorderLayout(0, 14));
        caraBookingWrap.setOpaque(false);
        caraBookingWrap.setBorder(new EmptyBorder(12, 32, 30, 32));

        JPanel caraHeader = new JPanel(new BorderLayout(0, 4));
        caraHeader.setOpaque(false);
        caraHeader.add(StudioTheme.createSectionTitle("Cara Booking"), BorderLayout.NORTH);
        JTextArea txtCaraSub = createWrappedArea(
                "Empat langkah mudah untuk memesan jadwal pemotretan di FotoStudio.",
                StudioTheme.fontBody(13),
                StudioTheme.COLOR_TEXT_MUTED
        );
        caraHeader.add(txtCaraSub, BorderLayout.CENTER);
        caraBookingWrap.add(caraHeader, BorderLayout.NORTH);

        stepsGridPanel = new JPanel(new GridLayout(1, 4, 16, 16));
        stepsGridPanel.setOpaque(false);
        stepsGridPanel.add(createStepCard(
                "01",
                StepVectorIcon.Kind.PACKAGE,
                "Pilih Paket",
                "Pelanggan memilih paket fotografi yang diinginkan."
        ));
        stepsGridPanel.add(createStepCard(
                "02",
                StepVectorIcon.Kind.CALENDAR,
                "Pilih Jadwal",
                "Pelanggan menentukan tanggal dan waktu sesi yang tersedia."
        ));
        stepsGridPanel.add(createStepCard(
                "03",
                StepVectorIcon.Kind.UPLOAD,
                "Bayar dan Upload Bukti",
                "Pelanggan melakukan pembayaran sesuai ketentuan dan mengunggah bukti pembayaran."
        ));
        stepsGridPanel.add(createStepCard(
                "04",
                StepVectorIcon.Kind.CHECK,
                "Tunggu Konfirmasi",
                "Pelanggan menunggu verifikasi dan konfirmasi dari admin."
        ));
        caraBookingWrap.add(stepsGridPanel, BorderLayout.CENTER);

        // === E. FOOTER CHARCOAL (DATA DARI TABEL PENGATURAN) ===
        footerPanel = new JPanel(new BorderLayout(0, 16));
        footerPanel.setBackground(StudioTheme.COLOR_CHARCOAL);
        footerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                new EmptyBorder(24, 32, 22, 32)
        ));

        footerGridPanel = new JPanel(new GridLayout(1, 4, 20, 14));
        footerGridPanel.setOpaque(false);

        // Kolom 1: Identitas Studio
        JPanel colBrand = new JPanel();
        colBrand.setOpaque(false);
        colBrand.setLayout(new BoxLayout(colBrand, BoxLayout.Y_AXIS));

        lblFooterBrand = new JLabel("FotoStudio");
        lblFooterBrand.setFont(StudioTheme.fontDisplay(20));
        lblFooterBrand.setForeground(StudioTheme.COLOR_TEXT_ON_DARK);
        lblFooterBrand.setAlignmentX(LEFT_ALIGNMENT);

        JTextArea txtBrandSub = createWrappedArea(
                "Studio fotografi modern untuk momen spesial Anda.",
                StudioTheme.fontSmall(12),
                StudioTheme.COLOR_TEXT_MUTED_ON_DARK,
                160
        );
        colBrand.add(lblFooterBrand);
        colBrand.add(Box.createVerticalStrut(6));
        colBrand.add(txtBrandSub);

        // Kolom 2: Alamat Studio
        txtFooterAlamat = createFooterValueArea(TEXT_UNAVAILABLE);
        JPanel colAlamat = createFooterInfoColumn("ALAMAT STUDIO", txtFooterAlamat);

        // Kolom 3: Nomor WhatsApp
        txtFooterWhatsapp = createFooterValueArea(TEXT_UNAVAILABLE);
        JPanel colWhatsapp = createFooterInfoColumn("WHATSAPP", txtFooterWhatsapp);

        // Kolom 4: Jam Operasional (WITA)
        txtFooterJam = createFooterValueArea(TEXT_UNAVAILABLE);
        JPanel colJam = createFooterInfoColumn("JAM OPERASIONAL", txtFooterJam);

        footerGridPanel.add(colBrand);
        footerGridPanel.add(colAlamat);
        footerGridPanel.add(colWhatsapp);
        footerGridPanel.add(colJam);
        footerPanel.add(footerGridPanel, BorderLayout.CENTER);

        // Susun seluruh seksi ke contentPanel agar scroll vertikal mulus & footer full-bleed
        GridBagConstraints pageGbc = new GridBagConstraints();
        pageGbc.gridx = 0;
        pageGbc.weightx = 1.0;
        pageGbc.fill = GridBagConstraints.HORIZONTAL;
        pageGbc.anchor = GridBagConstraints.NORTH;

        pageGbc.gridy = 0;
        pageGbc.weighty = 0;
        contentPanel.add(heroSectionWrap, pageGbc);

        pageGbc.gridy = 1;
        contentPanel.add(paketSectionWrap, pageGbc);

        pageGbc.gridy = 2;
        contentPanel.add(caraBookingWrap, pageGbc);

        JPanel verticalSpacer = new JPanel();
        verticalSpacer.setOpaque(false);
        pageGbc.gridy = 3;
        pageGbc.weighty = 1.0;
        pageGbc.fill = GridBagConstraints.BOTH;
        contentPanel.add(verticalSpacer, pageGbc);

        pageGbc.gridy = 4;
        pageGbc.weighty = 0;
        pageGbc.fill = GridBagConstraints.HORIZONTAL;
        pageGbc.anchor = GridBagConstraints.SOUTH;
        contentPanel.add(footerPanel, pageGbc);

        scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(StudioTheme.COLOR_CREAM);
        scrollPane.getVerticalScrollBar().setUnitIncrement(18);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.addMouseWheelListener(e -> keepTopOnInitialLoad = false);
        scrollPane.getVerticalScrollBar().addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                keepTopOnInitialLoad = false;
            }
        });
        add(scrollPane, BorderLayout.CENTER);

        // Listener responsif (900x600, 1000x700, 1280x800, maximized)
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout();
            }
        });
        scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout();
                int cols = computeColumnCount();
                if (cols != lastColumnCount) {
                    relayoutPackageGrid();
                }
                scheduleInitialTopResetIfNeeded();
            }
        });

        applyResponsiveLayout();
        loadActivePackages();
        loadStudioFooterInfo();
        scrollToTop();
    }

    /**
     * Mengambil hanya paket foto berstatus aktif dari database melalui {@link PaketFotoImple}.
     */
    public final void loadActivePackages() {
        if (packagesBusy) {
            pendingPackagesReload = true;
            return;
        }
        packagesBusy = true;
        SwingWorker<List<PaketFoto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<PaketFoto> doInBackground() throws SQLException {
                return paketDao.findActive();
            }

            @Override
            protected void done() {
                packagesBusy = false;
                try {
                    currentPackages = get();
                    if (currentPackages == null) {
                        currentPackages = new ArrayList<>();
                    }
                    rebuildCardsAndRender();
                } catch (Exception ex) {
                    currentPackages = new ArrayList<>();
                    cachedCards.clear();
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    renderMessageState(
                            "Gagal Memuat Paket Foto",
                            "Tidak dapat mengambil data dari database. Pastikan MySQL aktif dan tabel paket_foto tersedia.\nDetail: "
                                    + cause.getMessage()
                    );
                }
                scheduleInitialTopResetIfNeeded();
                if (pendingPackagesReload) {
                    pendingPackagesReload = false;
                    loadActivePackages();
                }
            }
        };
        worker.execute();
    }

    private void loadStudioFooterInfo() {
        SwingWorker<Map<String, String>, Void> worker = new SwingWorker<>() {
            @Override
            protected Map<String, String> doInBackground() {
                Map<String, String> map = new HashMap<>();
                String sql = "SELECT kunci, nilai FROM pengaturan "
                        + "WHERE kunci IN ('studio_nama', 'studio_alamat', 'studio_telepon', 'jam_buka', 'jam_tutup')";
                try (Connection conn = Koneksi.getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String key = rs.getString("kunci");
                        String val = rs.getString("nilai");
                        if (key != null && val != null && !val.isBlank()) {
                            map.put(key.trim(), val.trim());
                        }
                    }
                } catch (SQLException ignored) {
                    // Biarkan map kosong agar footer tetap aman tanpa mengarang nilai fiktif
                }
                return map;
            }

            @Override
            protected void done() {
                try {
                    Map<String, String> cfg = get();
                    String nama = cfg.get("studio_nama");
                    if (nama != null && !nama.isBlank()) {
                        lblFooterBrand.setText(nama);
                    }
                    txtFooterAlamat.setText(valueOrUnavailable(cfg.get("studio_alamat")));
                    txtFooterWhatsapp.setText(valueOrUnavailable(cfg.get("studio_telepon")));

                    String jamBuka = cfg.get("jam_buka");
                    String jamTutup = cfg.get("jam_tutup");
                    if (jamBuka != null && !jamBuka.isBlank() && jamTutup != null && !jamTutup.isBlank()) {
                        txtFooterJam.setText(jamBuka + " - " + jamTutup + " WITA");
                    } else {
                        txtFooterJam.setText(TEXT_UNAVAILABLE);
                    }
                    footerPanel.revalidate();
                    footerPanel.repaint();
                    scheduleInitialTopResetIfNeeded();
                } catch (Exception ignored) {
                    // Tetap tampilkan TEXT_UNAVAILABLE tanpa memicu error UI
                }
            }
        };
        worker.execute();
    }

    private String valueOrUnavailable(String value) {
        return (value != null && !value.isBlank()) ? value : TEXT_UNAVAILABLE;
    }

    private void applyResponsiveLayout() {
        int w = getEffectiveWidth();
        boolean wide = w >= StudioTheme.BREAKPOINT_LARGE;

        if (wide != lastWideLayout) {
            lastWideLayout = wide;

            int sidePad = wide ? 32 : 22;
            heroSectionWrap.setBorder(new EmptyBorder(wide ? 24 : 18, sidePad, 14, sidePad));
            paketSectionWrap.setBorder(new EmptyBorder(12, sidePad, 18, sidePad));
            caraBookingWrap.setBorder(new EmptyBorder(12, sidePad, 26, sidePad));
            footerPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                    new EmptyBorder(22, sidePad, 20, sidePad)
            ));

            heroCard.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(StudioTheme.COLOR_BORDER, 1, true),
                    wide ? new EmptyBorder(26, 30, 26, 30) : new EmptyBorder(20, 22, 20, 22)
            ));
            updateHeroHeadlineStyle(wide ? 32 : 25);
            txtHeroDesc.setFont(StudioTheme.fontBody(wide ? 14 : 13));
            heroPhotoPanel.setPreferredSize(wide ? new Dimension(440, 270) : new Dimension(340, 225));

            stepsGridPanel.setLayout(wide ? new GridLayout(1, 4, 16, 16) : new GridLayout(2, 2, 14, 14));
            footerGridPanel.setLayout(wide ? new GridLayout(1, 4, 20, 14) : new GridLayout(2, 2, 20, 16));

            heroCard.revalidate();
            stepsGridPanel.revalidate();
            footerGridPanel.revalidate();
            contentPanel.revalidate();
            repaint();
        }
    }

    private int getEffectiveWidth() {
        int viewportW = scrollPane != null ? scrollPane.getViewport().getWidth() : 0;
        if (viewportW > 0) {
            return viewportW;
        }
        return getWidth() > 0 ? getWidth() : 1280;
    }

    private int computeColumnCount() {
        return getEffectiveWidth() >= StudioTheme.BREAKPOINT_LARGE ? 3 : 2;
    }

    private void rebuildCardsAndRender() {
        cachedCards.clear();
        for (PaketFoto paket : currentPackages) {
            cachedCards.add(new CardPaket(paket, this::showDetailDialog, this::navigateToBooking));
        }
        relayoutPackageGrid();
    }

    private void relayoutPackageGrid() {
        gridContainer.removeAll();
        if (cachedCards.isEmpty()) {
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

        for (int i = 0; i < cachedCards.size(); i++) {
            CardPaket card = cachedCards.get(i);
            int col = i % cols;
            int row = i / cols;
            gbc.gridx = col;
            gbc.gridy = row;
            gbc.insets = new Insets(
                    row == 0 ? 0 : 12,
                    col == 0 ? 0 : 10,
                    12,
                    col == cols - 1 ? 0 : 10
            );
            gridContainer.add(card, gbc);
        }

        int remainder = cachedCards.size() % cols;
        if (remainder != 0) {
            int lastRow = cachedCards.size() / cols;
            for (int c = remainder; c < cols; c++) {
                JPanel spacer = new JPanel();
                spacer.setOpaque(false);
                gbc.gridx = c;
                gbc.gridy = lastRow;
                gbc.insets = new Insets(lastRow == 0 ? 0 : 12, 10, 12, c == cols - 1 ? 0 : 10);
                gridContainer.add(spacer, gbc);
            }
        }

        gridContainer.revalidate();
        gridContainer.repaint();
    }

    private void renderMessageState(String heading, String message) {
        gridContainer.removeAll();
        JPanel box = StudioTheme.createCardPanel(null, new Insets(30, 24, 30, 24));
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JTextPane lblHeading = createCenteredWrappedPane(
                heading,
                StudioTheme.fontHeading(20),
                StudioTheme.COLOR_TEXT_DARK
        );
        lblHeading.setAlignmentX(CENTER_ALIGNMENT);

        JTextPane lblMsg = createCenteredWrappedPane(
                message,
                StudioTheme.fontBody(13),
                StudioTheme.COLOR_TEXT_MUTED
        );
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

    private void handleHeroBookingClick() {
        if (currentPackages == null || currentPackages.isEmpty()) {
            JFrame owner = resolveHostFrame();
            JOptionPane.showMessageDialog(
                    owner != null ? owner : this,
                    "Belum ada paket foto aktif yang tersedia untuk dipesan saat ini.",
                    "Informasi Booking",
                    JOptionPane.WARNING_MESSAGE
            );
            scrollToPaketSection();
            return;
        }
        if (currentPackages.size() == 1) {
            navigateToBooking(currentPackages.get(0));
            return;
        }
        showQuickBookChooserDialog();
    }

    /**
     * Dialog pilihan cepat saat tombol "Pesan Sekarang" di hero ditekan agar validasi
     * wajib memilih paket pada {@link BookingPage} tetap terpenuhi.
     */
    private void showQuickBookChooserDialog() {
        JFrame owner = resolveHostFrame();
        JDialog dialog = new JDialog(owner, "Pilih Paket Foto untuk Booking", true);
        dialog.setSize(560, 440);
        dialog.setMinimumSize(new Dimension(440, 340));
        dialog.setLocationRelativeTo(owner != null ? owner : this);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(StudioTheme.COLOR_CREAM);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.add(StudioTheme.createSectionTitle("Pilih Paket Pemotretan"), BorderLayout.NORTH);
        header.add(createWrappedArea(
                "Pilih salah satu paket aktif di bawah ini untuk melanjutkan ke formulir booking.",
                StudioTheme.fontBody(13),
                StudioTheme.COLOR_TEXT_MUTED
        ), BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        JPanel listPanel = new JPanel();
        listPanel.setOpaque(false);
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));

        for (int i = 0; i < currentPackages.size(); i++) {
            PaketFoto paket = currentPackages.get(i);
            JPanel row = StudioTheme.createCardPanel(new BorderLayout(14, 4), new Insets(14, 16, 14, 16));
            row.setAlignmentX(LEFT_ALIGNMENT);

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

            JLabel lblNama = new JLabel(paket.getNamaPaket());
            lblNama.setFont(StudioTheme.fontHeading(17));
            lblNama.setForeground(StudioTheme.COLOR_TEXT_DARK);
            lblNama.setAlignmentX(LEFT_ALIGNMENT);

            JLabel lblHarga = new JLabel(CardPaket.formatRupiah(paket.getHarga()));
            lblHarga.setFont(StudioTheme.fontBodyBold(14));
            lblHarga.setForeground(StudioTheme.COLOR_DUSTY_PINK_DARK);
            lblHarga.setAlignmentX(LEFT_ALIGNMENT);

            JLabel lblMeta = new JLabel(paket.getDurasiMenit() + " menit  •  Maks. " + paket.getMaksOrang() + " orang");
            lblMeta.setFont(StudioTheme.fontSmall(12));
            lblMeta.setForeground(StudioTheme.COLOR_TEXT_MUTED);
            lblMeta.setAlignmentX(LEFT_ALIGNMENT);

            info.add(lblNama);
            info.add(Box.createVerticalStrut(2));
            info.add(lblHarga);
            info.add(Box.createVerticalStrut(3));
            info.add(lblMeta);

            RoundedButton btnPilih = StudioTheme.createAccentButton("Pilih & Booking");
            btnPilih.setPreferredSize(new Dimension(142, 36));
            btnPilih.addActionListener(e -> {
                dialog.dispose();
                navigateToBooking(paket);
            });

            JPanel btnWrap = new JPanel(new GridBagLayout());
            btnWrap.setOpaque(false);
            btnWrap.add(btnPilih);

            row.add(info, BorderLayout.CENTER);
            row.add(btnWrap, BorderLayout.EAST);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            listPanel.add(row);
            if (i < currentPackages.size() - 1) {
                listPanel.add(Box.createVerticalStrut(10));
            }
        }

        JScrollPane listScroll = new JScrollPane(listPanel);
        listScroll.setBorder(null);
        listScroll.getViewport().setBackground(StudioTheme.COLOR_CREAM);
        listScroll.getVerticalScrollBar().setUnitIncrement(14);
        listScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(listScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        RoundedButton btnTutup = StudioTheme.createSecondaryButton("Tutup");
        btnTutup.addActionListener(e -> dialog.dispose());
        footer.add(btnTutup);
        root.add(footer, BorderLayout.SOUTH);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    /**
     * Menampilkan dialog detail lengkap paket foto.
     */
    private void showDetailDialog(PaketFoto paket) {
        if (paket == null) {
            return;
        }
        JFrame owner = resolveHostFrame();
        JDialog dialog = new JDialog(owner, "Detail Paket — " + paket.getNamaPaket(), true);
        dialog.setSize(620, 640);
        dialog.setMinimumSize(new Dimension(460, 480));
        dialog.setLocationRelativeTo(owner != null ? owner : this);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(StudioTheme.COLOR_CREAM);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        ImagePanel imgPanel = new ImagePanel(paket.getNamaPaket());
        imgPanel.setPreferredSize(new Dimension(540, 235));
        ImageCacheUtil.loadIntoImagePanel(paket.getGambarPath(), 720, 360, imgPanel);
        root.add(imgPanel, BorderLayout.NORTH);

        JPanel body = StudioTheme.createCardPanel(null, new Insets(18, 20, 18, 20));
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JTextArea lblNama = createWrappedArea(paket.getNamaPaket(), StudioTheme.fontHeading(24), StudioTheme.COLOR_TEXT_DARK);
        JLabel lblHarga = new JLabel(CardPaket.formatRupiah(paket.getHarga()));
        lblHarga.setFont(StudioTheme.fontBodyBold(19));
        lblHarga.setForeground(StudioTheme.COLOR_DUSTY_PINK_DARK);
        lblHarga.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblMeta = new JLabel("Durasi: " + paket.getDurasiMenit() + " menit   •   Kapasitas: Maks. "
                + paket.getMaksOrang() + " orang");
        lblMeta.setFont(StudioTheme.fontBody(13));
        lblMeta.setForeground(StudioTheme.COLOR_TEXT_MUTED);
        lblMeta.setAlignmentX(LEFT_ALIGNMENT);

        body.add(lblNama);
        body.add(Box.createVerticalStrut(4));
        body.add(lblHarga);
        body.add(Box.createVerticalStrut(8));
        body.add(lblMeta);

        if (paket.getDeskripsi() != null && !paket.getDeskripsi().isBlank()) {
            body.add(Box.createVerticalStrut(14));
            JLabel lblDeskTitle = new JLabel("Deskripsi Paket");
            lblDeskTitle.setFont(StudioTheme.fontBodyBold(13));
            lblDeskTitle.setForeground(StudioTheme.COLOR_TEXT_DARK);
            lblDeskTitle.setAlignmentX(LEFT_ALIGNMENT);

            JTextArea lblDesk = createWrappedArea(paket.getDeskripsi().trim(), StudioTheme.fontBody(13), StudioTheme.COLOR_TEXT_DARK);
            body.add(lblDeskTitle);
            body.add(Box.createVerticalStrut(4));
            body.add(lblDesk);
        }

        body.add(Box.createVerticalStrut(14));
        JLabel lblFasTitle = new JLabel("Fasilitas Termasuk");
        lblFasTitle.setFont(StudioTheme.fontBodyBold(13));
        lblFasTitle.setForeground(StudioTheme.COLOR_TEXT_DARK);
        lblFasTitle.setAlignmentX(LEFT_ALIGNMENT);
        body.add(lblFasTitle);
        body.add(Box.createVerticalStrut(6));

        for (String item : CardPaket.splitFasilitas(paket.getFasilitas())) {
            JTextArea lblItem = createWrappedArea("• " + item, StudioTheme.fontBody(13), StudioTheme.COLOR_TEXT_DARK);
            body.add(lblItem);
            body.add(Box.createVerticalStrut(4));
        }

        JScrollPane bodyScroll = new JScrollPane(body);
        bodyScroll.setBorder(null);
        bodyScroll.getVerticalScrollBar().setUnitIncrement(14);
        bodyScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(bodyScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);

        RoundedButton btnTutup = StudioTheme.createSecondaryButton("Tutup");
        btnTutup.addActionListener(e -> dialog.dispose());

        RoundedButton btnBooking = StudioTheme.createAccentButton("Lanjut ke Booking");
        btnBooking.setPreferredSize(new Dimension(172, 38));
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

    /** Menggulirkan tampilan Beranda ke posisi paling atas. */
    public void scrollToTop() {
        SwingUtilities.invokeLater(() -> {
            resetScrollToTopNow();
            SwingUtilities.invokeLater(this::resetScrollToTopNow);
        });
    }

    /** Menggulirkan tampilan Beranda menuju bagian Paket Foto. */
    public void scrollToPaketSection() {
        keepTopOnInitialLoad = false;
        SwingUtilities.invokeLater(() -> {
            keepTopOnInitialLoad = false;
            if (!contentPanel.isValid()) {
                contentPanel.validate();
            }
            int y = Math.max(0, paketSectionWrap.getY() - 6);
            int max = Math.max(0, contentPanel.getHeight() - scrollPane.getViewport().getHeight());
            scrollPane.getVerticalScrollBar().setValue(Math.min(y, max));
        });
    }

    private void scheduleInitialTopResetIfNeeded() {
        if (!keepTopOnInitialLoad) {
            return;
        }
        SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> {
            if (keepTopOnInitialLoad) {
                resetScrollToTopNow();
            }
        }));
    }

    private void resetScrollToTopNow() {
        scrollPane.getViewport().setViewPosition(new Point(0, 0));
        scrollPane.getVerticalScrollBar().setValue(0);
    }

    private JFrame resolveHostFrame() {
        if (hostFrame != null) {
            return hostFrame;
        }
        Window win = SwingUtilities.getWindowAncestor(this);
        return win instanceof JFrame jf ? jf : null;
    }

    /**
     * Navigasi menuju halaman form booking untuk paket yang dipilih pelanggan.
     */
    private void navigateToBooking(PaketFoto paket) {
        if (bookingNavigator != null) {
            bookingNavigator.accept(paket);
            return;
        }
        JFrame owner = resolveHostFrame();
        BookingPage bookingPage = new BookingPage(paket, owner);
        if (owner != null) {
            owner.setVisible(false);
        }
        bookingPage.setVisible(true);
    }

    private JPanel createStepCard(String stepNo, StepVectorIcon.Kind iconKind, String title, String description) {
        JPanel card = StudioTheme.createCardPanel(new BorderLayout(0, 12), new Insets(18, 18, 18, 18));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);

        JPanel iconBadge = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(StudioTheme.COLOR_DUSTY_PINK_SOFT);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        iconBadge.setOpaque(false);
        iconBadge.setPreferredSize(new Dimension(40, 40));
        iconBadge.add(new JLabel(new StepVectorIcon(iconKind, StudioTheme.COLOR_DUSTY_PINK_DARK)));

        JLabel lblNo = new JLabel(stepNo);
        lblNo.setFont(StudioTheme.fontDisplay(16));
        lblNo.setForeground(StudioTheme.COLOR_DUSTY_PINK_DARK);
        lblNo.setVerticalAlignment(SwingConstants.TOP);

        topRow.add(iconBadge, BorderLayout.WEST);
        topRow.add(lblNo, BorderLayout.EAST);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JTextArea txtStepTitle = createWrappedArea(title, StudioTheme.fontHeading(16), StudioTheme.COLOR_TEXT_DARK, 160);
        JTextArea txtStepDesc = createWrappedArea(description, StudioTheme.fontSmall(12), StudioTheme.COLOR_TEXT_MUTED, 160);

        body.add(txtStepTitle);
        body.add(Box.createVerticalStrut(6));
        body.add(txtStepDesc);

        card.add(topRow, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel createFooterInfoColumn(String label, JTextArea valueArea) {
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

        JLabel lbl = new JLabel(label);
        lbl.setFont(StudioTheme.fontBodyBold(11));
        lbl.setForeground(StudioTheme.COLOR_DUSTY_PINK);
        lbl.setAlignmentX(LEFT_ALIGNMENT);

        col.add(lbl);
        col.add(Box.createVerticalStrut(6));
        col.add(valueArea);
        return col;
    }

    private JTextArea createFooterValueArea(String initialText) {
        return createWrappedArea(initialText, StudioTheme.fontBody(13), StudioTheme.COLOR_TEXT_ON_DARK, 160);
    }

    private JTextPane createHeroHeadlinePane(int fontSize) {
        WrappedTextPane pane = new WrappedTextPane(260);
        pane.setAlignmentX(LEFT_ALIGNMENT);
        populateHeroHeadline(pane, fontSize);
        return pane;
    }

    private void updateHeroHeadlineStyle(int fontSize) {
        populateHeroHeadline(txtHeroHeadline, fontSize);
    }

    private void populateHeroHeadline(JTextPane pane, int fontSize) {
        StyledDocument doc = pane.getStyledDocument();
        try {
            doc.remove(0, doc.getLength());
            SimpleAttributeSet darkAttr = new SimpleAttributeSet();
            StyleConstants.setFontFamily(darkAttr, "Serif");
            StyleConstants.setBold(darkAttr, true);
            StyleConstants.setFontSize(darkAttr, fontSize);
            StyleConstants.setForeground(darkAttr, StudioTheme.COLOR_TEXT_DARK);

            SimpleAttributeSet roseAttr = new SimpleAttributeSet();
            StyleConstants.setFontFamily(roseAttr, "Serif");
            StyleConstants.setBold(roseAttr, true);
            StyleConstants.setFontSize(roseAttr, fontSize);
            StyleConstants.setForeground(roseAttr, StudioTheme.COLOR_DUSTY_PINK_DARK);

            doc.insertString(doc.getLength(), "Booking Studio Foto Lebih ", darkAttr);
            doc.insertString(doc.getLength(), "Mudah & Praktis", roseAttr);
        } catch (BadLocationException ignored) {
            pane.setText("Booking Studio Foto Lebih Mudah & Praktis");
        }
    }

    private JTextArea createWrappedArea(String text, Font font, Color color) {
        return createWrappedArea(text, font, color, 220);
    }

    private JTextArea createWrappedArea(String text, Font font, Color color, int defaultWrapWidth) {
        return new WrappedTextArea(text, font, color, defaultWrapWidth);
    }

    private JTextPane createCenteredWrappedPane(String text, Font font, Color color) {
        WrappedTextPane pane = new WrappedTextPane(320);
        pane.setText(text != null ? text : "");
        pane.setFont(font);
        pane.setForeground(color);
        StyledDocument doc = pane.getStyledDocument();
        SimpleAttributeSet center = new SimpleAttributeSet();
        StyleConstants.setAlignment(center, StyleConstants.ALIGN_CENTER);
        doc.setParagraphAttributes(0, doc.getLength(), center, false);
        return pane;
    }

    private static void disableCaretAutoScroll(JTextComponent comp) {
        if (comp != null && comp.getCaret() instanceof DefaultCaret caret) {
            caret.setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
        }
    }

    /**
     * JTextArea read-only yang menghitung tinggi wrap sesuai lebar kontainer aktual
     * tanpa menggelembungkan preferredWidth atau memicu scrollRectToVisible via DefaultCaret.
     */
    private static final class WrappedTextArea extends JTextArea {

        private final int defaultWrapWidth;
        private int lastMeasuredWidth = -1;
        private boolean measuring = false;
        private boolean revalidateScheduled = false;

        WrappedTextArea(String text, Font font, Color color, int defaultWrapWidth) {
            super(text != null ? text : "");
            this.defaultWrapWidth = Math.max(80, defaultWrapWidth);
            setFont(font);
            setForeground(color);
            setOpaque(false);
            setEditable(false);
            setFocusable(false);
            setLineWrap(true);
            setWrapStyleWord(true);
            setBorder(null);
            setAlignmentX(LEFT_ALIGNMENT);
            disableCaretAutoScroll(this);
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

    /**
     * JTextPane read-only dengan lebar aman dan tinggi wrap dinamis tanpa auto-scroll caret.
     */
    private static final class WrappedTextPane extends JTextPane {

        private final int defaultWrapWidth;
        private int lastMeasuredWidth = -1;
        private boolean measuring = false;
        private boolean revalidateScheduled = false;

        WrappedTextPane(int defaultWrapWidth) {
            this.defaultWrapWidth = Math.max(80, defaultWrapWidth);
            putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
            setOpaque(false);
            setEditable(false);
            setFocusable(false);
            setBorder(null);
            disableCaretAutoScroll(this);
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
            int minLineH = fm != null ? fm.getHeight() : 20;
            int prefH;

            measuring = true;
            try {
                View rootView = getUI().getRootView(this);
                rootView.setSize(innerW, Float.MAX_VALUE);
                prefH = (int) Math.ceil(rootView.getPreferredSpan(View.Y_AXIS)) + ins.top + ins.bottom + 4;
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

    /**
     * Panel foto Hero dengan sudut membulat, proporsi crop cover (tanpa distorsi),
     * pemuatan asinkron melalui {@link ImageCacheUtil}, serta placeholder informatif.
     */
    private static final class HeroPhotoPanel extends JPanel {

        private enum State {
            LOADING, LOADED, MISSING
        }

        private BufferedImage image;
        private State state = State.LOADING;
        private final AtomicBoolean disposedFlag = new AtomicBoolean(false);

        HeroPhotoPanel() {
            setOpaque(false);
        }

        void loadHeroImage(String relativePath) {
            state = State.LOADING;
            image = null;
            repaint();
            WeakReference<HeroPhotoPanel> ref = new WeakReference<>(this);
            ImageCacheUtil.loadAsync(
                    relativePath,
                    HERO_DECODE_WIDTH,
                    HERO_DECODE_HEIGHT,
                    () -> {
                        HeroPhotoPanel panel = ref.get();
                        return panel != null && !panel.disposedFlag.get();
                    },
                    loaded -> {
                        HeroPhotoPanel panel = ref.get();
                        if (panel == null || panel.disposedFlag.get()) {
                            return;
                        }
                        if (loaded != null) {
                            panel.image = loaded;
                            panel.state = State.LOADED;
                        } else {
                            panel.image = null;
                            panel.state = State.MISSING;
                        }
                        panel.repaint();
                    }
            );
        }

        @Override
        public void removeNotify() {
            disposedFlag.set(true);
            super.removeNotify();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D clip = new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 20, 20);
                g2.setClip(clip);

                if (state == State.LOADED && image != null) {
                    double imgRatio = (double) image.getWidth() / image.getHeight();
                    double boxRatio = (double) w / Math.max(h, 1);
                    int drawW;
                    int drawH;
                    if (imgRatio > boxRatio) {
                        drawH = h;
                        drawW = (int) Math.round(h * imgRatio);
                    } else {
                        drawW = w;
                        drawH = (int) Math.round(w / imgRatio);
                    }
                    int x = (w - drawW) / 2;
                    int y = (h - drawH) / 2;
                    g2.drawImage(image, x, y, drawW, drawH, null);
                } else {
                    g2.setColor(StudioTheme.COLOR_CREAM);
                    g2.fillRect(0, 0, w, h);

                    int circleSize = 68;
                    int cx = w / 2 - circleSize / 2;
                    int cy = h / 2 - 52;
                    g2.setColor(StudioTheme.COLOR_DUSTY_PINK_SOFT);
                    g2.fillOval(cx, cy, circleSize, circleSize);

                    g2.setColor(StudioTheme.COLOR_CHARCOAL);
                    g2.setFont(StudioTheme.fontDisplay(24));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString("FS", w / 2 - fm.stringWidth("FS") / 2, cy + 42);

                    g2.setColor(StudioTheme.COLOR_TEXT_DARK);
                    g2.setFont(StudioTheme.fontHeading(15));
                    FontMetrics fmTitle = g2.getFontMetrics();
                    String heading = state == State.LOADING ? "Memuat Foto Studio..." : "Foto Studio Utama";
                    g2.drawString(heading, Math.max(12, (w - fmTitle.stringWidth(heading)) / 2), cy + circleSize + 26);

                    g2.setColor(StudioTheme.COLOR_TEXT_MUTED);
                    g2.setFont(StudioTheme.fontSmall(12));
                    FontMetrics fmSub = g2.getFontMetrics();
                    String sub = state == State.LOADING
                            ? "Menyiapkan tampilan terbaik untuk Anda"
                            : "Belum ditemukan file FotoStudio/assets/hero.jpg";
                    if (fmSub.stringWidth(sub) > w - 24 && state != State.LOADING) {
                        sub = "Foto assets/hero.jpg belum tersedia";
                    }
                    g2.drawString(sub, Math.max(12, (w - fmSub.stringWidth(sub)) / 2), cy + circleSize + 46);
                }

                g2.setClip(null);
                g2.setColor(StudioTheme.COLOR_BORDER);
                g2.draw(clip);
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Ikon vektor Java2D bergaya garis minimalis (setara Lucide Icons) untuk 4 langkah Cara Booking.
     */
    private static final class StepVectorIcon implements Icon {

        enum Kind {
            PACKAGE, CALENDAR, UPLOAD, CHECK
        }

        private final Kind kind;
        private final Color color;

        StepVectorIcon(Kind kind, Color color) {
            this.kind = kind;
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.translate(x, y);

                switch (kind) {
                    case PACKAGE -> {
                        // Ikon kamera studio (garis halus)
                        g2.drawRoundRect(2, 5, 16, 12, 3, 3);
                        g2.drawLine(6, 5, 7, 3);
                        g2.drawLine(7, 3, 13, 3);
                        g2.drawLine(13, 3, 14, 5);
                        g2.drawOval(7, 8, 6, 6);
                    }
                    case CALENDAR -> {
                        // Ikon kalender jadwal
                        g2.drawRoundRect(2, 4, 16, 14, 3, 3);
                        g2.drawLine(6, 2, 6, 5);
                        g2.drawLine(14, 2, 14, 5);
                        g2.drawLine(2, 8, 18, 8);
                        g2.drawLine(6, 12, 8, 12);
                        g2.drawLine(11, 12, 14, 12);
                    }
                    case UPLOAD -> {
                        // Ikon unggah bukti pembayaran
                        g2.drawLine(10, 12, 10, 3);
                        g2.drawLine(6, 7, 10, 3);
                        g2.drawLine(14, 7, 10, 3);
                        g2.drawLine(3, 13, 3, 17);
                        g2.drawLine(3, 17, 17, 17);
                        g2.drawLine(17, 17, 17, 13);
                    }
                    case CHECK -> {
                        // Ikon konfirmasi selesai
                        g2.drawOval(2, 2, 16, 16);
                        g2.drawLine(6, 10, 9, 13);
                        g2.drawLine(9, 13, 14, 7);
                    }
                }
            } finally {
                g2.dispose();
            }
        }

        @Override
        public int getIconWidth() {
            return 20;
        }

        @Override
        public int getIconHeight() {
            return 20;
        }
    }

    /** Panel isi ScrollPane yang selalu mengikuti lebar viewport agar tidak terjadi horizontal scroll. */
    private static final class ScrollableContentPanel extends JPanel implements Scrollable {

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(48, visibleRect.height - 36);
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
