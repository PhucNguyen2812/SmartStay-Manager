package com.smartstay.jni;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * NativeBillingConnector - JNI Bridge cho C Engine tính toán hóa đơn.
 *
 * Quản lý vòng đời nạp DLL và khai báo native methods.
 * Phương châm Fail-Safe: Kiểm tra isLoaded trước mọi lời gọi native.
 *
 * Data Flow: Java (long params) -> JNI (jlong) -> C (long long) -> JNI (jlongArray) -> Java
 */
public class NativeBillingConnector {

    private static final Logger logger = LoggerFactory.getLogger(NativeBillingConnector.class);
    private static final String LIBRARY_NAME = "smartstay_manager_native";

    /** Trạng thái nạp DLL - volatile để an toàn với đa luồng */
    private static volatile boolean isLoaded = false;
    private static String loadErrorMessage = null;

    // --- Static initializer: Nạp DLL khi class được load ---
    static {
        tryLoadLibrary();
    }

    private static void tryLoadLibrary() {
        try {
            System.loadLibrary(LIBRARY_NAME);
            isLoaded = true;
            logger.info("✅ DLL '{}' nạp thành công.", LIBRARY_NAME);
        } catch (UnsatisfiedLinkError e) {
            isLoaded = false;
            loadErrorMessage = "❌ Không thể nạp thư viện native '" + LIBRARY_NAME + "'. " +
                               "Kiểm tra DLL tại 'src/main/resources/native/'. " +
                               "Lỗi chi tiết: " + e.getMessage();
            logger.error(loadErrorMessage, e);
        }
    }

    // ==========================================================================
    // Native Method Declaration
    // ==========================================================================

    /**
     * Tính toán hóa đơn theo từng bước (Step-by-Step) dựa trên Business Rules R1-R4.
     *
     * <p><b>Tham số đầu vào (Java Long -> jlong trong C):</b>
     * <ul>
     *   <li>{@code giaCoban}   - Giá cơ bản của phòng (VNĐ), phải > 0</li>
     *   <li>{@code soNgay}     - Số ngày lưu trú, phải > 0</li>
     *   <li>{@code gioCheckin} - Giờ check-in (0-23), dùng cho R1</li>
     *   <li>{@code maHangThe}  - 0=Thường, 1=Silver, 2=Gold (dùng cho R2)</li>
     *   <li>{@code laCuoiTuan} - 1 nếu là ngày cuối tuần, 0 nếu ngày thường (R4)</li>
     *   <li>{@code laNgayLe}   - 1 nếu là ngày lễ, 0 nếu không (R4)</li>
     * </ul>
     *
     * <p><b>Giá trị trả về (jlongArray với 6 phần tử):</b>
     * <ul>
     *   <li>[0] {@code tongHoaDon} - Tổng hóa đơn cuối cùng</li>
     *   <li>[1] {@code phucapR4}   - Khoản phụ thu từ R4 (Cao điểm)</li>
     *   <li>[2] {@code phucapR1}   - Khoản phụ thu từ R1 (Early Check-in)</li>
     *   <li>[3] {@code giamgiaR3}  - Khoản giảm giá từ R3 (Dài hạn) - giá trị dương</li>
     *   <li>[4] {@code giamgiaR2}  - Khoản giảm giá từ R2 (Thành viên) - giá trị dương</li>
     *   <li>[5] {@code giaCoban}   - Giá cơ bản tổng (giaCoban * soNgay) trước khi áp rules</li>
     * </ul>
     *
     * @return long[] với 6 phần tử, hoặc null nếu DLL chưa được nạp
     */
    public native long[] CalculateSteps(
        long giaCoban,
        long soNgay,
        long gioCheckin,
        long maHangThe,
        long laCuoiTuan,
        long laNgayLe
    );

    // ==========================================================================
    // Public API
    // ==========================================================================

    /**
     * Kiểm tra DLL đã được nạp thành công chưa.
     * @return true nếu ready, false nếu gặp lỗi
     */
    public static boolean isLibraryLoaded() {
        return isLoaded;
    }

    /**
     * Lấy thông báo lỗi khi DLL không nạp được.
     * @return Chuỗi thông báo lỗi, hoặc null nếu DLL load thành công
     */
    public static String getLoadErrorMessage() {
        return loadErrorMessage;
    }

    /**
     * Gọi CalculateSteps với kiểm tra an toàn (Fail-Safe wrapper).
     *
     * @return long[] kết quả, hoặc ném IllegalStateException nếu DLL chưa nạp
     * @throws IllegalStateException nếu native library chưa được nạp
     * @throws IllegalArgumentException nếu tham số không hợp lệ
     */
    public long[] calculateStepsSafe(
        long giaCoban,
        long soNgay,
        long gioCheckin,
        long maHangThe,
        long laCuoiTuan,
        long laNgayLe
    ) {
        // Kiểm tra DLL
        if (!isLoaded) {
            throw new IllegalStateException(
                "Native library chưa được nạp. " + loadErrorMessage
            );
        }

        // Kiểm tra tham số đầu vào (Java-side Sanitization)
        if (giaCoban <= 0) {
            throw new IllegalArgumentException("giaCoban phải > 0, nhận được: " + giaCoban);
        }
        if (soNgay <= 0) {
            throw new IllegalArgumentException("soNgay phải > 0, nhận được: " + soNgay);
        }
        if (gioCheckin < 0 || gioCheckin > 23) {
            throw new IllegalArgumentException("gioCheckin phải trong khoảng [0, 23], nhận được: " + gioCheckin);
        }
        if (maHangThe < 0 || maHangThe > 2) {
            throw new IllegalArgumentException("maHangThe phải là 0, 1 hoặc 2, nhận được: " + maHangThe);
        }

        logger.debug("Gọi CalculateSteps: giaCoban={}, soNgay={}, gioCheckin={}, maHangThe={}, cuoiTuan={}, ngayLe={}",
                     giaCoban, soNgay, gioCheckin, maHangThe, laCuoiTuan, laNgayLe);

        long[] result = CalculateSteps(giaCoban, soNgay, gioCheckin, maHangThe, laCuoiTuan, laNgayLe);

        if (result == null || result.length != 6) {
            throw new RuntimeException("C engine trả về kết quả không hợp lệ (null hoặc length != 6).");
        }

        logger.debug("Kết quả: tong={}, R4={}, R1={}, R3={}, R2={}, giaCoban={}",
                     result[0], result[1], result[2], result[3], result[4], result[5]);

        return result;
    }
}
