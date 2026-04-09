package com.smartstay.jni;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * NativeBillingConnectorTest - Unit test cho JNI Bridge.
 *
 * QUAN TRỌNG: Test này chạy trên JVM thực tế (Hotspot) trên Windows.
 * DLL phải được nạp để các test Happy Path pass.
 * Nếu DLL không có, chỉ các test trạng thái (isLoaded) được xác minh.
 *
 * Testing Strategy (PLAN.md Section 4):
 * - Happy Path: Java gọi CalculateSteps và nhận lại mảng long[]
 * - Edge Cases: Tham số biên, Gold member miễn R1, ...
 */
class NativeBillingConnectorTest {

    private NativeBillingConnector connector;

    @BeforeEach
    void setUp() {
        connector = new NativeBillingConnector();
    }

    // ==========================================================================
    // DLL Load Status Tests (không cần DLL)
    // ==========================================================================

    @Test
    @DisplayName("isLibraryLoaded() trả về boolean hợp lệ (không throw)")
    void isLibraryLoaded_shouldNotThrow() {
        // Chỉ kiểm tra hàm không throw, không quan tâm giá trị
        assertDoesNotThrow(NativeBillingConnector::isLibraryLoaded);
    }

    @Test
    @DisplayName("Khi DLL không được nạp, getLoadErrorMessage() trả về thông báo lỗi")
    void getLoadErrorMessage_whenDllMissing_shouldReturnMessage() {
        if (!NativeBillingConnector.isLibraryLoaded()) {
            String msg = NativeBillingConnector.getLoadErrorMessage();
            assertNotNull(msg, "Thông báo lỗi không được null khi DLL thiếu");
            assertFalse(msg.isEmpty(), "Thông báo lỗi không được rỗng");
        }
    }

    // ==========================================================================
    // calculateStepsSafe() - Input Validation Tests (không cần DLL)
    // ==========================================================================

    @Test
    @DisplayName("calculateStepsSafe() ném IllegalStateException khi DLL chưa nạp")
    void calculateStepsSafe_whenDllNotLoaded_shouldThrowIllegalState() {
        Assumptions.assumeFalse(NativeBillingConnector.isLibraryLoaded(),
            "Test này chỉ chạy khi DLL chưa được nạp");

        assertThrows(IllegalStateException.class, () ->
            connector.calculateStepsSafe(350000L, 3L, 9L, 0L, 0L, 0L)
        );
    }

    @Test
    @DisplayName("calculateStepsSafe() ném IllegalArgumentException khi giaCoban <= 0")
    void calculateStepsSafe_withZeroGia_shouldThrowIllegalArgument() {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Test này chỉ chạy khi DLL đã được nạp");

        assertThrows(IllegalArgumentException.class, () ->
            connector.calculateStepsSafe(0L, 3L, 9L, 0L, 0L, 0L)
        );
    }

    @Test
    @DisplayName("calculateStepsSafe() ném IllegalArgumentException khi soNgay <= 0")
    void calculateStepsSafe_withZeroNgay_shouldThrowIllegalArgument() {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Test này chỉ chạy khi DLL đã được nạp");

        assertThrows(IllegalArgumentException.class, () ->
            connector.calculateStepsSafe(350000L, 0L, 9L, 0L, 0L, 0L)
        );
    }

    @Test
    @DisplayName("calculateStepsSafe() ném IllegalArgumentException khi gioCheckin > 23")
    void calculateStepsSafe_withInvalidGioCheckin_shouldThrowIllegalArgument() {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Test này chỉ chạy khi DLL đã được nạp");

        assertThrows(IllegalArgumentException.class, () ->
            connector.calculateStepsSafe(350000L, 3L, 25L, 0L, 0L, 0L)
        );
    }

    // ==========================================================================
    // Happy Path Tests (yêu cầu DLL đã nạp)
    // ==========================================================================

    @Test
    @DisplayName("CalculateSteps trả về mảng 6 phần tử hợp lệ")
    void calculateSteps_shouldReturnArrayOfSix() {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Bỏ qua: DLL chưa được nạp");

        long[] result = connector.calculateStepsSafe(350000L, 3L, 12L, 0L, 0L, 0L);

        assertNotNull(result);
        assertEquals(6, result.length, "Kết quả phải có đúng 6 phần tử");
    }

    @Test
    @DisplayName("Giá cơ bản tổng = gia * soNgay (3 đêm, không có rule nào)")
    void calculateSteps_basicCase_shouldComputeCorrectBase() {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Bỏ qua: DLL chưa được nạp");

        // Thường, check-in ban ngày, không cuối tuần, không lễ
        // [0]=tong, [1]=R4, [2]=R1, [3]=R3, [4]=R2, [5]=giaCobanTong
        long[] result = connector.calculateStepsSafe(350000L, 3L, 12L, 0L, 0L, 0L);

        long expected_giaCobanTong = 350000L * 3; // 1.050.000
        long expected_r3 = expected_giaCobanTong * 10 / 100; // 10% vì 3-7 ngày
        long expected_tong = expected_giaCobanTong - expected_r3;
        assertEquals(expected_tong, result[0], "Tổng hóa đơn sau giảm R3");
        assertEquals(0L, result[1], "Không có phụ thu R4 (ngày thường)");
        assertEquals(0L, result[2], "Không có phụ thu R1 (check-in ban ngày)");
        assertEquals(expected_r3, result[3], "Giảm giá R3: 10% vì 3-7 ngày");
        assertEquals(0L, result[4], "Không có chiết khấu R2 (thành viên Thường)");
    }

    @Test
    @DisplayName("R1: Check-in trước 6h → phụ thu 100% giá đêm")
    void calculateSteps_earlyCheckin_shouldApplyR1_100Percent() {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Bỏ qua: DLL chưa được nạp");

        long giaCoban = 500000L;
        // [0]=tong, [1]=R4, [2]=R1, [3]=R3, [4]=R2, [5]=giaCobanTong
        long[] result = connector.calculateStepsSafe(giaCoban, 2L, 3L, 0L, 0L, 0L);

        assertEquals(giaCoban, result[2], "R1 phụ thu phải bằng 100% giá đêm (500.000)");
    }

    @Test
    @DisplayName("R1: Check-in 6-10h → phụ thu 50% giá đêm")
    void calculateSteps_morningCheckin_shouldApplyR1_50Percent() {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Bỏ qua: DLL chưa được nạp");

        long giaCoban = 500000L;
        // [0]=tong, [1]=R4, [2]=R1, [3]=R3, [4]=R2, [5]=giaCobanTong
        long[] result = connector.calculateStepsSafe(giaCoban, 2L, 8L, 0L, 0L, 0L);

        assertEquals(giaCoban / 2, result[2], "R1 phụ thu phải bằng 50% giá đêm (250.000)");
    }

    @Test
    @DisplayName("R2: Gold member được miễn R1 và giảm 10% tổng")
    void calculateSteps_goldMember_shouldWaiveR1AndDiscount10Percent() {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Bỏ qua: DLL chưa được nạp");

        // [0]=tong, [1]=R4, [2]=R1, [3]=R3, [4]=R2, [5]=giaCobanTong
        long[] result = connector.calculateStepsSafe(500000L, 2L, 3L, 2L, 0L, 0L);

        assertEquals(0L, result[2], "Gold member phải được miễn R1");
        assertTrue(result[4] > 0L, "Gold member phải có giảm giá R2");
    }

    @Test
    @DisplayName("Tổng hóa đơn [5] phải > 0 với mọi tham số hợp lệ")
    void calculateSteps_alwaysPositiveFinalAmount() {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Bỏ qua: DLL chưa được nạp");

        // Trường hợp cực đoan: Gold, 10 ngày, check-in ban ngày, ngày lễ cuối tuần
        long[] result = connector.calculateStepsSafe(100000L, 10L, 12L, 2L, 1L, 1L);

        assertTrue(result[5] > 0L, "Tổng hóa đơn luôn phải dương");
    }

    // ==========================================================================
    // Parameterized Test: R3 Edge Cases
    // ==========================================================================

    @ParameterizedTest(name = "soNgay={0} → R3={1}%")
    @CsvSource({
        "1,  0",    // 1 ngày: Không có R3
        "2,  0",    // 2 ngày: Không có R3
        "3,  10",   // 3 ngày: Giảm 10%
        "7,  10",   // 7 ngày: Vẫn giảm 10%
        "8,  20",   // 8 ngày: Giảm 20%
        "30, 20"    // 30 ngày: Giảm 20%
    })
    @DisplayName("R3: Kiểm tra ngưỡng giảm giá theo số ngày")
    void calculateSteps_r3TierBoundaries_shouldApplyCorrectDiscount(int soNgay, int expectedTyLe) {
        Assumptions.assumeTrue(NativeBillingConnector.isLibraryLoaded(),
            "Bỏ qua: DLL chưa được nạp");

        long giaCoban = 1000000L;
        long[] result = connector.calculateStepsSafe(
            giaCoban, (long) soNgay, 12L, 0L, 0L, 0L
        );

        long expectedR3 = giaCoban * soNgay * expectedTyLe / 100L;
        assertEquals(expectedR3, result[3],
            "R3 cho " + soNgay + " ngày phải là " + expectedTyLe + "%");
    }
}
