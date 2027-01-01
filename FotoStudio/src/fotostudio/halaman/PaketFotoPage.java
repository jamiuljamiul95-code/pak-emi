package fotostudio.halaman;

import Entity.PaketFoto;
import Imple.PaketFotoImple;
import Interface.PaketFotoInterface;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.ImagePanel;
import fotostudio.komponen.CardPaket.RoundedButton;
import fotostudio.komponen.ImageCacheUtil;
import fotostudio.komponen.StudioTheme;
import fotostudio.komponen.StudioTheme.LayoutMode;
import fotostudio.komponen.WrapLayout;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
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
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.Scrollable;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/**
 * Halaman Daftar Paket Foto utama untuk pelanggan dengan desain <b>Modern Elegant</b>.
 * Menggunakan token {@link StudioTheme}, {@link WrapLayout}, dan {@link ImageCacheUtil}.
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Halaman ini ditulis secara programatik
 * (belum memiliki file {@code .form} resmi dari NetBeans Form Editor).</p>
 */
public class PaketFotoPage extends JFrame {

    private final PaketFotoInterface paketDao;
    private final Consumer<PaketFoto> bookingNavigator;

    private final JPanel header;
    private final JPanel headerActions;
    private final JLabel lblStatus;
    private final RoundedButton btnRefresh;
    private final RoundedButton btnGaleri;
    private final RoundedButton btnCekBooking;
    private final RoundedButton btnAdmin;

    private final JPanel heroCard;
    private final JLabel lblEyebrow;
    private final JTextArea txtTitle;
    private final JTextArea txtSubtitle;
    private final JPanel heroRight;
    private final RoundedButton btnHeroGaleri;
    private final JPanel footer;
    private final JTextPane footerText;
    private final JPanel bottomNavBar;
    private final ScrollableContentPanel contentPanel;
    private final JPanel gridContainer;
    private final JScrollPane scrollPane;

    private List<PaketFoto> currentPackages = new ArrayList<>();
    private final List<CardPaket> cachedCards = new ArrayList<>();
    private int lastColumnCount = -1;
    private LayoutMode lastLayoutMode = null;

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
        setMinimumSize(new Dimension(360, 520));
        setSize(1160, 760);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(StudioTheme.COLOR_CREAM);
        setContentPane(root);

        // === 1. Header Navigasi Charcoal Elegan ===
        header = new JPanel(new BorderLayout(12, 6));
        header.setBackground(StudioTheme.COLOR_CHARCOAL);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                new EmptyBorder(14, 24, 14, 24)
        ));

        JPanel logoWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        logoWrap.setOpaque(false);
        logoWrap.add(StudioTheme.createLogoBadge(true, "Capture Your Moment"));
        header.add(logoWrap, BorderLayout.WEST);

        headerActions = new JPanel(new WrapLayout(FlowLayout.RIGHT, 8, 4));
        headerActions.setOpaque(false);

        lblStatus = StudioTheme.createBadge(
                "Memuat paket...",
                StudioTheme.COLOR_CHARCOAL_SOFT,
                StudioTheme.COLOR_TEXT_MUTED_ON_DARK
        );

        btnRefresh = createHeaderDarkButton("Muat Ulang", 108);
        btnRefresh.addActionListener(e -> loadActivePackages());

        btnGaleri = createHeaderDarkButton("Galeri", 90);
        btnGaleri.addActionListener(e -> bukaGaleri());

        btnCekBooking = StudioTheme.createAccentButton("Cek Booking");
        btnCekBooking.setPreferredSize(new Dimension(118, 36));
        btnCekBooking.addActionListener(e -> bukaCekBooking());

        btnAdmin = createHeaderDarkButton("Admin", 82);
        btnAdmin.addActionListener(e -> bukaLoginAdmin());

        headerActions.add(lblStatus);
        headerActions.add(btnRefresh);
        headerActions.add(btnGaleri);
        headerActions.add(btnCekBooking);
        headerActions.add(btnAdmin);
        header.add(headerActions, BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        // === 2. Area Konten Utama Cream (Scrollable menempel lebar viewport) ===
        contentPanel = new ScrollableContentPanel();
        contentPanel.setLayout(new BorderLayout(0, 22));
        contentPanel.setBackground(StudioTheme.COLOR_CREAM);
        contentPanel.setBorder(new EmptyBorder(24, 28, 30, 28));

        // Kartu Intro / Hero Studio Fotografi Minimalis
        heroCard = StudioTheme.createCardPanel(new BorderLayout(20, 10), new Insets(22, 24, 22, 24));

        JPanel heroTextStack = new JPanel();
        heroTextStack.setOpaque(false);
        heroTextStack.setLayout(new BoxLayout(heroTextStack, BoxLayout.Y_AXIS));

        lblEyebrow = new JLabel("STUDIO FOTOGRAFI PROFESIONAL");
        lblEyebrow.setFont(StudioTheme.fontBodyBold(11));
        lblEyebrow.setForeground(StudioTheme.COLOR_DUSTY_PINK_DARK);
        lblEyebrow.setAlignmentX(LEFT_ALIGNMENT);

        txtTitle = createWrappedArea("Pilihan Paket Fotografi", StudioTheme.fontDisplay(28), StudioTheme.COLOR_TEXT_DARK);
        txtSubtitle = createWrappedArea(
                "Pilih paket pemotretan sesuai kebutuhan sesi Anda. Harga, durasi, kapasitas, dan fasilitas "
                        + "terjamin transparan langsung dari katalog aktif FotoStudio.",
                StudioTheme.fontBody(14),
                StudioTheme.COLOR_TEXT_MUTED
        );

        heroTextStack.add(lblEyebrow);
        heroTextStack.add(Box.createVerticalStrut(4));
        heroTextStack.add(txtTitle);
        heroTextStack.add(Box.createVerticalStrut(6));
        heroTextStack.add(txtSubtitle);
        heroCard.add(heroTextStack, BorderLayout.CENTER);

        heroRight = new JPanel(new WrapLayout(FlowLayout.RIGHT, 8, 4));
        heroRight.setOpaque(false);
        btnHeroGaleri = StudioTheme.createSecondaryButton("Lihat Galeri Studio");
        btnHeroGaleri.setPreferredSize(new Dimension(154, 38));
        btnHeroGaleri.addActionListener(e -> bukaGaleri());
        heroRight.add(btnHeroGaleri);
        heroCard.add(heroRight, BorderLayout.SOUTH);

        contentPanel.add(heroCard, BorderLayout.NORTH);

        // Seksi Grid Daftar Paket
        JPanel catalogWrap = new JPanel(new BorderLayout(0, 14));
        catalogWrap.setOpaque(false);

        JPanel sectionBar = new JPanel(new BorderLayout(0, 4));
        sectionBar.setOpaque(false);
        sectionBar.add(StudioTheme.createSectionTitle("Daftar Paket Aktif"), BorderLayout.NORTH);

        JTextArea txtCatalogHint = createWrappedArea(
                "Klik Lihat Detail atau Booking untuk melanjutkan reservasi",
                StudioTheme.fontSmall(12),
                StudioTheme.COLOR_TEXT_MUTED
        );
        sectionBar.add(txtCatalogHint, BorderLayout.CENTER);
        catalogWrap.add(sectionBar, BorderLayout.NORTH);

        gridContainer = new JPanel(new GridBagLayout());
        gridContainer.setOpaque(false);
        catalogWrap.add(gridContainer, BorderLayout.CENTER);

        contentPanel.add(catalogWrap, BorderLayout.CENTER);

        scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(StudioTheme.COLOR_CREAM);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(scrollPane, BorderLayout.CENTER);

        // === 3. Footer / Navigasi Bawah Responsif ===
        JPanel southContainer = new JPanel();
        southContainer.setLayout(new BoxLayout(southContainer, BoxLayout.Y_AXIS));
        southContainer.setOpaque(false);

        footer = new JPanel(new BorderLayout());
        footer.setBackground(StudioTheme.COLOR_CREAM);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudioTheme.COLOR_BORDER),
                new EmptyBorder(8, 16, 8, 16)
        ));
        footerText = createCenteredWrappedPane(
                "FotoStudio  •  Menampilkan hanya paket foto berstatus aktif",
                StudioTheme.fontSmall(12),
                StudioTheme.COLOR_TEXT_MUTED
        );
        footer.add(footerText, BorderLayout.CENTER);

        // Grid 2 kolom x 2 baris agar keempat tombol seimbang pada mode COMPACT
        bottomNavBar = new JPanel(new GridLayout(2, 2, 8, 6));
        bottomNavBar.setBackground(StudioTheme.COLOR_CHARCOAL);
        bottomNavBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                new EmptyBorder(8, 12, 8, 12)
        ));

        RoundedButton bnPaket = StudioTheme.createAccentButton("Paket");
        bnPaket.setPreferredSize(new Dimension(100, 34));
        bnPaket.addActionListener(e -> scrollPane.getVerticalScrollBar().setValue(0));

        RoundedButton bnGaleri = createHeaderDarkButton("Galeri", 100);
        bnGaleri.setPreferredSize(new Dimension(100, 34));
        bnGaleri.addActionListener(e -> bukaGaleri());

        RoundedButton bnCek = createHeaderDarkButton("Cek Booking", 100);
        bnCek.setPreferredSize(new Dimension(100, 34));
        bnCek.addActionListener(e -> bukaCekBooking());

        RoundedButton bnAdmin = createHeaderDarkButton("Admin", 100);
        bnAdmin.setPreferredSize(new Dimension(100, 34));
        bnAdmin.addActionListener(e -> bukaLoginAdmin());

        bottomNavBar.add(bnPaket);
        bottomNavBar.add(bnGaleri);
        bottomNavBar.add(bnCek);
        bottomNavBar.add(bnAdmin);
        bottomNavBar.setVisible(false);

        southContainer.add(footer);
        southContainer.add(bottomNavBar);
        root.add(southContainer, BorderLayout.SOUTH);

        // Responsif 3 breakpoint saat jendela maupun viewport berubah ukuran
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveChrome();
            }
        });
        scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int cols = computeColumnCount();
                if (cols != lastColumnCount) {
                    relayoutPackageGrid();
                }
            }
        });

        applyResponsiveChrome();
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
                    if (currentPackages == null) {
                        currentPackages = new ArrayList<>();
                    }
                    lblStatus.setText(currentPackages.size() + " paket aktif");
                    rebuildCardsAndRender();
                } catch (Exception ex) {
                    currentPackages = new ArrayList<>();
                    cachedCards.clear();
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

    private void applyResponsiveChrome() {
        int w = getWidth() > 0 ? getWidth() : 1160;
        LayoutMode mode = StudioTheme.detectLayoutMode(w);
        if (mode == lastLayoutMode) {
            return;
        }
        lastLayoutMode = mode;

        boolean compact = (mode == LayoutMode.COMPACT);
        btnGaleri.setVisible(!compact);
        btnCekBooking.setVisible(!compact);
        btnAdmin.setVisible(!compact);
        bottomNavBar.setVisible(compact);

        // Header lebih ringkas pada layar sempit
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                compact ? new EmptyBorder(10, 14, 10, 14) : new EmptyBorder(14, 24, 14, 24)
        ));
        btnRefresh.setPreferredSize(compact ? new Dimension(94, 32) : new Dimension(108, 36));

        // Hero ringkas di mode COMPACT, tetap lega di MEDIUM & LARGE
        heroCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(StudioTheme.COLOR_BORDER, 1, true),
                compact ? new EmptyBorder(12, 14, 12, 14) : new EmptyBorder(22, 24, 22, 24)
        ));
        lblEyebrow.setFont(StudioTheme.fontBodyBold(compact ? 10 : 11));
        txtTitle.setFont(StudioTheme.fontDisplay(compact ? 21 : 28));
        txtSubtitle.setFont(StudioTheme.fontBody(compact ? 12 : 14));
        heroRight.setLayout(new WrapLayout(compact ? FlowLayout.LEFT : FlowLayout.RIGHT, 6, 2));
        btnHeroGaleri.setPreferredSize(compact ? new Dimension(148, 32) : new Dimension(154, 38));

        // Footer lebih tipis di mode COMPACT tanpa menghilangkan teks
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudioTheme.COLOR_BORDER),
                compact ? new EmptyBorder(4, 10, 4, 10) : new EmptyBorder(8, 16, 8, 16)
        ));
        footerText.setFont(StudioTheme.fontSmall(compact ? 11 : 12));

        int horizPad = compact ? 14 : (mode == LayoutMode.MEDIUM ? 22 : 28);
        int vertGap = compact ? 14 : 22;
        ((BorderLayout) contentPanel.getLayout()).setVgap(vertGap);
        contentPanel.setBorder(new EmptyBorder(compact ? 14 : 24, horizPad, compact ? 18 : 30, horizPad));

        header.revalidate();
        headerActions.revalidate();
        heroCard.revalidate();
        contentPanel.revalidate();
        bottomNavBar.getParent().revalidate();
        repaint();
    }

    private int computeColumnCount() {
        int w = getWidth() > 0
                ? getWidth()
                : (scrollPane.getViewport().getWidth() > 0 ? scrollPane.getViewport().getWidth() : 1160);
        LayoutMode mode = StudioTheme.detectLayoutMode(w);
        return switch (mode) {
            case LARGE -> 3;
            case MEDIUM -> 2;
            case COMPACT -> 1;
        };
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

        // Kolom penyeimbang agar ukuran kartu baris terakhir tetap seragam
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
        JPanel box = StudioTheme.createCardPanel(null, new Insets(28, 20, 28, 20));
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

    /**
     * Menampilkan dialog detail lengkap paket foto.
     */
    private void showDetailDialog(PaketFoto paket) {
        if (paket == null) {
            return;
        }
        JDialog dialog = new JDialog(this, "Detail Paket — " + paket.getNamaPaket(), true);
        dialog.setSize(620, 640);
        dialog.setMinimumSize(new Dimension(340, 440));
        dialog.setLocationRelativeTo(this);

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

    private void bukaGaleri() {
        GaleriPage page = new GaleriPage(this);
        setVisible(false);
        page.setVisible(true);
    }

    private void bukaCekBooking() {
        CekBookingPage page = new CekBookingPage(this);
        setVisible(false);
        page.setVisible(true);
    }

    private void bukaLoginAdmin() {
        LoginAdmin login = new LoginAdmin(this);
        setVisible(false);
        login.setVisible(true);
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

    private RoundedButton createHeaderDarkButton(String text, int width) {
        RoundedButton btn = new RoundedButton(
                text,
                StudioTheme.COLOR_CHARCOAL_SOFT,
                StudioTheme.COLOR_TEXT_ON_DARK,
                StudioTheme.COLOR_CHARCOAL_BORDER
        );
        btn.setHoverBackground(StudioTheme.COLOR_CHARCOAL_HOVER);
        btn.setHoverForeground(StudioTheme.COLOR_WHITE);
        btn.setPreferredSize(new Dimension(width, 36));
        return btn;
    }

    private JTextArea createWrappedArea(String text, Font font, Color color) {
        JTextArea area = new JTextArea(text != null ? text : "");
        area.setFont(font);
        area.setForeground(color);
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(null);
        area.setAlignmentX(LEFT_ALIGNMENT);
        area.setMinimumSize(new Dimension(10, 10));
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        return area;
    }

    private JTextPane createCenteredWrappedPane(String text, Font font, Color color) {
        JTextPane pane = new JTextPane();
        pane.putClientProperty(javax.swing.JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        pane.setText(text != null ? text : "");
        pane.setFont(font);
        pane.setForeground(color);
        pane.setOpaque(false);
        pane.setEditable(false);
        pane.setFocusable(false);
        pane.setBorder(null);
        pane.setMinimumSize(new Dimension(10, 10));
        pane.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        StyledDocument doc = pane.getStyledDocument();
        SimpleAttributeSet center = new SimpleAttributeSet();
        StyleConstants.setAlignment(center, StyleConstants.ALIGN_CENTER);
        doc.setParagraphAttributes(0, doc.getLength(), center, false);
        return pane;
    }

    /** Panel isi ScrollPane yang selalu mengikuti lebar viewport agar tidak terjadi clipping kanan. */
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
