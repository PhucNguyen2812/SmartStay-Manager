/**
 * billing_core_only.c - Pure C implementation (khong co JNI dependencies)
 *
 * File nay chua logic tinh toan thuan tuy C, duoc su dung cho:
 *   1. CBMC Formal Verification (verify_harness.c)
 *   2. C Unit Testing (test_billing.c)
 *
 * File nay KHONG include jni.h.
 * File chinh (tinh_toan_phong.c) goi lai cac ham nay qua JNI wrapper.
 */

#include <stdlib.h>
#include <string.h>
#include <stdint.h>

#define KET_QUA_SIZE 6

/* ============================================================
 * Hang so Business Rules
 * ============================================================ */
#define R1_TRUOC_6H_TY_LE      100LL
#define R1_TU_6_DEN_10H_TY_LE   50LL
#define MA_HANG_SILVER     1LL
#define MA_HANG_GOLD       2LL
#define R2_SILVER_TY_LE    5LL
#define R2_GOLD_TY_LE     10LL
#define R3_3_7_NGAY_TY_LE 10LL
#define R3_TREN_7_TY_LE   20LL
#define R4_CUOI_TUAN_TY_LE 15LL
#define R4_NGAY_LE_TY_LE   30LL

/* ============================================================
 * Ham noi bo
 * ============================================================ */
static long long tinh_gia_co_ban(long long gia_co_ban, long long so_ngay) {
    __int128 tam = (__int128)gia_co_ban * (__int128)so_ngay;
    if (tam > (__int128)9223372036854775807LL) return -1LL;
    return (long long)tam;
}

static long long tinh_phu_cap_r1(long long gia_co_ban, long long gio_checkin, long long ma_hang_the) {
    if (ma_hang_the == MA_HANG_GOLD) return 0LL;
    if (gio_checkin < 6LL)  return gia_co_ban * R1_TRUOC_6H_TY_LE / 100LL;
    if (gio_checkin < 10LL) return gia_co_ban * R1_TU_6_DEN_10H_TY_LE / 100LL;
    return 0LL;
}

static long long tinh_giam_gia_r2(long long tong, long long ma_hang_the) {
    if (ma_hang_the == MA_HANG_SILVER) return tong * R2_SILVER_TY_LE / 100LL;
    if (ma_hang_the == MA_HANG_GOLD)   return tong * R2_GOLD_TY_LE   / 100LL;
    return 0LL;
}

static long long tinh_giam_gia_r3(long long gia_co_ban_tong, long long so_ngay) {
    if (so_ngay > 7LL)  return gia_co_ban_tong * R3_TREN_7_TY_LE   / 100LL;
    if (so_ngay >= 3LL) return gia_co_ban_tong * R3_3_7_NGAY_TY_LE / 100LL;
    return 0LL;
}

static long long tinh_phu_cap_r4(long long gia_co_ban_tong, long long la_cuoi_tuan, long long la_ngay_le) {
    long long phu_cap = 0LL;
    if (la_cuoi_tuan == 1LL) {
        phu_cap += gia_co_ban_tong * R4_CUOI_TUAN_TY_LE / 100LL;
    }
    if (la_ngay_le == 1LL) {
        long long base = gia_co_ban_tong + phu_cap;
        phu_cap += base * R4_NGAY_LE_TY_LE / 100LL;
    }
    return phu_cap;
}

/* ============================================================
 * Ham loi - duoc goi boi JNI wrapper va Test/CBMC
 * ============================================================ */
int calculate_core(
    long long gia_co_ban,
    long long so_ngay,
    long long gio_checkin,
    long long ma_hang_the,
    long long la_cuoi_tuan,
    long long la_ngay_le,
    long long out[KET_QUA_SIZE]
) {
    if (gia_co_ban <= 0 || so_ngay <= 0) {
        out[0] = -1LL;
        return -1;
    }

    long long gia_co_ban_tong = tinh_gia_co_ban(gia_co_ban, so_ngay);
    if (gia_co_ban_tong < 0) { out[0] = -1LL; return -1; }
    out[5] = gia_co_ban_tong;

    /* Buoc 1: R4 */
    long long phu_cap_r4 = tinh_phu_cap_r4(gia_co_ban_tong, la_cuoi_tuan, la_ngay_le);
    out[1] = phu_cap_r4;
    long long tong = gia_co_ban_tong + phu_cap_r4;

    /* Buoc 2: R1 */
    long long phu_cap_r1 = tinh_phu_cap_r1(gia_co_ban, gio_checkin, ma_hang_the);
    out[2] = phu_cap_r1;
    tong += phu_cap_r1;

    /* Buoc 3: R3 (tren gia goc) */
    long long giam_gia_r3 = tinh_giam_gia_r3(gia_co_ban_tong, so_ngay);
    out[3] = giam_gia_r3;
    tong -= giam_gia_r3;

    /* Buoc 4: R2 (tren tong luy ke) */
    long long giam_gia_r2 = tinh_giam_gia_r2(tong, ma_hang_the);
    out[4] = giam_gia_r2;
    tong -= giam_gia_r2;

    out[0] = tong;
    return 0;
}
