package com.smartstay.db;

import com.smartstay.model.DatPhong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;

public class DatPhongRepository {

    private static final Logger logger = LoggerFactory.getLogger(DatPhongRepository.class);
    private final JdbcTemplate jdbcTemplate;

    public DatPhongRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Khởi tạo quá trình check-in (Lưu thông tin trước khi tính tiền).
     * @param datPhong Thực thể DatPhong ban đầu.
     * @return madatphong (ID tự sinh từ DB).
     */
    public int createCheckIn(DatPhong datPhong) {
        String sql = "INSERT INTO datphong (maphong, mathanhvien, giocheckin, songay, giacoban, phucapR1, giamgiaR2, giamgiaR3, phucapR4, tonghoadon) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setInt(1, datPhong.getMaphong());
                
                if (datPhong.getMathanhvien() != null) {
                    ps.setInt(2, datPhong.getMathanhvien());
                } else {
                    ps.setNull(2, java.sql.Types.INTEGER);
                }
                
                ps.setTimestamp(3, Timestamp.valueOf(datPhong.getGiocheckin()));
                ps.setInt(4, datPhong.getSongay());
                ps.setLong(5, datPhong.getGiacoban());
                ps.setLong(6, datPhong.getPhucapR1());
                ps.setLong(7, datPhong.getGiamgiaR2());
                ps.setLong(8, datPhong.getGiamgiaR3());
                ps.setLong(9, datPhong.getPhucapR4());
                ps.setLong(10, datPhong.getTonghoadon());

                return ps;
            }, keyHolder);

            if (keyHolder.getKey() != null) {
                return keyHolder.getKey().intValue();
            }
        } catch (Exception e) {
            logger.error("Lỗi khi tạo DatPhong mới: {}", e.getMessage());
        }
        return -1;
    }

    /**
     * Cập nhật thông tin tài chính (Sau khi chạy mô-đun Native C).
     * @param datPhong Chứa các kết quả hóa đơn đã tính trong DLL.
     * @return true nếu update thành công.
     */
    public boolean updateBillingResult(DatPhong datPhong) {
        String sql = "UPDATE datphong SET giacoban = ?, phucapR1 = ?, giamgiaR2 = ?, giamgiaR3 = ?, " +
                     "phucapR4 = ?, tonghoadon = ?, trangthai = ? WHERE madatphong = ?";
        try {
            int rows = jdbcTemplate.update(sql,
                    datPhong.getGiacoban(),
                    datPhong.getPhucapR1(),
                    datPhong.getGiamgiaR2(),
                    datPhong.getGiamgiaR3(),
                    datPhong.getPhucapR4(),
                    datPhong.getTonghoadon(),
                    datPhong.getTrangthai(),
                    datPhong.getMadatphong()
            );
            return rows > 0;
        } catch (Exception e) {
            logger.error("Lỗi cập nhật kết quả Billing: {}", e.getMessage());
            return false;
        }
    }
}
