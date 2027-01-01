package fotostudio.komponen;

import Entity.PaketFoto;
import java.awt.BorderLayout;
import java.awt.Color;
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
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * Komponen kartu reusable untuk menampilkan satu {@link PaketFoto}
 * dengan tema Soft Elegant (#F7F2EB, #FFFFFF, #D8A7A7, #292525, #77716F).
 * Dibuat secara programatik (tanpa file .form NetBeans).
 */
public class CardPaket extends JPanel {

    public static final Color COLOR_CREAM = new Color(0xF7, 0xF2, 0xEB);
    public static final Color COLOR_WHITE = new Color(0xFF, 0xFF, 0xFF);
    public static final Color COLOR_DUSTY_PINK = new Color(0xD8, 0xA7, 0xA7);
    public static final Color COLOR_DUSTY_PINK_DARK = new Color(0xC2, 0x8A, 0x8A);
    public static final Color COLOR_DARK_TEXT = new Color(0x29, 0x25, 0x25);
    public static final Color COLOR_MUTED_TEXT = new Color(0x77, 0x71, 0x6F);
    public static final Color COLOR_BORDER = new Color(0xE8, 0xDF, 0xD6);

    private static final int CARD_RADIUS = 16;
    private static final int IMAGE_HEIGHT = 185;
    private static final int MAX_PREVIEW_FACILITIES = 4;

    private boolean hovered = false;

    public CardPaket(PaketFoto paket, Consumer<PaketFoto> onDetail, Consumer<PaketFoto> onBook) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(14, 14, 16, 14));
        setPreferredSize(new Dimension(320, 480));
        setMinimumSize(new Dimension(260, 440));

        // 1. Gambar Paket (asinkron + LRU cache, tidak memblokir EDT)
        ImagePanel imagePanel = new ImagePanel(paket.getNamaPaket());
        imagePanel.setPreferredSize(new Dimension(292, IMAGE_HEIGHT));
        ImageCacheUtil.loadIntoImagePanel(paket.getGambarPath(), 420, 260, imagePanel);
        add(imagePanel, BorderLayout.NORTH);

        // 2. Konten Utama
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(14, 4, 12, 4));

        JLabel lblNama = new JLabel(paket.getNamaPaket());
        lblNama.setFont(new Font("SansSerif", Font.BOLD, 20));
        lblNama.setForeground(COLOR_DARK_TEXT);
        lblNama.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblHarga = new JLabel(formatRupiah(paket.getHarga()));
        lblHarga.setFont(new Font("SansSerif", Font.BOLD, 17));
        lblHarga.setForeground(COLOR_DUSTY_PINK_DARK);
        lblHarga.setAlignmentX(LEFT_ALIGNMENT);

        JLabel lblMeta = new JLabel(paket.getDurasiMenit() + " menit  •  Maks. " + paket.getMaksOrang() + " orang");
        lblMeta.setFont(new Font("SansSerif", Font.PLAIN, 13));
        lblMeta.setForeground(COLOR_MUTED_TEXT);
        lblMeta.setAlignmentX(LEFT_ALIGNMENT);

        body.add(lblNama);
        body.add(Box.createVerticalStrut(4));
        body.add(lblHarga);
        body.add(Box.createVerticalStrut(6));
        body.add(lblMeta);
        body.add(Box.createVerticalStrut(12));

        // Daftar fasilitas ringkas
        JPanel fasilitasPanel = new JPanel();
        fasilitasPanel.setOpaque(false);
        fasilitasPanel.setLayout(new BoxLayout(fasilitasPanel, BoxLayout.Y_AXIS));
        fasilitasPanel.setAlignmentX(LEFT_ALIGNMENT);
        fasilitasPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER),
                new EmptyBorder(10, 0, 0, 0)
        ));

        List<String> fasilitasList = splitFasilitas(paket.getFasilitas());
        int shown = Math.min(fasilitasList.size(), MAX_PREVIEW_FACILITIES);
        for (int i = 0; i < shown; i++) {
            JLabel item = new JLabel("<html><body style='width: 215px'>• " + escapeHtml(fasilitasList.get(i)) + "</body></html>");
            item.setFont(new Font("SansSerif", Font.PLAIN, 12));
            item.setForeground(COLOR_DARK_TEXT);
            item.setAlignmentX(LEFT_ALIGNMENT);
            fasilitasPanel.add(item);
            fasilitasPanel.add(Box.createVerticalStrut(4));
        }
        if (fasilitasList.size() > MAX_PREVIEW_FACILITIES) {
            JLabel more = new JLabel("+ " + (fasilitasList.size() - MAX_PREVIEW_FACILITIES) + " fasilitas lainnya");
            more.setFont(new Font("SansSerif", Font.ITALIC, 12));
            more.setForeground(COLOR_MUTED_TEXT);
            more.setAlignmentX(LEFT_ALIGNMENT);
            fasilitasPanel.add(more);
        }

        body.add(fasilitasPanel);
        add(body, BorderLayout.CENTER);

        // 3. Tombol Aksi
        JPanel actions = new JPanel(new GridBagLayout());
        actions.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0.5;
        gbc.insets = new Insets(0, 0, 0, 6);

        RoundedButton btnDetail = new RoundedButton("Lihat Detail", COLOR_CREAM, COLOR_DARK_TEXT, COLOR_BORDER);
        btnDetail.addActionListener(e -> {
            if (onDetail != null) {
                onDetail.accept(paket);
            }
        });
        actions.add(btnDetail, gbc);

        gbc.gridx = 1;
        gbc.insets = new Insets(0, 6, 0, 0);
        RoundedButton btnPesan = new RoundedButton("Booking", COLOR_DUSTY_PINK, COLOR_DARK_TEXT, COLOR_DUSTY_PINK);
        btnPesan.setHoverBackground(COLOR_DUSTY_PINK_DARK);
        btnPesan.setHoverForeground(COLOR_WHITE);
        btnPesan.addActionListener(e -> {
            if (onBook != null) {
                onBook.accept(paket);
            }
        });
        actions.add(btnPesan, gbc);

        add(actions, BorderLayout.SOUTH);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Double(1, 1, w - 3, h - 3, CARD_RADIUS, CARD_RADIUS);
            g2.setColor(COLOR_WHITE);
            g2.fill(shape);
            g2.setColor(hovered ? COLOR_DUSTY_PINK : COLOR_BORDER);
            g2.draw(shape);
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }

    public static String formatRupiah(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount : BigDecimal.ZERO;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.of("id", "ID"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        return "Rp " + df.format(safe);
    }

    public static List<String> splitFasilitas(String raw) {
        List<String> items = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return items;
        }
        for (String part : raw.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                items.add(trimmed);
            }
        }
        return items;
    }

    /**
     * Memuat file gambar lokal melalui {@link ImageCacheUtil} (batas cache LRU + downscale proporsional).
     * Untuk tampilan Swing, utamakan {@link ImageCacheUtil#loadIntoImagePanel}.
     */
    public static BufferedImage loadImage(String relativePath) {
        return ImageCacheUtil.loadSync(relativePath, 640, 480);
    }

    public static String escapeHtml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    /**
     * Panel gambar dengan sudut membulat, scale crop proporsional (cover),
     * serta dukungan placeholder LOADING dan FAILED.
     */
    public static class ImagePanel extends JPanel {

        public enum LoadState {
            LOADING, LOADED, FAILED
        }

        private final AtomicLong loadToken = new AtomicLong(0L);
        private BufferedImage image;
        private LoadState state;
        private final String fallbackTitle;

        /** Konstruktor untuk pemuatan asinkron (awal berstatus LOADING). */
        public ImagePanel(String fallbackTitle) {
            this.image = null;
            this.state = LoadState.LOADING;
            this.fallbackTitle = fallbackTitle != null ? fallbackTitle : "FotoStudio";
            setOpaque(false);
        }

        /** Konstruktor kompatibilitas untuk gambar yang sudah siap ditampilkan. */
        public ImagePanel(BufferedImage image, String fallbackTitle) {
            this.image = image;
            this.state = image != null ? LoadState.LOADED : LoadState.FAILED;
            this.fallbackTitle = fallbackTitle != null ? fallbackTitle : "FotoStudio";
            setOpaque(false);
        }

        public long nextLoadToken() {
            return loadToken.incrementAndGet();
        }

        public boolean isCurrentToken(long token) {
            return loadToken.get() == token;
        }

        public BufferedImage getImage() {
            return image;
        }

        public void setImage(BufferedImage image) {
            this.image = image;
            this.state = image != null ? LoadState.LOADED : LoadState.FAILED;
            repaint();
        }

        public void setLoading() {
            this.image = null;
            this.state = LoadState.LOADING;
            repaint();
        }

        public void setFailed() {
            this.image = null;
            this.state = LoadState.FAILED;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D clip = new RoundRectangle2D.Double(0, 0, w, h, 12, 12);
                g2.setClip(clip);

                if (state == LoadState.LOADED && image != null) {
                    double imgRatio = (double) image.getWidth() / image.getHeight();
                    double boxRatio = (double) w / Math.max(h, 1);
                    int drawW;
                    int drawH;
                    if (imgRatio > boxRatio) {
                        drawH = h;
                        drawW = (int) Math.round(h * imgRatio);
                    } else {
                        drawW = w;
                        drawH = (int) Math.round(w / imgRatio);
                    }
                    int x = (w - drawW) / 2;
                    int y = (h - drawH) / 2;
                    g2.drawImage(image, x, y, drawW, drawH, null);
                } else {
                    g2.setColor(COLOR_CREAM);
                    g2.fillRect(0, 0, w, h);
                    g2.setColor(COLOR_DUSTY_PINK);
                    g2.fillOval(w / 2 - 28, h / 2 - 42, 56, 56);
                    g2.setColor(COLOR_DARK_TEXT);
                    g2.setFont(new Font("Serif", Font.BOLD, 22));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString("FS", w / 2 - fm.stringWidth("FS") / 2, h / 2 - 6);
                    g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
                    g2.setColor(COLOR_MUTED_TEXT);
                    FontMetrics fmSub = g2.getFontMetrics();
                    String msg = state == LoadState.LOADING
                            ? "Memuat gambar..."
                            : fallbackTitle + " (gambar tidak ditemukan)";
                    g2.drawString(msg, Math.max(8, (w - fmSub.stringWidth(msg)) / 2), h / 2 + 40);
                }
            } finally {
                g2.dispose();
            }
        }
    }

    /**
     * Tombol sudut membulat sederhana dengan efek hover halus.
     */
    public static class RoundedButton extends JButton {

        private final Color baseBg;
        private final Color baseFg;
        private final Color borderColor;
        private Color hoverBg;
        private Color hoverFg;
        private boolean isHovered = false;

        public RoundedButton(String text, Color baseBg, Color baseFg, Color borderColor) {
            super(text);
            this.baseBg = baseBg;
            this.baseFg = baseFg;
            this.borderColor = borderColor;
            this.hoverBg = COLOR_BORDER;
            this.hoverFg = baseFg;

            setFont(new Font("SansSerif", Font.BOLD, 13));
            setForeground(baseFg);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setHorizontalAlignment(SwingConstants.CENTER);
            setPreferredSize(new Dimension(120, 38));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    isHovered = true;
                    setForeground(hoverFg);
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    isHovered = false;
                    setForeground(baseFg);
                    repaint();
                }
            });
        }

        public void setHoverBackground(Color hoverBg) {
            this.hoverBg = hoverBg;
        }

        public void setHoverForeground(Color hoverFg) {
            this.hoverFg = hoverFg;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                Color bg = !isEnabled() ? COLOR_CREAM : (isHovered ? hoverBg : baseBg);
                Color border = !isEnabled() ? COLOR_BORDER : (isHovered ? hoverBg : borderColor);
                g2.setColor(bg);
                g2.fill(shape);
                g2.setColor(border);
                g2.draw(shape);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /**
     * Badge monogram FS kecil untuk header halaman pelanggan.
     */
    public static JPanel createLogoBadge() {
        JPanel badge = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        badge.setOpaque(false);

        JLabel monogram = new JLabel("FS", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(COLOR_DUSTY_PINK);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        monogram.setFont(new Font("Serif", Font.BOLD, 18));
        monogram.setForeground(COLOR_DARK_TEXT);
        monogram.setPreferredSize(new Dimension(42, 42));

        JLabel brand = new JLabel("FotoStudio");
        brand.setFont(new Font("Serif", Font.BOLD, 24));
        brand.setForeground(COLOR_DARK_TEXT);

        badge.add(monogram);
        badge.add(brand);
        return badge;
    }
}
