package Entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Representasi tabel `pembayaran`.
 */
public class Pembayaran {

    public enum JenisPembayaran {
        DP, PELUNASAN, PENUH
    }

    public enum MetodePembayaran {
        TRANSFER_BANK("Transfer Bank"),
        QRIS_SIMULASI("QRIS Simulasi");

        private final String label;

        MetodePembayaran(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public enum StatusVerifikasi {
        MENUNGGU_VERIFIKASI("Menunggu Verifikasi"),
        DISETUJUI("Disetujui"),
        DITOLAK("Ditolak");

        private final String label;

        StatusVerifikasi(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private int idPembayaran;
    private int idBooking;
    private JenisPembayaran jenisPembayaran;
    private MetodePembayaran metodePembayaran;
    private BigDecimal nominalDibayar;
    private String buktiPath;
    private StatusVerifikasi statusVerifikasi;
    private String alasanPenolakan;
    private Integer idAdminVerifikator;
    private LocalDateTime tanggalUpload;
    private LocalDateTime tanggalVerifikasi;

    public Pembayaran() {
    }

    public int getIdPembayaran() {
        return idPembayaran;
    }

    public void setIdPembayaran(int idPembayaran) {
        this.idPembayaran = idPembayaran;
    }

    public int getIdBooking() {
        return idBooking;
    }

    public void setIdBooking(int idBooking) {
        this.idBooking = idBooking;
    }

    public JenisPembayaran getJenisPembayaran() {
        return jenisPembayaran;
    }

    public void setJenisPembayaran(JenisPembayaran jenisPembayaran) {
        this.jenisPembayaran = jenisPembayaran;
    }

    public MetodePembayaran getMetodePembayaran() {
        return metodePembayaran;
    }

    public void setMetodePembayaran(MetodePembayaran metodePembayaran) {
        this.metodePembayaran = metodePembayaran;
    }

    public BigDecimal getNominalDibayar() {
        return nominalDibayar;
    }

    public void setNominalDibayar(BigDecimal nominalDibayar) {
        this.nominalDibayar = nominalDibayar;
    }

    public String getBuktiPath() {
        return buktiPath;
    }

    public void setBuktiPath(String buktiPath) {
        this.buktiPath = buktiPath;
    }

    public StatusVerifikasi getStatusVerifikasi() {
        return statusVerifikasi;
    }

    public void setStatusVerifikasi(StatusVerifikasi statusVerifikasi) {
        this.statusVerifikasi = statusVerifikasi;
    }

    public String getAlasanPenolakan() {
        return alasanPenolakan;
    }

    public void setAlasanPenolakan(String alasanPenolakan) {
        this.alasanPenolakan = alasanPenolakan;
    }

    public Integer getIdAdminVerifikator() {
        return idAdminVerifikator;
    }

    public void setIdAdminVerifikator(Integer idAdminVerifikator) {
        this.idAdminVerifikator = idAdminVerifikator;
    }

    public LocalDateTime getTanggalUpload() {
        return tanggalUpload;
    }

    public void setTanggalUpload(LocalDateTime tanggalUpload) {
        this.tanggalUpload = tanggalUpload;
    }

    public LocalDateTime getTanggalVerifikasi() {
        return tanggalVerifikasi;
    }

    public void setTanggalVerifikasi(LocalDateTime tanggalVerifikasi) {
        this.tanggalVerifikasi = tanggalVerifikasi;
    }
}
