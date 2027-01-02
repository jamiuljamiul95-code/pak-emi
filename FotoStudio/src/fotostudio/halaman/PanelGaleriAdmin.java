package fotostudio.halaman;

import Entity.Galeri;
import Entity.KonsepFoto;
import Entity.PaketFoto;
import Imple.GaleriImple;
import Imple.KonsepFotoImple;
import Imple.PaketFotoImple;
import Interface.GaleriInterface;
import Interface.GaleriInterface.GaleriItem;
import Interface.KonsepFotoInterface;
import Interface.PaketFotoInterface;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.RoundedButton;
import fotostudio.komponen.WrapLayout;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;

/**
 * Panel manajemen Galeri Foto dalam tampilan grid untuk Dashboard Admin (tema Dark Elegant).
 * Menyimpan file gambar di folder {@code uploads/galeri/} dan path relatifnya pada database
 * (bukan BLOB).
 */
public class PanelGaleriAdmin extends JPanel {

    private static final Color COLOR_BG = new Color(0x17, 0x17, 0x19);
    private static final Color COLOR_SIDEBAR = new Color(0x20, 0x20, 0x24);
    private static final Color COLOR_CARD = new Color(0x29, 0x29, 0x2E);
    private static final Color COLOR_BORDER = new Color(0x36, 0x36, 0x3F);
    private static final Color COLOR_WHITE = new Color(0xFF, 0xFF, 0xFF);
    private static final Color COLOR_PINK = new Color(0xD8, 0xA7, 0xA7);
    private static final Color COLOR_MUTED = new Color(0xAA, 0xA6, 0xA6);
    private static final Color COLOR_ERROR = new Color(0xE8, 0x7A, 0x7A);

    private final GaleriInterface galeriDao;
    private final PaketFotoInterface paketDao;
    private final KonsepFotoInterface konsepDao;

    private final JTextField txtCari;
    private final JComboBox<String> cmbKategori;
    private final JLabel lblInfo;
    private final JPanel gridContainer;
    private final RoundedButton btnTambah;
    private List<GaleriItem> cache = new ArrayList<>();
    private boolean busy = false;

    public PanelGaleriAdmin() {
        this(new GaleriImple(), new PaketFotoImple(), new KonsepFotoImple());
    }

    public PanelGaleriAdmin(GaleriInterface galeriDao, PaketFotoInterface paketDao, KonsepFotoInterface konsepDao) {
        this.galeriDao = galeriDao != null ? galeriDao : new GaleriImple();
        this.paketDao = paketDao != null ? paketDao : new PaketFotoImple();
        this.konsepDao = konsepDao != null ? konsepDao : new KonsepFotoImple();

        setLayout(new BorderLayout(0, 12));
        setBackground(COLOR_BG);
        setBorder(new EmptyBorder(20, 24, 22, 24));

        // Bar filter & tombol tambah
        JPanel topBar = createCardPanel(new BorderLayout(12, 8), new EmptyBorder(12, 16, 12, 16));

        JPanel filterLeft = new JPanel(new WrapLayout(FlowLayout.LEFT, 8, 4));
        filterLeft.setOpaque(false);

        txtCari = createTextField("", 16);
        txtCari.setPreferredSize(new Dimension(185, 34));
        txtCari.setMinimumSize(new Dimension(140, 34));
        txtCari.setToolTipText("Cari judul, kategori, atau deskripsi foto");
        txtCari.addActionListener(e -> muatData());

        cmbKategori = new JComboBox<>(new String[] { "Semua Kategori" });
        styleDarkComboBox(cmbKategori);
        cmbKategori.setPreferredSize(new Dimension(170, 34));
        cmbKategori.setMinimumSize(new Dimension(145, 34));
        cmbKategori.addActionListener(e -> {
            if (!busy) {
                muatData();
            }
        });

        RoundedButton btnCari = createButton("Cari", COLOR_SIDEBAR, COLOR_WHITE);
        btnCari.addActionListener(e -> muatData());

        RoundedButton btnReset = createButton("Reset", COLOR_SIDEBAR, COLOR_MUTED);
        btnReset.addActionListener(e -> {
            txtCari.setText("");
            cmbKategori.setSelectedIndex(0);
            muatData();
        });

        filterLeft.add(txtCari);
        filterLeft.add(cmbKategori);
        filterLeft.add(btnCari);
        filterLeft.add(btnReset);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        rightControls.setOpaque(false);
        lblInfo = new JLabel("Memuat galeri...");
        lblInfo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblInfo.setForeground(COLOR_MUTED);
        btnTambah = createButton("+ Tambah Foto", COLOR_PINK, COLOR_BG);
        btnTambah.addActionListener(e -> bukaDialogForm(null));
        rightControls.add(lblInfo);
        rightControls.add(btnTambah);

        JPanel rightWrap = new JPanel(new BorderLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(rightControls, BorderLayout.NORTH);

        topBar.add(filterLeft, BorderLayout.CENTER);
        topBar.add(rightWrap, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Grid foto dalam scroll pane
        gridContainer = new JPanel(new GridLayout(0, 3, 16, 16));
        gridContainer.setBackground(COLOR_BG);

        JPanel gridTopAlign = new JPanel(new BorderLayout());
        gridTopAlign.setBackground(COLOR_BG);
        gridTopAlign.add(gridContainer, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(gridTopAlign);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(COLOR_BG);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
    }

    public void muatData() {
        if (busy) {
            return;
        }
        String kw = txtCari.getText() != null ? txtCari.getText().trim() : "";
        String kat = cmbKategori.getSelectedItem() != null ? cmbKategori.getSelectedItem().toString() : "Semua Kategori";
        setBusy(true);

        SwingWorker<GaleriLoadResult, Void> worker = new SwingWorker<>() {
            @Override
            protected GaleriLoadResult doInBackground() throws SQLException {
                List<String> kategoriList = galeriDao.getDaftarKategori();
                List<GaleriItem> items = galeriDao.findAll(kw, kat);
                return new GaleriLoadResult(kategoriList, items);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    GaleriLoadResult res = get();
                    updateKategoriCombo(res.kategoriList, kat);
                    cache = res.items;
                    renderGrid();
                    lblInfo.setText(cache.size() + " foto");
                } catch (Exception ex) {
                    lblInfo.setText("Gagal memuat galeri");
                    showError(ex, "Gagal memuat data galeri foto dari database.");
                }
            }
        };
        worker.execute();
    }

    private void updateKategoriCombo(List<String> kategoriList, String selected) {
        String prev = selected != null ? selected : "Semua Kategori";
        busy = true;
        try {
            cmbKategori.removeAllItems();
            cmbKategori.addItem("Semua Kategori");
            for (String k : kategoriList) {
                cmbKategori.addItem(k);
            }
            cmbKategori.setSelectedItem(prev);
            if (cmbKategori.getSelectedIndex() < 0) {
                cmbKategori.setSelectedIndex(0);
            }
        } finally {
            busy = false;
        }
    }

    private void renderGrid() {
        gridContainer.removeAll();
        if (cache.isEmpty()) {
            gridContainer.setLayout(new BorderLayout());
            JPanel empty = createCardPanel(new BorderLayout(), new EmptyBorder(40, 24, 40, 24));
            JLabel lbl = new JLabel(
                    "Belum ada foto pada galeri untuk filter ini. Klik '+ Tambah Foto' untuk mengunggah.",
                    SwingConstants.CENTER
            );
            lbl.setFont(new Font("SansSerif", Font.PLAIN, 13));
            lbl.setForeground(COLOR_MUTED);
            empty.add(lbl, BorderLayout.CENTER);
            gridContainer.add(empty, BorderLayout.CENTER);
        } else {
            gridContainer.setLayout(new GridLayout(0, 3, 16, 16));
            for (GaleriItem item : cache) {
                gridContainer.add(createPhotoCard(item));
            }
        }
        gridContainer.revalidate();
        gridContainer.repaint();
    }

    private JPanel createPhotoCard(GaleriItem item) {
        Galeri g = item.getGaleri();
        JPanel card = createCardPanel(new BorderLayout(0, 10), new EmptyBorder(12, 12, 12, 12));

        // Thumbnail preview
        JLabel imgLabel = new JLabel("Memuat...", SwingConstants.CENTER);
        imgLabel.setPreferredSize(new Dimension(220, 150));
        imgLabel.setOpaque(true);
        imgLabel.setBackground(COLOR_SIDEBAR);
        imgLabel.setForeground(COLOR_MUTED);
        imgLabel.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        loadThumbnail(g.getGambarPath(), imgLabel, 240, 145);
        card.add(imgLabel, BorderLayout.NORTH);

        // Info teks
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        JLabel lblJudul = new JLabel(g.getJudul());
        lblJudul.setFont(new Font("Serif", Font.BOLD, 16));
        lblJudul.setForeground(COLOR_WHITE);
        lblJudul.setAlignmentX(LEFT_ALIGNMENT);

        String metaKat = "Kategori: " + (g.getKategori() != null ? g.getKategori() : "Umum");
        JLabel lblKat = new JLabel(metaKat);
        lblKat.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblKat.setForeground(COLOR_PINK);
        lblKat.setAlignmentX(LEFT_ALIGNMENT);

        String relasi = "";
        if (item.getNamaPaket() != null) {
            relasi += "Paket: " + item.getNamaPaket();
        }
        if (item.getNamaKonsep() != null) {
            relasi += (relasi.isEmpty() ? "" : " | ") + "Konsep: " + item.getNamaKonsep();
        }
        JLabel lblRelasi = new JLabel(relasi.isEmpty() ? "Tidak tertaut paket/konsep" : relasi);
        lblRelasi.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblRelasi.setForeground(COLOR_MUTED);
        lblRelasi.setAlignmentX(LEFT_ALIGNMENT);

        String descText = (g.getDeskripsi() != null && !g.getDeskripsi().isBlank())
                ? g.getDeskripsi().trim() : "-";
        JLabel lblDesc = new JLabel("<html><div style='width:200px;'>"
                + CardPaket.escapeHtml(descText) + "</div></html>");
        lblDesc.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblDesc.setForeground(COLOR_MUTED);
        lblDesc.setAlignmentX(LEFT_ALIGNMENT);

        info.add(lblJudul);
        info.add(Box.createVerticalStrut(3));
        info.add(lblKat);
        info.add(Box.createVerticalStrut(3));
        info.add(lblRelasi);
        info.add(Box.createVerticalStrut(4));
        info.add(lblDesc);
        card.add(info, BorderLayout.CENTER);

        // Bar tombol bawah kartu
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);

        RoundedButton btnEdit = createButton("Edit", COLOR_SIDEBAR, COLOR_WHITE);
        btnEdit.setPreferredSize(new Dimension(72, 30));
        btnEdit.addActionListener(e -> bukaDialogForm(item));

        RoundedButton btnHapus = createButton("Hapus", COLOR_ERROR, COLOR_BG);
        btnHapus.setPreferredSize(new Dimension(76, 30));
        btnHapus.addActionListener(e -> hapusFoto(g));

        actions.add(btnEdit);
        actions.add(btnHapus);
        card.add(actions, BorderLayout.SOUTH);

        return card;
    }

    private void bukaDialogForm(GaleriItem existingItem) {
        boolean isEdit = existingItem != null;
        Galeri existing = isEdit ? existingItem.getGaleri() : null;

        setBusy(true);
        SwingWorker<RefData, Void> refLoader = new SwingWorker<>() {
            @Override
            protected RefData doInBackground() throws SQLException {
                return new RefData(paketDao.findAll(), konsepDao.findAll());
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    RefData ref = get();
                    tampilkanDialogForm(existing, ref.paketList, ref.konsepList);
                } catch (Exception ex) {
                    showError(ex, "Gagal memuat daftar paket/konsep untuk formulir galeri.");
                }
            }
        };
        refLoader.execute();
    }

    private void tampilkanDialogForm(Galeri existing, List<PaketFoto> paketList, List<KonsepFoto> konsepList) {
        boolean isEdit = existing != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, isEdit ? "Edit Foto Galeri" : "Tambah Foto Galeri",
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(620, 620);
        dialog.setMinimumSize(new Dimension(540, 560));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(COLOR_BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel(isEdit ? "Edit Foto: " + existing.getJudul() : "Tambah Foto ke Galeri");
        title.setFont(new Font("Serif", Font.BOLD, 21));
        title.setForeground(COLOR_WHITE);
        root.add(title, BorderLayout.NORTH);

        JPanel form = createCardPanel(new GridBagLayout(), new EmptyBorder(16, 18, 16, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(6, 0, 6, 10);

        JTextField txtJudul = createTextField(isEdit ? existing.getJudul() : "", 24);
        JTextField txtKategori = createTextField(isEdit && existing.getKategori() != null ? existing.getKategori() : "Umum", 24);
        JTextArea areaDeskripsi = createTextArea(isEdit && existing.getDeskripsi() != null ? existing.getDeskripsi() : "", 3);

        JComboBox<ComboOption> cmbPaket = new JComboBox<>();
        cmbPaket.addItem(new ComboOption(null, "-- Tidak tertaut paket --"));
        for (PaketFoto p : paketList) {
            ComboOption opt = new ComboOption(p.getIdPaket(), p.getNamaPaket() + (p.isActive() ? "" : " (Nonaktif)"));
            cmbPaket.addItem(opt);
            if (isEdit && existing.getIdPaket() != null && existing.getIdPaket().equals(p.getIdPaket())) {
                cmbPaket.setSelectedItem(opt);
            }
        }
        styleDarkComboBox(cmbPaket);

        JComboBox<ComboOption> cmbKonsep = new JComboBox<>();
        cmbKonsep.addItem(new ComboOption(null, "-- Tidak tertaut konsep --"));
        for (KonsepFoto k : konsepList) {
            ComboOption opt = new ComboOption(k.getIdKonsep(), k.getNamaKonsep() + (k.isActive() ? "" : " (Nonaktif)"));
            cmbKonsep.addItem(opt);
            if (isEdit && existing.getIdKonsep() != null && existing.getIdKonsep().equals(k.getIdKonsep())) {
                cmbKonsep.setSelectedItem(opt);
            }
        }
        styleDarkComboBox(cmbKonsep);

        JTextField txtPath = createTextField(isEdit && existing.getGambarPath() != null ? existing.getGambarPath() : "", 24);
        txtPath.setEditable(false);

        JLabel lblPreview = new JLabel("Belum ada gambar dipilih", SwingConstants.CENTER);
        lblPreview.setPreferredSize(new Dimension(240, 145));
        lblPreview.setOpaque(true);
        lblPreview.setBackground(COLOR_SIDEBAR);
        lblPreview.setForeground(COLOR_MUTED);
        lblPreview.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        if (isEdit && existing.getGambarPath() != null) {
            loadThumbnail(existing.getGambarPath(), lblPreview, 240, 140);
        }

        final File[] pendingFile = new File[1];

        JPanel uploadRow = new JPanel(new BorderLayout(8, 0));
        uploadRow.setOpaque(false);
        uploadRow.add(txtPath, BorderLayout.CENTER);
        RoundedButton btnPilih = createButton("Upload Gambar", COLOR_SIDEBAR, COLOR_WHITE);
        btnPilih.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Pilih Gambar Galeri (JPG/JPEG/PNG maks. 5 MB)");
            chooser.setFileFilter(new FileNameExtensionFilter("Gambar (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                File selected = chooser.getSelectedFile();
                pendingFile[0] = selected;
                txtPath.setText("(Akan diunggah) " + selected.getName());
                loadFilePreview(selected, lblPreview, 240, 140);
            }
        });
        uploadRow.add(btnPilih, BorderLayout.EAST);

        int r = 0;
        addFormRow(form, gbc, r++, "Judul Foto *", txtJudul);
        addFormRow(form, gbc, r++, "Kategori", txtKategori);
        addFormRow(form, gbc, r++, "Paket Terkait", cmbPaket);
        addFormRow(form, gbc, r++, "Konsep Terkait", cmbKonsep);
        addFormRow(form, gbc, r++, "Deskripsi", new JScrollPane(areaDeskripsi));
        addFormRow(form, gbc, r++, "File Gambar *", uploadRow);
        addFormRow(form, gbc, r++, "Pratinjau", lblPreview);

        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(null);
        formScroll.getViewport().setBackground(COLOR_BG);
        root.add(formScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        RoundedButton btnBatal = createButton("Batal", COLOR_CARD, COLOR_WHITE);
        btnBatal.addActionListener(e -> dialog.dispose());
        RoundedButton btnSimpan = createButton(isEdit ? "Simpan Perubahan" : "Simpan Foto", COLOR_PINK, COLOR_BG);
        btnSimpan.addActionListener(e -> {
            String judul = txtJudul.getText().trim();
            if (judul.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Judul foto wajib diisi.", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!isEdit && pendingFile[0] == null) {
                JOptionPane.showMessageDialog(dialog, "Pilih file gambar (JPG/JPEG/PNG maks. 5 MB) terlebih dahulu.",
                        "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String kategori = txtKategori.getText().trim();
            String deskripsi = areaDeskripsi.getText().trim();
            ComboOption optPaket = (ComboOption) cmbPaket.getSelectedItem();
            ComboOption optKonsep = (ComboOption) cmbKonsep.getSelectedItem();

            btnSimpan.setEnabled(false);
            btnBatal.setEnabled(false);

            SwingWorker<Galeri, Void> worker = new SwingWorker<>() {
                @Override
                protected Galeri doInBackground() throws SQLException, IOException {
                    Galeri g = isEdit ? existing : new Galeri();
                    String pathFinal = isEdit ? existing.getGambarPath() : null;
                    if (pendingFile[0] != null) {
                        pathFinal = GaleriImple.simpanGambarGaleri(pendingFile[0]);
                    }
                    g.setJudul(judul);
                    g.setKategori(kategori.isEmpty() ? "Umum" : kategori);
                    g.setDeskripsi(deskripsi.isEmpty() ? null : deskripsi);
                    g.setGambarPath(pathFinal);
                    g.setIdPaket(optPaket != null ? optPaket.id : null);
                    g.setIdKonsep(optKonsep != null ? optKonsep.id : null);
                    if (isEdit) {
                        galeriDao.update(g);
                    } else {
                        galeriDao.insert(g);
                    }
                    return g;
                }

                @Override
                protected void done() {
                    try {
                        Galeri saved = get();
                        dialog.dispose();
                        JOptionPane.showMessageDialog(
                                PanelGaleriAdmin.this,
                                "Foto galeri '" + saved.getJudul() + "' berhasil "
                                        + (isEdit ? "diperbarui." : "ditambahkan ke uploads/galeri/."),
                                "Berhasil",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                        muatData();
                    } catch (Exception ex) {
                        btnSimpan.setEnabled(true);
                        btnBatal.setEnabled(true);
                        showError(ex, "Gagal mengunggah atau menyimpan foto galeri.");
                    }
                }
            };
            worker.execute();
        });
        footer.add(btnBatal);
        footer.add(btnSimpan);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void hapusFoto(Galeri g) {
        if (busy || g == null) {
            return;
        }
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Hapus foto '" + g.getJudul() + "' dari galeri?\n"
                        + "File demo di assets/demo/ tetap aman dan tidak akan dihapus.",
                "Konfirmasi Hapus Foto",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (ok != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true);
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws SQLException {
                return galeriDao.delete(g.getIdGaleri());
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    JOptionPane.showMessageDialog(
                            PanelGaleriAdmin.this,
                            "Foto '" + g.getJudul() + "' berhasil dihapus dari galeri.",
                            "Berhasil",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatData();
                } catch (Exception ex) {
                    showError(ex, "Gagal menghapus foto galeri.");
                }
            }
        };
        worker.execute();
    }

    private void loadThumbnail(String relativePath, JLabel target, int maxW, int maxH) {
        Path p = GaleriImple.resolveExistingFilePath(relativePath);
        if (p == null || !Files.isRegularFile(p)) {
            target.setIcon(null);
            target.setText("Gambar tidak ditemukan");
            return;
        }
        loadFilePreview(p.toFile(), target, maxW, maxH);
    }

    private void loadFilePreview(File file, JLabel target, int maxW, int maxH) {
        if (file == null || !file.isFile()) {
            target.setIcon(null);
            target.setText("Gambar tidak ditemukan");
            return;
        }
        try {
            BufferedImage img = ImageIO.read(file);
            if (img == null) {
                target.setIcon(null);
                target.setText("Format tidak terbaca");
                return;
            }
            double ratio = Math.min((double) maxW / img.getWidth(), (double) maxH / img.getHeight());
            int w = Math.max(1, (int) Math.round(img.getWidth() * ratio));
            int h = Math.max(1, (int) Math.round(img.getHeight() * ratio));
            Image scaled = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
            target.setText(null);
            target.setIcon(new ImageIcon(scaled));
        } catch (IOException ex) {
            target.setIcon(null);
            target.setText("Gagal memuat gambar");
        }
    }

    private void setBusy(boolean value) {
        this.busy = value;
        btnTambah.setEnabled(!value);
    }

    private void showError(Exception ex, String fallback) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        String msg = (cause instanceof IllegalArgumentException || cause instanceof IllegalStateException)
                ? cause.getMessage()
                : (cause instanceof SQLException && cause.getMessage() != null
                && !cause.getMessage().toLowerCase().contains("sql")
                ? cause.getMessage()
                : fallback);
        JOptionPane.showMessageDialog(this, msg, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    private JPanel createCardPanel(java.awt.LayoutManager layout, EmptyBorder border) {
        JPanel p = new JPanel(layout);
        p.setBackground(COLOR_CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                border
        ));
        return p;
    }

    private RoundedButton createButton(String text, Color bg, Color fg) {
        RoundedButton btn = new RoundedButton(text, bg, fg, COLOR_BORDER);
        btn.setHoverBackground(COLOR_PINK);
        btn.setHoverForeground(COLOR_BG);
        btn.setMargin(new Insets(0, 10, 0, 10));
        FontMetrics fm = btn.getFontMetrics(btn.getFont());
        int textWidth = fm != null ? fm.stringWidth(text) : text.length() * 9;
        Dimension size = new Dimension(Math.max(88, textWidth + 44), 34);
        btn.setPreferredSize(size);
        btn.setMinimumSize(size);
        return btn;
    }

    private <T> void styleDarkComboBox(JComboBox<T> combo) {
        combo.setOpaque(true);
        combo.setBackground(COLOR_SIDEBAR);
        combo.setForeground(COLOR_WHITE);
        combo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        combo.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new BasicArrowButton(
                        SwingConstants.SOUTH,
                        COLOR_CARD,
                        COLOR_BORDER,
                        COLOR_PINK,
                        COLOR_CARD
                );
                arrow.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, COLOR_BORDER));
                arrow.setFocusPainted(false);
                return arrow;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(COLOR_SIDEBAR);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }

            @Override
            protected ComboPopup createPopup() {
                BasicComboPopup popup = new BasicComboPopup(comboBox) {
                    @Override
                    protected JScrollPane createScroller() {
                        JScrollPane sp = super.createScroller();
                        sp.getViewport().setBackground(COLOR_SIDEBAR);
                        sp.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1));
                        return sp;
                    }
                };
                popup.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1));
                popup.getList().setBackground(COLOR_SIDEBAR);
                popup.getList().setForeground(COLOR_WHITE);
                popup.getList().setSelectionBackground(COLOR_PINK);
                popup.getList().setSelectionForeground(COLOR_BG);
                return popup;
            }
        });
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                lbl.setOpaque(true);
                lbl.setFont(combo.getFont());
                lbl.setBorder(new EmptyBorder(5, 10, 5, 10));
                if (index == -1) {
                    lbl.setBackground(COLOR_SIDEBAR);
                    lbl.setForeground(COLOR_WHITE);
                } else if (isSelected) {
                    lbl.setBackground(COLOR_PINK);
                    lbl.setForeground(COLOR_BG);
                } else {
                    lbl.setBackground(COLOR_SIDEBAR);
                    lbl.setForeground(COLOR_WHITE);
                }
                return lbl;
            }
        });
    }

    private JTextField createTextField(String value, int cols) {
        JTextField tf = new JTextField(value, cols);
        tf.setBackground(COLOR_SIDEBAR);
        tf.setForeground(COLOR_WHITE);
        tf.setCaretColor(COLOR_PINK);
        tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(5, 10, 5, 10)
        ));
        return tf;
    }

    private JTextArea createTextArea(String value, int rows) {
        JTextArea ta = new JTextArea(value, rows, 24);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        ta.setBackground(COLOR_SIDEBAR);
        ta.setForeground(COLOR_WHITE);
        ta.setCaretColor(COLOR_PINK);
        ta.setFont(new Font("SansSerif", Font.PLAIN, 13));
        ta.setBorder(new EmptyBorder(6, 10, 6, 10));
        return ta;
    }

    private void addFormRow(JPanel form, GridBagConstraints gbc, int row, String label, Component comp) {
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.weightx = 0.25;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
        lbl.setForeground(COLOR_MUTED);
        lbl.setBorder(new EmptyBorder(6, 0, 0, 0));
        form.add(lbl, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.75;
        if (comp instanceof JScrollPane sp) {
            sp.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        }
        form.add(comp, gbc);
    }

    private static final class ComboOption {
        final Integer id;
        final String label;

        ComboOption(Integer id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final class GaleriLoadResult {
        final List<String> kategoriList;
        final List<GaleriItem> items;

        GaleriLoadResult(List<String> kategoriList, List<GaleriItem> items) {
            this.kategoriList = kategoriList;
            this.items = items;
        }
    }

    private static final class RefData {
        final List<PaketFoto> paketList;
        final List<KonsepFoto> konsepList;

        RefData(List<PaketFoto> paketList, List<KonsepFoto> konsepList) {
            this.paketList = paketList;
            this.konsepList = konsepList;
        }
    }
}
