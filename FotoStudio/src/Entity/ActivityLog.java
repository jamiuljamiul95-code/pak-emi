package Entity;

import java.time.LocalDateTime;

/**
 * Representasi tabel `activity_log`.
 */
public class ActivityLog {

    private int idLog;
    private Integer idAdmin;
    private String aksi;
    private String modul;
    private String targetKode;
    private String keterangan;
    private LocalDateTime createdAt;

    public ActivityLog() {
    }

    public int getIdLog() {
        return idLog;
    }

    public void setIdLog(int idLog) {
        this.idLog = idLog;
    }

    public Integer getIdAdmin() {
        return idAdmin;
    }

    public void setIdAdmin(Integer idAdmin) {
        this.idAdmin = idAdmin;
    }

    public String getAksi() {
        return aksi;
    }

    public void setAksi(String aksi) {
        this.aksi = aksi;
    }

    public String getModul() {
        return modul;
    }

    public void setModul(String modul) {
        this.modul = modul;
    }

    public String getTargetKode() {
        return targetKode;
    }

    public void setTargetKode(String targetKode) {
        this.targetKode = targetKode;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
