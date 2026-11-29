#ifndef _GNU_SOURCE
#define _GNU_SOURCE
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
#define KM_WIN_JNI_TLS __declspec(thread)
#elif defined(__STDC_VERSION__) && __STDC_VERSION__ >= 201112L && !defined(__STDC_NO_THREADS__)
#define KM_WIN_JNI_TLS _Thread_local
#else
#define KM_WIN_JNI_TLS __thread
#endif

#ifdef _WIN32
#ifndef WIN32_LEAN_AND_MEAN
#define WIN32_LEAN_AND_MEAN
#endif
#include <windows.h>
static KM_WIN_JNI_TLS uint32_t km_win_jni_saved_error = 0;
#endif

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsLastError(
    JNIEnv* env,
    jclass clazz
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    if (km_win_jni_saved_error != 0) {
        return (jint)km_win_jni_saved_error;
    }
    return (jint)(uint32_t)GetLastError();
#else
    return (jint)ENOSYS;
#endif
}

JNIEXPORT jlong JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsGetCurrentProcess(
    JNIEnv* env,
    jclass clazz
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    return (jlong)(uintptr_t)GetCurrentProcess();
#else
    errno = ENOSYS;
    return (jlong)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsCloseHandle(
    JNIEnv* env,
    jclass clazz,
    jlong hObject
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    BOOL ok = CloseHandle((HANDLE)(uintptr_t)hObject);
    if (!ok) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jint)0;
    }
    km_win_jni_saved_error = 0;
    return (jint)ok;
#else
    (void)hObject;
    errno = ENOSYS;
    return (jint)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsDuplicateHandle(
    JNIEnv* env,
    jclass clazz,
    jlong hSourceProcessHandle,
    jlong hSourceHandle,
    jlong hTargetProcessHandle,
    jlong lpTargetHandle,
    jint dwDesiredAccess,
    jint bInheritHandle,
    jint dwOptions
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    BOOL ok = DuplicateHandle(
        (HANDLE)(uintptr_t)hSourceProcessHandle,
        (HANDLE)(uintptr_t)hSourceHandle,
        (HANDLE)(uintptr_t)hTargetProcessHandle,
        (LPHANDLE)(uintptr_t)lpTargetHandle,
        (DWORD)(uint32_t)dwDesiredAccess,
        (BOOL)bInheritHandle,
        (DWORD)(uint32_t)dwOptions
    );
    if (!ok) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jint)0;
    }
    km_win_jni_saved_error = 0;
    return (jint)ok;
#else
    (void)hSourceProcessHandle;
    (void)hSourceHandle;
    (void)hTargetProcessHandle;
    (void)lpTargetHandle;
    (void)dwDesiredAccess;
    (void)bInheritHandle;
    (void)dwOptions;
    errno = ENOSYS;
    return (jint)0;
#endif
}

JNIEXPORT jlong JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsCreateFileMappingW(
    JNIEnv* env,
    jclass clazz,
    jlong hFile,
    jlong lpFileMappingAttributes,
    jint flProtect,
    jint dwMaximumSizeHigh,
    jint dwMaximumSizeLow,
    jlong lpName
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    HANDLE h = CreateFileMappingW(
        (HANDLE)(uintptr_t)hFile,
        (LPSECURITY_ATTRIBUTES)(uintptr_t)lpFileMappingAttributes,
        (DWORD)(uint32_t)flProtect,
        (DWORD)(uint32_t)dwMaximumSizeHigh,
        (DWORD)(uint32_t)dwMaximumSizeLow,
        (LPCWSTR)(uintptr_t)lpName
    );
    if (h == NULL) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jlong)0;
    }
    km_win_jni_saved_error = 0;
    return (jlong)(uintptr_t)h;
#else
    (void)hFile;
    (void)lpFileMappingAttributes;
    (void)flProtect;
    (void)dwMaximumSizeHigh;
    (void)dwMaximumSizeLow;
    (void)lpName;
    errno = ENOSYS;
    return (jlong)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsFlushFileBuffers(
    JNIEnv* env,
    jclass clazz,
    jlong hFile
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    BOOL ok = FlushFileBuffers((HANDLE)(uintptr_t)hFile);
    if (!ok) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jint)0;
    }
    km_win_jni_saved_error = 0;
    return (jint)ok;
#else
    (void)hFile;
    errno = ENOSYS;
    return (jint)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsFlushViewOfFile(
    JNIEnv* env,
    jclass clazz,
    jlong lpBaseAddress,
    jlong dwNumberOfBytesToFlush
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    BOOL ok = FlushViewOfFile((LPCVOID)(uintptr_t)lpBaseAddress, (SIZE_T)(uint64_t)dwNumberOfBytesToFlush);
    if (!ok) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jint)0;
    }
    km_win_jni_saved_error = 0;
    return (jint)ok;
#else
    (void)lpBaseAddress;
    (void)dwNumberOfBytesToFlush;
    errno = ENOSYS;
    return (jint)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsUnmapViewOfFile(
    JNIEnv* env,
    jclass clazz,
    jlong lpBaseAddress
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    BOOL ok = UnmapViewOfFile((LPCVOID)(uintptr_t)lpBaseAddress);
    if (!ok) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jint)0;
    }
    km_win_jni_saved_error = 0;
    return (jint)ok;
#else
    (void)lpBaseAddress;
    errno = ENOSYS;
    return (jint)0;
#endif
}

JNIEXPORT jlong JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsMapViewOfFile(
    JNIEnv* env,
    jclass clazz,
    jlong hFileMappingObject,
    jint dwDesiredAccess,
    jint dwFileOffsetHigh,
    jint dwFileOffsetLow,
    jlong dwNumberOfBytesToMap
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    LPVOID p = MapViewOfFile(
        (HANDLE)(uintptr_t)hFileMappingObject,
        (DWORD)(uint32_t)dwDesiredAccess,
        (DWORD)(uint32_t)dwFileOffsetHigh,
        (DWORD)(uint32_t)dwFileOffsetLow,
        (SIZE_T)(uint64_t)dwNumberOfBytesToMap
    );
    if (p == NULL) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jlong)0;
    }
    km_win_jni_saved_error = 0;
    return (jlong)(uintptr_t)p;
#else
    (void)hFileMappingObject;
    (void)dwDesiredAccess;
    (void)dwFileOffsetHigh;
    (void)dwFileOffsetLow;
    (void)dwNumberOfBytesToMap;
    errno = ENOSYS;
    return (jlong)0;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsVirtualProtect(
    JNIEnv* env,
    jclass clazz,
    jlong lpAddress,
    jlong dwSize,
    jint flNewProtect,
    jlong lpflOldProtect
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    BOOL ok = VirtualProtect(
        (LPVOID)(uintptr_t)lpAddress,
        (SIZE_T)(uint64_t)dwSize,
        (DWORD)(uint32_t)flNewProtect,
        (PDWORD)(uintptr_t)lpflOldProtect
    );
    if (!ok) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jint)0;
    }
    km_win_jni_saved_error = 0;
    return (jint)ok;
#else
    (void)lpAddress;
    (void)dwSize;
    (void)flNewProtect;
    (void)lpflOldProtect;
    errno = ENOSYS;
    return (jint)0;
#endif
}

JNIEXPORT void JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsGetSystemInfo(
    JNIEnv* env,
    jclass clazz,
    jlong lpSystemInfo
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    LPSYSTEM_INFO p = (LPSYSTEM_INFO)(uintptr_t)lpSystemInfo;
    if (p != NULL) {
        GetSystemInfo(p);
    }
#else
    (void)lpSystemInfo;
    errno = ENOSYS;
#endif
}

JNIEXPORT jlong JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsFileLen(
    JNIEnv* env,
    jclass clazz,
    jlong hFile
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    LARGE_INTEGER size;
    if (!GetFileSizeEx((HANDLE)(uintptr_t)hFile, &size)) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jlong)-1;
    }
    km_win_jni_saved_error = 0;
    return (jlong)size.QuadPart;
#else
    (void)hFile;
    errno = ENOSYS;
    return (jlong)-1;
#endif
}

JNIEXPORT jlong JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsOpenPath(
    JNIEnv* env,
    jclass clazz,
    jlong widePath,
    jint openFlags
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    LPCWSTR pathPtr = (LPCWSTR)(uintptr_t)widePath;
    if (pathPtr == NULL) {
        km_win_jni_saved_error = ERROR_INVALID_PARAMETER;
        return (jlong)-1;
    }
    DWORD access = 0;
    if ((openFlags & 1) != 0) {
        access |= GENERIC_READ;
    }
    if ((openFlags & 2) != 0) {
        access |= GENERIC_WRITE;
    }
    if ((openFlags & 16) != 0) {
        access |= GENERIC_EXECUTE;
    }
    DWORD share = FILE_SHARE_READ | FILE_SHARE_WRITE | FILE_SHARE_DELETE;
    DWORD disposition = OPEN_EXISTING;
    if ((openFlags & 4) != 0 && (openFlags & 8) != 0) {
        disposition = CREATE_ALWAYS;
    } else if ((openFlags & 4) != 0) {
        disposition = OPEN_ALWAYS;
    } else if ((openFlags & 8) != 0) {
        disposition = TRUNCATE_EXISTING;
    }
    HANDLE h = CreateFileW(
        pathPtr,
        access,
        share,
        NULL,
        disposition,
        FILE_ATTRIBUTE_NORMAL,
        NULL
    );
    if (h == INVALID_HANDLE_VALUE) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jlong)-1;
    }
    km_win_jni_saved_error = 0;
    return (jlong)(uintptr_t)h;
#else
    (void)widePath;
    (void)openFlags;
    errno = ENOSYS;
    return (jlong)-1;
#endif
}

JNIEXPORT jint JNICALL Java_io_github_kotlinmania_memmap2_windows_WindowsJniBridge_memmap2WindowsSetFileLen(
    JNIEnv* env,
    jclass clazz,
    jlong hFile,
    jlong len
) {
    (void)env;
    (void)clazz;
#ifdef _WIN32
    LARGE_INTEGER dist;
    LARGE_INTEGER zero;
    dist.QuadPart = (LONGLONG)len;
    zero.QuadPart = 0;
    if (!SetFilePointerEx((HANDLE)(uintptr_t)hFile, dist, NULL, FILE_BEGIN)) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jint)0;
    }
    if (!SetEndOfFile((HANDLE)(uintptr_t)hFile)) {
        km_win_jni_saved_error = (uint32_t)GetLastError();
        return (jint)0;
    }
    (void)SetFilePointerEx((HANDLE)(uintptr_t)hFile, zero, NULL, FILE_BEGIN);
    km_win_jni_saved_error = 0;
    return (jint)1;
#else
    (void)hFile;
    (void)len;
    errno = ENOSYS;
    return (jint)0;
#endif
}
