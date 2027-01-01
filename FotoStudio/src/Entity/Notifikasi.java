package Entity;

import java.time.LocalDateTime;

/**
 * Representasi tabel `notifikasi` (notifikasi dalam aplikasi).
 */
public class Notifikasi {

    public enum TipePenerima {
        ADMIN, PELANGGAN
    }

    public enum Kategori {
        BOOKING, PEMBAYARAN, PEMBATALAN, PENGINGAT, SISTEM
    }

    private int idNotifikasi;
    private TipePenerima tipePenerima;
    private Integer idBooking;
    private String judul;
    private String pesan;
    private Kategori kategori;
    private boolean read;
    private LocalDateTime createdAt;

    public Notifikasi() {
    }

    public int getIdNotifikasi() {
        return idNotifikasi;
    }

    public void setIdNotifikasi(int idNotifikasi) {
        this.idNotifikasi = idNotifikasi;
    }

    public TipePenerima getTipePenerima() {
        return tipePenerima;
    }

    public void setTipePenerima(TipePenerima tipePenerima) {
        this.tipePenerima = tipePenerima;
    }

    public Integer getIdBooking() {
        return idBooking;
    }

    public void setIdBooking(Integer idBooking) {
        this.idBooking = idBooking;
    }

    public String getJudul() {
        return judul;
    }

    public void setJudul(String judul) {
        this.judul = judul;
    }

    public String getPesan() {
        return pesan;
    }

    public void setPesan(String pesan) {
        this.pesan = pesan;
    }

    public Kategori getKategori() {
        return kategori;
    }

    public void setKategori(Kategori kategori) {
        this.kategori = kategori;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
