package fotostudio.halaman;

import Entity.Galeri;
import Imple.GaleriImple;
import Interface.GaleriInterface;
import Interface.GaleriInterface.GaleriItem;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.ImagePanel;
import fotostudio.komponen.CardPaket.RoundedButton;
import fotostudio.komponen.ImageCacheUtil;
import fotostudio.komponen.StudioTheme;
import fotostudio.komponen.StudioTheme.LayoutMode;
import fotostudio.komponen.WrapLayout;
import java.awt.BorderLayout;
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
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.lang.ref.WeakReference;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Halaman Galeri Foto publik untuk pelanggan (tanpa login) bergaya <b>Modern Elegant</b>.
 * Konsisten dengan {@link PaketFotoPage}, menggunakan token {@link StudioTheme},
 * {@link WrapLayout}, dan pemuatan gambar asinkron ber-cache {@link ImageCacheUtil}.
 *
 * <p><b>Catatan keterbatasan skema:</b> Tabel {@code galeri} belum memiliki kolom {@code is_active},
 * sehingga halaman ini menampilkan seluruh data yang tersedia pada tabel {@code galeri}
 * (foto yang dihapus admin otomatis tidak tampil). Penyaringan aktif/nonaktif menunggu
 * persetujuan migrasi skema database.</p>
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Halaman ini ditulis secara programatik (tanpa file
 * {@code .form} manual).</p>
 */
public class GaleriPage extends JFrame {

    private static final String FILTER_SEMUA = "Semua";
    private static final int THUMB_MAX_W = 480;
    private static final int THUMB_MAX_H = 340;
    private static final int PREVIEW_MAX_W = 1400;
    private static final int PREVIEW_MAX_H = 1000;

    private final JFrame halamanSebelumnya;
    private final GaleriInterface galeriDao;

    private final JPanel headerActions;
    private final JComboBox<String> cmbKategori;
    private final JLabel lblStatus;
    private final RoundedButton btnRefresh;
    private final RoundedButton btnKembali;
    private final JPanel bottomNavBar;

    private final ScrollableContentPanel contentPanel;
    private final JPanel gridContainer;
    private final JScrollPane scrollPane;

    private List<GaleriItem> currentItems = new ArrayList<>();
    private final List<JPanel> cachedPhotoCards = new ArrayList<>();
    private int lastColumnCount = -1;
    private LayoutMode lastLayoutMode = null;
    private boolean updatingCombo = false;
    private boolean busy = false;

    public GaleriPage() {
        this(null, new GaleriImple());
    }

    public GaleriPage(JFrame halamanSebelumnya) {
        this(halamanSebelumnya, new GaleriImple());
    }

    public GaleriPage(JFrame halamanSebelumnya, GaleriInterface galeriDao) {
        this.halamanSebelumnya = halamanSebelumnya;
        this.galeriDao = galeriDao != null ? galeriDao : new GaleriImple();

        setTitle("FotoStudio — Galeri Foto");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(560, 560));
        setSize(1160, 760);
        setLocationRelativeTo(halamanSebelumnya);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                kembali();
            }
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(StudioTheme.COLOR_CREAM);
        setContentPane(root);

        // === 1. Header Charcoal Konsisten dengan PaketFotoPage ===
        JPanel header = new JPanel(new BorderLayout(16, 8));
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
                "Memuat galeri...",
                StudioTheme.COLOR_CHARCOAL_SOFT,
                StudioTheme.COLOR_TEXT_MUTED_ON_DARK
        );

        btnRefresh = createHeaderDarkButton("Muat Ulang", 108);
        btnRefresh.addActionListener(e -> loadGalleryData());

        btnKembali = StudioTheme.createAccentButton("← Kembali ke Paket");
        btnKembali.setPreferredSize(new Dimension(168, 36));
        btnKembali.addActionListener(e -> kembali());

        headerActions.add(lblStatus);
        headerActions.add(btnRefresh);
        headerActions.add(btnKembali);
        header.add(headerActions, BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        // === 2. Konten Utama Cream (Scrollable mengikuti lebar viewport) ===
        contentPanel = new ScrollableContentPanel();
        contentPanel.setLayout(new BorderLayout(0, 20));
        contentPanel.setBackground(StudioTheme.COLOR_CREAM);
        contentPanel.setBorder(new EmptyBorder(24, 28, 30, 28));

        JPanel topStack = new JPanel();
        topStack.setOpaque(false);
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));

        JPanel introCard = StudioTheme.createCardPanel(null, new Insets(20, 24, 20, 24));
        introCard.setLayout(new BoxLayout(introCard, BoxLayout.Y_AXIS));
        introCard.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblEyebrow = new JLabel("PORTOFOLIO STUDIO");
        lblEyebrow.setFont(StudioTheme.fontBodyBold(11));
        lblEyebrow.setForeground(StudioTheme.COLOR_DUSTY_PINK_DARK);
        lblEyebrow.setAlignmentX(LEFT_ALIGNMENT);

        JTextArea txtTitle = createWrappedArea(
                "Galeri Portofolio FotoStudio",
                StudioTheme.fontDisplay(28),
                StudioTheme.COLOR_TEXT_DARK
        );
        JTextArea txtSubtitle = createWrappedArea(
                "Jelajahi hasil pemotretan terbaik kami. Klik kartu foto mana saja untuk membuka pratinjau berukuran lebih besar.",
                StudioTheme.fontBody(14),
                StudioTheme.COLOR_TEXT_MUTED
        );

        introCard.add(lblEyebrow);
        introCard.add(Box.createVerticalStrut(4));
        introCard.add(txtTitle);
        introCard.add(Box.createVerticalStrut(6));
        introCard.add(txtSubtitle);

        // Bar Filter Kategori (WrapLayout agar responsif di layar sedang/sempit)
        JPanel filterBar = StudioTheme.createCardPanel(new WrapLayout(FlowLayout.LEFT, 10, 6), new Insets(8, 12, 8, 12));
        filterBar.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblFilter = new JLabel("Kategori:");
        lblFilter.setFont(StudioTheme.fontBodyBold(13));
        lblFilter.setForeground(StudioTheme.COLOR_TEXT_DARK);

        cmbKategori = new JComboBox<>(new String[] { FILTER_SEMUA });
        cmbKategori.setBackground(StudioTheme.COLOR_WHITE);
        cmbKategori.setForeground(StudioTheme.COLOR_TEXT_DARK);
        cmbKategori.setFont(StudioTheme.fontBody(13));
        cmbKategori.setPreferredSize(new Dimension(205, 34));
        cmbKategori.addActionListener(e -> {
            if (!updatingCombo && !busy) {
                loadGalleryData();
            }
        });

        RoundedButton btnSemua = StudioTheme.createSecondaryButton("Tampilkan Semua");
        btnSemua.setPreferredSize(new Dimension(142, 34));
        btnSemua.addActionListener(e -> tampilkanSemuaKategori());

        JLabel lblFilterHint = new JLabel("Filter langsung dari database");
        lblFilterHint.setFont(new Font("SansSerif", Font.ITALIC, 12));
        lblFilterHint.setForeground(StudioTheme.COLOR_TEXT_MUTED);

        filterBar.add(lblFilter);
        filterBar.add(cmbKategori);
        filterBar.add(btnSemua);
        filterBar.add(lblFilterHint);

        topStack.add(introCard);
        topStack.add(Box.createVerticalStrut(14));
        topStack.add(filterBar);
        contentPanel.add(topStack, BorderLayout.NORTH);

        // Grid Foto Utama
        gridContainer = new JPanel(new GridBagLayout());
        gridContainer.setOpaque(false);
        contentPanel.add(gridContainer, BorderLayout.CENTER);

        scrollPane = new JScrollPane(contentPanel);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(StudioTheme.COLOR_CREAM);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(scrollPane, BorderLayout.CENTER);

        // === 3. Footer & Navigasi Bawah Responsif ===
        JPanel southContainer = new JPanel();
        southContainer.setLayout(new BoxLayout(southContainer, BoxLayout.Y_AXIS));
        southContainer.setOpaque(false);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        footer.setBackground(StudioTheme.COLOR_CREAM);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, StudioTheme.COLOR_BORDER));
        JLabel footerText = new JLabel(
                "FotoStudio  •  Akses galeri terbuka tanpa login  •  Menampilkan seluruh foto tersedia di galeri"
        );
        footerText.setFont(StudioTheme.fontSmall(12));
        footerText.setForeground(StudioTheme.COLOR_TEXT_MUTED);
        footer.add(footerText);

        bottomNavBar = new JPanel(new WrapLayout(FlowLayout.CENTER, 8, 6));
        bottomNavBar.setBackground(StudioTheme.COLOR_CHARCOAL);
        bottomNavBar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, StudioTheme.COLOR_CHARCOAL_BORDER));

        RoundedButton bnKembali = StudioTheme.createAccentButton("← Paket Foto");
        bnKembali.setPreferredSize(new Dimension(126, 34));
        bnKembali.addActionListener(e -> kembali());

        RoundedButton bnSemua = createHeaderDarkButton("Semua Foto", 108);
        bnSemua.setPreferredSize(new Dimension(108, 34));
        bnSemua.addActionListener(e -> tampilkanSemuaKategori());

        RoundedButton bnRefresh = createHeaderDarkButton("Muat Ulang", 108);
        bnRefresh.setPreferredSize(new Dimension(108, 34));
        bnRefresh.addActionListener(e -> loadGalleryData());

        bottomNavBar.add(bnKembali);
        bottomNavBar.add(bnSemua);
        bottomNavBar.add(bnRefresh);
        bottomNavBar.setVisible(false);

        southContainer.add(footer);
        southContainer.add(bottomNavBar);
        root.add(southContainer, BorderLayout.SOUTH);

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
                    relayoutGalleryGrid();
                }
            }
        });

        applyResponsiveChrome();
        loadGalleryData();
    }

    /**
     * Memuat kategori unik dan daftar foto aktual dari database melalui {@link GaleriImple}.
     */
    public final void loadGalleryData() {
        if (busy) {
            return;
        }
        String selectedLabel = cmbKategori.getSelectedItem() != null
                ? cmbKategori.getSelectedItem().toString()
                : FILTER_SEMUA;
        String dbKategoriFilter = FILTER_SEMUA.equalsIgnoreCase(selectedLabel) ? null : selectedLabel;

        busy = true;
        btnRefresh.setEnabled(false);
        cmbKategori.setEnabled(false);
        lblStatus.setText("Memuat galeri...");

        SwingWorker<GaleriSnapshot, Void> worker = new SwingWorker<>() {
            @Override
            protected GaleriSnapshot doInBackground() throws SQLException {
                List<String> kategoriList = galeriDao.getDaftarKategori();
                List<GaleriItem> items = galeriDao.findAll("", dbKategoriFilter);
                return new GaleriSnapshot(kategoriList, items);
            }

            @Override
            protected void done() {
                busy = false;
                btnRefresh.setEnabled(true);
                cmbKategori.setEnabled(true);
                try {
                    GaleriSnapshot snap = get();
                    updateCategoryOptions(snap.kategoriList, selectedLabel);
                    currentItems = snap.items != null ? snap.items : new ArrayList<>();
                    lblStatus.setText(currentItems.size() + " foto");
                    rebuildCardsAndRender();
                } catch (Exception ex) {
                    currentItems = new ArrayList<>();
                    cachedPhotoCards.clear();
                    lblStatus.setText("Gagal memuat galeri");
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    renderMessageState(
                            "Gagal Memuat Galeri Foto",
                            "Tidak dapat mengambil data galeri dari database. Pastikan MySQL aktif dan tabel galeri tersedia.\nDetail: "
                                    + cause.getMessage()
                    );
                }
            }
        };
        worker.execute();
    }

    private void tampilkanSemuaKategori() {
        if (cmbKategori.getItemCount() > 0 && !FILTER_SEMUA.equals(cmbKategori.getSelectedItem())) {
            cmbKategori.setSelectedItem(FILTER_SEMUA);
        } else {
            loadGalleryData();
        }
    }

    private void applyResponsiveChrome() {
        int w = getWidth() > 0 ? getWidth() : 1160;
        LayoutMode mode = StudioTheme.detectLayoutMode(w);
        if (mode == lastLayoutMode) {
            return;
        }
        lastLayoutMode = mode;

        boolean compact = (mode == LayoutMode.COMPACT);
        btnKembali.setVisible(!compact);
        bottomNavBar.setVisible(compact);

        int horizPad = compact ? 16 : (mode == LayoutMode.MEDIUM ? 22 : 28);
        contentPanel.setBorder(new EmptyBorder(20, horizPad, 26, horizPad));

        headerActions.revalidate();
        contentPanel.revalidate();
        bottomNavBar.getParent().revalidate();
        repaint();
    }

    private void updateCategoryOptions(List<String> kategoriList, String selected) {
        updatingCombo = true;
        try {
            cmbKategori.removeAllItems();
            cmbKategori.addItem(FILTER_SEMUA);
            if (kategoriList != null) {
                for (String k : kategoriList) {
                    if (k != null && !k.isBlank() && !FILTER_SEMUA.equalsIgnoreCase(k.trim())) {
                        cmbKategori.addItem(k.trim());
                    }
                }
            }
            String target = (selected != null && !selected.isBlank()) ? selected : FILTER_SEMUA;
            cmbKategori.setSelectedItem(target);
            if (cmbKategori.getSelectedIndex() < 0) {
                cmbKategori.setSelectedIndex(0);
            }
        } finally {
            updatingCombo = false;
        }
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
        cachedPhotoCards.clear();
        if (currentItems != null) {
            for (GaleriItem item : currentItems) {
                if (item != null && item.getGaleri() != null) {
                    cachedPhotoCards.add(createPhotoCard(item));
                }
            }
        }
        relayoutGalleryGrid();
    }

    private void relayoutGalleryGrid() {
        gridContainer.removeAll();
        if (cachedPhotoCards.isEmpty()) {
            lastColumnCount = 0;
            String selectedKat = cmbKategori.getSelectedItem() != null
                    ? cmbKategori.getSelectedItem().toString()
                    : FILTER_SEMUA;
            String heading = FILTER_SEMUA.equals(selectedKat)
                    ? "Belum Ada Foto Galeri"
                    : "Tidak Ada Foto pada Kategori \"" + selectedKat + "\"";
            String desc = FILTER_SEMUA.equals(selectedKat)
                    ? "Saat ini belum ada foto portofolio yang tersedia di galeri studio."
                    : "Silakan pilih kategori lain atau tekan \"Tampilkan Semua\" untuk melihat seluruh koleksi foto.";
            renderMessageState(heading, desc);
            return;
        }

        int cols = computeColumnCount();
        lastColumnCount = cols;

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0 / cols;
        gbc.weighty = 0;
        gbc.anchor = GridBagConstraints.NORTH;

        for (int i = 0; i < cachedPhotoCards.size(); i++) {
            JPanel card = cachedPhotoCards.get(i);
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

        int remainder = cachedPhotoCards.size() % cols;
        if (remainder != 0) {
            int lastRow = cachedPhotoCards.size() / cols;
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

    private JPanel createPhotoCard(GaleriItem item) {
        Galeri g = item.getGaleri();

        JPanel card = StudioTheme.createCardPanel(new BorderLayout(0, 0), new Insets(12, 12, 14, 12));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        String altText = (g.getJudul() != null && !g.getJudul().isBlank()) ? g.getJudul().trim() : "Foto Galeri";
        ImagePanel imgPanel = new ImagePanel(altText);
        imgPanel.setPreferredSize(new Dimension(280, 230));
        ImageCacheUtil.loadIntoImagePanel(g.getGambarPath(), THUMB_MAX_W, THUMB_MAX_H, imgPanel);
        card.add(imgPanel, BorderLayout.NORTH);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBorder(new EmptyBorder(12, 4, 0, 4));

        if (g.getJudul() != null && !g.getJudul().isBlank()) {
            JTextArea txtJudul = createWrappedArea(
                    g.getJudul().trim(),
                    StudioTheme.fontHeading(17),
                    StudioTheme.COLOR_TEXT_DARK
            );
            info.add(txtJudul);
            info.add(Box.createVerticalStrut(4));
        }

        String metaText = buildMetaLine(g.getKategori(), item.getNamaKonsep());
        if (!metaText.isEmpty()) {
            JTextArea txtMeta = createWrappedArea(
                    metaText,
                    StudioTheme.fontBodyBold(12),
                    StudioTheme.COLOR_DUSTY_PINK_DARK
            );
            info.add(txtMeta);
            info.add(Box.createVerticalStrut(4));
        }

        JLabel lblHint = new JLabel("Klik untuk pratinjau penuh");
        lblHint.setFont(StudioTheme.fontSmall(11));
        lblHint.setForeground(StudioTheme.COLOR_TEXT_MUTED);
        lblHint.setAlignmentX(LEFT_ALIGNMENT);
        info.add(lblHint);

        card.add(info, BorderLayout.CENTER);

        MouseAdapter clickAndHover = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showPreviewDialog(item, imgPanel.getImage());
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(StudioTheme.COLOR_DUSTY_PINK_DARK, 1, true),
                        new EmptyBorder(12, 12, 14, 12)
                ));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(StudioTheme.COLOR_BORDER, 1, true),
                        new EmptyBorder(12, 12, 14, 12)
                ));
            }
        };
        card.addMouseListener(clickAndHover);
        imgPanel.addMouseListener(clickAndHover);
        info.addMouseListener(clickAndHover);

        return card;
    }

    private String buildMetaLine(String kategori, String namaKonsep) {
        StringBuilder sb = new StringBuilder();
        if (kategori != null && !kategori.isBlank()) {
            sb.append(kategori.trim());
        }
        if (namaKonsep != null && !namaKonsep.isBlank()) {
            if (!sb.isEmpty()) {
                sb.append("  •  ");
            }
            sb.append("Konsep: ").append(namaKonsep.trim());
        }
        return sb.toString();
    }

    private void showPreviewDialog(GaleriItem item, BufferedImage cachedThumbnail) {
        Galeri g = item.getGaleri();
        String title = (g.getJudul() != null && !g.getJudul().isBlank())
                ? g.getJudul().trim()
                : "Pratinjau Foto";

        JDialog dialog = new JDialog(this, "Pratinjau Galeri — " + title, true);
        dialog.setSize(880, 670);
        dialog.setMinimumSize(new Dimension(520, 440));
        dialog.setLocationRelativeTo(this);

        AtomicBoolean dialogClosed = new AtomicBoolean(false);
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                dialogClosed.set(true);
            }

            @Override
            public void windowClosing(WindowEvent e) {
                dialogClosed.set(true);
            }
        });

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(StudioTheme.COLOR_CREAM);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        BufferedImage initialPreview = ImageCacheUtil.getCached(g.getGambarPath(), PREVIEW_MAX_W, PREVIEW_MAX_H);
        PreviewImagePanel previewPanel = new PreviewImagePanel(
                initialPreview != null ? initialPreview : cachedThumbnail,
                title,
                initialPreview == null
        );
        previewPanel.setBackground(StudioTheme.COLOR_WHITE);
        previewPanel.setBorder(BorderFactory.createLineBorder(StudioTheme.COLOR_BORDER, 1, true));
        root.add(previewPanel, BorderLayout.CENTER);

        if (initialPreview == null) {
            WeakReference<PreviewImagePanel> previewRef = new WeakReference<>(previewPanel);
            ImageCacheUtil.loadAsync(
                    g.getGambarPath(),
                    PREVIEW_MAX_W,
                    PREVIEW_MAX_H,
                    () -> !dialogClosed.get() && previewRef.get() != null,
                    highRes -> {
                        PreviewImagePanel panel = previewRef.get();
                        if (panel == null || dialogClosed.get()) {
                            return;
                        }
                        if (highRes != null) {
                            panel.setImage(highRes);
                        } else if (cachedThumbnail == null) {
                            panel.setFailed();
                        }
                    }
            );
        }

        JPanel bottom = StudioTheme.createCardPanel(new BorderLayout(16, 10), new Insets(14, 18, 14, 18));

        JPanel metaStack = new JPanel();
        metaStack.setOpaque(false);
        metaStack.setLayout(new BoxLayout(metaStack, BoxLayout.Y_AXIS));

        JTextArea lblJudul = createWrappedArea(title, StudioTheme.fontHeading(22), StudioTheme.COLOR_TEXT_DARK);
        metaStack.add(lblJudul);

        StringBuilder sub = new StringBuilder();
        if (g.getKategori() != null && !g.getKategori().isBlank()) {
            sub.append("Kategori: ").append(g.getKategori().trim());
        }
        if (item.getNamaKonsep() != null && !item.getNamaKonsep().isBlank()) {
            if (!sub.isEmpty()) {
                sub.append("   •   ");
            }
            sub.append("Konsep: ").append(item.getNamaKonsep().trim());
        }
        if (item.getNamaPaket() != null && !item.getNamaPaket().isBlank()) {
            if (!sub.isEmpty()) {
                sub.append("   •   ");
            }
            sub.append("Paket: ").append(item.getNamaPaket().trim());
        }
        if (!sub.isEmpty()) {
            metaStack.add(Box.createVerticalStrut(4));
            JTextArea lblSub = createWrappedArea(sub.toString(), StudioTheme.fontBodyBold(12), StudioTheme.COLOR_DUSTY_PINK_DARK);
            metaStack.add(lblSub);
        }

        if (g.getDeskripsi() != null && !g.getDeskripsi().isBlank()) {
            metaStack.add(Box.createVerticalStrut(6));
            JTextArea lblDesc = createWrappedArea(
                    g.getDeskripsi().trim(),
                    StudioTheme.fontBody(13),
                    StudioTheme.COLOR_TEXT_MUTED
            );
            metaStack.add(lblDesc);
        }

        RoundedButton btnTutup = StudioTheme.createAccentButton("Tutup");
        btnTutup.setPreferredSize(new Dimension(110, 36));
        btnTutup.addActionListener(e -> dialog.dispose());

        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnWrap.setOpaque(false);
        btnWrap.add(btnTutup);

        bottom.add(metaStack, BorderLayout.CENTER);
        bottom.add(btnWrap, BorderLayout.EAST);
        root.add(bottom, BorderLayout.SOUTH);

        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void renderMessageState(String heading, String message) {
        gridContainer.removeAll();
        JPanel box = StudioTheme.createCardPanel(null, new Insets(40, 32, 40, 32));
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel lblHeading = new JLabel(heading, SwingConstants.CENTER);
        lblHeading.setFont(StudioTheme.fontHeading(22));
        lblHeading.setForeground(StudioTheme.COLOR_TEXT_DARK);
        lblHeading.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblMsg = new JLabel(
                "<html><div style='text-align:center; width:400px;'>"
                        + CardPaket.escapeHtml(message).replace("\n", "<br>")
                        + "</div></html>",
                SwingConstants.CENTER
        );
        lblMsg.setFont(StudioTheme.fontBody(13));
        lblMsg.setForeground(StudioTheme.COLOR_TEXT_MUTED);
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

    private void kembali() {
        dispose();
        if (halamanSebelumnya != null) {
            halamanSebelumnya.setVisible(true);
        } else {
            new PaketFotoPage().setVisible(true);
        }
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
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        return area;
    }

    /** Panel pratinjau gambar yang menjaga rasio aspek (contain fit) dengan placeholder loading/error. */
    private static final class PreviewImagePanel extends JPanel {

        private BufferedImage image;
        private final String altText;
        private boolean loading;
        private boolean failed;

        PreviewImagePanel(BufferedImage initialImage, String altText, boolean loading) {
            this.image = initialImage;
            this.altText = altText;
            this.loading = loading && initialImage == null;
            this.failed = false;
            setOpaque(true);
        }

        void setImage(BufferedImage image) {
            this.image = image;
            this.loading = false;
            this.failed = image == null;
            repaint();
        }

        void setFailed() {
            this.image = null;
            this.loading = false;
            this.failed = true;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int pad = 16;
                int availW = Math.max(1, getWidth() - pad * 2);
                int availH = Math.max(1, getHeight() - pad * 2);

                if (image == null) {
                    g2.setColor(StudioTheme.COLOR_TEXT_MUTED);
                    g2.setFont(StudioTheme.fontBody(14));
                    String msg = loading
                            ? "Memuat pratinjau foto..."
                            : (failed ? "Foto belum tersedia untuk pratinjau (" : "Foto belum tersedia (")
                                    + (altText != null ? altText : "FotoStudio") + ")";
                    int sw = g2.getFontMetrics().stringWidth(msg);
                    g2.drawString(msg, Math.max(12, (getWidth() - sw) / 2), getHeight() / 2);
                    return;
                }

                double ratio = Math.min((double) availW / image.getWidth(), (double) availH / image.getHeight());
                int drawW = Math.max(1, (int) Math.round(image.getWidth() * ratio));
                int drawH = Math.max(1, (int) Math.round(image.getHeight() * ratio));
                int x = (getWidth() - drawW) / 2;
                int y = (getHeight() - drawH) / 2;
                g2.drawImage(image, x, y, drawW, drawH, null);
            } finally {
                g2.dispose();
            }
        }
    }

    /** Panel isi ScrollPane yang selalu mengikuti lebar viewport agar bebas clipping horizontal. */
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

    private static final class GaleriSnapshot {
        final List<String> kategoriList;
        final List<GaleriItem> items;

        GaleriSnapshot(List<String> kategoriList, List<GaleriItem> items) {
            this.kategoriList = kategoriList;
            this.items = items;
        }
    }
}
