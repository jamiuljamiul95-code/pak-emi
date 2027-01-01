package Entity;

import java.time.LocalDateTime;

/**
 * Representasi tabel `pengaturan` (pasangan kunci-nilai studio & kebijakan).
 */
public class Pengaturan {

    private String kunci;
    private String nilai;
    private String deskripsi;
    private LocalDateTime updatedAt;

    public Pengaturan() {
    }

    public Pengaturan(String kunci, String nilai, String deskripsi) {
        this.kunci = kunci;
        this.nilai = nilai;
        this.deskripsi = deskripsi;
    }

    public String getKunci() {
        return kunci;
    }

    public void setKunci(String kunci) {
        this.kunci = kunci;
    }

    public String getNilai() {
        return nilai;
    }

    public void setNilai(String nilai) {
        this.nilai = nilai;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
