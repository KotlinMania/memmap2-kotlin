#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#ifndef _FILE_OFFSET_BITS
#define _FILE_OFFSET_BITS 64
#endif

#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>
#include <errno.h>

#if defined(__has_include)
#  if __has_include(<jni.h>)
#    include <jni.h>
#    define KM_HAS_JNI_H 1
#  endif
#endif
#ifndef KM_HAS_JNI_H
typedef uint8_t jboolean;
typedef int8_t jbyte;
typedef uint16_t jchar;
typedef int16_t jshort;
typedef int32_t jint;
typedef int64_t jlong;
typedef float jfloat;
typedef double jdouble;
typedef jint jsize;
typedef void* jobject;
typedef jobject jclass;
typedef jobject jstring;
typedef jobject jthrowable;
typedef jobject jarray;
typedef jarray jbyteArray;
struct JNINativeInterface_;
typedef const struct JNINativeInterface_* JNIEnv;
#ifdef _WIN32
#  define JNIEXPORT __declspec(dllexport)
#  define JNICALL __stdcall
#else
#  define JNIEXPORT __attribute__((visibility("default")))
#  define JNICALL
#endif
#endif

#if defined(_MSC_VER)
#define KM_UNIX_JNI_TLS __declspec(thread)
#elif defined(__STDC_VERSION__) && __STDC_VERSION__ >= 201112L && !defined(__STDC_NO_THREADS__)
#define KM_UNIX_JNI_TLS _Thread_local
#else
#define KM_UNIX_JNI_TLS __thread
#endif

#ifdef _WIN32
#ifndef WIN32_LEAN_AND_MEAN
#define WIN32_LEAN_AND_MEAN
#endif
#include <windows.h>
#else
#include <fcntl.h>
#include <sys/mman.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <unistd.h>
#endif

static KM_UNIX_JNI_TLS int32_t km_unix_jni_saved_errno = 0;

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixHostKind(JNIEnv* env, jclass clazz) {
    (void)env;
    (void)clazz;
#if defined(_WIN32)
    return 1;
#elif defined(__APPLE__)
    return 2;
#elif defined(__ANDROID__)
    return 4;
#elif defined(__linux__)
    return 3;
#else
    return 5;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixLastErrno(JNIEnv* env, jclass clazz) {
    (void)env;
    (void)clazz;
    if (km_unix_jni_saved_errno != 0) {
        return (jint)km_unix_jni_saved_errno;
    }
    return (jint)errno;
}

JNIEXPORT jlong JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixPageSize(JNIEnv* env, jclass clazz) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    SYSTEM_INFO info;
    GetSystemInfo(&info);
    return (jlong)info.dwPageSize;
#else
    long ps = sysconf(_SC_PAGESIZE);
    if (ps <= 0) {
        return (jlong)4096;
    }
    return (jlong)ps;
#endif
}

JNIEXPORT jlong JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixMmap(
    JNIEnv* env,
    jclass clazz,
    jlong addr,
    jlong len,
    jint prot,
    jint flags,
    jint fd,
    jlong offset
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)prot;
    (void)flags;
    (void)fd;
    (void)offset;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jlong)-1;
#else
    errno = 0;
    void* res = mmap((void*)(uintptr_t)addr, (size_t)(uint64_t)len, (int)prot, (int)flags, (int)fd, (off_t)offset);
    if (res == MAP_FAILED) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jlong)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jlong)(uintptr_t)res;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixMunmap(
    JNIEnv* env,
    jclass clazz,
    jlong addr,
    jlong len
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)addr;
    (void)len;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jint)-1;
#else
    errno = 0;
    int res = munmap((void*)(uintptr_t)addr, (size_t)(uint64_t)len);
    if (res != 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jint)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jint)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixMsync(
    JNIEnv* env,
    jclass clazz,
    jlong addr,
    jlong len,
    jint flags
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)flags;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jint)-1;
#else
    errno = 0;
    int res = msync((void*)(uintptr_t)addr, (size_t)(uint64_t)len, (int)flags);
    if (res != 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jint)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jint)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixMprotect(
    JNIEnv* env,
    jclass clazz,
    jlong addr,
    jlong len,
    jint prot
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)prot;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jint)-1;
#else
    errno = 0;
    int res = mprotect((void*)(uintptr_t)addr, (size_t)(uint64_t)len, (int)prot);
    if (res != 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jint)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jint)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixMadvise(
    JNIEnv* env,
    jclass clazz,
    jlong addr,
    jlong len,
    jint advice
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)advice;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jint)-1;
#else
    errno = 0;
    int res = madvise((void*)(uintptr_t)addr, (size_t)(uint64_t)len, (int)advice);
    if (res != 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jint)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jint)0;
#endif
}

JNIEXPORT jlong JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixMremap(
    JNIEnv* env,
    jclass clazz,
    jlong oldAddr,
    jlong oldSize,
    jlong newSize,
    jint flags
) {
    (void)env;
    (void)clazz;
#if defined(__linux__)
    errno = 0;
    void* res = mremap((void*)(uintptr_t)oldAddr, (size_t)(uint64_t)oldSize, (size_t)(uint64_t)newSize, (int)flags);
    if (res == MAP_FAILED) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jlong)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jlong)(uintptr_t)res;
#else
    (void)oldAddr;
    (void)oldSize;
    (void)newSize;
    (void)flags;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jlong)-1;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixMlock(
    JNIEnv* env,
    jclass clazz,
    jlong addr,
    jlong len
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)addr;
    (void)len;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jint)-1;
#else
    errno = 0;
    int res = mlock((const void*)(uintptr_t)addr, (size_t)(uint64_t)len);
    if (res != 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jint)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jint)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixMunlock(
    JNIEnv* env,
    jclass clazz,
    jlong addr,
    jlong len
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)addr;
    (void)len;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jint)-1;
#else
    errno = 0;
    int res = munlock((const void*)(uintptr_t)addr, (size_t)(uint64_t)len);
    if (res != 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jint)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jint)0;
#endif
}

JNIEXPORT jlong JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixFileLen(
    JNIEnv* env,
    jclass clazz,
    jint fd
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)fd;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jlong)-1;
#else
    struct stat st;
    errno = 0;
    if (fstat((int)fd, &st) != 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jlong)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jlong)st.st_size;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixOpenPath(
    JNIEnv* env,
    jclass clazz,
    jlong path,
    jint openFlags,
    jint mode
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)path;
    (void)openFlags;
    (void)mode;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jint)-1;
#else
    const char* pathPtr = (const char*)(uintptr_t)path;
    if (pathPtr == NULL) {
        errno = EINVAL;
        km_unix_jni_saved_errno = EINVAL;
        return (jint)-1;
    }
    int flags = 0;
    bool wantRead = (openFlags & 1) != 0;
    bool wantWrite = (openFlags & 2) != 0;
    if (wantRead && wantWrite) {
        flags |= O_RDWR;
    } else if (wantWrite) {
        flags |= O_WRONLY;
    } else {
        flags |= O_RDONLY;
    }
    if ((openFlags & 4) != 0) {
        flags |= O_CREAT;
    }
    if ((openFlags & 8) != 0) {
        flags |= O_TRUNC;
    }
#ifdef O_CLOEXEC
    flags |= O_CLOEXEC;
#endif
    errno = 0;
    int fd = open(pathPtr, flags, (mode_t)mode);
    if (fd < 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jint)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jint)fd;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixCloseFd(
    JNIEnv* env,
    jclass clazz,
    jint fd
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)fd;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jint)-1;
#else
    errno = 0;
    int res = close((int)fd);
    if (res != 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jint)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jint)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_unix_UnixJniBridge_memmap2UnixSetFileLen(
    JNIEnv* env,
    jclass clazz,
    jint fd,
    jlong len
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    (void)fd;
    (void)len;
    errno = ENOSYS;
    km_unix_jni_saved_errno = ENOSYS;
    return (jint)-1;
#else
    errno = 0;
    int res = ftruncate((int)fd, (off_t)(uint64_t)len);
    if (res != 0) {
        km_unix_jni_saved_errno = (int32_t)errno;
        return (jint)-1;
    }
    km_unix_jni_saved_errno = 0;
    return (jint)0;
#endif
}
