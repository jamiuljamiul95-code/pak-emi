package Entity;

import java.time.LocalDateTime;

/**
 * Representasi tabel `pelanggan`.
 */
public class Pelanggan {

    private int idPelanggan;
    private String namaLengkap;
    private String noHp;
    private String email;
    private String catatan;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Pelanggan() {
    }

    public Pelanggan(int idPelanggan, String namaLengkap, String noHp, String email, String catatan) {
        this.idPelanggan = idPelanggan;
        this.namaLengkap = namaLengkap;
        this.noHp = noHp;
        this.email = email;
        this.catatan = catatan;
    }

    public int getIdPelanggan() {
        return idPelanggan;
    }

    public void setIdPelanggan(int idPelanggan) {
        this.idPelanggan = idPelanggan;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getNoHp() {
        return noHp;
    }

    public void setNoHp(String noHp) {
        this.noHp = noHp;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan;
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
        return namaLengkap + " (" + noHp + ")";
    }
}
