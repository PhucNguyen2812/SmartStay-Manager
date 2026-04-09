package com.smartstay.model;

/**
 * Model đại diện cho một phòng trong hệ thống.
 * Ánh xạ với bảng "phong" trong PostgreSQL.
 */
public class Phong {

    private int maphong;
    private String tenphong;
    private String loaiphong;
    private long gia;           // long tương ứng BIGINT PostgreSQL và long long C
    private String trangthai;   // 'Trong', 'DaDat', 'DangDon'
    private int tang;
    private String ghichu;

    // --- Constructors ---

    public Phong() {}

    public Phong(int maphong, String tenphong, String loaiphong,
                 long gia, String trangthai, int tang, String ghichu) {
        this.maphong = maphong;
        this.tenphong = tenphong;
        this.loaiphong = loaiphong;
        this.gia = gia;
        this.trangthai = trangthai;
        this.tang = tang;
        this.ghichu = ghichu;
    }

    // --- Getters & Setters ---

    public int getMaphong() { return maphong; }
    public void setMaphong(int maphong) { this.maphong = maphong; }

    public String getTenphong() { return tenphong; }
    public void setTenphong(String tenphong) { this.tenphong = tenphong; }

    public String getLoaiphong() { return loaiphong; }
    public void setLoaiphong(String loaiphong) { this.loaiphong = loaiphong; }

    public long getGia() { return gia; }
    public void setGia(long gia) { this.gia = gia; }

    public String getTrangthai() { return trangthai; }
    public void setTrangthai(String trangthai) { this.trangthai = trangthai; }

    public int getTang() { return tang; }
    public void setTang(int tang) { this.tang = tang; }

    public String getGhichu() { return ghichu; }
    public void setGhichu(String ghichu) { this.ghichu = ghichu; }

    @Override
    public String toString() {
        return "Phong{maphong=" + maphong + ", tenphong='" + tenphong +
               "', trangthai='" + trangthai + "', gia=" + gia + "}";
    }
}
