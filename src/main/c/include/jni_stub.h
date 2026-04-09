/**
 * jni_stub.h - JNI type stub cho C Unit Test (khong can JDK)
 *
 * Su dung: Them vao compiler flags: -DTEST_MODE -include jni_stub.h
 * Hoac: compile voi jni_stub.c thay vi jni.h
 */

#ifndef JNI_STUB_H
#define JNI_STUB_H

/* Khai bao toi thieu JNI types can thiet cho tinh_toan_phong.h */
typedef long long  jlong;
typedef jlong*     jlongArray;
typedef void*      JNIEnv;
typedef void*      jobject;

#define JNIEXPORT
#define JNICALL
#define JNIENV void*

/* Stubs cho cac ham JNI su dung trong DLL */
static inline jlongArray NewLongArray_stub(JNIEnv *env, int size) {
    (void)env;
    return (jlongArray)malloc((size_t)size * sizeof(jlong));
}

static inline void SetLongArrayRegion_stub(JNIEnv *env, jlongArray arr, int start, int len, const jlong *buf) {
    (void)env;
    for (int i = 0; i < len; i++) arr[start + i] = buf[i];
}

#endif /* JNI_STUB_H */
