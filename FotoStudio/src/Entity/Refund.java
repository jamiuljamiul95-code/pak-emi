package Entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Representasi tabel `refund`.
 */
public class Refund {

    public enum StatusRefund {
        MENUNGGU, DIPROSES, SELESAI, DITOLAK;

        public String getLabel() {
            return name().charAt(0) + name().substring(1).toLowerCase();
        }
    }

    private int idRefund;
    private int idBooking;
    private Integer idTransaksi;
    private BigDecimal totalTerbayar;
    private BigDecimal persentaseRefund;
    private BigDecimal nominalRefund;
    private StatusRefund statusRefund;
    private String alasan;
    private String catatanAdmin;
    private Integer idAdmin;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;

    public Refund() {
    }

    public int getIdRefund() {
        return idRefund;
    }

    public void setIdRefund(int idRefund) {
        this.idRefund = idRefund;
    }

    public int getIdBooking() {
        return idBooking;
    }

    public void setIdBooking(int idBooking) {
        this.idBooking = idBooking;
    }

    public Integer getIdTransaksi() {
        return idTransaksi;
    }

    public void setIdTransaksi(Integer idTransaksi) {
        this.idTransaksi = idTransaksi;
    }

    public BigDecimal getTotalTerbayar() {
        return totalTerbayar;
    }

    public void setTotalTerbayar(BigDecimal totalTerbayar) {
        this.totalTerbayar = totalTerbayar;
    }

    public BigDecimal getPersentaseRefund() {
        return persentaseRefund;
    }

    public void setPersentaseRefund(BigDecimal persentaseRefund) {
        this.persentaseRefund = persentaseRefund;
    }

    public BigDecimal getNominalRefund() {
        return nominalRefund;
    }

    public void setNominalRefund(BigDecimal nominalRefund) {
        this.nominalRefund = nominalRefund;
    }

    public StatusRefund getStatusRefund() {
        return statusRefund;
    }

    public void setStatusRefund(StatusRefund statusRefund) {
        this.statusRefund = statusRefund;
    }

    public String getAlasan() {
        return alasan;
    }

    public void setAlasan(String alasan) {
        this.alasan = alasan;
    }

    public String getCatatanAdmin() {
        return catatanAdmin;
    }

    public void setCatatanAdmin(String catatanAdmin) {
        this.catatanAdmin = catatanAdmin;
    }

    public Integer getIdAdmin() {
        return idAdmin;
    }

    public void setIdAdmin(Integer idAdmin) {
        this.idAdmin = idAdmin;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }
}
