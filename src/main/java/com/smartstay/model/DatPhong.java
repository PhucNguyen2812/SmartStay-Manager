package com.smartstay.model;

import java.time.LocalDateTime;

/**
 * Model đại diện cho một bản ghi đặt phòng.
 * Ánh xạ với bảng "datphong" trong PostgreSQL.
 */
public class DatPhong {

    private int madatphong;
    private int maphong;
    private Integer mathanhvien;    // Nullable - khách vãng lai
    private LocalDateTime giocheckin;
    private LocalDateTime giocheckout;
    private int songay;

    // Thông tin tài chính từ C engine (đơn vị: VNĐ)
    private long giacoban;
    private long phucapR1;
    private long giamgiaR2;
    private long giamgiaR3;
    private long phucapR4;
    private long tonghoadon;

    private String trangthai;
    private LocalDateTime ngaytao;

    // --- Constructors ---

    public DatPhong() {}

    // --- Getters & Setters ---

    public int getMadatphong() { return madatphong; }
    public void setMadatphong(int madatphong) { this.madatphong = madatphong; }

    public int getMaphong() { return maphong; }
    public void setMaphong(int maphong) { this.maphong = maphong; }

    public Integer getMathanhvien() { return mathanhvien; }
    public void setMathanhvien(Integer mathanhvien) { this.mathanhvien = mathanhvien; }

    public LocalDateTime getGiocheckin() { return giocheckin; }
    public void setGiocheckin(LocalDateTime giocheckin) { this.giocheckin = giocheckin; }

    public LocalDateTime getGiocheckout() { return giocheckout; }
    public void setGiocheckout(LocalDateTime giocheckout) { this.giocheckout = giocheckout; }

    public int getSongay() { return songay; }
    public void setSongay(int songay) { this.songay = songay; }

    public long getGiacoban() { return giacoban; }
    public void setGiacoban(long giacoban) { this.giacoban = giacoban; }

    public long getPhucapR1() { return phucapR1; }
    public void setPhucapR1(long phucapR1) { this.phucapR1 = phucapR1; }

    public long getGiamgiaR2() { return giamgiaR2; }
    public void setGiamgiaR2(long giamgiaR2) { this.giamgiaR2 = giamgiaR2; }

    public long getGiamgiaR3() { return giamgiaR3; }
    public void setGiamgiaR3(long giamgiaR3) { this.giamgiaR3 = giamgiaR3; }

    public long getPhucapR4() { return phucapR4; }
    public void setPhucapR4(long phucapR4) { this.phucapR4 = phucapR4; }

    public long getTonghoadon() { return tonghoadon; }
    public void setTonghoadon(long tonghoadon) { this.tonghoadon = tonghoadon; }

    public String getTrangthai() { return trangthai; }
    public void setTrangthai(String trangthai) { this.trangthai = trangthai; }

    public LocalDateTime getNgaytao() { return ngaytao; }
    public void setNgaytao(LocalDateTime ngaytao) { this.ngaytao = ngaytao; }
}
