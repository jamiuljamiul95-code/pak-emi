package fotostudio.komponen;

/**
 * Definisi satu item navigasi untuk {@link ResponsiveNavShell}.
 */
public final class ResponsiveNavItem {

    private final String id;
    private final String label;
    private final String shortLabel;
    private final String badgeText;

    public ResponsiveNavItem(String id, String label, String shortLabel) {
        this(id, label, shortLabel, null);
    }

    public ResponsiveNavItem(String id, String label, String shortLabel, String badgeText) {
        this.id = id != null ? id : "";
        this.label = label != null ? label : "";
        this.shortLabel = (shortLabel != null && !shortLabel.isBlank()) ? shortLabel : this.label;
        this.badgeText = badgeText;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getShortLabel() {
        return shortLabel;
    }

    public String getBadgeText() {
        return badgeText;
    }
}
