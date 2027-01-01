package Entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Representasi tabel `jadwal`.
 */
public class Jadwal {

    public enum StatusSlot {
        TERSEDIA("Tersedia"),
        DIBOOKING("Dibooking"),
        DITUTUP("Ditutup");

        private final String label;

        StatusSlot(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private int idJadwal;
    private LocalDate tanggal;
    private LocalTime jamMulai;
    private LocalTime jamSelesai;
    private StatusSlot statusSlot;
    private Integer idBooking;
    private String keterangan;
    private LocalDateTime updatedAt;

    public Jadwal() {
    }

    public int getIdJadwal() {
        return idJadwal;
    }

    public void setIdJadwal(int idJadwal) {
        this.idJadwal = idJadwal;
    }

    public LocalDate getTanggal() {
        return tanggal;
    }

    public void setTanggal(LocalDate tanggal) {
        this.tanggal = tanggal;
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

    public StatusSlot getStatusSlot() {
        return statusSlot;
    }

    public void setStatusSlot(StatusSlot statusSlot) {
        this.statusSlot = statusSlot;
    }

    public Integer getIdBooking() {
        return idBooking;
    }

    public void setIdBooking(Integer idBooking) {
        this.idBooking = idBooking;
    }

    public String getKeterangan() {
        return keterangan;
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
