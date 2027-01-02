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
import java.awt.Container;
import java.awt.Cursor;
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
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.text.DefaultCaret;
import javax.swing.text.View;

/**
 * Panel Galeri Foto publik untuk pelanggan (kartu {@code GALERI} di {@link MainFrame})
 * bergaya <b>Modern Elegant</b>. Menggunakan token {@link StudioTheme}, {@link WrapLayout},
 * dan pemuatan gambar asinkron ber-cache {@link ImageCacheUtil}.
 *
 * <p><b>Catatan keterbatasan skema:</b> Tabel {@code galeri} belum memiliki kolom {@code is_active},
 * sehingga halaman ini menampilkan seluruh data yang tersedia pada tabel {@code galeri}
 * (foto yang dihapus admin otomatis tidak tampil). Penyaringan aktif/nonaktif menunggu
 * persetujuan migrasi skema database.</p>
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Panel ini ditulis secara programatik (tanpa file
 * {@code .form} manual).</p>
 */
public class GaleriPage extends JPanel {

    private static final String FILTER_SEMUA = "Semua";
    private static final int THUMB_MAX_W = 480;
    private static final int THUMB_MAX_H = 340;
    private static final int PREVIEW_MAX_W = 1400;
    private static final int PREVIEW_MAX_H = 1000;

    private final JFrame hostFrame;
    private final GaleriInterface galeriDao;
    private final Runnable onBack;

    private final JComboBox<String> cmbKategori;
    private final JPanel pilKategori = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JTextField txtCari;
    private final RoundedButton btnCari;
    private final RoundedButton btnSemua;
    private final JLabel lblStatus;
    private final RoundedButton btnRefresh;
    private final RoundedButton btnKembali;

    private final ScrollableContentPanel contentPanel;
    private final JPanel gridContainer;
    private final JScrollPane scrollPane;

    private List<GaleriItem> currentItems = new ArrayList<>();
    private final List<JPanel> cachedPhotoCards = new ArrayList<>();
    private int lastColumnCount = -1;
    private LayoutMode lastLayoutMode = null;
    private boolean updatingCombo = false;
    private boolean busy = false;
    private boolean pendingReload = false;
    private boolean userScrolled = false;

    public GaleriPage() {
        this(null, new GaleriImple(), null);
    }

    public GaleriPage(JFrame hostFrame) {
        this(hostFrame, new GaleriImple(), null);
    }

    public GaleriPage(JFrame hostFrame, GaleriInterface galeriDao) {
        this(hostFrame, galeriDao, null);
    }

    public GaleriPage(JFrame hostFrame, GaleriInterface galeriDao, Runnable onBack) {
        this.hostFrame = hostFrame;
        this.galeriDao = galeriDao != null ? galeriDao : new GaleriImple();
        this.onBack = onBack;

        setLayout(new BorderLayout());
        setBackground(StudioTheme.COLOR_CREAM);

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

        pilKategori.setOpaque(false);

        JLabel lblFilter = new JLabel("Kategori:");
        lblFilter.setFont(StudioTheme.fontBodyBold(13));
        lblFilter.setForeground(StudioTheme.COLOR_TEXT_DARK);

        cmbKategori = new JComboBox<>(new String[] { FILTER_SEMUA });
        cmbKategori.setBackground(StudioTheme.COLOR_WHITE);
        cmbKategori.setForeground(StudioTheme.COLOR_TEXT_DARK);
        cmbKategori.setFont(StudioTheme.fontBody(13));
        cmbKategori.setPreferredSize(new Dimension(185, 34));
        cmbKategori.addActionListener(e -> {
            if (!updatingCombo && !busy) {
                loadGalleryData();
            }
        });

        JLabel lblCari = new JLabel("Cari:");
        lblCari.setFont(StudioTheme.fontBodyBold(13));
        lblCari.setForeground(StudioTheme.COLOR_TEXT_DARK);

        txtCari = StudioTheme.createTextField("", 15);
        txtCari.setPreferredSize(new Dimension(185, 34));
        txtCari.setToolTipText("Cari judul atau kategori foto");
        txtCari.addActionListener(e -> loadGalleryData());

        btnCari = StudioTheme.createAccentButton("Cari");
        btnCari.setPreferredSize(new Dimension(78, 34));
        btnCari.addActionListener(e -> loadGalleryData());

        btnSemua = StudioTheme.createSecondaryButton("Tampilkan Semua");
        btnSemua.setPreferredSize(new Dimension(142, 34));
        btnSemua.addActionListener(e -> tampilkanSemuaKategori());

        btnRefresh = StudioTheme.createSecondaryButton("Muat Ulang");
        btnRefresh.setPreferredSize(new Dimension(108, 34));
        btnRefresh.addActionListener(e -> loadGalleryData());

        lblStatus = StudioTheme.createBadge(
                "Memuat galeri...",
                StudioTheme.COLOR_CREAM,
                StudioTheme.COLOR_TEXT_MUTED
        );

        btnKembali = StudioTheme.createSecondaryButton("← Beranda");
        btnKembali.setPreferredSize(new Dimension(108, 34));
        btnKembali.addActionListener(e -> kembali());
        btnKembali.setVisible(onBack != null || hostFrame != null);

        filterBar.add(pilKategori);
        filterBar.add(Box.createHorizontalStrut(16));
        filterBar.add(txtCari);
        filterBar.add(btnCari);
        filterBar.add(lblStatus);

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
        scrollPane.addMouseWheelListener(e -> userScrolled = true);
        scrollPane.getVerticalScrollBar().addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                userScrolled = true;
            }
        });
        add(scrollPane, BorderLayout.CENTER);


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

    /** Menggulirkan tampilan Galeri kembali ke posisi paling atas. */
    public void scrollToTop() {
        userScrolled = false;
        SwingUtilities.invokeLater(() -> {
            resetScrollToTopNow();
            SwingUtilities.invokeLater(this::resetScrollToTopNow);
        });
    }

    private void resetScrollToTopNow() {
        scrollPane.getViewport().setViewPosition(new Point(0, 0));
        scrollPane.getVerticalScrollBar().setValue(0);
    }

    /**
     * Memuat kategori unik dan daftar foto aktual dari database melalui {@link GaleriImple}.
     * Mencegah dua pemuatan berjalan bersamaan dengan antrean pemuatan ulang tunggal.
     */
    public final void loadGalleryData() {
        if (busy) {
            pendingReload = true;
            return;
        }
        String selectedLabel = cmbKategori.getSelectedItem() != null
                ? cmbKategori.getSelectedItem().toString()
                : FILTER_SEMUA;
        String dbKategoriFilter = FILTER_SEMUA.equalsIgnoreCase(selectedLabel) ? null : selectedLabel;
        String keyword = txtCari.getText() != null ? txtCari.getText().trim() : "";

        busy = true;
        btnRefresh.setEnabled(false);
        btnCari.setEnabled(false);
        btnSemua.setEnabled(false);
        cmbKategori.setEnabled(false);
        lblStatus.setText("Memuat galeri...");

        SwingWorker<GaleriSnapshot, Void> worker = new SwingWorker<>() {
            @Override
            protected GaleriSnapshot doInBackground() throws SQLException {
                List<String> kategoriList = galeriDao.getDaftarKategori();
                List<GaleriItem> items = galeriDao.findAll(keyword, dbKategoriFilter);
                return new GaleriSnapshot(kategoriList, items);
            }

            @Override
            protected void done() {
                busy = false;
                btnRefresh.setEnabled(true);
                btnCari.setEnabled(true);
                btnSemua.setEnabled(true);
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
                if (!userScrolled) {
                    SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> {
                        if (!userScrolled) {
                            resetScrollToTopNow();
                        }
                    }));
                }
                if (pendingReload) {
                    pendingReload = false;
                    loadGalleryData();
                }
            }
        };
        worker.execute();
    }

    private void tampilkanSemuaKategori() {
        txtCari.setText("");
        if (cmbKategori.getItemCount() > 0 && !FILTER_SEMUA.equals(cmbKategori.getSelectedItem())) {
            cmbKategori.setSelectedItem(FILTER_SEMUA);
        } else {
            loadGalleryData();
        }
    }

    private void applyResponsiveChrome() {
        int w = getEffectiveWidth();
        LayoutMode mode = StudioTheme.detectLayoutMode(w);
        if (mode == lastLayoutMode) {
            return;
        }
        lastLayoutMode = mode;

        boolean compact = (mode == LayoutMode.COMPACT);
        int horizPad = compact ? 16 : (mode == LayoutMode.MEDIUM ? 22 : 28);
        contentPanel.setBorder(new EmptyBorder(20, horizPad, 26, horizPad));

        contentPanel.revalidate();
        repaint();
    }

    /** Tombol pil per kategori; combo tetap menyimpan pilihan aktif. */
    private void susunPilKategori() {
        pilKategori.removeAll();
        for (int i = 0; i < cmbKategori.getItemCount(); i++) {
            String nama = cmbKategori.getItemAt(i);
            boolean aktif = i == cmbKategori.getSelectedIndex();
            java.awt.Color latar = aktif ? StudioTheme.COLOR_CHARCOAL : StudioTheme.COLOR_CREAM;
            java.awt.Color teks = aktif ? java.awt.Color.WHITE : StudioTheme.COLOR_TEXT_DARK;
            RoundedButton pil = new RoundedButton(nama, latar, teks, latar);
            pil.setArc(34);
            pil.setHoverBackground(StudioTheme.COLOR_DUSTY_PINK);
            pil.setHoverForeground(StudioTheme.COLOR_TEXT_DARK);
            pil.setPreferredSize(new Dimension(pil.getFontMetrics(pil.getFont()).stringWidth(nama) + 48, 34));
            pil.addActionListener(e -> cmbKategori.setSelectedItem(nama));
            pilKategori.add(pil);
        }
        pilKategori.revalidate();
        pilKategori.repaint();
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
            susunPilKategori();
        } finally {
            updatingCombo = false;
        }
    }

    private int getEffectiveWidth() {
        int vw = scrollPane != null ? scrollPane.getViewport().getWidth() : 0;
        if (vw > 0) {
            return vw;
        }
        return getWidth() > 0 ? getWidth() : 1160;
    }

    private int computeColumnCount() {
        LayoutMode mode = StudioTheme.detectLayoutMode(getEffectiveWidth());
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
        imgPanel.setMinimumSize(new Dimension(180, 230));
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

        JFrame owner = resolveHostFrame();
        JDialog dialog = new JDialog(owner, "Pratinjau Galeri — " + title, true);
        dialog.setSize(880, 670);
        dialog.setMinimumSize(new Dimension(520, 440));
        dialog.setLocationRelativeTo(owner != null ? owner : this);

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

    private JFrame resolveHostFrame() {
        if (hostFrame != null) {
            return hostFrame;
        }
        Window win = SwingUtilities.getWindowAncestor(this);
        return win instanceof JFrame jf ? jf : null;
    }

    private void kembali() {
        if (onBack != null) {
            onBack.run();
            return;
        }
        JFrame owner = resolveHostFrame();
        if (owner instanceof MainFrame mainFrame) {
            mainFrame.showBeranda();
        } else if (owner != null) {
            owner.setVisible(true);
        }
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

    /**
     * JTextArea read-only yang mematikan auto-scroll caret sebelum setText
     * serta menghitung tinggi wrap sesuai lebar kontainer agar teks tidak terpotong.
     */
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