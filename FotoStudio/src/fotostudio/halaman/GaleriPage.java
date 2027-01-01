package fotostudio.halaman;

import Entity.Galeri;
import Imple.GaleriImple;
import Interface.GaleriInterface;
import Interface.GaleriInterface.GaleriItem;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.ImagePanel;
import fotostudio.komponen.CardPaket.RoundedButton;
import fotostudio.komponen.ImageCacheUtil;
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
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

/**
 * Halaman Galeri Foto publik untuk pelanggan (tanpa login) dengan tema Soft Elegant.
 * Menampilkan data aktual melalui {@link GaleriImple} dengan filter kategori dari database
 * dan dialog preview gambar berukuran besar. Tidak menyediakan fitur tambah, edit, hapus, atau upload.
 *
 * <p><b>Catatan keterbatasan skema:</b> Tabel {@code galeri} saat ini belum memiliki kolom
 * {@code is_active}, sehingga halaman ini menampilkan seluruh data yang tersedia pada tabel
 * {@code galeri} (foto yang dihapus admin otomatis tidak tampil). Penyaringan aktif/nonaktif
 * memerlukan persetujuan migrasi kolom {@code is_active}.</p>
 *
 * <p><b>Catatan NetBeans GUI Builder:</b> Halaman ini ditulis secara programatik (tanpa file
 * {@code .form} manual).</p>
 */
public class GaleriPage extends JFrame {

    private static final String FILTER_SEMUA = "Semua";
    private static final int THUMB_MAX_W = 400;
    private static final int THUMB_MAX_H = 300;
    private static final int PREVIEW_MAX_W = 1400;
    private static final int PREVIEW_MAX_H = 1000;

    private final JFrame halamanSebelumnya;
    private final GaleriInterface galeriDao;

    private final JComboBox<String> cmbKategori;
    private final JLabel lblStatus;
    private final RoundedButton btnRefresh;
    private final JPanel gridContainer;
    private final JScrollPane scrollPane;

    private List<GaleriItem> currentItems = new ArrayList<>();
    private int lastColumnCount = -1;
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
        setMinimumSize(new Dimension(760, 620));
        setSize(1120, 740);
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
                new EmptyBorder(16, 28, 16, 28)
        ));
        header.add(CardPaket.createLogoBadge(), BorderLayout.WEST);

        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        headerActions.setOpaque(false);

        lblStatus = new JLabel("Memuat galeri...");
        lblStatus.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblStatus.setForeground(CardPaket.COLOR_MUTED_TEXT);

        btnRefresh = new RoundedButton("Muat Ulang", CardPaket.COLOR_CREAM, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_BORDER);
        btnRefresh.setPreferredSize(new Dimension(112, 36));
        btnRefresh.addActionListener(e -> loadGalleryData());

        RoundedButton btnKembali = new RoundedButton("← Kembali ke Paket", CardPaket.COLOR_DUSTY_PINK, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_DUSTY_PINK);
        btnKembali.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btnKembali.setHoverForeground(Color.WHITE);
        btnKembali.setPreferredSize(new Dimension(168, 36));
        btnKembali.addActionListener(e -> kembali());

        headerActions.add(lblStatus);
        headerActions.add(btnRefresh);
        headerActions.add(btnKembali);
        header.add(headerActions, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Konten utama
        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setBackground(CardPaket.COLOR_CREAM);
        content.setBorder(new EmptyBorder(26, 28, 32, 28));

        JPanel topStack = new JPanel();
        topStack.setOpaque(false);
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));

        JPanel intro = new JPanel();
        intro.setOpaque(false);
        intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));
        intro.setAlignmentX(LEFT_ALIGNMENT);

        JLabel title = new JLabel("Galeri Portofolio FotoStudio");
        title.setFont(new Font("Serif", Font.BOLD, 30));
        title.setForeground(CardPaket.COLOR_DARK_TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Jelajahi hasil pemotretan studio kami. Klik foto untuk melihat pratinjau berukuran lebih besar.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(CardPaket.COLOR_MUTED_TEXT);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        intro.add(title);
        intro.add(Box.createVerticalStrut(6));
        intro.add(subtitle);

        // Bar filter kategori
        JPanel filterBar = new JPanel(new BorderLayout(12, 0));
        filterBar.setBackground(CardPaket.COLOR_WHITE);
        filterBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(12, 16, 12, 16)
        ));
        filterBar.setAlignmentX(LEFT_ALIGNMENT);
        filterBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filterLeft.setOpaque(false);

        JLabel lblFilter = new JLabel("Kategori:");
        lblFilter.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblFilter.setForeground(CardPaket.COLOR_DARK_TEXT);

        cmbKategori = new JComboBox<>(new String[] { FILTER_SEMUA });
        cmbKategori.setBackground(CardPaket.COLOR_WHITE);
        cmbKategori.setForeground(CardPaket.COLOR_DARK_TEXT);
        cmbKategori.setFont(new Font("SansSerif", Font.PLAIN, 13));
        cmbKategori.setPreferredSize(new Dimension(210, 34));
        cmbKategori.addActionListener(e -> {
            if (!updatingCombo && !busy) {
                loadGalleryData();
            }
        });

        RoundedButton btnSemua = new RoundedButton("Tampilkan Semua", CardPaket.COLOR_CREAM, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_BORDER);
        btnSemua.setPreferredSize(new Dimension(138, 34));
        btnSemua.addActionListener(e -> {
            if (cmbKategori.getItemCount() > 0 && !FILTER_SEMUA.equals(cmbKategori.getSelectedItem())) {
                cmbKategori.setSelectedItem(FILTER_SEMUA);
            } else {
                loadGalleryData();
            }
        });

        filterLeft.add(lblFilter);
        filterLeft.add(cmbKategori);
        filterLeft.add(btnSemua);

        JLabel lblFilterHint = new JLabel("Filter langsung dari database");
        lblFilterHint.setFont(new Font("SansSerif", Font.ITALIC, 12));
        lblFilterHint.setForeground(CardPaket.COLOR_MUTED_TEXT);

        filterBar.add(filterLeft, BorderLayout.WEST);
        filterBar.add(lblFilterHint, BorderLayout.EAST);

        topStack.add(intro);
        topStack.add(Box.createVerticalStrut(16));
        topStack.add(filterBar);
        content.add(topStack, BorderLayout.NORTH);

        // Grid foto responsif
        gridContainer = new JPanel(new GridBagLayout());
        gridContainer.setOpaque(false);

        JPanel gridAlignTop = new JPanel(new BorderLayout());
        gridAlignTop.setOpaque(false);
        gridAlignTop.add(gridContainer, BorderLayout.NORTH);
        content.add(gridAlignTop, BorderLayout.CENTER);

        scrollPane = new JScrollPane(content);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(CardPaket.COLOR_CREAM);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(scrollPane, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footer.setBackground(CardPaket.COLOR_CREAM);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, CardPaket.COLOR_BORDER));
        JLabel footerText = new JLabel(
                "FotoStudio  •  Akses galeri terbuka tanpa login  •  Menampilkan seluruh foto yang tersedia di galeri"
        );
        footerText.setFont(new Font("SansSerif", Font.PLAIN, 12));
        footerText.setForeground(CardPaket.COLOR_MUTED_TEXT);
        footer.add(footerText);
        root.add(footer, BorderLayout.SOUTH);

        scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int cols = computeColumnCount();
                if (cols != lastColumnCount) {
                    renderGallery(currentItems);
                }
            }
        });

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
                    renderGallery(currentItems);
                } catch (Exception ex) {
                    currentItems = new ArrayList<>();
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
        int viewportWidth = scrollPane.getViewport().getWidth();
        if (viewportWidth <= 0) {
            viewportWidth = getWidth();
        }
        int available = Math.max(300, viewportWidth - 56);
        if (available >= 980) {
            return 3;
        }
        if (available >= 660) {
            return 2;
        }
        return 1;
    }

    private void renderGallery(List<GaleriItem> items) {
        gridContainer.removeAll();
        if (items == null || items.isEmpty()) {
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

        for (int i = 0; i < items.size(); i++) {
            GaleriItem item = items.get(i);
            JPanel card = createPhotoCard(item);
            int col = i % cols;
            int row = i / cols;
            gbc.gridx = col;
            gbc.gridy = row;
            gbc.insets = new Insets(
                    row == 0 ? 0 : 10,
                    col == 0 ? 0 : 10,
                    10,
                    col == cols - 1 ? 0 : 10
            );
            gridContainer.add(card, gbc);
        }

        int remainder = items.size() % cols;
        if (remainder != 0) {
            int lastRow = items.size() / cols;
            for (int c = remainder; c < cols; c++) {
                JPanel spacer = new JPanel();
                spacer.setOpaque(false);
                gbc.gridx = c;
                gbc.gridy = lastRow;
                gbc.insets = new Insets(lastRow == 0 ? 0 : 10, 10, 10, c == cols - 1 ? 0 : 10);
                gridContainer.add(spacer, gbc);
            }
        }

        gridContainer.revalidate();
        gridContainer.repaint();
    }

    private JPanel createPhotoCard(GaleriItem item) {
        Galeri g = item.getGaleri();

        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(CardPaket.COLOR_WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(12, 12, 14, 12)
        ));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        String altText = (g.getJudul() != null && !g.getJudul().isBlank()) ? g.getJudul() : "Foto Galeri";
        ImagePanel imgPanel = new ImagePanel(altText);
        imgPanel.setPreferredSize(new Dimension(280, 210));
        ImageCacheUtil.loadIntoImagePanel(g.getGambarPath(), THUMB_MAX_W, THUMB_MAX_H, imgPanel);
        card.add(imgPanel, BorderLayout.NORTH);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBorder(new EmptyBorder(12, 4, 0, 4));

        if (g.getJudul() != null && !g.getJudul().isBlank()) {
            JLabel lblJudul = new JLabel(
                    "<html><div style='width:240px;'>" + CardPaket.escapeHtml(g.getJudul().trim()) + "</div></html>"
            );
            lblJudul.setFont(new Font("Serif", Font.BOLD, 18));
            lblJudul.setForeground(CardPaket.COLOR_DARK_TEXT);
            lblJudul.setAlignmentX(LEFT_ALIGNMENT);
            info.add(lblJudul);
            info.add(Box.createVerticalStrut(4));
        }

        String metaText = buildMetaLine(g.getKategori(), item.getNamaKonsep());
        if (!metaText.isEmpty()) {
            JLabel lblMeta = new JLabel(
                    "<html><div style='width:240px;'>" + CardPaket.escapeHtml(metaText) + "</div></html>"
            );
            lblMeta.setFont(new Font("SansSerif", Font.BOLD, 12));
            lblMeta.setForeground(CardPaket.COLOR_DUSTY_PINK_DARK);
            lblMeta.setAlignmentX(LEFT_ALIGNMENT);
            info.add(lblMeta);
            info.add(Box.createVerticalStrut(4));
        }

        JLabel lblHint = new JLabel("Klik untuk pratinjau lebih besar");
        lblHint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblHint.setForeground(CardPaket.COLOR_MUTED_TEXT);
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
                        BorderFactory.createLineBorder(CardPaket.COLOR_DUSTY_PINK, 1, true),
                        new EmptyBorder(12, 12, 14, 12)
                ));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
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
        dialog.setSize(860, 660);
        dialog.setMinimumSize(new Dimension(560, 460));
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
        root.setBackground(CardPaket.COLOR_CREAM);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        // Panel preview menjaga rasio gambar tetap proporsional; tampilkan cache sementara versi besar dimuat
        BufferedImage initialPreview = ImageCacheUtil.getCached(g.getGambarPath(), PREVIEW_MAX_W, PREVIEW_MAX_H);
        PreviewImagePanel previewPanel = new PreviewImagePanel(
                initialPreview != null ? initialPreview : cachedThumbnail,
                title,
                initialPreview == null
        );
        previewPanel.setBackground(CardPaket.COLOR_WHITE);
        previewPanel.setBorder(BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true));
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

        // Panel informasi bawah & tombol tutup
        JPanel bottom = new JPanel(new BorderLayout(16, 0));
        bottom.setBackground(CardPaket.COLOR_WHITE);
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(14, 18, 14, 18)
        ));

        JPanel metaStack = new JPanel();
        metaStack.setOpaque(false);
        metaStack.setLayout(new BoxLayout(metaStack, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel(title);
        lblJudul.setFont(new Font("Serif", Font.BOLD, 22));
        lblJudul.setForeground(CardPaket.COLOR_DARK_TEXT);
        lblJudul.setAlignmentX(LEFT_ALIGNMENT);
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
            JLabel lblSub = new JLabel(sub.toString());
            lblSub.setFont(new Font("SansSerif", Font.BOLD, 12));
            lblSub.setForeground(CardPaket.COLOR_DUSTY_PINK_DARK);
            lblSub.setAlignmentX(LEFT_ALIGNMENT);
            metaStack.add(lblSub);
        }

        if (g.getDeskripsi() != null && !g.getDeskripsi().isBlank()) {
            metaStack.add(Box.createVerticalStrut(6));
            JLabel lblDesc = new JLabel(
                    "<html><div style='width:580px;'>"
                            + CardPaket.escapeHtml(g.getDeskripsi().trim()) + "</div></html>"
            );
            lblDesc.setFont(new Font("SansSerif", Font.PLAIN, 13));
            lblDesc.setForeground(CardPaket.COLOR_MUTED_TEXT);
            lblDesc.setAlignmentX(LEFT_ALIGNMENT);
            metaStack.add(lblDesc);
        }

        RoundedButton btnTutup = new RoundedButton("Tutup", CardPaket.COLOR_DUSTY_PINK, CardPaket.COLOR_DARK_TEXT, CardPaket.COLOR_DUSTY_PINK);
        btnTutup.setHoverBackground(CardPaket.COLOR_DUSTY_PINK_DARK);
        btnTutup.setHoverForeground(Color.WHITE);
        btnTutup.setPreferredSize(new Dimension(108, 36));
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
        JPanel box = new JPanel();
        box.setBackground(CardPaket.COLOR_WHITE);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CardPaket.COLOR_BORDER, 1, true),
                new EmptyBorder(42, 36, 42, 36)
        ));
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel lblHeading = new JLabel(heading, SwingConstants.CENTER);
        lblHeading.setFont(new Font("Serif", Font.BOLD, 22));
        lblHeading.setForeground(CardPaket.COLOR_DARK_TEXT);
        lblHeading.setAlignmentX(CENTER_ALIGNMENT);

        JLabel lblMsg = new JLabel(
                "<html><div style='text-align:center; width:440px;'>"
                        + CardPaket.escapeHtml(message).replace("\n", "<br>")
                        + "</div></html>",
                SwingConstants.CENTER
        );
        lblMsg.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblMsg.setForeground(CardPaket.COLOR_MUTED_TEXT);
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
                    g2.setColor(CardPaket.COLOR_MUTED_TEXT);
                    g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
                    String msg = loading
                            ? "Memuat pratinjau gambar..."
                            : (failed ? "Gagal memuat gambar: " : "Gambar tidak tersedia: ")
                                    + (altText != null ? altText : "");
                    int sw = g2.getFontMetrics().stringWidth(msg);
                    g2.drawString(msg, (getWidth() - sw) / 2, getHeight() / 2);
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

    private static final class GaleriSnapshot {
        final List<String> kategoriList;
        final List<GaleriItem> items;

        GaleriSnapshot(List<String> kategoriList, List<GaleriItem> items) {
            this.kategoriList = kategoriList;
            this.items = items;
        }
    }
}
