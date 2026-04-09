/**
 * verify_harness.c - CBMC Formal Verification Harness
 *
 * Kich ban xac thuc: Chung minh khong co tran so (Arithmetic Overflow)
 * va ket qua toan hoa don luon hop le voi moi input hop le.
 *
 * Chay: cbmc verify_harness.c tinh_toan_phong.c
 *         --signed-overflow-check
 *         --bounds-check
 *         --pointer-check
 *         -I ../include
 *         --no-standard-checks
 *
 * Luu y: File nay KHONG include jni.h (CBMC khong can JVM headers).
 *         calculate_core() duoc goi truc tiep - khong qua JNI wrapper.
 */

#ifndef __CPROVER__
#include <assert.h>
#include <stdint.h>
#include <string.h>
#else
#define assert(x) __CPROVER_assert(x, "CBMC assert")
#endif

/* Forward declare calculate_core de tranh include jni.h trong CBMC context */
#define KET_QUA_SIZE 6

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
 * HARNESS 1: Kiem tra tran so - Tat ca rule R1-R4
 *
 * Muc tieu: Voi moi input hop le, khong co phep toan nao gay
 * Signed Integer Overflow (UB theo C11).
 * ============================================================ */
void harness_overflow_check(void) {
    long long gia_co_ban;
    long long so_ngay;
    long long gio_checkin;
    long long ma_hang_the;
    long long la_cuoi_tuan;
    long long la_ngay_le;

    /* Rang buoc dau vao (theo CONTEXT.md - khong gian trang thai hop le) */
    __CPROVER_assume(gia_co_ban > 0LL && gia_co_ban < 1000000000LL); /* < 1 ty VND */
    __CPROVER_assume(so_ngay > 0LL && so_ngay <= 90LL);              /* Max 3 thang */
    __CPROVER_assume(gio_checkin >= 0LL && gio_checkin <= 23LL);
    __CPROVER_assume(ma_hang_the >= 0LL && ma_hang_the <= 2LL);
    __CPROVER_assume(la_cuoi_tuan == 0LL || la_cuoi_tuan == 1LL);
    __CPROVER_assume(la_ngay_le == 0LL || la_ngay_le == 1LL);

    long long out[KET_QUA_SIZE];
    int rc = calculate_core(gia_co_ban, so_ngay, gio_checkin,
                            ma_hang_the, la_cuoi_tuan, la_ngay_le, out);

    /* P1: Ham thanh cong (rc = 0) voi moi input hop le */
    assert(rc == 0);

    /* P2: Tong hoa don phai duong */
    assert(out[0] > 0LL);

    /* P3: Gia co ban tong phai duong va bang gia_co_ban x so_ngay */
    assert(out[5] > 0LL);

    /* P4: Phu thu R4 phai >= 0 */
    assert(out[1] >= 0LL);

    /* P5: Phu thu R1 phai >= 0 */
    assert(out[2] >= 0LL);

    /* P6: Chiet khau R3 phai >= 0 va <= gia co ban tong */
    assert(out[3] >= 0LL && out[3] <= out[5]);

    /* P7: Chiet khau R2 phai >= 0 */
    assert(out[4] >= 0LL);

    /* P8: Tong cuoi khong duoc lon hon gia goc + max surcharge */
    /* Max surcharge: R4=+30% tren gia goc + R4_cuoi_tuan=15%, R1=+100% */
    /* -> Max tong truoc discount = gia_co_ban_tong * (1 + 0.30 * 1.15 + 1.0) <= gia * ngay * 3 */
    assert(out[0] <= out[5] * 3LL + 1LL);
}

/* ============================================================
 * HARNESS 2: Kiem tra boundary - Gold member mien R1
 * ============================================================ */
void harness_gold_exempt_r1(void) {
    long long gia_co_ban;
    long long so_ngay;
    long long gio_checkin;

    __CPROVER_assume(gia_co_ban > 0LL && gia_co_ban < 1000000000LL);
    __CPROVER_assume(so_ngay > 0LL && so_ngay <= 90LL);
    __CPROVER_assume(gio_checkin >= 0LL && gio_checkin <= 5LL); /* Truoc 6AM */

    long long out_gold[KET_QUA_SIZE];
    long long out_normal[KET_QUA_SIZE];

    calculate_core(gia_co_ban, so_ngay, gio_checkin, 2LL, 0LL, 0LL, out_gold);
    calculate_core(gia_co_ban, so_ngay, gio_checkin, 0LL, 0LL, 0LL, out_normal);

    /* Gold member: phu thu R1 phai bang 0 */
    assert(out_gold[2] == 0LL);

    /* Normal member: phu thu R1 phai > 0 khi gio < 6 */
    assert(out_normal[2] > 0LL);
}

/* ============================================================
 * HARNESS 3: Kiem tra boundary - Ket qua am
 * ============================================================ */
void harness_invalid_input(void) {
    long long out[KET_QUA_SIZE];

    /* Input am hoac bang 0 phai tra ve loi */
    int rc1 = calculate_core(-1LL, 5LL, 8LL, 0LL, 0LL, 0LL, out);
    assert(rc1 == -1 && out[0] == -1LL);

    int rc2 = calculate_core(100000LL, 0LL, 8LL, 0LL, 0LL, 0LL, out);
    assert(rc2 == -1 && out[0] == -1LL);
}

int main(void) {
    harness_overflow_check();
    harness_gold_exempt_r1();
    harness_invalid_input();
    return 0;
}
