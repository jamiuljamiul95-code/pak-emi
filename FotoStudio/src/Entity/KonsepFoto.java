package Entity;

import java.time.LocalDateTime;

/**
 * Representasi tabel `konsep_foto`.
 */
public class KonsepFoto {

    private int idKonsep;
    private String namaKonsep;
    private String deskripsi;
    private String gambarPath;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public KonsepFoto() {
    }

    public KonsepFoto(int idKonsep, String namaKonsep, String deskripsi, String gambarPath, boolean active) {
        this.idKonsep = idKonsep;
        this.namaKonsep = namaKonsep;
        this.deskripsi = deskripsi;
        this.gambarPath = gambarPath;
        this.active = active;
    }

    public int getIdKonsep() {
        return idKonsep;
    }

    public void setIdKonsep(int idKonsep) {
        this.idKonsep = idKonsep;
    }

    public String getNamaKonsep() {
        return namaKonsep;
    }

    public void setNamaKonsep(String namaKonsep) {
        this.namaKonsep = namaKonsep;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }

    public String getGambarPath() {
        return gambarPath;
    }

    public void setGambarPath(String gambarPath) {
        this.gambarPath = gambarPath;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return namaKonsep;
    }
}
