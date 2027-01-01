package fotostudio.halaman;

import Entity.Jadwal.StatusSlot;
import Imple.JadwalImple;
import Interface.JadwalInterface;
import Interface.JadwalInterface.JadwalSlotAdminItem;
import Koneksi.Koneksi;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

/**
 * Panel manajemen Jadwal Studio untuk Dashboard Admin (tema Dark Elegant).
 * Menampilkan seluruh slot operasional (09:00–17:00, WITA) per tanggal,
 * mendukung penutupan slot tersedia dengan alasan wajib dan pembukaan kembali slot tertutup.
 */
public class PanelManajemenJadwal extends JPanel {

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

    private static final DateTimeFormatter FMT_ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter FMT_TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final JadwalInterface jadwalDao;
    private final JTextField txtTanggal;
    private final JLabel lblSummary;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final RoundedButton btnTutupSlot;
    private final RoundedButton btnBukaSlot;
    private List<JadwalSlotAdminItem> cache = new ArrayList<>();
    private LocalDate tanggalAktif = LocalDate.now(Koneksi.APP_ZONE);
    private boolean busy = false;

    public PanelManajemenJadwal() {
        this(new JadwalImple());
    }

    public PanelManajemenJadwal(JadwalInterface jadwalDao) {
        this.jadwalDao = jadwalDao != null ? jadwalDao : new JadwalImple();
        setLayout(new BorderLayout(0, 14));
        setBackground(COLOR_BG);
        setBorder(new EmptyBorder(20, 24, 22, 24));

        // Bar atas: pilih tanggal & ringkasan slot
        JPanel topBar = createCardPanel(new BorderLayout(12, 0), new EmptyBorder(12, 16, 12, 16));
        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterLeft.setOpaque(false);

        JLabel lblTgl = new JLabel("Tanggal (YYYY-MM-DD):");
        lblTgl.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTgl.setForeground(COLOR_MUTED);

        txtTanggal = new JTextField(tanggalAktif.format(FMT_ISO), 11);
        txtTanggal.setBackground(COLOR_SIDEBAR);
        txtTanggal.setForeground(COLOR_WHITE);
        txtTanggal.setCaretColor(COLOR_PINK);
        txtTanggal.setFont(new Font("SansSerif", Font.BOLD, 13));
        txtTanggal.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(5, 10, 5, 10)
        ));
        txtTanggal.addActionListener(e -> muatDariInputTanggal());

        RoundedButton btnMuat = createButton("Muat Jadwal", COLOR_PINK, COLOR_BG);
        btnMuat.addActionListener(e -> muatDariInputTanggal());

        RoundedButton btnHariIni = createButton("Hari Ini", COLOR_SIDEBAR, COLOR_WHITE);
        btnHariIni.addActionListener(e -> {
            LocalDate now = LocalDate.now(Koneksi.APP_ZONE);
            txtTanggal.setText(now.format(FMT_ISO));
            muatData(now);
        });

        RoundedButton btnBesok = createButton("Besok", COLOR_SIDEBAR, COLOR_WHITE);
        btnBesok.addActionListener(e -> {
            LocalDate besok = LocalDate.now(Koneksi.APP_ZONE).plusDays(1);
            txtTanggal.setText(besok.format(FMT_ISO));
            muatData(besok);
        });

        filterLeft.add(lblTgl);
        filterLeft.add(txtTanggal);
        filterLeft.add(btnMuat);
        filterLeft.add(btnHariIni);
        filterLeft.add(btnBesok);

        lblSummary = new JLabel("Memuat jadwal...");
        lblSummary.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblSummary.setForeground(COLOR_PINK);

        topBar.add(filterLeft, BorderLayout.WEST);
        topBar.add(lblSummary, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // Tabel slot per jam
        tableModel = new DefaultTableModel(new String[] {
            "Jam Mulai", "Jam Selesai", "Status Slot", "Kode Booking", "Pelanggan", "Status Booking", "Keterangan / Alasan"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = createTable(tableModel);
        table.getColumnModel().getColumn(0).setPreferredWidth(85);
        table.getColumnModel().getColumn(1).setPreferredWidth(85);
        table.getColumnModel().getColumn(2).setPreferredWidth(105);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(140);
        table.getColumnModel().getColumn(6).setPreferredWidth(240);
        table.getColumnModel().getColumn(2).setCellRenderer(new SlotStatusRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        scroll.getViewport().setBackground(COLOR_CARD);
        add(scroll, BorderLayout.CENTER);

        // Bar aksi bawah
        JPanel actionBar = createCardPanel(new FlowLayout(FlowLayout.LEFT, 10, 4), new EmptyBorder(10, 14, 10, 14));
        btnTutupSlot = createButton("Tutup Slot", COLOR_ERROR, COLOR_BG);
        btnBukaSlot = createButton("Buka Kembali Slot", COLOR_SUCCESS, COLOR_BG);

        btnTutupSlot.addActionListener(e -> aksiTutupSlot());
        btnBukaSlot.addActionListener(e -> aksiBukaSlot());

        actionBar.add(btnTutupSlot);
        actionBar.add(btnBukaSlot);

        JLabel note = new JLabel("  Slot berstatus DIBOOKING dilindungi dan tidak dapat ditutup secara manual.");
        note.setFont(new Font("SansSerif", Font.ITALIC, 11));
        note.setForeground(COLOR_MUTED);
        actionBar.add(note);
        add(actionBar, BorderLayout.SOUTH);

        updateButtons();
    }

    public void muatData() {
        muatData(tanggalAktif);
    }

    private void muatDariInputTanggal() {
        String raw = txtTanggal.getText() != null ? txtTanggal.getText().trim() : "";
        try {
            LocalDate parsed = LocalDate.parse(raw, FMT_ISO);
            muatData(parsed);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Format tanggal tidak valid. Gunakan format YYYY-MM-DD (contoh: 2027-01-15).",
                    "Validasi Tanggal",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    private void muatData(LocalDate tanggal) {
        if (busy || tanggal == null) {
            return;
        }
        this.tanggalAktif = tanggal;
        txtTanggal.setText(tanggal.format(FMT_ISO));
        setBusy(true);

        SwingWorker<List<JadwalSlotAdminItem>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<JadwalSlotAdminItem> doInBackground() throws SQLException {
                return jadwalDao.getDaftarJadwalOperasionalAdmin(tanggal);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    cache = get();
                    tableModel.setRowCount(0);
                    int tersedia = 0;
                    int dibooking = 0;
                    int ditutup = 0;
                    for (JadwalSlotAdminItem item : cache) {
                        StatusSlot st = item.getStatusSlot();
                        if (st == StatusSlot.TERSEDIA) {
                            tersedia++;
                        } else if (st == StatusSlot.DIBOOKING) {
                            dibooking++;
                        } else if (st == StatusSlot.DITUTUP) {
                            ditutup++;
                        }
                        tableModel.addRow(new Object[] {
                            item.getJamMulai() != null ? item.getJamMulai().format(FMT_TIME) : "-",
                            item.getJamSelesai() != null ? item.getJamSelesai().format(FMT_TIME) : "-",
                            st != null ? st.name() : "-",
                            item.getKodeBooking() != null ? item.getKodeBooking() : "-",
                            item.getNamaPelanggan() != null ? item.getNamaPelanggan() : "-",
                            item.getStatusBooking() != null ? item.getStatusBooking() : "-",
                            item.getKeterangan() != null && !item.getKeterangan().isBlank() ? item.getKeterangan() : "-"
                        });
                    }
                    lblSummary.setText("Tersedia: " + tersedia + "  |  Dibooking: " + dibooking + "  |  Ditutup: " + ditutup);
                    updateButtons();
                } catch (Exception ex) {
                    lblSummary.setText("Gagal memuat jadwal");
                    showError(ex, "Gagal memuat jadwal studio dari database.");
                }
            }
        };
        worker.execute();
    }

    private void aksiTutupSlot() {
        JadwalSlotAdminItem item = getSelected();
        if (item == null || busy) {
            return;
        }
        if (item.getStatusSlot() == StatusSlot.DIBOOKING || item.getIdBooking() != null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Slot ini sudah dibooking oleh pelanggan dan tidak dapat ditutup secara manual.",
                    "Slot Dilindungi",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        String jam = item.getJamMulai().format(FMT_TIME) + " - " + item.getJamSelesai().format(FMT_TIME) + " WITA";
        String alasan = JOptionPane.showInputDialog(
                this,
                "Masukkan alasan penutupan slot " + item.getTanggal().format(FMT_ISO) + " (" + jam + "):",
                "Tutup Slot Studio",
                JOptionPane.QUESTION_MESSAGE
        );
        if (alasan == null) {
            return;
        }
        String alasanBersih = alasan.trim();
        if (alasanBersih.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Alasan penutupan slot wajib diisi.",
                    "Validasi",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        setBusy(true);
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws SQLException {
                jadwalDao.tutupSlot(item.getTanggal(), item.getJamMulai(), item.getJamSelesai(), alasanBersih);
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    JOptionPane.showMessageDialog(
                            PanelManajemenJadwal.this,
                            "Slot " + jam + " berhasil ditutup.\nAlasan: " + alasanBersih,
                            "Slot Ditutup",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatData(item.getTanggal());
                } catch (Exception ex) {
                    showError(ex, "Gagal menutup slot jadwal.");
                }
            }
        };
        worker.execute();
    }

    private void aksiBukaSlot() {
        JadwalSlotAdminItem item = getSelected();
        if (item == null || busy) {
            return;
        }
        if (item.getStatusSlot() != StatusSlot.DITUTUP || item.getIdJadwal() == null) {
            return;
        }
        String jam = item.getJamMulai().format(FMT_TIME) + " - " + item.getJamSelesai().format(FMT_TIME) + " WITA";
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Buka kembali slot " + item.getTanggal().format(FMT_ISO) + " (" + jam + ") agar dapat dipesan pelanggan?",
                "Konfirmasi Buka Kembali Slot",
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
                return jadwalDao.bukaKembaliSlot(item.getIdJadwal());
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    JOptionPane.showMessageDialog(
                            PanelManajemenJadwal.this,
                            "Slot " + jam + " berhasil dibuka kembali dan tersedia untuk pemesanan.",
                            "Slot Dibuka",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    muatData(item.getTanggal());
                } catch (Exception ex) {
                    showError(ex, "Gagal membuka kembali slot jadwal.");
                }
            }
        };
        worker.execute();
    }

    private JadwalSlotAdminItem getSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= cache.size()) {
            return null;
        }
        return cache.get(row);
    }

    private void updateButtons() {
        JadwalSlotAdminItem sel = getSelected();
        boolean canClose = sel != null && !busy
                && sel.getStatusSlot() == StatusSlot.TERSEDIA
                && sel.getIdBooking() == null;
        boolean canOpen = sel != null && !busy
                && sel.getStatusSlot() == StatusSlot.DITUTUP
                && sel.getIdJadwal() != null
                && sel.getIdBooking() == null;
        btnTutupSlot.setEnabled(canClose);
        btnBukaSlot.setEnabled(canOpen);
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
        btn.setPreferredSize(new Dimension(Math.max(100, text.length() * 8 + 24), 34));
        return btn;
    }

    private JTable createTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setBackground(COLOR_CARD);
        t.setForeground(COLOR_WHITE);
        t.setGridColor(COLOR_BORDER);
        t.setRowHeight(34);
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

    private static final class SlotStatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSel,
                                                       boolean hasFocus, int row, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(tbl, val, isSel, hasFocus, row, col);
            String txt = val != null ? val.toString() : "";
            l.setHorizontalAlignment(CENTER);
            l.setFont(new Font("SansSerif", Font.BOLD, 11));
            if (!isSel) {
                l.setBackground(row % 2 == 0 ? COLOR_CARD : COLOR_CARD_ALT);
                if ("TERSEDIA".equals(txt)) {
                    l.setForeground(COLOR_SUCCESS);
                } else if ("DIBOOKING".equals(txt)) {
                    l.setForeground(COLOR_WARN);
                } else {
                    l.setForeground(COLOR_ERROR);
                }
            }
            return l;
        }
    }
}
