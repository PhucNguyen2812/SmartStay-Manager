package com.smartstay.db;

import com.smartstay.model.Phong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/**
 * PhongRepository - Data Access Object cho bảng "phong".
 * Sử dụng Spring JdbcTemplate (không dùng Hibernate, gọn nhẹ theo RESEARCH.md).
 */
public class PhongRepository {

    private static final Logger logger = LoggerFactory.getLogger(PhongRepository.class);

    private final JdbcTemplate jdbcTemplate;

    public PhongRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // ==========================================================================
    // RowMapper: Chuyển đổi ResultSet -> Phong
    // ==========================================================================

    private static final RowMapper<Phong> PHONG_ROW_MAPPER = new RowMapper<Phong>() {
        @Override
        public Phong mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new Phong(
                rs.getInt("maphong"),
                rs.getString("tenphong"),
                rs.getString("loaiphong"),
                rs.getLong("gia"),
                rs.getString("trangthai"),
                rs.getInt("tang"),
                rs.getString("ghichu")
            );
        }
    };

    // ==========================================================================
    // Queries
    // ==========================================================================

    /**
     * Lấy toàn bộ danh sách phòng để hiển thị trên Dashboard.
     * @return Danh sách Phong, rỗng nếu lỗi kết nối DB
     */
    public List<Phong> findAll() {
        try {
            String sql = "SELECT maphong, tenphong, loaiphong, gia, trangthai, tang, ghichu " +
                         "FROM phong ORDER BY tang, maphong";
            return jdbcTemplate.query(sql, PHONG_ROW_MAPPER);
        } catch (DataAccessException e) {
            logger.error("❌ Lỗi kết nối DB khi truy vấn bảng phong: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * Tìm phòng theo ID.
     * @param maphong ID phòng cần tìm
     * @return Phong object hoặc null nếu không tìm thấy / lỗi DB
     */
    public Phong findById(int maphong) {
        try {
            String sql = "SELECT maphong, tenphong, loaiphong, gia, trangthai, tang, ghichu " +
                         "FROM phong WHERE maphong = ?";
            List<Phong> results = jdbcTemplate.query(sql, PHONG_ROW_MAPPER, maphong);
            return results.isEmpty() ? null : results.get(0);
        } catch (DataAccessException e) {
            logger.error("❌ Lỗi khi tìm phòng ID={}: {}", maphong, e.getMessage(), e);
            return null;
        }
    }

    /**
     * Cập nhật trạng thái phòng.
     * @param maphong ID phòng
     * @param trangthai Trạng thái mới: 'Trong', 'DaDat', 'DangDon'
     * @return true nếu thành công
     */
    public boolean updateTrangthai(int maphong, String trangthai) {
        try {
            String sql = "UPDATE phong SET trangthai = ? WHERE maphong = ?";
            int rowsAffected = jdbcTemplate.update(sql, trangthai, maphong);
            return rowsAffected > 0;
        } catch (DataAccessException e) {
            logger.error("❌ Lỗi khi cập nhật trạng thái phòng ID={}: {}", maphong, e.getMessage(), e);
            return false;
        }
    }

    /**
     * Đếm số phòng theo trạng thái.
     * @param trangthai Trạng thái cần đếm
     * @return Số lượng phòng
     */
    public int countByTrangthai(String trangthai) {
        try {
            String sql = "SELECT COUNT(*) FROM phong WHERE trangthai = ?";
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, trangthai);
            return count != null ? count : 0;
        } catch (DataAccessException e) {
            logger.error("❌ Lỗi khi đếm phòng theo trạng thái '{}': {}", trangthai, e.getMessage(), e);
            return 0;
        }
    }
}
