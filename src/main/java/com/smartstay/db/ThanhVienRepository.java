package com.smartstay.db;

import com.smartstay.model.ThanhVien;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.Optional;

public class ThanhVienRepository {

    private static final Logger logger = LoggerFactory.getLogger(ThanhVienRepository.class);
    private final JdbcTemplate jdbcTemplate;

    public ThanhVienRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<ThanhVien> rowMapper = (rs, rowNum) -> {
        ThanhVien t = new ThanhVien();
        t.setMathanhvien(rs.getInt("mathanhvien"));
        t.setHoten(rs.getString("hoten"));
        t.setSdt(rs.getString("sdt"));
        t.setEmail(rs.getString("email"));
        t.setHangthe(rs.getString("hangthe"));
        if (rs.getTimestamp("ngaytao") != null) {
            t.setNgaytao(rs.getTimestamp("ngaytao").toLocalDateTime());
        }
        return t;
    };

    /**
     * Tìm thành viên theo mã thành viên
     * @param mathanhvien ID của thành viên
     * @return Optional<ThanhVien> (Hỗ trợ Null Safety)
     */
    public Optional<ThanhVien> findById(int mathanhvien) {
        String sql = "SELECT * FROM thanhvien WHERE mathanhvien = ?";
        try {
            ThanhVien tv = jdbcTemplate.queryForObject(sql, rowMapper, mathanhvien);
            return Optional.ofNullable(tv);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        } catch (Exception e) {
            logger.error("Lỗi khi tìm kiếm thành viên MA={}: {}", mathanhvien, e.getMessage());
            return Optional.empty();
        }
    }
}
