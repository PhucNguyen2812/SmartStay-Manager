package com.smartstay.service;

import com.smartstay.db.DatPhongRepository;
import com.smartstay.db.PhongRepository;
import com.smartstay.db.ThanhVienRepository;
import com.smartstay.jni.NativeBillingConnector;
import com.smartstay.model.DatPhong;
import com.smartstay.model.Phong;
import com.smartstay.model.ThanhVien;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * BillingService - Trái tim của Hệ thống Tích hợp Phase 3.
 * Điều phối dữ liệu từ DB, gọi C Engine qua JNI và cập nhật kết quả hóa đơn.
 */
public class BillingService {

    private static final Logger logger = LoggerFactory.getLogger(BillingService.class);

    private final PhongRepository phongRepository;
    private final ThanhVienRepository thanhVienRepository;
    private final DatPhongRepository datPhongRepository;
    private final NativeBillingConnector billingConnector;

    public BillingService(PhongRepository phongRepository,
                          ThanhVienRepository thanhVienRepository,
                          DatPhongRepository datPhongRepository,
                          NativeBillingConnector billingConnector) {
        this.phongRepository = phongRepository;
        this.thanhVienRepository = thanhVienRepository;
        this.datPhongRepository = datPhongRepository;
        this.billingConnector = billingConnector;
    }

    /**
     * Thực hiện thanh toán và cập nhật hóa đơn.
     * Thu thập thông tin từ DatPhong -> Gọi Native C -> Update Invoice.
     *
     * @param datPhong Hệ thống đã cung cấp đối tượng datPhong hợp lệ.
     * @return true nếu C tính hợp lệ và Database update thành công.
     */
    public boolean processCheckout(DatPhong datPhong) {
        try {
            // Lấy thông tin phòng để lấy giá cơ bản
            Phong phong = phongRepository.findAll().stream()
                    .filter(p -> p.getMaphong() == datPhong.getMaphong())
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy Phòng ID=" + datPhong.getMaphong()));

            // Tính số ngày
            long soNgay = (datPhong.getGiocheckout() != null)
                    ? ChronoUnit.DAYS.between(datPhong.getGiocheckin().toLocalDate(), datPhong.getGiocheckout().toLocalDate())
                    : datPhong.getSongay();
            if (soNgay <= 0) soNgay = 1; // Mặc định tính 1 ngày nếu trong ngày.

            // Chuyển giờ Check-in để tính R1
            long gioCheckin = datPhong.getGiocheckin().getHour();

            // Xác định maHangThe (0=Thường, 1=Silver, 2=Gold)
            long maHangThe = 0;
            if (datPhong.getMathanhvien() != null) {
                Optional<ThanhVien> tvOpt = thanhVienRepository.findById(datPhong.getMathanhvien());
                if (tvOpt.isPresent()) {
                    String hang = tvOpt.get().getHangthe();
                    if ("Silver".equalsIgnoreCase(hang)) maHangThe = 1;
                    else if ("Gold".equalsIgnoreCase(hang)) maHangThe = 2;
                }
            }

            // R4: Cuối tuần / Lễ
            long cuoiTuan = (isWeekend(datPhong.getGiocheckout()) || isWeekend(datPhong.getGiocheckin())) ? 1 : 0;
            long ngayLe = isHoliday(datPhong.getGiocheckout()) ? 1 : 0;

            // Gọi JNI -> Vượt giới hạn JVM
            logger.info("📡 Tích hợp JNI: Gửi params xuống C Engine...");
            long[] result = billingConnector.calculateStepsSafe(
                    phong.getGia(),
                    soNgay,
                    gioCheckin,
                    maHangThe,
                    cuoiTuan,
                    ngayLe
            );

            // Mảng trả về của Phase 2: [0]=tong, [1]=R4, [2]=R1, [3]=R3, [4]=R2, [5]=giaCoBanBase
            if (result[0] == -1) {
                logger.error("❌ C Engine từ chối do Overflow hoặc logic fail.");
                return false;
            }

            // Unpack vào DatPhong (Non-transactional, insert/update updateBillingResult separated)
            datPhong.setGiacoban(result[5]);
            datPhong.setPhucapR4(result[1]);
            datPhong.setPhucapR1(result[2]);
            datPhong.setGiamgiaR3(result[3]);
            datPhong.setGiamgiaR2(result[4]);
            datPhong.setTonghoadon(result[0]);

            datPhong.setTrangthai("CheckedOut");

            // Lưu Database
            boolean updated = datPhongRepository.updateBillingResult(datPhong);
            if (updated) {
                phongRepository.updateTrangthai(datPhong.getMaphong(), "Trong");
                logger.info("✅ Cập nhật Hóa đơn và DB thành công. Tổng tiền = {}", result[0]);
                return true;
            }

        } catch (Exception e) {
            logger.error("Lỗi trong quá trình Integration/Quy trình thanh toán: {}", e.getMessage(), e);
        }
        return false;
    }

    private boolean isWeekend(java.time.LocalDateTime dt) {
        if (dt == null) return false;
        java.time.DayOfWeek day = dt.getDayOfWeek();
        return day == java.time.DayOfWeek.SATURDAY || day == java.time.DayOfWeek.SUNDAY;
    }

    private boolean isHoliday(java.time.LocalDateTime dt) {
        // Hardcode mock cho bài tập
        return false;
    }
}
