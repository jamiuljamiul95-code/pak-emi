package fotostudio.halaman;

import Entity.KonsepFoto;
import Imple.KonsepFotoImple;
import Interface.KonsepFotoInterface;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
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
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Panel manajemen Konsep Foto untuk Dashboard Admin (tema Dark Elegant).
 * Mendukung daftar, tambah, edit, aktif/nonaktif, upload gambar aman ke
 * {@code uploads/konsep/} (JPG/JPEG/PNG maks 5 MB), dan hapus aman.
 */
public class PanelManajemenKonsep extends JPanel {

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

    private final KonsepFotoInterface konsepDao;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final RoundedButton btnTambah;
    private final RoundedButton btnEdit;
    private final RoundedButton btnToggleAktif;
    private final RoundedButton btnHapus;
    private final JLabel lblInfo;
    private List<KonsepFoto> cache = new ArrayList<>();
    private boolean busy = false;

    public PanelManajemenKonsep() {
        this(new KonsepFotoImple());
    }

    public PanelManajemenKonsep(KonsepFotoInterface konsepDao) {
        this.konsepDao = konsepDao != null ? konsepDao : new KonsepFotoImple();
        setLayout(new BorderLayout(0, 14));
        setBackground(COLOR_BG);
        setBorder(new EmptyBorder(20, 24, 22, 24));

        // Bar atas
        JPanel topBar = createCardPanel(new BorderLayout(12, 0), new EmptyBorder(12, 16, 12, 16));
        lblInfo = new JLabel("Memuat daftar konsep foto...");
        lblInfo.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblInfo.setForeground(COLOR_MUTED);
        topBar.add(lblInfo, BorderLayout.WEST);

        btnTambah = createButton("+ Tambah Konsep", COLOR_PINK, COLOR_BG);
        btnTambah.addActionListener(e -> bukaDialogForm(null));
        topBar.add(btnTambah, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Tabel konsep
        tableModel = new DefaultTableModel(new String[] {
            "ID", "Nama Konsep", "Deskripsi", "Status", "Path Gambar"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = createTable(tableModel);
        table.getColumnModel().getColumn(0).setPreferredWidth(48);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(260);
        table.getColumnModel().getColumn(3).setPreferredWidth(95);
        table.getColumnModel().getColumn(4).setPreferredWidth(220);
        table.getColumnModel().getColumn(3).setCellRenderer(new StatusCellRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        scroll.getViewport().setBackground(COLOR_CARD);
        add(scroll, BorderLayout.CENTER);

        // Bar aksi bawah
        JPanel actionBar = createCardPanel(new FlowLayout(FlowLayout.LEFT, 10, 4), new EmptyBorder(10, 14, 10, 14));
        btnEdit = createButton("Edit Konsep", COLOR_SIDEBAR, COLOR_WHITE);
        btnToggleAktif = createButton("Nonaktifkan", COLOR_WARN, COLOR_BG);
        btnHapus = createButton("Hapus Konsep", COLOR_ERROR, COLOR_BG);

        btnEdit.addActionListener(e -> {
            KonsepFoto sel = getSelected();
            if (sel != null) {
                bukaDialogForm(sel);
            }
        });
        btnToggleAktif.addActionListener(e -> toggleAktif());
        btnHapus.addActionListener(e -> hapusKonsep());

        actionBar.add(btnEdit);
        actionBar.add(btnToggleAktif);
        actionBar.add(btnHapus);

        JLabel note = new JLabel("  Gambar upload disimpan aman di uploads/konsep/ (JPG/JPEG/PNG maks. 5 MB).");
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
        SwingWorker<List<KonsepFoto>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<KonsepFoto> doInBackground() throws SQLException {
                return konsepDao.findAll();
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    cache = get();
                    tableModel.setRowCount(0);
                    int aktif = 0;
                    for (KonsepFoto k : cache) {
                        if (k.isActive()) {
                            aktif++;
                        }
                        tableModel.addRow(new Object[] {
                            k.getIdKonsep(),
                            k.getNamaKonsep(),
                            k.getDeskripsi() != null && !k.getDeskripsi().isBlank() ? k.getDeskripsi() : "-",
                            k.isActive() ? "Aktif" : "Nonaktif",
                            k.getGambarPath() != null && !k.getGambarPath().isBlank() ? k.getGambarPath() : "-"
                        });
                    }
                    lblInfo.setText("Total " + cache.size() + " konsep foto (" + aktif + " aktif, "
                            + (cache.size() - aktif) + " nonaktif).");
                    updateButtons();
                } catch (Exception ex) {
                    lblInfo.setText("Gagal memuat konsep foto.");
                    showError(ex, "Gagal memuat data konsep foto dari database.");
                }
            }
        };
        worker.execute();
    }

    private void bukaDialogForm(KonsepFoto existing) {
        boolean isEdit = existing != null;
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, isEdit ? "Edit Konsep Foto" : "Tambah Konsep Foto",
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(580, 560);
        dialog.setMinimumSize(new Dimension(500, 500));
        dialog.setLocationRelativeTo(this);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(COLOR_BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel title = new JLabel(isEdit ? "Edit Konsep: " + existing.getNamaKonsep() : "Tambah Konsep Foto Baru");
        title.setFont(new Font("Serif", Font.BOLD, 21));
        title.setForeground(COLOR_WHITE);
        root.add(title, BorderLayout.NORTH);

        JPanel form = createCardPanel(new GridBagLayout(), new EmptyBorder(16, 18, 16, 18));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(6, 0, 6, 10);

        JTextField txtNama = createTextField(isEdit ? existing.getNamaKonsep() : "");
        JTextArea areaDeskripsi = createTextArea(isEdit && existing.getDeskripsi() != null ? existing.getDeskripsi() : "", 4);
        JTextField txtGambar = createTextField(isEdit && existing.getGambarPath() != null ? existing.getGambarPath() : "");
        txtGambar.setEditable(false);

        JLabel lblPreview = new JLabel("Belum ada gambar", SwingConstants.CENTER);
        lblPreview.setPreferredSize(new Dimension(200, 130));
        lblPreview.setOpaque(true);
        lblPreview.setBackground(COLOR_SIDEBAR);
        lblPreview.setForeground(COLOR_MUTED);
        lblPreview.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        if (isEdit && existing.getGambarPath() != null && !existing.getGambarPath().isBlank()) {
            loadPreview(resolveExistingFile(existing.getGambarPath()), lblPreview);
        }

        final File[] pendingUpload = new File[1];

        JPanel uploadRow = new JPanel(new BorderLayout(8, 0));
        uploadRow.setOpaque(false);
        uploadRow.add(txtGambar, BorderLayout.CENTER);
        RoundedButton btnPilih = createButton("Upload Gambar", COLOR_SIDEBAR, COLOR_WHITE);
        btnPilih.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Pilih Gambar Konsep (JPG/JPEG/PNG maks. 5 MB)");
            chooser.setFileFilter(new FileNameExtensionFilter("Gambar (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));
            if (chooser.showOpenDialog(dialog) == JFileChooser.APPROVE_OPTION) {
                File selected = chooser.getSelectedFile();
                pendingUpload[0] = selected;
                txtGambar.setText("(Akan diupload) " + selected.getName());
                loadPreview(selected, lblPreview);
            }
        });
        uploadRow.add(btnPilih, BorderLayout.EAST);

        JCheckBox chkAktif = new JCheckBox("Konsep Aktif (tersedia saat booking baru)", !isEdit || existing.isActive());
        chkAktif.setOpaque(false);
        chkAktif.setForeground(COLOR_WHITE);
        chkAktif.setFont(new Font("SansSerif", Font.PLAIN, 13));

        int r = 0;
        addFormRow(form, gbc, r++, "Nama Konsep *", txtNama);
        addFormRow(form, gbc, r++, "Deskripsi", new JScrollPane(areaDeskripsi));
        addFormRow(form, gbc, r++, "Gambar Konsep", uploadRow);
        addFormRow(form, gbc, r++, "Pratinjau", lblPreview);

        gbc.gridx = 1;
        gbc.gridy = r;
        gbc.weightx = 1.0;
        form.add(chkAktif, gbc);

        root.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        RoundedButton btnBatal = createButton("Batal", COLOR_CARD, COLOR_WHITE);
        btnBatal.addActionListener(e -> dialog.dispose());
        RoundedButton btnSimpan = createButton(isEdit ? "Simpan Perubahan" : "Tambah Konsep", COLOR_PINK, COLOR_BG);
        btnSimpan.addActionListener(e -> {
            String nama = txtNama.getText().trim();
            if (nama.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Nama konsep wajib diisi.", "Validasi", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String deskripsi = areaDeskripsi.getText().trim();
            boolean aktif = chkAktif.isSelected();
            btnSimpan.setEnabled(false);
            btnBatal.setEnabled(false);

            SwingWorker<KonsepFoto, Void> worker = new SwingWorker<>() {
                @Override
                protected KonsepFoto doInBackground() throws SQLException, IOException {
                    KonsepFoto k = isEdit ? existing : new KonsepFoto();
                    String pathGambar = isEdit ? existing.getGambarPath() : null;
                    if (pendingUpload[0] != null) {
                        pathGambar = KonsepFotoImple.simpanGambarKonsep(pendingUpload[0]);
                    }
                    k.setNamaKonsep(nama);
                    k.setDeskripsi(deskripsi.isEmpty() ? null : deskripsi);
                    k.setGambarPath(pathGambar);
                    k.setActive(aktif);
                    if (isEdit) {
                        konsepDao.update(k);
                    } else {
                        konsepDao.insert(k);
                    }
                    return k;
                }

                @Override
                protected void done() {
                    try {
                        KonsepFoto saved = get();
                        dialog.dispose();
                        JOptionPane.showMessageDialog(
                                PanelManajemenKonsep.this,
                                "Konsep foto '" + saved.getNamaKonsep() + "' berhasil "
                                        + (isEdit ? "diperbarui." : "ditambahkan."),
                                "Berhasil",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                        muatData();
                    } catch (Exception ex) {
                        btnSimpan.setEnabled(true);
                        btnBatal.setEnabled(true);
                        showError(ex, "Gagal menyimpan konsep foto.");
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

    private void toggleAktif() {
        KonsepFoto k = getSelected();
        if (k == null || busy) {
            return;
        }
        boolean targetActive = !k.isActive();
        int ok = JOptionPane.showConfirmDialog(
                this,
                (targetActive ? "Aktifkan" : "Nonaktifkan") + " konsep foto '" + k.getNamaKonsep() + "'?",
                "Konfirmasi Status Konsep",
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
                return konsepDao.setActive(k.getIdKonsep(), targetActive);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    JOptionPane.showMessageDialog(
                            PanelManajemenKonsep.this,
                            "Konsep '" + k.getNamaKonsep() + "' berhasil "
                                    + (targetActive ? "diaktifkan." : "dinonaktifkan."),
                            "Berhasil",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatData();
                } catch (Exception ex) {
                    showError(ex, "Gagal mengubah status konsep foto.");
                }
            }
        };
        worker.execute();
    }

    private void hapusKonsep() {
        KonsepFoto k = getSelected();
        if (k == null || busy) {
            return;
        }
        setBusy(true);
        SwingWorker<Boolean, Void> cekWorker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws SQLException {
                return konsepDao.isDipakaiBooking(k.getIdKonsep());
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    if (get()) {
                        JOptionPane.showMessageDialog(
                                PanelManajemenKonsep.this,
                                "Konsep foto '" + k.getNamaKonsep()
                                        + "' tidak dapat dihapus karena masih digunakan dalam booking.\n"
                                        + "Silakan nonaktifkan konsep ini agar riwayat booking tetap utuh.",
                                "Tidak Dapat Dihapus",
                                JOptionPane.WARNING_MESSAGE
                        );
                        return;
                    }
                    int ok = JOptionPane.showConfirmDialog(
                            PanelManajemenKonsep.this,
                            "Hapus permanen konsep foto '" + k.getNamaKonsep() + "'?",
                            "Konfirmasi Hapus Konsep",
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
                            return konsepDao.delete(k.getIdKonsep());
                        }

                        @Override
                        protected void done() {
                            setBusy(false);
                            try {
                                get();
                                JOptionPane.showMessageDialog(
                                        PanelManajemenKonsep.this,
                                        "Konsep foto '" + k.getNamaKonsep() + "' berhasil dihapus.",
                                        "Berhasil",
                                        JOptionPane.INFORMATION_MESSAGE
                                );
                                muatData();
                            } catch (Exception ex) {
                                showError(ex, "Gagal menghapus konsep foto.");
                            }
                        }
                    };
                    delWorker.execute();
                } catch (Exception ex) {
                    showError(ex, "Gagal memeriksa relasi booking konsep foto.");
                }
            }
        };
        cekWorker.execute();
    }

    private File resolveExistingFile(String relPath) {
        File f = new File(relPath);
        if (f.exists()) {
            return f;
        }
        return new File("FotoStudio", relPath);
    }

    private void loadPreview(File file, JLabel target) {
        if (file == null || !file.isFile()) {
            target.setIcon(null);
            target.setText("File tidak ditemukan");
            return;
        }
        try {
            BufferedImage img = ImageIO.read(file);
            if (img == null) {
                target.setIcon(null);
                target.setText("Format gambar tidak terbaca");
                return;
            }
            Image scaled = img.getScaledInstance(190, 120, Image.SCALE_SMOOTH);
            target.setText(null);
            target.setIcon(new ImageIcon(scaled));
        } catch (IOException ex) {
            target.setIcon(null);
            target.setText("Gagal memuat pratinjau");
        }
    }

    private KonsepFoto getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= cache.size()) {
            return null;
        }
        return cache.get(row);
    }

    private void updateButtons() {
        KonsepFoto sel = getSelected();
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
