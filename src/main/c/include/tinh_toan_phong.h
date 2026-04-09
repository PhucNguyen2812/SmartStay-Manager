/**
 * tinh_toan_phong.h - Header cho SmartStay C Billing Engine
 *
 * Khai bao JNI function signature va ham loi calculate_core().
 * calculate_core() duoc expose de ca CBMC harness va C Unit Test co the goi.
 */

#ifndef TINH_TOAN_PHONG_H
#define TINH_TOAN_PHONG_H

#ifdef __CPROVER__
  typedef long long jlong;
  typedef jlong* jlongArray;
  typedef void* JNIEnv;
  typedef void* jobject;
  #define JNIEXPORT
  #define JNICALL
#elif defined(TEST_MODE)
  #include "jni_stub.h"
#else
  #include <jni.h>
#endif

#ifdef __cplusplus
extern "C" {
#endif

#define KET_QUA_SIZE 6

/**
 * calculate_core - Ham loi tinh toan hoa don (khong JNI).
 *
 * Thu tu ap dung (Surcharge First):
 *   Buoc 1: R4 (Cao diem surcharge)
 *   Buoc 2: R1 (Check-in som surcharge)
 *   Buoc 3: R3 (Dai han discount - tren gia goc)
 *   Buoc 4: R2 (Thanh vien discount - tren tong luy ke)
 *
 * @param out Mang ket qua [KET_QUA_SIZE]:
 *   [0] tong_hoa_don   (-1 neu loi)
 *   [1] phu_cap_r4
 *   [2] phu_cap_r1
 *   [3] giam_gia_r3
 *   [4] giam_gia_r2
 *   [5] gia_co_ban_tong
 * @return 0 thanh cong, -1 neu loi
 */
int calculate_core(
    long long gia_co_ban,
    long long so_ngay,
    long long gio_checkin,
    long long ma_hang_the,
    long long la_cuoi_tuan,
    long long la_ngay_le,
    long long out[KET_QUA_SIZE]
);

/**
 * JNI Method: NativeBillingConnector.CalculateSteps(...)
 *
 * @return jlongArray[6] = {tong, r4, r1, r3, r2, gia_goc}
 *         NULL neu OutOfMemoryError
 */
JNIEXPORT jlongArray JNICALL
Java_com_smartstay_jni_NativeBillingConnector_CalculateSteps(
    JNIEnv *env,
    jobject obj,
    jlong   gia_co_ban,
    jlong   so_ngay,
    jlong   gio_checkin,
    jlong   ma_hang_the,
    jlong   la_cuoi_tuan,
    jlong   la_ngay_le
);

#ifdef __cplusplus
}
#endif

#endif /* TINH_TOAN_PHONG_H */
