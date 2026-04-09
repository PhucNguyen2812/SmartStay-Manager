/**
 * test_billing.c - Unit Test cho C Billing Engine (SmartStay Manager)
 *
 * Kiem tra cac truong hop bien cu the (Business Rules R1-R4).
 * Khong can JVM - compile va chay bang GCC thuan.
 *
 * Bien dich va chay:
 *   gcc -std=c11 -Wall -Wextra -I src/main/c/include \
 *       src/main/c/tinh_toan_phong.c src/main/c/test_billing.c \
 *       -o build/test_billing.exe -DTEST_MODE
 *   .\build\test_billing.exe
 *
 * Luu y: Trong TEST_MODE, jni.h duoc mock bang stub trong file nay.
 */

#define TEST_MODE 1
#include <stdio.h>
#include <stdlib.h>
#include <assert.h>
#include <string.h>

/* ============================================================
 * JNI Stub cho TEST_MODE
 * (Thay the jni.h khi compile ma khong co JDK trong PATH cua test)
 * ============================================================ */
#ifdef TEST_MODE
  typedef long long jlong;
  typedef jlong*    jlongArray;
  typedef void*     JNIEnv;
  typedef void*     jobject;
#endif

#define KET_QUA_SIZE 6

/* Forward declare */
int calculate_core(
    long long gia_co_ban,
    long long so_ngay,
    long long gio_checkin,
    long long ma_hang_the,
    long long la_cuoi_tuan,
    long long la_ngay_le,
    long long out[KET_QUA_SIZE]
);

/* ============================================================
 * Macro test helper
 * ============================================================ */
static int g_pass = 0;
static int g_fail = 0;

#define TEST(name, cond, expected, actual) do { \
    if ((cond)) { \
        printf("[PASS] %-50s  expected=%-12lld  got=%-12lld\n", \
               name, (long long)(expected), (long long)(actual)); \
        g_pass++; \
    } else { \
        printf("[FAIL] %-50s  expected=%-12lld  got=%-12lld\n", \
               name, (long long)(expected), (long long)(actual)); \
        g_fail++; \
    } \
} while (0)

/* ============================================================
 * Test Cases
 * ============================================================ */

/**
 * TC-01: Truong hop co ban - Khach binh thuong, gio binh thuong.
 * Gia: 500,000/dem, 2 dem, check-in 12h, Normal, ngay thuong.
 * Ket qua mong doi: 500000 * 2 = 1,000,000 (khong co R)
 */
static void tc01_basic_no_rule(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(500000LL, 2LL, 12LL, 0LL, 0LL, 0LL, out);
    TEST("TC-01: Tong (basic, no rule)", out[0] == 1000000LL, 1000000LL, out[0]);
    TEST("TC-01: R4=0", out[1] == 0LL, 0LL, out[1]);
    TEST("TC-01: R1=0", out[2] == 0LL, 0LL, out[2]);
    TEST("TC-01: R3=0", out[3] == 0LL, 0LL, out[3]);
    TEST("TC-01: R2=0", out[4] == 0LL, 0LL, out[4]);
}

/**
 * TC-02: R1 - Check-in truoc 6:00 AM (Normal member).
 * Gia: 1,000,000/dem, 1 dem, check-in 3h.
 * Gia co ban: 1,000,000. R1 = +100% x 1 dem = 1,000,000.
 * Tong: 2,000,000.
 */
static void tc02_r1_before_6am(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 1LL, 3LL, 0LL, 0LL, 0LL, out);
    TEST("TC-02: R1 phu cap (check-in 3h)",  out[2] == 1000000LL, 1000000LL, out[2]);
    TEST("TC-02: Tong",                       out[0] == 2000000LL, 2000000LL, out[0]);
}

/**
 * TC-03: R1 - Check-in 6:00-10:00 AM (Normal member).
 * Gia: 1,000,000/dem, 1 dem, check-in 8h.
 * R1 = +50% x 1 dem = 500,000.
 * Tong: 1,500,000.
 */
static void tc03_r1_6_to_10am(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 1LL, 8LL, 0LL, 0LL, 0LL, out);
    TEST("TC-03: R1 (6-10h)", out[2] == 500000LL, 500000LL, out[2]);
    TEST("TC-03: Tong",       out[0] == 1500000LL, 1500000LL, out[0]);
}

/**
 * TC-04: R2 Gold - Mien R1 + Giam 10%.
 * Gia: 1,000,000/dem, 1 dem, check-in 3h, Gold member.
 * R1 = 0 (mien). Gia co ban: 1,000,000.
 * R2 = -10% x 1,000,000 = -100,000.
 * Tong: 900,000.
 */
static void tc04_r2_gold_exempt_r1(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 1LL, 3LL, 2LL, 0LL, 0LL, out);
    TEST("TC-04: R1=0 (Gold mien)",           out[2] == 0LL,       0LL,       out[2]);
    TEST("TC-04: R2 chiet khau Gold",          out[4] == 100000LL,  100000LL,  out[4]);
    TEST("TC-04: Tong",                        out[0] == 900000LL,  900000LL,  out[0]);
}

/**
 * TC-05: R2 Silver - Giam 5%.
 * Gia: 1,000,000/dem, 2 dem, check-in 12h, Silver.
 * Gia co ban: 2,000,000. R2 = -5% = -100,000.
 * Tong: 1,900,000.
 */
static void tc05_r2_silver(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 2LL, 12LL, 1LL, 0LL, 0LL, out);
    TEST("TC-05: R2 Silver chiet khau", out[4] == 100000LL,  100000LL,  out[4]);
    TEST("TC-05: Tong",                 out[0] == 1900000LL, 1900000LL, out[0]);
}

/**
 * TC-06: R3 - Luu tru 3-7 ngay (giam 10% gia goc).
 * Gia: 500,000/dem, 5 dem, check-in 12h, Normal.
 * Gia co ban tong: 2,500,000. R3 = -10% x 2,500,000 = -250,000.
 * Tong: 2,250,000.
 */
static void tc06_r3_3to7days(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(500000LL, 5LL, 12LL, 0LL, 0LL, 0LL, out);
    TEST("TC-06: R3 giam (3-7 ngay)", out[3] == 250000LL,  250000LL,  out[3]);
    TEST("TC-06: Tong",               out[0] == 2250000LL, 2250000LL, out[0]);
}

/**
 * TC-07: R3 - Luu tru > 7 ngay (giam 20%).
 * Gia: 500,000/dem, 10 dem, check-in 12h, Normal.
 * Gia co ban tong: 5,000,000. R3 = -20% x 5,000,000 = -1,000,000.
 * Tong: 4,000,000.
 */
static void tc07_r3_over7days(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(500000LL, 10LL, 12LL, 0LL, 0LL, 0LL, out);
    TEST("TC-07: R3 giam (>7 ngay)", out[3] == 1000000LL, 1000000LL, out[3]);
    TEST("TC-07: Tong",              out[0] == 4000000LL, 4000000LL, out[0]);
}

/**
 * TC-08: R4 - Cuoi tuan (+15% gia goc).
 * Gia: 1,000,000/dem, 1 dem, check-in 12h, Normal, cuoi tuan.
 * Gia co ban: 1,000,000. R4 = +15% = +150,000.
 * Tong: 1,150,000.
 */
static void tc08_r4_weekend(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 1LL, 12LL, 0LL, 1LL, 0LL, out);
    TEST("TC-08: R4 cuoi tuan", out[1] == 150000LL,  150000LL,  out[1]);
    TEST("TC-08: Tong",         out[0] == 1150000LL, 1150000LL, out[0]);
}

/**
 * TC-09: R4 - Ngay le (+30% tong hoa don).
 * Gia: 1,000,000/dem, 1 dem, check-in 12h, Normal, ngay le.
 * Gia co ban: 1,000,000. R4 = +30% x 1,000,000 = +300,000.
 * Tong: 1,300,000.
 */
static void tc09_r4_holiday(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 1LL, 12LL, 0LL, 0LL, 1LL, out);
    TEST("TC-09: R4 ngay le", out[1] == 300000LL,  300000LL,  out[1]);
    TEST("TC-09: Tong",       out[0] == 1300000LL, 1300000LL, out[0]);
}

/**
 * TC-10: R4 - Cuoi tuan + Ngay le (luy ke).
 * Gia: 1,000,000/dem, 1 dem.
 * R4_cuoi_tuan = +15% x 1,000,000 = 150,000.
 * R4_ngay_le = +30% x (1,000,000 + 150,000) = 345,000.
 * Tong R4 = 495,000. Tong: 1,495,000.
 */
static void tc10_r4_weekend_and_holiday(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 1LL, 12LL, 0LL, 1LL, 1LL, out);
    TEST("TC-10: R4 (cuoi tuan+ngay le)", out[1] == 495000LL,  495000LL,  out[1]);
    TEST("TC-10: Tong",                   out[0] == 1495000LL, 1495000LL, out[0]);
}

/**
 * TC-11: Tat ca rule (Complex Case).
 * Gia: 1,000,000/dem, 10 dem, check-in 3h, Gold member, cuoi tuan + ngay le.
 *
 * Gia co ban tong = 1,000,000 x 10 = 10,000,000
 * R4_cuoi_tuan = +15% x 10,000,000 = 1,500,000
 * R4_ngay_le = +30% x (10,000,000 + 1,500,000) = 3,450,000
 * Tong_R4 = 4,950,000
 * Sau R4 = 10,000,000 + 4,950,000 = 14,950,000
 * R1 = 0 (Gold mien)
 * Sau R1 = 14,950,000
 * R3 = -20% x 10,000,000 (gia goc) = -2,000,000
 * Sau R3 = 14,950,000 - 2,000,000 = 12,950,000
 * R2 = -10% x 12,950,000 = -1,295,000
 * Tong cuoi = 12,950,000 - 1,295,000 = 11,655,000
 */
static void tc11_complex_all_rules(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 10LL, 3LL, 2LL, 1LL, 1LL, out);
    TEST("TC-11: R4",        out[1] == 4950000LL,  4950000LL,  out[1]);
    TEST("TC-11: R1=0 Gold", out[2] == 0LL,        0LL,        out[2]);
    TEST("TC-11: R3",        out[3] == 2000000LL,  2000000LL,  out[3]);
    TEST("TC-11: R2 Gold",   out[4] == 1295000LL,  1295000LL,  out[4]);
    TEST("TC-11: Tong",      out[0] == 11655000LL, 11655000LL, out[0]);
}

/**
 * TC-12: Edge Case - Input khong hop le.
 */
static void tc12_invalid_input(void) {
    long long out[KET_QUA_SIZE];
    int rc;

    rc = calculate_core(-100LL, 5LL, 12LL, 0LL, 0LL, 0LL, out);
    TEST("TC-12: Gia am -> loi", rc == -1 && out[0] == -1LL, -1LL, out[0]);

    rc = calculate_core(100000LL, 0LL, 12LL, 0LL, 0LL, 0LL, out);
    TEST("TC-12: so_ngay=0 -> loi", rc == -1 && out[0] == -1LL, -1LL, out[0]);
}

/**
 * TC-13: Boundary - Check-in dung 5:59 (truoc 6h).
 * Gia: 1,000,000/dem, 1 dem. R1 = +100%.
 */
static void tc13_boundary_5h59(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 1LL, 5LL, 0LL, 0LL, 0LL, out);
    TEST("TC-13: R1 gio=5 (truoc 6h)", out[2] == 1000000LL, 1000000LL, out[2]);
}

/**
 * TC-14: Boundary - Check-in dung 10:00 (khong con R1).
 */
static void tc14_boundary_10h(void) {
    long long out[KET_QUA_SIZE];
    calculate_core(1000000LL, 1LL, 10LL, 0LL, 0LL, 0LL, out);
    TEST("TC-14: R1=0 gio=10 (het phu thu)", out[2] == 0LL, 0LL, out[2]);
}

/* ============================================================
 * Main
 * ============================================================ */
int main(void) {
    printf("============================================================\n");
    printf("  SmartStay Manager - C Billing Engine Unit Tests\n");
    printf("============================================================\n\n");

    tc01_basic_no_rule();
    tc02_r1_before_6am();
    tc03_r1_6_to_10am();
    tc04_r2_gold_exempt_r1();
    tc05_r2_silver();
    tc06_r3_3to7days();
    tc07_r3_over7days();
    tc08_r4_weekend();
    tc09_r4_holiday();
    tc10_r4_weekend_and_holiday();
    tc11_complex_all_rules();
    tc12_invalid_input();
    tc13_boundary_5h59();
    tc14_boundary_10h();

    printf("\n============================================================\n");
    printf("  Ket qua: %d PASS / %d FAIL (Tong: %d)\n",
           g_pass, g_fail, g_pass + g_fail);
    printf("============================================================\n");

    return (g_fail > 0) ? 1 : 0;
}
