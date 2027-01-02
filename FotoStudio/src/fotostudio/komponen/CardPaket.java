package fotostudio.komponen;

import Entity.PaketFoto;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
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
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.text.DefaultCaret;
import javax.swing.text.View;

/**
 * Komponen kartu reusable bergaya <b>Modern Elegant</b> untuk menampilkan satu {@link PaketFoto}.
 * Menggunakan token warna {@link StudioTheme} dan pemuatan gambar asinkron ber-cache melalui
 * {@link ImageCacheUtil}.
 *
 * <p>Dibuat secara programatik (tanpa file {@code .form} NetBeans).</p>
 */
public class CardPaket extends JPanel {

    // Token kompatibilitas yang merujuk ke StudioTheme agar seluruh pemanggil lama tetap selaras
    public static final Color COLOR_CREAM = StudioTheme.COLOR_CREAM;
    public static final Color COLOR_WHITE = StudioTheme.COLOR_WHITE;
    public static final Color COLOR_DUSTY_PINK = StudioTheme.COLOR_DUSTY_PINK;
    public static final Color COLOR_DUSTY_PINK_DARK = StudioTheme.COLOR_DUSTY_PINK_DARK;
    public static final Color COLOR_DARK_TEXT = StudioTheme.COLOR_TEXT_DARK;
    public static final Color COLOR_MUTED_TEXT = StudioTheme.COLOR_TEXT_MUTED;
    public static final Color COLOR_BORDER = StudioTheme.COLOR_BORDER;

    private static final int CARD_RADIUS = 16;
    private static final int IMAGE_HEIGHT = 200;
    private static final int MAX_PREVIEW_FACILITIES = 4;

    private boolean hovered = false;

    private boolean rekomendasi;

    @Override
    protected void paintChildren(java.awt.Graphics g) {
        super.paintChildren(g);
        if (!rekomendasi) {
            return;
        }
        java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
        g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(StudioTheme.COLOR_CHARCOAL);
        g2.fillRoundRect(24, 24, 112, 26, 26, 26);
        g2.setColor(java.awt.Color.WHITE);
        g2.setFont(StudioTheme.fontBodyBold(11));
        g2.drawString("Rekomendasi", 44, 41);
        g2.dispose();
    }

    public CardPaket(PaketFoto paket, Consumer<PaketFoto> onDetail, Consumer<PaketFoto> onBook) {
        rekomendasi = "Standard".equalsIgnoreCase(paket.getNamaPaket());
        setOpaque(false);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(14, 14, 16, 14));

        String namaPaket = (paket != null && paket.getNamaPaket() != null && !paket.getNamaPaket().isBlank())
                ? paket.getNamaPaket().trim()
                : "Paket FotoStudio";
        BigDecimal harga = paket != null ? paket.getHarga() : BigDecimal.ZERO;
        int durasi = paket != null ? paket.getDurasiMenit() : 0;
        int maksOrang = paket != null ? paket.getMaksOrang() : 1;
        String deskripsi = paket != null ? paket.getDeskripsi() : null;
        String fasilitasRaw = paket != null ? paket.getFasilitas() : null;
        String gambarPath = paket != null ? paket.getGambarPath() : null;

        // 1. Foto Paket Dominan di bagian atas kartu
        ImagePanel imagePanel = new ImagePanel(namaPaket);
        imagePanel.setPreferredSize(new Dimension(260, IMAGE_HEIGHT));
        imagePanel.setMinimumSize(new Dimension(180, IMAGE_HEIGHT));
        ImageCacheUtil.loadIntoImagePanel(gambarPath, 520, 360, imagePanel);
        add(imagePanel, BorderLayout.NORTH);

        // 2. Konten Utama (Hierarki: Nama -> Harga -> Meta -> Deskripsi -> Fasilitas)
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(14, 4, 16, 4));

        JTextArea txtNama = createWrappedText(namaPaket, StudioTheme.fontHeading(20), COLOR_DARK_TEXT);
        body.add(txtNama);
        body.add(Box.createVerticalStrut(4));

        JLabel lblHarga = new JLabel(formatRupiah(harga));
        lblHarga.setFont(StudioTheme.fontBodyBold(18));
        lblHarga.setForeground(COLOR_DUSTY_PINK_DARK);
        lblHarga.setAlignmentX(LEFT_ALIGNMENT);
        body.add(lblHarga);
        body.add(Box.createVerticalStrut(6));

        JLabel lblMeta = new JLabel(durasi + " menit  •  Maks. " + maksOrang + " orang");
        lblMeta.setFont(StudioTheme.fontSmall(12));
        lblMeta.setForeground(COLOR_MUTED_TEXT);
        lblMeta.setAlignmentX(LEFT_ALIGNMENT);
        body.add(lblMeta);

        if (deskripsi != null && !deskripsi.isBlank()) {
            body.add(Box.createVerticalStrut(8));
            JTextArea txtDesc = createWrappedText(
                    truncateText(deskripsi.trim(), 110),
                    StudioTheme.fontSmall(12),
                    COLOR_MUTED_TEXT
            );
            body.add(txtDesc);
        }

        body.add(Box.createVerticalStrut(10));

        // Daftar fasilitas ringkas
        JPanel fasilitasPanel = new JPanel();
        fasilitasPanel.setOpaque(false);
        fasilitasPanel.setLayout(new BoxLayout(fasilitasPanel, BoxLayout.Y_AXIS));
        fasilitasPanel.setAlignmentX(LEFT_ALIGNMENT);
        fasilitasPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, COLOR_BORDER),
                new EmptyBorder(10, 0, 0, 0)
        ));

        List<String> fasilitasList = splitFasilitas(fasilitasRaw);
        if (fasilitasList.isEmpty()) {
            JTextArea emptyFas = createWrappedText(
                    "Termasuk sesi foto studio profesional",
                    StudioTheme.fontSmall(12),
                    COLOR_MUTED_TEXT
            );
            fasilitasPanel.add(emptyFas);
        } else {
            int shown = Math.min(fasilitasList.size(), MAX_PREVIEW_FACILITIES);
            for (int i = 0; i < shown; i++) {
                JTextArea item = createWrappedText("• " + fasilitasList.get(i), StudioTheme.fontBody(12), COLOR_DARK_TEXT);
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
        }

        body.add(fasilitasPanel);
        body.add(Box.createVerticalGlue());
        add(body, BorderLayout.CENTER);

        // 3. Tombol Aksi Seimbang (tidak terpotong saat ukuran jendela berubah)
        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);

        RoundedButton btnDetail = StudioTheme.createSecondaryButton("Lihat Detail");
        btnDetail.setPreferredSize(new Dimension(110, 38));
        btnDetail.setMinimumSize(new Dimension(90, 38));
        btnDetail.addActionListener(e -> {
            if (onDetail != null && paket != null) {
                onDetail.accept(paket);
            }
        });

        RoundedButton btnPesan = StudioTheme.createAccentButton("Booking");
        btnPesan.setPreferredSize(new Dimension(110, 38));
        btnPesan.setMinimumSize(new Dimension(90, 38));
        btnPesan.addActionListener(e -> {
            if (onBook != null && paket != null) {
                onBook.accept(paket);
            }
        });

        actions.add(btnDetail);
        actions.add(btnPesan);
        add(actions, BorderLayout.SOUTH);

        MouseAdapter hoverListener = new MouseAdapter() {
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
        };
        addMouseListener(hoverListener);
        imagePanel.addMouseListener(hoverListener);
    }

    private JTextArea createWrappedText(String text, Font font, Color color) {
        return new WrappedTextArea(text, font, color, 240);
    }

    private static String truncateText(String text, int maxLen) {
        if (text == null || text.length() <= maxLen) {
            return text != null ? text : "";
        }
        return text.substring(0, Math.max(0, maxLen - 3)).trim() + "...";
    }

    /**
     * JTextArea read-only yang menghitung tinggi wrap sesuai lebar kolom aktual tanpa
     * menggelembungkan preferredWidth atau menggeser posisi scroll lewat DefaultCaret.
     */
    private static final class WrappedTextArea extends JTextArea {

        private final int defaultWrapWidth;
        private int lastMeasuredWidth = -1;
        private boolean measuring = false;
        private boolean revalidateScheduled = false;

        WrappedTextArea(String text, Font font, Color color, int defaultWrapWidth) {
            super(text != null ? text : "");
            this.defaultWrapWidth = Math.max(80, defaultWrapWidth);
            setFont(font);
            setForeground(color);
            setOpaque(false);
            setEditable(false);
            setFocusable(false);
            setLineWrap(true);
            setWrapStyleWord(true);
            setBorder(null);
            setAlignmentX(LEFT_ALIGNMENT);
            if (getCaret() instanceof DefaultCaret caret) {
                caret.setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
            }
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
            g2.setColor(hovered ? COLOR_DUSTY_PINK_DARK : COLOR_BORDER);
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
     * serta dukungan placeholder LOADING dan FAILED tanpa pernah menampilkan path file.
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
            this.fallbackTitle = (fallbackTitle != null && !fallbackTitle.isBlank())
                    ? fallbackTitle.trim()
                    : "FotoStudio";
            setOpaque(false);
        }

        /** Konstruktor kompatibilitas untuk gambar yang sudah siap ditampilkan. */
        public ImagePanel(BufferedImage image, String fallbackTitle) {
            this.image = image;
            this.state = image != null ? LoadState.LOADED : LoadState.FAILED;
            this.fallbackTitle = (fallbackTitle != null && !fallbackTitle.isBlank())
                    ? fallbackTitle.trim()
                    : "FotoStudio";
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
                    g2.setColor(StudioTheme.COLOR_DUSTY_PINK_SOFT);
                    g2.fillOval(w / 2 - 28, h / 2 - 42, 56, 56);
                    g2.setColor(StudioTheme.COLOR_CHARCOAL);
                    g2.setFont(StudioTheme.fontDisplay(20));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString("FS", w / 2 - fm.stringWidth("FS") / 2, h / 2 - 7);
                    g2.setFont(StudioTheme.fontSmall(12));
                    g2.setColor(COLOR_MUTED_TEXT);
                    FontMetrics fmSub = g2.getFontMetrics();
                    String msg = state == LoadState.LOADING
                            ? "Memuat foto..."
                            : "Foto belum tersedia (" + fallbackTitle + ")";
                    if (fmSub.stringWidth(msg) > w - 20) {
                        msg = state == LoadState.LOADING ? "Memuat foto..." : "Foto belum tersedia";
                    }
                    g2.drawString(msg, Math.max(8, (w - fmSub.stringWidth(msg)) / 2), h / 2 + 38);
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
        private int arc = 10;

        public RoundedButton(String text, Color baseBg, Color baseFg, Color borderColor) {
            super(text);
            this.baseBg = baseBg;
            this.baseFg = baseFg;
            this.borderColor = borderColor;
            this.hoverBg = COLOR_BORDER;
            this.hoverFg = baseFg;

            setFont(StudioTheme.fontBodyBold(13));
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

        public void setArc(int arc) {
            this.arc = arc;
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
                RoundRectangle2D shape = new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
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
     * Badge monogram FS kecil untuk header halaman pelanggan (tema terang).
     */
    public static JPanel createLogoBadge() {
        return StudioTheme.createLogoBadge(false, "Capture Your Moment");
    }
}