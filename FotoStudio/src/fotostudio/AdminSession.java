package fotostudio;

import Entity.Admin;

/**
 * Pengelola sesi login admin secara in-memory selama aplikasi desktop aktif.
 * Password hash tidak pernah disimpan di dalam objek sesi.
 */
public final class AdminSession {

    private static Admin currentAdmin;

    private AdminSession() {
    }

    public static synchronized void login(Admin admin) {
        if (admin == null || admin.getIdAdmin() <= 0 || admin.getUsername() == null || admin.getUsername().isBlank()) {
            throw new IllegalArgumentException("Data admin tidak valid untuk sesi login.");
        }
        Admin safeCopy = new Admin();
        safeCopy.setIdAdmin(admin.getIdAdmin());
        safeCopy.setUsername(admin.getUsername());
        safeCopy.setNamaLengkap(admin.getNamaLengkap());
        safeCopy.setEmail(admin.getEmail());
        safeCopy.setCreatedAt(admin.getCreatedAt());
        safeCopy.setUpdatedAt(admin.getUpdatedAt());
        safeCopy.setPasswordHash(null);
        currentAdmin = safeCopy;
    }

    public static synchronized void logout() {
        currentAdmin = null;
    }

    public static synchronized boolean isAuthenticated() {
        return currentAdmin != null && currentAdmin.getIdAdmin() > 0;
    }

    public static synchronized boolean isCurrentAdmin(Admin candidate) {
        return candidate != null
                && currentAdmin != null
                && candidate.getIdAdmin() > 0
                && candidate.getIdAdmin() == currentAdmin.getIdAdmin();
    }

    public static synchronized Admin getCurrentAdmin() {
        if (currentAdmin == null) {
            return null;
        }
        Admin copy = new Admin();
        copy.setIdAdmin(currentAdmin.getIdAdmin());
        copy.setUsername(currentAdmin.getUsername());
        copy.setNamaLengkap(currentAdmin.getNamaLengkap());
        copy.setEmail(currentAdmin.getEmail());
        copy.setCreatedAt(currentAdmin.getCreatedAt());
        copy.setUpdatedAt(currentAdmin.getUpdatedAt());
        copy.setPasswordHash(null);
        return copy;
    }
}
