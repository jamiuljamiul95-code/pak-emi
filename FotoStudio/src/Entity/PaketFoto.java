package Entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Representasi tabel `paket_foto`.
 */
public class PaketFoto {

    private int idPaket;
    private String namaPaket;
    private BigDecimal harga;
    private int durasiMenit;
    private int maksOrang;
    private String fasilitas;
    private String deskripsi;
    private String gambarPath;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public PaketFoto() {
    }

    public PaketFoto(int idPaket, String namaPaket, BigDecimal harga, int durasiMenit,
                     int maksOrang, String fasilitas, String deskripsi, String gambarPath, boolean active) {
        this.idPaket = idPaket;
        this.namaPaket = namaPaket;
        this.harga = harga;
        this.durasiMenit = durasiMenit;
        this.maksOrang = maksOrang;
        this.fasilitas = fasilitas;
        this.deskripsi = deskripsi;
        this.gambarPath = gambarPath;
        this.active = active;
    }

    public int getIdPaket() {
        return idPaket;
    }

    public void setIdPaket(int idPaket) {
        this.idPaket = idPaket;
    }

    public String getNamaPaket() {
        return namaPaket;
    }

    public void setNamaPaket(String namaPaket) {
        this.namaPaket = namaPaket;
    }

    public BigDecimal getHarga() {
        return harga;
    }

    public void setHarga(BigDecimal harga) {
        this.harga = harga;
    }

    public int getDurasiMenit() {
        return durasiMenit;
    }

    public void setDurasiMenit(int durasiMenit) {
        this.durasiMenit = durasiMenit;
    }

    public int getMaksOrang() {
        return maksOrang;
    }

    public void setMaksOrang(int maksOrang) {
        this.maksOrang = maksOrang;
    }

    public String getFasilitas() {
        return fasilitas;
    }

    public void setFasilitas(String fasilitas) {
        this.fasilitas = fasilitas;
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
        return namaPaket;
    }
}
