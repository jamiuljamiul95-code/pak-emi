package Entity;

import java.time.LocalDateTime;

/**
 * Representasi tabel `galeri`.
 */
public class Galeri {

    private int idGaleri;
    private String judul;
    private String kategori;
    private String deskripsi;
    private String gambarPath;
    private Integer idPaket;
    private Integer idKonsep;
    private LocalDateTime createdAt;

    public Galeri() {
    }

    public int getIdGaleri() {
        return idGaleri;
    }

    public void setIdGaleri(int idGaleri) {
        this.idGaleri = idGaleri;
    }

    public String getJudul() {
        return judul;
    }

    public void setJudul(String judul) {
        this.judul = judul;
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori;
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

    public Integer getIdPaket() {
        return idPaket;
    }

    public void setIdPaket(Integer idPaket) {
        this.idPaket = idPaket;
    }

    public Integer getIdKonsep() {
        return idKonsep;
    }

    public void setIdKonsep(Integer idKonsep) {
        this.idKonsep = idKonsep;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
