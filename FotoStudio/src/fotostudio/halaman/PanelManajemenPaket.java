package fotostudio.halaman;

import Entity.PaketFoto;
import Imple.PaketFotoImple;
import Interface.PaketFotoInterface;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.io.File;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Panel manajemen Paket Foto untuk Dashboard Admin (tema Dark Elegant).
 * Mendukung daftar, tambah, edit, aktif/nonaktif, dan hapus aman (menolak hapus paket
 * yang sudah digunakan dalam tabel {@code booking}).
 */
public class PanelManajemenPaket extends JPanel {

    private static final Color COLOR_BG = new Color(0x17, 0x17, 0x19);
    private static final Color COLOR_SIDEBAR = new Color(0x20, 0x20, 0x24);
    private static final Color COLOR_CARD = new Color(0x29, 0x29, 0x2E);
    private static final Color COLOR_CARD_ALT = new Color(0x23, 0x23, 0x28);
    private static final Color COLOR_BORDER = new Color(0x36, 0x36, 0x3F);
    private static final Color COLOR_WHITE = new Color(0xFF, 0xFF, 0xFF);
    private static final Color COLOR_PINK = new Color(0xD8, 0xA7, 0xA7);
    private static final Color COLOR_MUTED = new Color(0xAA, 0xA6, 0xA6);
    private static final Color COLOR_SUCCESS = new Color(0x6D, 0xC4, 0x93);
    private static final Color COLOR_ERROR = new Color(0xE8, 0x7A, 0x7A);
    private static final Color COLOR_WARN = new Color(0xE5, 0xBA, 0x6F);

    private final PaketFotoInterface paketDao;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final RoundedButton btnTambah;
    private final RoundedButton btnEdit;
    private final RoundedButton btnToggleAktif;
    private final RoundedButton btnHapus;
    private final JLabel lblInfo;
    private List<PaketFoto> cache = new ArrayList<>();
    private boolean busy = false;

    public PanelManajemenPaket() {
        this(new PaketFotoImple());
    }

    public PanelManajemenPaket(PaketFotoInterface paketDao) {
        this.paketDao = paketDao != null ? paketDao : new PaketFotoImple();
        setLayout(new BorderLayout(0, 14));
        setBackground(COLOR_BG);
        setBorder(new EmptyBorder(20, 24, 22, 24));

        // Bar atas: ringkasan & tombol tambah
        JPanel topBar = createCardPanel(new BorderLayout(12, 0), new EmptyBorder(12, 16, 12, 16));
        lblInfo = new JLabel("Memuat daftar paket foto...");
        lblInfo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblInfo.setForeground(COLOR_MUTED);
        topBar.add(lblInfo, BorderLayout.WEST);

        btnTambah = createButton("+ Tambah Paket", COLOR_PINK, COLOR_BG);
        btnTambah.addActionListener(e -> bukaDialogForm(null));
        topBar.add(btnTambah, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Tabel paket
        tableModel = new DefaultTableModel(new String[] {
            "ID", "Nama Paket", "Harga", "Durasi", "Maks Orang", "Status", "Gambar"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = createTable(tableModel);
        table.getColumnModel().getColumn(0).setPreferredWidth(48);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(85);
        table.getColumnModel().getColumn(4).setPreferredWidth(90);
        table.getColumnModel().getColumn(5).setPreferredWidth(95);
        table.getColumnModel().getColumn(6).setPreferredWidth(210);
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusCellRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        scroll.getViewport().setBackground(COLOR_CARD);
        add(scroll, BorderLayout.CENTER);

        // Bar aksi bawah
        JPanel actionBar = createCardPanel(new FlowLayout(FlowLayout.LEFT, 10, 4), new EmptyBorder(10, 14, 10, 14));
        btnEdit = createButton("Edit Paket", COLOR_SIDEBAR, COLOR_WHITE);
        btnToggleAktif = createButton("Nonaktifkan", COLOR_WARN, COLOR_BG);
        btnHapus = createButton("Hapus Paket", COLOR_ERROR, COLOR_BG);

        btnEdit.addActionListener(e -> {
            PaketFoto sel = getSelected();
            if (sel != null) {
                bukaDialogForm(sel);
            }
        });
        btnToggleAktif.addActionListener(e -> toggleAktif());
        btnHapus.addActionListener(e -> hapusPaket());

        actionBar.add(btnEdit);
        actionBar.add(btnToggleAktif);
        actionBar.add(btnHapus);

        JLabel note = new JLabel("  Paket nonaktif disembunyikan dari pemesanan baru. Paket yang dipakai booking tidak dapat dihapus.");
        note.setFont(new Font("SansSerif", Font.ITALIC, 11));
        note.setForeground(COLOR_MUTED);
        actionBar.add(note);
        add(actionBar, BorderLayout.SOUTH);

        updateButtons();
    }

    public void muatData() {
        if (busy) {
            return;
        }
        setBusy(true);
        SwingWorker<List<PaketFoto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<PaketFoto> doInBackground() throws SQLException {
                return paketDao.findAll();
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    cache = get();
                    tableModel.setRowCount(0);
                    int aktif = 0;
                    for (PaketFoto p : cache) {
                        if (p.isActive()) {
                            aktif++;
                        }
                        tableModel.addRow(new Object[] {
                            p.getIdPaket(),
                            p.getNamaPaket(),
                            CardPaket.formatRupiah(p.getHarga()),
                            p.getDurasiMenit() + " menit",
                            p.getMaksOrang() + " orang",
                            p.isActive() ? "Aktif" : "Nonaktif",
                            p.getGambarPath() != null && !p.getGambarPath().isBlank() ? p.getGambarPath() : "-"
                        });
                    }
                    lblInfo.setText("Total " + cache.size() + " paket foto (" + aktif + " aktif, "
                            + (cache.size() - aktif) + " nonaktif).");
                    updateButtons();
                } catch (Exception ex) {
                    lblInfo.setText("Gagal memuat paket foto.");
                    showError(ex, "Gagal memuat data paket foto dari database.");
                }
            }
        };
        worker.execute();
    }

    private void bukaDialogForm(PaketFoto existing) {
        boolean isEdit = existing != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, isEdit ? "Edit Paket Foto" : "Tambah Paket Foto",
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(600, 620);
        dialog.setMinimumSize(new Dimension(520, 560));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(COLOR_BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel(isEdit ? "Edit Paket: " + existing.getNamaPaket() : "Tambah Paket Foto Baru");
        title.setFont(new Font("Serif", Font.BOLD, 21));
        title.setForeground(COLOR_WHITE);
        root.add(title, BorderLayout.NORTH);

        JPanel form = createCardPanel(new GridBagLayout(), new EmptyBorder(16, 18, 16, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(5, 0, 5, 10);

        JTextField txtNama = createTextField(isEdit ? existing.getNamaPaket() : "");
        JTextField txtHarga = createTextField(isEdit && existing.getHarga() != null
                ? existing.getHarga().stripTrailingZeros().toPlainString() : "");
        JTextField txtDurasi = createTextField(isEdit ? String.valueOf(existing.getDurasiMenit()) : "60");
        JTextField txtMaks = createTextField(isEdit ? String.valueOf(existing.getMaksOrang()) : "4");
        JTextArea areaFasilitas = createTextArea(isEdit ? existing.getFasilitas() : "", 3);
        JTextArea areaDeskripsi = createTextArea(isEdit && existing.getDeskripsi() != null ? existing.getDeskripsi() : "", 3);
        JTextField txtGambar = createTextField(isEdit && existing.getGambarPath() != null ? existing.getGambarPath() : "");
        JCheckBox chkAktif = new JCheckBox("Paket Aktif (ditampilkan ke pelanggan)", !isEdit || existing.isActive());
        chkAktif.setOpaque(false);
        chkAktif.setForeground(COLOR_WHITE);
        chkAktif.setFont(new Font("SansSerif", Font.PLAIN, 13));

        int r = 0;
        addFormRow(form, gbc, r++, "Nama Paket *", txtNama);
        addFormRow(form, gbc, r++, "Harga (Rp) *", txtHarga);
        addFormRow(form, gbc, r++, "Durasi (menit) *", txtDurasi);
        addFormRow(form, gbc, r++, "Maks. Orang *", txtMaks);
        addFormRow(form, gbc, r++, "Fasilitas *", new JScrollPane(areaFasilitas));
        addFormRow(form, gbc, r++, "Deskripsi", new JScrollPane(areaDeskripsi));

        JPanel pathRow = new JPanel(new BorderLayout(8, 0));
        pathRow.setOpaque(false);
        pathRow.add(txtGambar, BorderLayout.CENTER);
        RoundedButton btnBrowse = createButton("Pilih File", COLOR_SIDEBAR, COLOR_WHITE);
        btnBrowse.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Pilih Gambar Paket");
            chooser.setFileFilter(new FileNameExtensionFilter("Gambar (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));
            File demoDir = resolveDemoDir();
            if (demoDir.isDirectory()) {
                chooser.setCurrentDirectory(demoDir);
            }
            if (chooser.showOpenDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                File selected = chooser.getSelectedFile();
                txtGambar.setText(toRelativeOrAbsolutePath(selected));
            }
        });
        pathRow.add(btnBrowse, BorderLayout.EAST);
        addFormRow(form, gbc, r++, "Path Gambar", pathRow);

        gbc.gridx = 1;
        gbc.gridy = r;
        gbc.weightx = 1.0;
        form.add(chkAktif, gbc);

        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(null);
        formScroll.getViewport().setBackground(COLOR_BG);
        root.add(formScroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        RoundedButton btnBatal = createButton("Batal", COLOR_CARD, COLOR_WHITE);
        btnBatal.addActionListener(e -> dialog.dispose());
        RoundedButton btnSimpan = createButton(isEdit ? "Simpan Perubahan" : "Tambah Paket", COLOR_PINK, COLOR_BG);
        btnSimpan.addActionListener(e -> {
            try {
                PaketFoto p = isEdit ? existing : new PaketFoto();
                String nama = txtNama.getText().trim();
                if (nama.isEmpty()) {
                    throw new IllegalArgumentException("Nama paket wajib diisi.");
                }
                BigDecimal harga = parseHarga(txtHarga.getText());
                int durasi = parsePositiveInt(txtDurasi.getText(), "Durasi pemotretan");
                int maks = parsePositiveInt(txtMaks.getText(), "Maksimal jumlah orang");
                String fasilitas = areaFasilitas.getText().trim();
                if (fasilitas.isEmpty()) {
                    throw new IllegalArgumentException("Fasilitas paket wajib diisi.");
                }
                String deskripsi = areaDeskripsi.getText().trim();
                String gambar = txtGambar.getText().trim();

                p.setNamaPaket(nama);
                p.setHarga(harga);
                p.setDurasiMenit(durasi);
                p.setMaksOrang(maks);
                p.setFasilitas(fasilitas);
                p.setDeskripsi(deskripsi.isEmpty() ? null : deskripsi);
                p.setGambarPath(gambar.isEmpty() ? null : gambar);
                p.setActive(chkAktif.isSelected());

                btnSimpan.setEnabled(false);
                btnBatal.setEnabled(false);
                SwingWorker<Void, Void> worker = new SwingWorker<>() {
                    @Override
                    protected Void doInBackground() throws SQLException {
                        if (isEdit) {
                            paketDao.update(p);
                        } else {
                            paketDao.insert(p);
                        }
                        return null;
                    }

                    @Override
                    protected void done() {
                        try {
                            get();
                            dialog.dispose();
                            JOptionPane.showMessageDialog(
                                    PanelManajemenPaket.this,
                                    "Paket foto '" + p.getNamaPaket() + "' berhasil "
                                            + (isEdit ? "diperbarui." : "ditambahkan."),
                                    "Berhasil",
                                    JOptionPane.INFORMATION_MESSAGE
                            );
                            muatData();
                        } catch (Exception ex) {
                            btnSimpan.setEnabled(true);
                            btnBatal.setEnabled(true);
                            showError(ex, "Gagal menyimpan paket foto.");
                        }
                    }
                };
                worker.execute();
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(dialog, ex.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
            }
        });
        footer.add(btnBatal);
        footer.add(btnSimpan);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private void toggleAktif() {
        PaketFoto p = getSelected();
        if (p == null || busy) {
            return;
        }
        boolean targetActive = !p.isActive();
        String label = targetActive ? "Mengaktifkan" : "Menonaktifkan";
        int ok = JOptionPane.showConfirmDialog(
                this,
                (targetActive ? "Aktifkan" : "Nonaktifkan") + " paket foto '" + p.getNamaPaket() + "'?\n"
                        + (targetActive
                        ? "Paket akan tampil kembali untuk pemesanan baru."
                        : "Paket tidak akan tampil untuk pemesanan baru, namun riwayat booking lama tetap aman."),
                "Konfirmasi Status Paket",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (ok != JOptionPane.YES_OPTION) {
            return;
        }
        setBusy(true);
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws SQLException {
                return paketDao.setActive(p.getIdPaket(), targetActive);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    JOptionPane.showMessageDialog(
                            PanelManajemenPaket.this,
                            "Paket '" + p.getNamaPaket() + "' berhasil "
                                    + (targetActive ? "diaktifkan." : "dinonaktifkan."),
                            "Berhasil",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatData();
                } catch (Exception ex) {
                    showError(ex, "Gagal " + label.toLowerCase() + " paket foto.");
                }
            }
        };
        worker.execute();
    }

    private void hapusPaket() {
        PaketFoto p = getSelected();
        if (p == null || busy) {
            return;
        }
        setBusy(true);
        SwingWorker<Boolean, Void> cekWorker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws SQLException {
                return paketDao.isDipakaiBooking(p.getIdPaket());
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    boolean dipakai = get();
                    if (dipakai) {
                        JOptionPane.showMessageDialog(
                                PanelManajemenPaket.this,
                                "Paket foto '" + p.getNamaPaket()
                                        + "' tidak dapat dihapus karena sudah pernah digunakan dalam booking.\n"
                                        + "Silakan gunakan tombol Nonaktifkan agar tidak muncul pada pemesanan baru.",
                                "Tidak Dapat Dihapus",
                                JOptionPane.WARNING_MESSAGE
                        );
                        return;
                    }
                    int ok = JOptionPane.showConfirmDialog(
                            PanelManajemenPaket.this,
                            "Hapus permanen paket foto '" + p.getNamaPaket() + "'?\n"
                                    + "Tindakan ini hanya diizinkan karena paket belum pernah dipakai booking.",
                            "Konfirmasi Hapus Paket",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE
                    );
                    if (ok != JOptionPane.YES_OPTION) {
                        return;
                    }
                    setBusy(true);
                    SwingWorker<Boolean, Void> delWorker = new SwingWorker<>() {
                        @Override
                        protected Boolean doInBackground() throws SQLException {
                            return paketDao.delete(p.getIdPaket());
                        }

                        @Override
                        protected void done() {
                            setBusy(false);
                            try {
                                get();
                                JOptionPane.showMessageDialog(
                                        PanelManajemenPaket.this,
                                        "Paket foto '" + p.getNamaPaket() + "' berhasil dihapus.",
                                        "Berhasil",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                muatData();
                            } catch (Exception ex) {
                                showError(ex, "Gagal menghapus paket foto.");
                            }
                        }
                    };
                    delWorker.execute();
                } catch (Exception ex) {
                    showError(ex, "Gagal memeriksa relasi booking paket foto.");
                }
            }
        };
        cekWorker.execute();
    }

    private PaketFoto getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= cache.size()) {
            return null;
        }
        return cache.get(row);
    }

    private void updateButtons() {
        PaketFoto sel = getSelected();
        boolean has = sel != null && !busy;
        btnTambah.setEnabled(!busy);
        btnEdit.setEnabled(has);
        btnToggleAktif.setEnabled(has);
        btnHapus.setEnabled(has);
        if (sel != null) {
            btnToggleAktif.setText(sel.isActive() ? "Nonaktifkan" : "Aktifkan");
            btnToggleAktif.setBackground(sel.isActive() ? COLOR_WARN : COLOR_SUCCESS);
        } else {
            btnToggleAktif.setText("Nonaktifkan");
            btnToggleAktif.setBackground(COLOR_WARN);
        }
    }

    private void setBusy(boolean value) {
        this.busy = value;
        updateButtons();
    }

    private BigDecimal parseHarga(String raw) {
        String cleaned = raw != null ? raw.trim().replace(".", "").replace(",", ".") : "";
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException("Harga paket wajib diisi.");
        }
        try {
            BigDecimal val = new BigDecimal(cleaned);
            if (val.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Harga paket tidak boleh negatif.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Format harga tidak valid. Masukkan angka saja.");
        }
    }

    private int parsePositiveInt(String raw, String fieldLabel) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + " wajib diisi.");
        }
        try {
            int val = Integer.parseInt(raw.trim());
            if (val < 1) {
                throw new IllegalArgumentException(fieldLabel + " minimal 1.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldLabel + " harus berupa bilangan bulat.");
        }
    }

    private File resolveDemoDir() {
        File direct = new File("assets/demo");
        if (direct.isDirectory()) {
            return direct;
        }
        File nested = new File("FotoStudio/assets/demo");
        return nested.isDirectory() ? nested : new File(".");
    }

    private String toRelativeOrAbsolutePath(File file) {
        String normalized = file.getPath().replace('\\', '/');
        int idxAssets = normalized.indexOf("assets/");
        if (idxAssets >= 0) {
            return normalized.substring(idxAssets);
        }
        int idxUploads = normalized.indexOf("uploads/");
        if (idxUploads >= 0) {
            return normalized.substring(idxUploads);
        }
        return normalized;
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
        btn.setPreferredSize(new Dimension(Math.max(120, text.length() * 8 + 26), 34));
        return btn;
    }

    private JTextField createTextField(String value) {
        JTextField tf = new JTextField(value);
        tf.setBackground(COLOR_SIDEBAR);
        tf.setForeground(COLOR_WHITE);
        tf.setCaretColor(COLOR_PINK);
        tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(6, 10, 6, 10)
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

    private JTable createTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setBackground(COLOR_CARD);
        t.setForeground(COLOR_WHITE);
        t.setGridColor(COLOR_BORDER);
        t.setRowHeight(32);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setSelectionBackground(new Color(0x45, 0x36, 0x39));
        t.setSelectionForeground(COLOR_WHITE);
        t.setFont(new Font("SansSerif", Font.PLAIN, 12));
        t.setFillsViewportHeight(true);

        JTableHeader header = t.getTableHeader();
        header.setBackground(COLOR_SIDEBAR);
        header.setForeground(COLOR_PINK);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER));
        header.setPreferredSize(new Dimension(0, 34));

        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel,
                                                           boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
                if (!isSel) {
                    c.setBackground(row % 2 == 0 ? COLOR_CARD : COLOR_CARD_ALT);
                    c.setForeground(COLOR_WHITE);
                }
                if (c instanceof JLabel l) {
                    l.setBorder(new EmptyBorder(0, 8, 0, 8));
                }
                return c;
            }
        });
        return t;
    }

    private static final class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel,
                                                       boolean hasFocus, int row, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
            String txt = val != null ? val.toString() : "";
            l.setHorizontalAlignment(CENTER);
            l.setFont(new Font("SansSerif", Font.BOLD, 11));
            if (!isSel) {
                l.setBackground(row % 2 == 0 ? COLOR_CARD : COLOR_CARD_ALT);
                l.setForeground("Aktif".equals(txt) ? COLOR_SUCCESS : COLOR_ERROR);
            }
            return l;
        }
    }
}
