package fotostudio.komponen;

import fotostudio.komponen.StudioTheme.LayoutMode;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * Shell navigasi desktop responsif 3 breakpoint dengan gaya <b>Modern Elegant</b>:
 * <ul>
 *   <li><b>LARGE (&ge; 1100px):</b> Sidebar charcoal penuh di kiri (230px) + konten luas.</li>
 *   <li><b>MEDIUM (820–1099px):</b> Sidebar ringkas (96px) yang dapat diperluas/ciutkan via tombol toggle.</li>
 *   <li><b>COMPACT (&lt; 820px):</b> Sidebar disembunyikan dan beralih ke navigasi bawah scrollable.</li>
 * </ul>
 *
 * <p>Memiliki konstruktor kosong agar ramah digunakan bersama NetBeans GUI Builder.</p>
 */
public class ResponsiveNavShell extends JPanel {

    private static final int SIDEBAR_FULL_WIDTH = 230;
    private static final int SIDEBAR_SLIM_WIDTH = 96;

    private final JPanel sidebar;
    private final JPanel sidebarHeaderSlot;
    private final JPanel sidebarMenuList;
    private final JPanel sidebarFooterSlot;

    private final JPanel mainContainer;
    private final JPanel topBar;
    private final JButton btnToggleSidebar;
    private final JPanel topBarContentSlot;
    private final JPanel centerContentSlot;

    private final JScrollPane bottomNavScroll;
    private final JPanel bottomNavPanel;

    private final List<ResponsiveNavItem> items = new ArrayList<>();
    private final Map<String, NavButton> sidebarButtons = new LinkedHashMap<>();
    private final Map<String, BottomNavButton> bottomButtons = new LinkedHashMap<>();
    private final List<Consumer<String>> listeners = new ArrayList<>();

    private String activeItemId;
    private LayoutMode currentMode = LayoutMode.LARGE;
    private boolean manuallyExpandedInMedium = false;

    public ResponsiveNavShell() {
        setLayout(new BorderLayout());
        setBackground(StudioTheme.COLOR_CREAM);

        // === Sidebar Kiri (Charcoal Gelap) ===
        sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(StudioTheme.COLOR_CHARCOAL);
        sidebar.setPreferredSize(new Dimension(SIDEBAR_FULL_WIDTH, 0));

        sidebarHeaderSlot = new JPanel(new BorderLayout());
        sidebarHeaderSlot.setOpaque(false);
        sidebarHeaderSlot.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                new EmptyBorder(18, 16, 16, 16)
        ));
        sidebarHeaderSlot.add(StudioTheme.createLogoBadge(true, "Admin Panel"), BorderLayout.WEST);

        sidebarMenuList = new JPanel();
        sidebarMenuList.setOpaque(false);
        sidebarMenuList.setLayout(new BoxLayout(sidebarMenuList, BoxLayout.Y_AXIS));
        sidebarMenuList.setBorder(new EmptyBorder(12, 10, 12, 10));

        JScrollPane sidebarScroll = new JScrollPane(sidebarMenuList);
        sidebarScroll.setBorder(null);
        sidebarScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sidebarScroll.getViewport().setBackground(StudioTheme.COLOR_CHARCOAL);
        sidebarScroll.getVerticalScrollBar().setUnitIncrement(14);

        sidebarFooterSlot = new JPanel(new BorderLayout());
        sidebarFooterSlot.setOpaque(false);
        sidebarFooterSlot.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                new EmptyBorder(12, 14, 16, 14)
        ));

        sidebar.add(sidebarHeaderSlot, BorderLayout.NORTH);
        sidebar.add(sidebarScroll, BorderLayout.CENTER);
        sidebar.add(sidebarFooterSlot, BorderLayout.SOUTH);
        add(sidebar, BorderLayout.WEST);

        // === Area Konten Utama (Cream/Putih) ===
        mainContainer = new JPanel(new BorderLayout());
        mainContainer.setBackground(StudioTheme.COLOR_CREAM);

        topBar = new JPanel(new BorderLayout(10, 0));
        topBar.setBackground(StudioTheme.COLOR_WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudioTheme.COLOR_BORDER),
                new EmptyBorder(12, 18, 12, 18)
        ));

        btnToggleSidebar = new JButton("≡");
        btnToggleSidebar.setFont(new Font("SansSerif", Font.BOLD, 18));
        btnToggleSidebar.setForeground(StudioTheme.COLOR_TEXT_DARK);
        btnToggleSidebar.setBackground(StudioTheme.COLOR_CREAM);
        btnToggleSidebar.setFocusPainted(false);
        btnToggleSidebar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnToggleSidebar.setPreferredSize(new Dimension(38, 36));
        btnToggleSidebar.setBorder(BorderFactory.createLineBorder(StudioTheme.COLOR_BORDER, 1, true));
        btnToggleSidebar.setToolTipText("Perluas atau ciutkan menu sidebar");
        btnToggleSidebar.addActionListener(e -> {
            manuallyExpandedInMedium = !manuallyExpandedInMedium;
            applyResponsiveLayout(getWidth());
        });

        topBarContentSlot = new JPanel(new BorderLayout());
        topBarContentSlot.setOpaque(false);
        topBar.add(btnToggleSidebar, BorderLayout.WEST);
        topBar.add(topBarContentSlot, BorderLayout.CENTER);

        centerContentSlot = new JPanel(new BorderLayout());
        centerContentSlot.setBackground(StudioTheme.COLOR_CREAM);

        mainContainer.add(topBar, BorderLayout.NORTH);
        mainContainer.add(centerContentSlot, BorderLayout.CENTER);
        add(mainContainer, BorderLayout.CENTER);

        // === Navigasi Bawah (muncul otomatis pada layar sempit COMPACT) ===
        bottomNavPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        bottomNavPanel.setBackground(StudioTheme.COLOR_CHARCOAL);
        bottomNavPanel.setBorder(new EmptyBorder(2, 8, 2, 8));

        bottomNavScroll = new JScrollPane(bottomNavPanel);
        bottomNavScroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, StudioTheme.COLOR_CHARCOAL_BORDER));
        bottomNavScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_NEVER);
        bottomNavScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        bottomNavScroll.getViewport().setBackground(StudioTheme.COLOR_CHARCOAL);
        bottomNavScroll.getHorizontalScrollBar().setUnitIncrement(18);
        bottomNavScroll.setPreferredSize(new Dimension(0, 56));
        bottomNavScroll.setVisible(false);
        add(bottomNavScroll, BorderLayout.SOUTH);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout(getWidth());
            }
        });
    }

    /** Mengatur daftar item navigasi untuk sidebar dan navigasi bawah sekaligus. */
    public void setNavItems(List<ResponsiveNavItem> navItems) {
        items.clear();
        sidebarButtons.clear();
        bottomButtons.clear();
        sidebarMenuList.removeAll();
        bottomNavPanel.removeAll();

        if (navItems != null) {
            items.addAll(navItems);
        }

        for (int i = 0; i < items.size(); i++) {
            ResponsiveNavItem item = items.get(i);
            NavButton sbBtn = new NavButton(item);
            sbBtn.addActionListener(e -> fireNavSelected(item.getId()));
            sidebarButtons.put(item.getId(), sbBtn);
            sidebarMenuList.add(sbBtn);
            if (i < items.size() - 1) {
                sidebarMenuList.add(Box.createVerticalStrut(4));
            }

            BottomNavButton bnBtn = new BottomNavButton(item);
            bnBtn.addActionListener(e -> fireNavSelected(item.getId()));
            bottomButtons.put(item.getId(), bnBtn);
            bottomNavPanel.add(bnBtn);
        }

        setActiveItem(activeItemId);
        applyResponsiveLayout(getWidth() > 0 ? getWidth() : StudioTheme.BREAKPOINT_LARGE);
    }

    public void addNavListener(Consumer<String> listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void setActiveItem(String id) {
        this.activeItemId = id;
        for (Map.Entry<String, NavButton> entry : sidebarButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(id));
        }
        for (Map.Entry<String, BottomNavButton> entry : bottomButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(id));
        }
    }

    public void setSidebarHeader(JComponent comp) {
        sidebarHeaderSlot.removeAll();
        if (comp != null) {
            sidebarHeaderSlot.add(comp, BorderLayout.CENTER);
        }
        sidebarHeaderSlot.revalidate();
        sidebarHeaderSlot.repaint();
    }

    public void setSidebarFooter(JComponent comp) {
        sidebarFooterSlot.removeAll();
        if (comp != null) {
            sidebarFooterSlot.add(comp, BorderLayout.CENTER);
        }
        sidebarFooterSlot.revalidate();
        sidebarFooterSlot.repaint();
    }

    public void setHeaderContent(JComponent comp) {
        topBarContentSlot.removeAll();
        if (comp != null) {
            topBarContentSlot.add(comp, BorderLayout.CENTER);
        }
        topBarContentSlot.revalidate();
        topBarContentSlot.repaint();
    }

    public void setContentComponent(JComponent comp) {
        centerContentSlot.removeAll();
        if (comp != null) {
            centerContentSlot.add(comp, BorderLayout.CENTER);
        }
        centerContentSlot.revalidate();
        centerContentSlot.repaint();
    }

    public LayoutMode getCurrentMode() {
        return currentMode;
    }

    private void fireNavSelected(String id) {
        setActiveItem(id);
        for (Consumer<String> listener : listeners) {
            listener.accept(id);
        }
    }

    private void applyResponsiveLayout(int width) {
        if (width <= 0) {
            return;
        }
        LayoutMode nextMode = StudioTheme.detectLayoutMode(width);
        this.currentMode = nextMode;

        switch (nextMode) {
            case LARGE -> {
                sidebar.setVisible(true);
                sidebar.setPreferredSize(new Dimension(SIDEBAR_FULL_WIDTH, 0));
                sidebarFooterSlot.setVisible(true);
                btnToggleSidebar.setVisible(false);
                bottomNavScroll.setVisible(false);
                updateSidebarCompactMode(false);
            }
            case MEDIUM -> {
                boolean expanded = manuallyExpandedInMedium;
                sidebar.setVisible(true);
                sidebar.setPreferredSize(new Dimension(expanded ? SIDEBAR_FULL_WIDTH : SIDEBAR_SLIM_WIDTH, 0));
                sidebarFooterSlot.setVisible(expanded);
                btnToggleSidebar.setVisible(true);
                bottomNavScroll.setVisible(false);
                updateSidebarCompactMode(!expanded);
            }
            case COMPACT -> {
                sidebar.setVisible(false);
                btnToggleSidebar.setVisible(false);
                bottomNavScroll.setVisible(true);
            }
        }
        revalidate();
        repaint();
    }

    private void updateSidebarCompactMode(boolean slim) {
        for (NavButton btn : sidebarButtons.values()) {
            btn.setCompact(slim);
        }
        sidebarHeaderSlot.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, StudioTheme.COLOR_CHARCOAL_BORDER),
                slim ? new EmptyBorder(16, 12, 14, 12) : new EmptyBorder(18, 16, 16, 16)
        ));
    }

    /** Tombol navigasi sidebar charcoal dengan aksen dusty pink saat aktif. */
    private static final class NavButton extends JButton {

        private final ResponsiveNavItem item;
        private boolean active = false;
        private boolean hovered = false;
        private boolean compact = false;

        NavButton(ResponsiveNavItem item) {
            super(item.getLabel());
            this.item = item;
            setToolTipText(item.getLabel());
            setFont(StudioTheme.fontBodyBold(13));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setHorizontalAlignment(SwingConstants.LEFT);
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            setPreferredSize(new Dimension(208, 40));
            setBorder(new EmptyBorder(0, 14, 0, 12));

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

        void setActive(boolean active) {
            this.active = active;
            repaint();
        }

        void setCompact(boolean compact) {
            this.compact = compact;
            setText(compact ? item.getShortLabel() : item.getLabel());
            setHorizontalAlignment(compact ? SwingConstants.CENTER : SwingConstants.LEFT);
            setBorder(compact ? new EmptyBorder(0, 4, 0, 4) : new EmptyBorder(0, 14, 0, 12));
            setFont(StudioTheme.fontBodyBold(compact ? 11 : 13));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                if (active) {
                    g2.setColor(StudioTheme.COLOR_DUSTY_PINK_SOFT);
                    g2.fillRoundRect(0, 0, w, h, 10, 10);
                    if (!compact) {
                        g2.setColor(StudioTheme.COLOR_DUSTY_PINK_DARK);
                        g2.fillRoundRect(0, 8, 4, h - 16, 4, 4);
                    }
                    setForeground(StudioTheme.COLOR_CHARCOAL);
                } else {
                    if (hovered) {
                        g2.setColor(StudioTheme.COLOR_CHARCOAL_HOVER);
                        g2.fillRoundRect(0, 0, w, h, 10, 10);
                    }
                    setForeground(hovered ? StudioTheme.COLOR_TEXT_ON_DARK : StudioTheme.COLOR_TEXT_MUTED_ON_DARK);
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /** Tombol navigasi ringkas pada bottom navigation bar saat jendela sempit. */
    private static final class BottomNavButton extends JButton {

        private boolean active = false;

        BottomNavButton(ResponsiveNavItem item) {
            super(item.getShortLabel());
            setToolTipText(item.getLabel());
            setFont(StudioTheme.fontBodyBold(11));
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(6, 12, 6, 12));
        }

        void setActive(boolean active) {
            this.active = active;
            setForeground(active ? StudioTheme.COLOR_CHARCOAL : StudioTheme.COLOR_TEXT_ON_DARK);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = active ? StudioTheme.COLOR_DUSTY_PINK : StudioTheme.COLOR_CHARCOAL_SOFT;
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                setForeground(active ? StudioTheme.COLOR_CHARCOAL : StudioTheme.COLOR_TEXT_ON_DARK);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
