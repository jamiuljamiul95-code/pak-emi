package Entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Representasi tabel `booking`.
 * Status booking dan status pembayaran dipisahkan secara tegas.
 */
public class Booking {

    public enum StatusBooking {
        MENUNGGU_KONFIRMASI("Menunggu Konfirmasi"),
        DITERIMA("Diterima"),
        DITOLAK("Ditolak"),
        MENUNGGU_PEMBATALAN("Menunggu Pembatalan"),
        DIBATALKAN("Dibatalkan"),
        SELESAI("Selesai"),
        KEDALUWARSA("Kedaluwarsa");

        private final String label;

        StatusBooking(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum StatusPembayaran {
        BELUM_DIBAYAR("Belum Dibayar"),
        MENUNGGU_VERIFIKASI("Menunggu Verifikasi"),
        DP_TERVERIFIKASI("DP Terverifikasi"),
        LUNAS("Lunas"),
        DITOLAK("Ditolak"),
        REFUND_DIPROSES("Refund Diproses"),
        REFUND_SELESAI("Refund Selesai");

        private final String label;

        StatusPembayaran(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private int idBooking;
    private String kodeBooking;
    private int idPelanggan;
    private int idPaket;
    private Integer idKonsep;
    private LocalDate tanggalPemotretan;
    private LocalTime jamMulai;
    private LocalTime jamSelesai;
    private int jumlahOrang;
    private String catatanPelanggan;
    private BigDecimal totalHarga;
    private BigDecimal nominalDpWajib;
    private StatusBooking statusBooking;
    private StatusPembayaran statusPembayaran;
    private LocalDateTime batasWaktuBayar;
    private String alasanPenolakan;
    private String alasanPembatalan;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Field bantu opsional untuk tampilan JOIN
    private String namaPelanggan;
    private String noHpPelanggan;
    private String namaPaket;
    private String namaKonsep;

    public Booking() {
    }

    public int getIdBooking() {
        return idBooking;
    }

    public void setIdBooking(int idBooking) {
        this.idBooking = idBooking;
    }

    public String getKodeBooking() {
        return kodeBooking;
    }

    public void setKodeBooking(String kodeBooking) {
        this.kodeBooking = kodeBooking;
    }

    public int getIdPelanggan() {
        return idPelanggan;
    }

    public void setIdPelanggan(int idPelanggan) {
        this.idPelanggan = idPelanggan;
    }

    public int getIdPaket() {
        return idPaket;
    }

    public void setIdPaket(int idPaket) {
        this.idPaket = idPaket;
    }

    public Integer getIdKonsep() {
        return idKonsep;
    }

    public void setIdKonsep(Integer idKonsep) {
        this.idKonsep = idKonsep;
    }

    public LocalDate getTanggalPemotretan() {
        return tanggalPemotretan;
    }

    public void setTanggalPemotretan(LocalDate tanggalPemotretan) {
        this.tanggalPemotretan = tanggalPemotretan;
    }

    public LocalTime getJamMulai() {
        return jamMulai;
    }

    public void setJamMulai(LocalTime jamMulai) {
        this.jamMulai = jamMulai;
    }

    public LocalTime getJamSelesai() {
        return jamSelesai;
    }

    public void setJamSelesai(LocalTime jamSelesai) {
        this.jamSelesai = jamSelesai;
    }

    public int getJumlahOrang() {
        return jumlahOrang;
    }

    public void setJumlahOrang(int jumlahOrang) {
        this.jumlahOrang = jumlahOrang;
    }

    public String getCatatanPelanggan() {
        return catatanPelanggan;
    }

    public void setCatatanPelanggan(String catatanPelanggan) {
        this.catatanPelanggan = catatanPelanggan;
    }

    public BigDecimal getTotalHarga() {
        return totalHarga;
    }

    public void setTotalHarga(BigDecimal totalHarga) {
        this.totalHarga = totalHarga;
    }

    public BigDecimal getNominalDpWajib() {
        return nominalDpWajib;
    }

    public void setNominalDpWajib(BigDecimal nominalDpWajib) {
        this.nominalDpWajib = nominalDpWajib;
    }

    public StatusBooking getStatusBooking() {
        return statusBooking;
    }

    public void setStatusBooking(StatusBooking statusBooking) {
        this.statusBooking = statusBooking;
    }

    public StatusPembayaran getStatusPembayaran() {
        return statusPembayaran;
    }

    public void setStatusPembayaran(StatusPembayaran statusPembayaran) {
        this.statusPembayaran = statusPembayaran;
    }

    public LocalDateTime getBatasWaktuBayar() {
        return batasWaktuBayar;
    }

    public void setBatasWaktuBayar(LocalDateTime batasWaktuBayar) {
        this.batasWaktuBayar = batasWaktuBayar;
    }

    public String getAlasanPenolakan() {
        return alasanPenolakan;
    }

    public void setAlasanPenolakan(String alasanPenolakan) {
        this.alasanPenolakan = alasanPenolakan;
    }

    public String getAlasanPembatalan() {
        return alasanPembatalan;
    }

    public void setAlasanPembatalan(String alasanPembatalan) {
        this.alasanPembatalan = alasanPembatalan;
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

    public String getNamaPelanggan() {
        return namaPelanggan;
    }

    public void setNamaPelanggan(String namaPelanggan) {
        this.namaPelanggan = namaPelanggan;
    }

    public String getNoHpPelanggan() {
        return noHpPelanggan;
    }

    public void setNoHpPelanggan(String noHpPelanggan) {
        this.noHpPelanggan = noHpPelanggan;
    }

    public String getNamaPaket() {
        return namaPaket;
    }

    public void setNamaPaket(String namaPaket) {
        this.namaPaket = namaPaket;
    }

    public String getNamaKonsep() {
        return namaKonsep;
    }

    public void setNamaKonsep(String namaKonsep) {
        this.namaKonsep = namaKonsep;
    }
}
