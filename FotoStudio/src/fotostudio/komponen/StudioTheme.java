package fotostudio.komponen;

import fotostudio.komponen.CardPaket.RoundedButton;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Design system terpusat bergaya <b>Modern Elegant</b> untuk seluruh halaman
 * pelanggan dan admin FotoStudio (palet hitam/charcoal, cream, putih, dan dusty pink).
 *
 * <p>Komponen dan factory di kelas ini dibuat murni Java Swing agar konsisten,
 * responsif, dan mudah dipasangkan ke form yang dibuat di NetBeans GUI Builder.</p>
 */
public final class StudioTheme {

    // === Palet Utama: Hitam/Charcoal, Cream, Putih, Dusty Pink ===
    public static final Color COLOR_CHARCOAL = new Color(0x1E, 0x1C, 0x1C);
    public static final Color COLOR_CHARCOAL_SOFT = new Color(0x2A, 0x27, 0x27);
    public static final Color COLOR_CHARCOAL_HOVER = new Color(0x36, 0x32, 0x32);
    public static final Color COLOR_CHARCOAL_BORDER = new Color(0x3A, 0x35, 0x35);

    public static final Color COLOR_CREAM = new Color(0xF7, 0xF2, 0xEB);
    public static final Color COLOR_CREAM_SOFT = new Color(0xFC, 0xF9, 0xF5);
    public static final Color COLOR_WHITE = new Color(0xFF, 0xFF, 0xFF);

    public static final Color COLOR_DUSTY_PINK = new Color(0xD8, 0xA7, 0xA7);
    public static final Color COLOR_DUSTY_PINK_DARK = new Color(0xC2, 0x8A, 0x8A);
    public static final Color COLOR_DUSTY_PINK_SOFT = new Color(0xF1, 0xE3, 0xE2);

    public static final Color COLOR_TEXT_DARK = new Color(0x29, 0x25, 0x25);
    public static final Color COLOR_TEXT_MUTED = new Color(0x77, 0x71, 0x6F);
    public static final Color COLOR_TEXT_ON_DARK = new Color(0xF5, 0xF2, 0xEE);
    public static final Color COLOR_TEXT_MUTED_ON_DARK = new Color(0xB6, 0xAE, 0xAB);

    public static final Color COLOR_BORDER = new Color(0xE8, 0xDF, 0xD6);
    public static final Color COLOR_BORDER_STRONG = new Color(0xD7, 0xCB, 0xC0);

    // === Warna Status Semantik (kontras tinggi di atas kartu putih/cream) ===
    public static final Color COLOR_SUCCESS = new Color(0x2F, 0x76, 0x4E);
    public static final Color COLOR_SUCCESS_BG = new Color(0xE7, 0xF4, 0xEC);
    public static final Color COLOR_WARN = new Color(0x95, 0x5E, 0x14);
    public static final Color COLOR_WARN_BG = new Color(0xFB, 0xF1, 0xDF);
    public static final Color COLOR_DANGER = new Color(0xB0, 0x3E, 0x3E);
    public static final Color COLOR_DANGER_BG = new Color(0xFB, 0xEA, 0xEA);
    public static final Color COLOR_INFO = new Color(0x2F, 0x5D, 0x8A);
    public static final Color COLOR_INFO_BG = new Color(0xEA, 0xF2, 0xFA);
    public static final Color COLOR_NEUTRAL = new Color(0x63, 0x5D, 0x5B);
    public static final Color COLOR_NEUTRAL_BG = new Color(0xEF, 0xEA, 0xE4);

    // === Breakpoint Responsif Desktop ===
    public static final int BREAKPOINT_LARGE = 1100;
    public static final int BREAKPOINT_MEDIUM = 820;

    public enum LayoutMode {
        /** Layar besar: sidebar penuh di kiri + area konten luas. */
        LARGE,
        /** Layar sedang: sidebar ringkas/collapsible. */
        MEDIUM,
        /** Layar sempit: sidebar disembunyikan, digantikan navigasi bawah. */
        COMPACT
    }

    private StudioTheme() {
        // Kelas utilitas token desain
    }

    public static LayoutMode detectLayoutMode(int width) {
        if (width >= BREAKPOINT_LARGE) {
            return LayoutMode.LARGE;
        }
        if (width >= BREAKPOINT_MEDIUM) {
            return LayoutMode.MEDIUM;
        }
        return LayoutMode.COMPACT;
    }

    public static Font fontDisplay(int size) {
        return new Font("Serif", Font.BOLD, size);
    }

    public static Font fontHeading(int size) {
        return new Font("Serif", Font.BOLD, size);
    }

    public static Font fontBody(int size) {
        return new Font("SansSerif", Font.PLAIN, size);
    }

    public static Font fontBodyBold(int size) {
        return new Font("SansSerif", Font.BOLD, size);
    }

    public static Font fontSmall(int size) {
        return new Font("SansSerif", Font.PLAIN, size);
    }

    /** Membuat kartu putih bersih berborder lembut sesuai gaya Modern Elegant. */
    public static JPanel createCardPanel(LayoutManager layout, Insets padding) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(COLOR_WHITE);
        Insets pad = padding != null ? padding : new Insets(16, 18, 16, 18);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(pad)
        ));
        return panel;
    }

    /** Membuat panel permukaan cream lembut (mis. strip fitur atau bar ringkasan). */
    public static JPanel createSoftPanel(LayoutManager layout, Insets padding) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(COLOR_CREAM_SOFT);
        Insets pad = padding != null ? padding : new Insets(12, 16, 12, 16);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER, 1, true),
                new EmptyBorder(pad)
        ));
        return panel;
    }

    /** Membuat tombol utama charcoal gelap dengan teks putih. */
    public static RoundedButton createPrimaryButton(String text) {
        RoundedButton btn = new RoundedButton(text, COLOR_CHARCOAL, COLOR_WHITE, COLOR_CHARCOAL);
        btn.setHoverBackground(COLOR_CHARCOAL_HOVER);
        btn.setHoverForeground(COLOR_WHITE);
        btn.setFont(fontBodyBold(13));
        return btn;
    }

    /** Membuat tombol aksen dusty pink dengan teks gelap. */
    public static RoundedButton createAccentButton(String text) {
        RoundedButton btn = new RoundedButton(text, COLOR_DUSTY_PINK, COLOR_TEXT_DARK, COLOR_DUSTY_PINK);
        btn.setHoverBackground(COLOR_DUSTY_PINK_DARK);
        btn.setHoverForeground(COLOR_WHITE);
        btn.setFont(fontBodyBold(13));
        return btn;
    }

    /** Membuat tombol sekunder putih berborder lembut. */
    public static RoundedButton createSecondaryButton(String text) {
        RoundedButton btn = new RoundedButton(text, COLOR_WHITE, COLOR_TEXT_DARK, COLOR_BORDER_STRONG);
        btn.setHoverBackground(COLOR_CREAM);
        btn.setHoverForeground(COLOR_TEXT_DARK);
        btn.setFont(fontBodyBold(13));
        return btn;
    }

    /** Membuat badge status berwarna lembut dengan kontras baik. */
    public static JLabel createBadge(String text, Color bg, Color fg) {
        JLabel badge = new JLabel(text != null ? text : "-", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(bg);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        badge.setOpaque(false);
        badge.setForeground(fg);
        badge.setFont(fontBodyBold(11));
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));
        return badge;
    }

    /** Membuat judul seksi dengan aksen garis vertikal dusty pink seperti referensi. */
    public static JPanel createSectionTitle(String title) {
        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        wrap.setOpaque(false);
        JPanel bar = new JPanel();
        bar.setBackground(COLOR_DUSTY_PINK_DARK);
        bar.setPreferredSize(new Dimension(4, 20));
        JLabel lbl = new JLabel(title);
        lbl.setFont(fontHeading(18));
        lbl.setForeground(COLOR_TEXT_DARK);
        wrap.add(bar);
        wrap.add(lbl);
        return wrap;
    }

    /** Membuat input teks modern seragam di atas permukaan terang. */
    public static JTextField createTextField(String value, int cols) {
        JTextField tf = new JTextField(value != null ? value : "", cols);
        tf.setBackground(COLOR_WHITE);
        tf.setForeground(COLOR_TEXT_DARK);
        tf.setCaretColor(COLOR_DUSTY_PINK_DARK);
        tf.setFont(fontBody(13));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COLOR_BORDER_STRONG, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        return tf;
    }

    /**
     * Membuat badge brand FotoStudio untuk header/sidebar terang maupun gelap.
     *
     * @param onDark {@code true} bila ditempatkan di atas latar charcoal gelap
     * @param subtitle teks pendek di bawah nama brand (mis. {@code "Capture Your Moment"} atau {@code "Admin Panel"})
     */
    public static JPanel createLogoBadge(boolean onDark, String subtitle) {
        JPanel badge = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        badge.setOpaque(false);

        JLabel monogram = new JLabel("FS", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(onDark ? COLOR_DUSTY_PINK : COLOR_CHARCOAL);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        monogram.setFont(fontDisplay(17));
        monogram.setForeground(onDark ? COLOR_CHARCOAL : COLOR_WHITE);
        monogram.setPreferredSize(new Dimension(40, 40));

        JPanel textStack = new JPanel();
        textStack.setOpaque(false);
        textStack.setLayout(new BoxLayout(textStack, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("FotoStudio");
        brand.setFont(fontDisplay(21));
        brand.setForeground(onDark ? COLOR_TEXT_ON_DARK : COLOR_TEXT_DARK);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        textStack.add(brand);

        if (subtitle != null && !subtitle.isBlank()) {
            JLabel sub = new JLabel(subtitle);
            sub.setFont(fontSmall(10));
            sub.setForeground(onDark ? COLOR_TEXT_MUTED_ON_DARK : COLOR_TEXT_MUTED);
            sub.setAlignmentX(Component.LEFT_ALIGNMENT);
            textStack.add(Box.createVerticalStrut(1));
            textStack.add(sub);
        }

        badge.add(monogram);
        badge.add(textStack);
        return badge;
    }

    /** Menerapkan gaya Modern Elegant (cerah & bersih) pada {@link JTable}. */
    public static void styleModernTable(JTable table) {
        if (table == null) {
            return;
        }
        table.setBackground(COLOR_WHITE);
        table.setForeground(COLOR_TEXT_DARK);
        table.setGridColor(COLOR_BORDER);
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFont(fontBody(12));
        table.setSelectionBackground(COLOR_DUSTY_PINK_SOFT);
        table.setSelectionForeground(COLOR_TEXT_DARK);
        table.setFillsViewportHeight(true);

        table.getTableHeader().setBackground(COLOR_CREAM);
        table.getTableHeader().setForeground(COLOR_TEXT_DARK);
        table.getTableHeader().setFont(fontBodyBold(12));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER_STRONG));
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                    boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                c.setBackground(isSelected
                        ? COLOR_DUSTY_PINK_SOFT
                        : (row % 2 == 0 ? COLOR_WHITE : COLOR_CREAM_SOFT));
                c.setForeground(COLOR_TEXT_DARK);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, renderer);
    }

    /** Membungkus tabel ke dalam {@link JScrollPane} modern berborder lembut. */
    public static JScrollPane wrapTableScroll(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(COLOR_BORDER, 1, true));
        sp.getViewport().setBackground(COLOR_WHITE);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.getHorizontalScrollBar().setUnitIncrement(16);
        return sp;
    }
}
