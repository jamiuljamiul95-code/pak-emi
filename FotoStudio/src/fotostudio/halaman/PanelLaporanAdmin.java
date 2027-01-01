package fotostudio.halaman;

import Entity.Transaksi.JenisTransaksi;
import Entity.Transaksi.StatusTransaksi;
import Imple.LaporanImple;
import Interface.LaporanInterface;
import Interface.LaporanInterface.BarisLaporanBooking;
import Interface.LaporanInterface.BarisLaporanTransaksi;
import Interface.LaporanInterface.PeriodeLaporan;
import Interface.LaporanInterface.RingkasanLaporanBooking;
import Interface.LaporanInterface.RingkasanLaporanPendapatan;
import Koneksi.Koneksi;
import fotostudio.komponen.CardPaket;
import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * Panel admin Laporan Booking &amp; Laporan Pendapatan (tema Dark Elegant).
 * Mendukung filter: Hari Ini, Minggu Ini, Bulan Ini, dan Rentang Tanggal Khusus (YYYY-MM-DD).
 */
public class PanelLaporanAdmin extends JPanel {

    private static final Color COLOR_BG = new Color(0x17, 0x17, 0x19);
    private static final Color COLOR_SIDEBAR = new Color(0x20, 0x20, 0x24);
    private static final Color COLOR_CARD = new Color(0x29, 0x29, 0x2E);
    private static final Color COLOR_BORDER = new Color(0x36, 0x36, 0x3F);
    private static final Color COLOR_WHITE = new Color(0xFF, 0xFF, 0xFF);
    private static final Color COLOR_PINK = new Color(0xD8, 0xA7, 0xA7);
    private static final Color COLOR_MUTED = new Color(0xAA, 0xA6, 0xA6);
    private static final Color COLOR_SUCCESS = new Color(0x7B, 0xC4, 0x9C);
    private static final Color COLOR_WARN = new Color(0xE5, 0xBA, 0x6F);
    private static final Color COLOR_ERROR = new Color(0xE8, 0x7A, 0x7A);

    private static final DateTimeFormatter FMT_INPUT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter FMT_DT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private static final DateTimeFormatter FMT_TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final LaporanInterface laporanDao;

    // Filter periode
    private final JComboBox<PeriodeLaporan> cmbPeriode;
    private final JTextField txtMulai;
    private final JTextField txtSelesai;
    private final RoundedButton btnTerapkan;
    private final JLabel lblRentangAktif;

    // Tab Booking
    private final JLabel lblTotalBooking;
    private final JLabel lblBookingDiterima;
    private final JLabel lblBookingMenunggu;
    private final JLabel lblBookingDibatalkan;
    private final JLabel lblBookingSelesai;
    private final DefaultTableModel modelBooking;

    // Tab Pendapatan
    private final JLabel lblTotalBayar;
    private final JLabel lblTotalBayarSub;
    private final JLabel lblTotalRefund;
    private final JLabel lblTotalRefundSub;
    private final JLabel lblPendapatanBersih;
    private final JLabel lblCatatanRefundPending;
    private final DefaultTableModel modelTransaksi;

    private boolean syncingFilter = false;
    private boolean busy = false;

    public PanelLaporanAdmin() {
        this(new LaporanImple());
    }

    public PanelLaporanAdmin(LaporanInterface laporanDao) {
        this.laporanDao = laporanDao != null ? laporanDao : new LaporanImple();

        setLayout(new BorderLayout(0, 14));
        setBackground(COLOR_BG);
        setBorder(new EmptyBorder(20, 24, 22, 24));

        // Filter bar periode
        JPanel filterBar = createCardPanel(new BorderLayout(12, 0), new EmptyBorder(12, 16, 12, 16));
        JPanel filterControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterControls.setOpaque(false);

        JLabel lblFilter = new JLabel("Periode:");
        lblFilter.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblFilter.setForeground(COLOR_MUTED);

        cmbPeriode = new JComboBox<>(PeriodeLaporan.values());
        cmbPeriode.setSelectedItem(PeriodeLaporan.BULAN_INI);
        cmbPeriode.setBackground(COLOR_SIDEBAR);
        cmbPeriode.setForeground(COLOR_WHITE);
        cmbPeriode.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cmbPeriode.setPreferredSize(new Dimension(145, 32));

        LocalDate[] awalBulan = LaporanImple.hitungRentangPeriode(
                PeriodeLaporan.BULAN_INI, LocalDate.now(Koneksi.APP_ZONE));
        txtMulai = createTextField(awalBulan[0].format(FMT_INPUT), 10);
        txtSelesai = createTextField(awalBulan[1].format(FMT_INPUT), 10);
        txtMulai.setToolTipText("Format YYYY-MM-DD");
        txtSelesai.setToolTipText("Format YYYY-MM-DD");

        JLabel lblDari = new JLabel("Dari");
        lblDari.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblDari.setForeground(COLOR_MUTED);
        JLabel lblSd = new JLabel("s/d");
        lblSd.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblSd.setForeground(COLOR_MUTED);

        btnTerapkan = createButton("Terapkan", COLOR_PINK, COLOR_BG);
        btnTerapkan.setPreferredSize(new Dimension(98, 32));

        cmbPeriode.addActionListener(e -> {
            if (syncingFilter) {
                return;
            }
            PeriodeLaporan dipilih = (PeriodeLaporan) cmbPeriode.getSelectedItem();
            if (dipilih != null && dipilih != PeriodeLaporan.KUSTOM) {
                LocalDate[] range = LaporanImple.hitungRentangPeriode(dipilih, LocalDate.now(Koneksi.APP_ZONE));
                syncingFilter = true;
                try {
                    txtMulai.setText(range[0].format(FMT_INPUT));
                    txtSelesai.setText(range[1].format(FMT_INPUT));
                } finally {
                    syncingFilter = false;
                }
                muatData();
            }
            updateDateFieldState();
        });

        btnTerapkan.addActionListener(e -> {
            cmbPeriode.setSelectedItem(PeriodeLaporan.KUSTOM);
            muatData();
        });
        txtMulai.addActionListener(e -> btnTerapkan.doClick());
        txtSelesai.addActionListener(e -> btnTerapkan.doClick());

        filterControls.add(lblFilter);
        filterControls.add(cmbPeriode);
        filterControls.add(Box.createHorizontalStrut(6));
        filterControls.add(lblDari);
        filterControls.add(txtMulai);
        filterControls.add(lblSd);
        filterControls.add(txtSelesai);
        filterControls.add(btnTerapkan);

        lblRentangAktif = new JLabel("Menyiapkan laporan...");
        lblRentangAktif.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblRentangAktif.setForeground(COLOR_PINK);

        filterBar.add(filterControls, BorderLayout.WEST);
        filterBar.add(lblRentangAktif, BorderLayout.EAST);
        add(filterBar, BorderLayout.NORTH);

        // Tabs: Laporan Booking & Laporan Pendapatan
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(COLOR_SIDEBAR);
        tabs.setForeground(COLOR_WHITE);
        tabs.setFont(new Font("SansSerif", Font.BOLD, 13));

        // --- Tab A: Laporan Booking ---
        JPanel tabBooking = new JPanel(new BorderLayout(0, 14));
        tabBooking.setBackground(COLOR_BG);
        tabBooking.setBorder(new EmptyBorder(14, 0, 0, 0));

        JPanel kpiBooking = new JPanel(new GridLayout(1, 5, 12, 0));
        kpiBooking.setOpaque(false);
        lblTotalBooking = new JLabel("0");
        lblBookingDiterima = new JLabel("0");
        lblBookingMenunggu = new JLabel("0");
        lblBookingDibatalkan = new JLabel("0");
        lblBookingSelesai = new JLabel("0");

        kpiBooking.add(createKpiCard("Total Booking", lblTotalBooking, COLOR_WHITE, "Dibuat pada periode"));
        kpiBooking.add(createKpiCard("Diterima", lblBookingDiterima, COLOR_SUCCESS, "Status DITERIMA"));
        kpiBooking.add(createKpiCard("Menunggu Konfirmasi", lblBookingMenunggu, COLOR_WARN, "Belum diputuskan"));
        kpiBooking.add(createKpiCard("Dibatalkan", lblBookingDibatalkan, COLOR_ERROR, "Status DIBATALKAN"));
        kpiBooking.add(createKpiCard("Selesai", lblBookingSelesai, COLOR_PINK, "Sesi tuntas"));
        tabBooking.add(kpiBooking, BorderLayout.NORTH);

        String[] colsBooking = {
            "Kode Booking", "Tgl Dibuat", "Pelanggan", "No. HP", "Paket / Konsep",
            "Jadwal Sesi", "Total Harga", "Status Booking", "Status Pembayaran"
        };
        modelBooking = createReadOnlyModel(colsBooking);
        JTable tblBooking = createStyledTable(modelBooking);
        tabBooking.add(wrapTableCard("Daftar Booking Sesuai Periode", tblBooking), BorderLayout.CENTER);

        // --- Tab B: Laporan Pendapatan ---
        JPanel tabPendapatan = new JPanel(new BorderLayout(0, 12));
        tabPendapatan.setBackground(COLOR_BG);
        tabPendapatan.setBorder(new EmptyBorder(14, 0, 0, 0));

        JPanel topPendapatan = new JPanel();
        topPendapatan.setOpaque(false);
        topPendapatan.setLayout(new BoxLayout(topPendapatan, BoxLayout.Y_AXIS));

        JPanel kpiPendapatan = new JPanel(new GridLayout(1, 3, 14, 0));
        kpiPendapatan.setOpaque(false);
        kpiPendapatan.setAlignmentX(LEFT_ALIGNMENT);

        lblTotalBayar = new JLabel("Rp 0");
        lblTotalBayarSub = new JLabel("0 pembayaran terverifikasi");
        lblTotalRefund = new JLabel("Rp 0");
        lblTotalRefundSub = new JLabel("0 refund selesai");
        lblPendapatanBersih = new JLabel("Rp 0");

        kpiPendapatan.add(createKpiCardDynamicSub(
                "Pembayaran Terverifikasi", lblTotalBayar, COLOR_SUCCESS, lblTotalBayarSub));
        kpiPendapatan.add(createKpiCardDynamicSub(
                "Refund Selesai", lblTotalRefund, COLOR_ERROR, lblTotalRefundSub));
        kpiPendapatan.add(createKpiCard(
                "Pendapatan Bersih", lblPendapatanBersih, COLOR_PINK, "Terverifikasi dikurangi refund selesai"));

        JPanel infoBanner = new JPanel(new BorderLayout());
        infoBanner.setBackground(COLOR_SIDEBAR);
        infoBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        infoBanner.setAlignmentX(LEFT_ALIGNMENT);
        lblCatatanRefundPending = new JLabel(
                "Hanya pembayaran DISETUJUI dan refund SELESAI yang memengaruhi pendapatan bersih "
                        + "(tidak ada penghitungan ganda DP/pelunasan)."
        );
        lblCatatanRefundPending.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblCatatanRefundPending.setForeground(COLOR_MUTED);
        infoBanner.add(lblCatatanRefundPending, BorderLayout.CENTER);

        topPendapatan.add(kpiPendapatan);
        topPendapatan.add(Box.createVerticalStrut(10));
        topPendapatan.add(infoBanner);
        tabPendapatan.add(topPendapatan, BorderLayout.NORTH);

        String[] colsTrx = {
            "Waktu Transaksi", "Kode Transaksi", "Kode Booking", "Pelanggan",
            "Jenis", "Metode", "Nominal", "Status Transaksi",
            "Status Booking", "Status Pembayaran", "Keterangan"
        };
        modelTransaksi = createReadOnlyModel(colsTrx);
        JTable tblTransaksi = createStyledTable(modelTransaksi);
        tabPendapatan.add(wrapTableCard("Rincian Buku Besar Transaksi Periode", tblTransaksi), BorderLayout.CENTER);

        tabs.addTab("Laporan Booking", tabBooking);
        tabs.addTab("Laporan Pendapatan", tabPendapatan);
        add(tabs, BorderLayout.CENTER);

        updateDateFieldState();
    }

    public void muatData() {
        if (busy) {
            return;
        }
        LocalDate[] range = parseValidatedRange();
        if (range == null) {
            return;
        }
        LocalDate mulai = range[0];
        LocalDate selesai = range[1];

        busy = true;
        btnTerapkan.setEnabled(false);
        lblRentangAktif.setText("Memuat periode " + mulai.format(FMT_DATE) + " s/d " + selesai.format(FMT_DATE) + "...");

        SwingWorker<LaporanPayload, Void> worker = new SwingWorker<>() {
            @Override
            protected LaporanPayload doInBackground() throws SQLException {
                RingkasanLaporanBooking rb = laporanDao.getRingkasanBooking(mulai, selesai);
                List<BarisLaporanBooking> listBooking = laporanDao.getDaftarBookingPeriode(mulai, selesai);
                RingkasanLaporanPendapatan rp = laporanDao.getRingkasanPendapatan(mulai, selesai);
                List<BarisLaporanTransaksi> listTrx = laporanDao.getRincianTransaksiPeriode(mulai, selesai);
                return new LaporanPayload(rb, listBooking, rp, listTrx);
            }

            @Override
            protected void done() {
                busy = false;
                btnTerapkan.setEnabled(true);
                try {
                    LaporanPayload p = get();
                    applyBooking(p.ringkasanBooking, p.daftarBooking);
                    applyPendapatan(p.ringkasanPendapatan, p.rincianTransaksi);
                    lblRentangAktif.setText("Periode: " + mulai.format(FMT_DATE)
                            + (mulai.equals(selesai) ? "" : " s/d " + selesai.format(FMT_DATE)));
                } catch (Exception ex) {
                    lblRentangAktif.setText("Gagal memuat laporan");
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String msg = (cause instanceof IllegalArgumentException)
                            ? cause.getMessage()
                            : "Gagal memuat data laporan dari database.";
                    JOptionPane.showMessageDialog(PanelLaporanAdmin.this, msg, "Peringatan",
                            JOptionPane.WARNING_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void applyBooking(RingkasanLaporanBooking rb, List<BarisLaporanBooking> rows) {
        lblTotalBooking.setText(String.valueOf(rb.getTotalBooking()));
        lblBookingDiterima.setText(String.valueOf(rb.getDiterima()));
        lblBookingMenunggu.setText(String.valueOf(rb.getMenungguKonfirmasi()));
        lblBookingDibatalkan.setText(String.valueOf(rb.getDibatalkan()));
        lblBookingSelesai.setText(String.valueOf(rb.getSelesai()));

        modelBooking.setRowCount(0);
        for (BarisLaporanBooking b : rows) {
            String paketKonsep = b.getNamaPaket()
                    + (b.getNamaKonsep() != null ? " / " + b.getNamaKonsep() : "");
            String jadwal = (b.getTanggalPemotretan() != null ? b.getTanggalPemotretan().format(FMT_DATE) : "-")
                    + " "
                    + (b.getJamMulai() != null ? b.getJamMulai().format(FMT_TIME) : "")
                    + "-"
                    + (b.getJamSelesai() != null ? b.getJamSelesai().format(FMT_TIME) : "");
            modelBooking.addRow(new Object[] {
                b.getKodeBooking(),
                b.getCreatedAt() != null ? b.getCreatedAt().format(FMT_DT) : "-",
                b.getNamaPelanggan(),
                b.getNoHpPelanggan(),
                paketKonsep,
                jadwal.trim(),
                CardPaket.formatRupiah(b.getTotalHarga()),
                b.getStatusBooking().getLabel(),
                b.getStatusPembayaran().getLabel()
            });
        }
    }

    private void applyPendapatan(RingkasanLaporanPendapatan rp, List<BarisLaporanTransaksi> rows) {
        lblTotalBayar.setText(CardPaket.formatRupiah(rp.getTotalPembayaranTerverifikasi()));
        lblTotalBayarSub.setText(rp.getJumlahPembayaranTerverifikasi() + " pembayaran DISETUJUI");
        lblTotalRefund.setText(CardPaket.formatRupiah(rp.getTotalRefundSelesai()));
        lblTotalRefundSub.setText(rp.getJumlahRefundSelesai() + " refund SELESAI");
        lblPendapatanBersih.setText(CardPaket.formatRupiah(rp.getPendapatanBersih()));

        if (rp.getJumlahRefundBelumSelesai() > 0) {
            lblCatatanRefundPending.setForeground(COLOR_WARN);
            lblCatatanRefundPending.setText(
                    "Info: Ada " + rp.getJumlahRefundBelumSelesai()
                            + " refund berstatus MENUNGGU/DIPROSES senilai "
                            + CardPaket.formatRupiah(rp.getNominalRefundBelumSelesai())
                            + " pada periode ini — BELUM mengurangi pendapatan bersih hingga ditandai SELESAI."
            );
        } else {
            lblCatatanRefundPending.setForeground(COLOR_MUTED);
            lblCatatanRefundPending.setText(
                    "Hanya pembayaran DISETUJUI dan refund SELESAI yang memengaruhi pendapatan bersih "
                            + "(tidak ada refund MENUNGGU/DIPROSES pada periode ini)."
            );
        }

        modelTransaksi.setRowCount(0);
        for (BarisLaporanTransaksi t : rows) {
            modelTransaksi.addRow(new Object[] {
                t.getTanggalTransaksi() != null ? t.getTanggalTransaksi().format(FMT_DT) : "-",
                t.getKodeTransaksi(),
                t.getKodeBooking(),
                t.getNamaPelanggan(),
                formatJenis(t.getJenisTransaksi()),
                t.getMetode(),
                CardPaket.formatRupiah(t.getNominal()),
                formatStatusTransaksi(t.getStatusTransaksi()),
                t.getStatusBooking().getLabel(),
                t.getStatusPembayaran().getLabel(),
                t.getKeterangan() != null ? t.getKeterangan() : "-"
            });
        }
    }

    private String formatJenis(JenisTransaksi jenis) {
        if (jenis == null) {
            return "-";
        }
        return jenis == JenisTransaksi.PEMBAYARAN ? "Pembayaran" : "Refund";
    }

    private String formatStatusTransaksi(StatusTransaksi status) {
        if (status == null) {
            return "-";
        }
        return switch (status) {
            case BERHASIL -> "Berhasil";
            case DIPROSES -> "Diproses";
            case DITOLAK -> "Ditolak";
        };
    }

    private LocalDate[] parseValidatedRange() {
        PeriodeLaporan dipilih = (PeriodeLaporan) cmbPeriode.getSelectedItem();
        if (dipilih != null && dipilih != PeriodeLaporan.KUSTOM) {
            return LaporanImple.hitungRentangPeriode(dipilih, LocalDate.now(Koneksi.APP_ZONE));
        }
        try {
            LocalDate mulai = LocalDate.parse(txtMulai.getText().trim(), FMT_INPUT);
            LocalDate selesai = LocalDate.parse(txtSelesai.getText().trim(), FMT_INPUT);
            if (selesai.isBefore(mulai)) {
                JOptionPane.showMessageDialog(
                        this,
                        "Tanggal selesai tidak boleh lebih awal dari tanggal mulai.",
                        "Validasi Tanggal",
                        JOptionPane.WARNING_MESSAGE
                );
                return null;
            }
            return new LocalDate[] { mulai, selesai };
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Format tanggal tidak valid. Gunakan format YYYY-MM-DD (contoh: 2026-05-01).",
                    "Validasi Tanggal",
                    JOptionPane.WARNING_MESSAGE
            );
            return null;
        }
    }

    private void updateDateFieldState() {
        boolean custom = cmbPeriode.getSelectedItem() == PeriodeLaporan.KUSTOM;
        txtMulai.setEditable(true);
        txtSelesai.setEditable(true);
        Color border = custom ? COLOR_PINK : COLOR_BORDER;
        txtMulai.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1, true),
                new EmptyBorder(5, 8, 5, 8)
        ));
        txtSelesai.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1, true),
                new EmptyBorder(5, 8, 5, 8)
        ));
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, Color accent, String subtitle) {
        JLabel sub = new JLabel(subtitle);
        return createKpiCardDynamicSub(title, valueLabel, accent, sub);
    }

    private JPanel createKpiCardDynamicSub(String title, JLabel valueLabel, Color accent, JLabel subLabel) {
        JPanel card = createCardPanel(new BorderLayout(0, 6), new EmptyBorder(14, 16, 14, 16));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTitle.setForeground(COLOR_MUTED);

        valueLabel.setFont(new Font("Serif", Font.BOLD, 24));
        valueLabel.setForeground(accent);

        subLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        subLabel.setForeground(COLOR_MUTED);

        card.add(lblTitle, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        card.add(subLabel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel wrapTableCard(String title, JTable table) {
        JPanel card = createCardPanel(new BorderLayout(0, 10), new EmptyBorder(14, 16, 14, 16));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Serif", Font.BOLD, 17));
        lblTitle.setForeground(COLOR_WHITE);
        card.add(lblTitle, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        sp.getViewport().setBackground(COLOR_SIDEBAR);
        card.add(sp, BorderLayout.CENTER);
        return card;
    }

    private DefaultTableModel createReadOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setBackground(COLOR_SIDEBAR);
        table.setForeground(COLOR_WHITE);
        table.setGridColor(COLOR_BORDER);
        table.setRowHeight(30);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setSelectionBackground(new Color(0x41, 0x34, 0x34));
        table.setSelectionForeground(COLOR_WHITE);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setBackground(COLOR_CARD);
        table.getTableHeader().setForeground(COLOR_PINK);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        table.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                c.setBackground(isSelected ? new Color(0x41, 0x34, 0x34)
                        : (row % 2 == 0 ? COLOR_SIDEBAR : COLOR_CARD));
                c.setForeground(COLOR_WHITE);
                setBorder(new EmptyBorder(0, 8, 0, 8));
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
        return table;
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
        btn.setHoverBackground(COLOR_WHITE);
        btn.setHoverForeground(COLOR_BG);
        return btn;
    }

    private JTextField createTextField(String value, int cols) {
        JTextField tf = new JTextField(value, cols);
        tf.setBackground(COLOR_SIDEBAR);
        tf.setForeground(COLOR_WHITE);
        tf.setCaretColor(COLOR_PINK);
        tf.setFont(new Font("SansSerif", Font.PLAIN, 12));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(5, 8, 5, 8)
        ));
        return tf;
    }

    private static final class LaporanPayload {
        final RingkasanLaporanBooking ringkasanBooking;
        final List<BarisLaporanBooking> daftarBooking;
        final RingkasanLaporanPendapatan ringkasanPendapatan;
        final List<BarisLaporanTransaksi> rincianTransaksi;

        LaporanPayload(RingkasanLaporanBooking ringkasanBooking, List<BarisLaporanBooking> daftarBooking,
                RingkasanLaporanPendapatan ringkasanPendapatan, List<BarisLaporanTransaksi> rincianTransaksi) {
            this.ringkasanBooking = ringkasanBooking;
            this.daftarBooking = daftarBooking;
            this.ringkasanPendapatan = ringkasanPendapatan;
            this.rincianTransaksi = rincianTransaksi;
        }
    }
}
