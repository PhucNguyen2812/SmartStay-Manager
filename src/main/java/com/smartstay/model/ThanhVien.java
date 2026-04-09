package com.smartstay.model;

import java.time.LocalDateTime;

/**
 * Model đại diện cho một thành viên trong hệ thống (phục vụ Rule 2).
 * Ánh xạ với bảng "thanhvien" trong PostgreSQL.
 */
public class ThanhVien {

    private int mathanhvien;
    private String hoten;
    private String sdt;
    private String email;
    private String hangthe; // 'Thuong', 'Silver', 'Gold'
    private LocalDateTime ngaytao;

    public ThanhVien() {}

    public ThanhVien(int mathanhvien, String hoten, String sdt, String email, String hangthe, LocalDateTime ngaytao) {
        this.mathanhvien = mathanhvien;
        this.hoten = hoten;
        this.sdt = sdt;
        this.email = email;
        this.hangthe = hangthe;
        this.ngaytao = ngaytao;
    }

    public int getMathanhvien() { return mathanhvien; }
    public void setMathanhvien(int mathanhvien) { this.mathanhvien = mathanhvien; }

    public String getHoten() { return hoten; }
    public void setHoten(String hoten) { this.hoten = hoten; }

    public String getSdt() { return sdt; }
    public void setSdt(String sdt) { this.sdt = sdt; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getHangthe() { return hangthe; }
    public void setHangthe(String hangthe) { this.hangthe = hangthe; }

    public LocalDateTime getNgaytao() { return ngaytao; }
    public void setNgaytao(LocalDateTime ngaytao) { this.ngaytao = ngaytao; }
}
