#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif

#include "windows_wrapper.h"
#include <errno.h>

#if defined(_MSC_VER)
#define KM_WIN_TLS __declspec(thread)
#elif defined(__STDC_VERSION__) && __STDC_VERSION__ >= 201112L && !defined(__STDC_NO_THREADS__)
#define KM_WIN_TLS _Thread_local
#else
#define KM_WIN_TLS __thread
#endif

#ifdef _WIN32
#ifndef WIN32_LEAN_AND_MEAN
#define WIN32_LEAN_AND_MEAN
#endif
#include <windows.h>
static KM_WIN_TLS uint32_t km_win_saved_error = 0;
#endif

uint32_t memmap2WindowsLastError(void) {
#ifdef _WIN32
    if (km_win_saved_error != 0) {
        return km_win_saved_error;
    }
    return (uint32_t)GetLastError();
#else
    return (uint32_t)ENOSYS;
#endif
}

void* memmap2WindowsGetCurrentProcess(void) {
#ifdef _WIN32
    return (void*)GetCurrentProcess();
#else
    errno = ENOSYS;
    return NULL;
#endif
}

int32_t memmap2WindowsCloseHandle(void* hObject) {
#ifdef _WIN32
    BOOL ok = CloseHandle((HANDLE)hObject);
    if (!ok) {
        km_win_saved_error = (uint32_t)GetLastError();
        return 0;
    }
    km_win_saved_error = 0;
    return (int32_t)ok;
#else
    (void)hObject;
    errno = ENOSYS;
    return 0;
#endif
}

int32_t memmap2WindowsDuplicateHandle(
    void* hSourceProcessHandle,
    void* hSourceHandle,
    void* hTargetProcessHandle,
    void* lpTargetHandle,
    uint32_t dwDesiredAccess,
    int32_t bInheritHandle,
    uint32_t dwOptions
) {
#ifdef _WIN32
    BOOL ok = DuplicateHandle(
        (HANDLE)hSourceProcessHandle,
        (HANDLE)hSourceHandle,
        (HANDLE)hTargetProcessHandle,
        (LPHANDLE)lpTargetHandle,
        (DWORD)dwDesiredAccess,
        (BOOL)bInheritHandle,
        (DWORD)dwOptions
    );
    if (!ok) {
        km_win_saved_error = (uint32_t)GetLastError();
        return 0;
    }
    km_win_saved_error = 0;
    return (int32_t)ok;
#else
    (void)hSourceProcessHandle;
    (void)hSourceHandle;
    (void)hTargetProcessHandle;
    (void)lpTargetHandle;
    (void)dwDesiredAccess;
    (void)bInheritHandle;
    (void)dwOptions;
    errno = ENOSYS;
    return 0;
#endif
}

void* memmap2WindowsCreateFileMappingW(
    void* hFile,
    void* lpFileMappingAttributes,
    uint32_t flProtect,
    uint32_t dwMaximumSizeHigh,
    uint32_t dwMaximumSizeLow,
    const void* lpName
) {
#ifdef _WIN32
    HANDLE h = CreateFileMappingW(
        (HANDLE)hFile,
        (LPSECURITY_ATTRIBUTES)lpFileMappingAttributes,
        (DWORD)flProtect,
        (DWORD)dwMaximumSizeHigh,
        (DWORD)dwMaximumSizeLow,
        (LPCWSTR)lpName
    );
    if (h == NULL) {
        km_win_saved_error = (uint32_t)GetLastError();
        return NULL;
    }
    km_win_saved_error = 0;
    return (void*)h;
#else
    (void)hFile;
    (void)lpFileMappingAttributes;
    (void)flProtect;
    (void)dwMaximumSizeHigh;
    (void)dwMaximumSizeLow;
    (void)lpName;
    errno = ENOSYS;
    return NULL;
#endif
}

int32_t memmap2WindowsFlushFileBuffers(void* hFile) {
#ifdef _WIN32
    BOOL ok = FlushFileBuffers((HANDLE)hFile);
    if (!ok) {
        km_win_saved_error = (uint32_t)GetLastError();
        return 0;
    }
    km_win_saved_error = 0;
    return (int32_t)ok;
#else
    (void)hFile;
    errno = ENOSYS;
    return 0;
#endif
}

int32_t memmap2WindowsFlushViewOfFile(const void* lpBaseAddress, uint64_t dwNumberOfBytesToFlush) {
#ifdef _WIN32
    BOOL ok = FlushViewOfFile(lpBaseAddress, (SIZE_T)dwNumberOfBytesToFlush);
    if (!ok) {
        km_win_saved_error = (uint32_t)GetLastError();
        return 0;
    }
    km_win_saved_error = 0;
    return (int32_t)ok;
#else
    (void)lpBaseAddress;
    (void)dwNumberOfBytesToFlush;
    errno = ENOSYS;
    return 0;
#endif
}

int32_t memmap2WindowsUnmapViewOfFile(const void* lpBaseAddress) {
#ifdef _WIN32
    BOOL ok = UnmapViewOfFile(lpBaseAddress);
    if (!ok) {
        km_win_saved_error = (uint32_t)GetLastError();
        return 0;
    }
    km_win_saved_error = 0;
    return (int32_t)ok;
#else
    (void)lpBaseAddress;
    errno = ENOSYS;
    return 0;
#endif
}

void* memmap2WindowsMapViewOfFile(
    void* hFileMappingObject,
    uint32_t dwDesiredAccess,
    uint32_t dwFileOffsetHigh,
    uint32_t dwFileOffsetLow,
    uint64_t dwNumberOfBytesToMap
) {
#ifdef _WIN32
    LPVOID p = MapViewOfFile(
        (HANDLE)hFileMappingObject,
        (DWORD)dwDesiredAccess,
        (DWORD)dwFileOffsetHigh,
        (DWORD)dwFileOffsetLow,
        (SIZE_T)dwNumberOfBytesToMap
    );
    if (p == NULL) {
        km_win_saved_error = (uint32_t)GetLastError();
        return NULL;
    }
    km_win_saved_error = 0;
    return p;
#else
    (void)hFileMappingObject;
    (void)dwDesiredAccess;
    (void)dwFileOffsetHigh;
    (void)dwFileOffsetLow;
    (void)dwNumberOfBytesToMap;
    errno = ENOSYS;
    return NULL;
#endif
}

int32_t memmap2WindowsVirtualProtect(
    void* lpAddress,
    uint64_t dwSize,
    uint32_t flNewProtect,
    void* lpflOldProtect
) {
#ifdef _WIN32
    BOOL ok = VirtualProtect(
        lpAddress,
        (SIZE_T)dwSize,
        (DWORD)flNewProtect,
        (PDWORD)lpflOldProtect
    );
    if (!ok) {
        km_win_saved_error = (uint32_t)GetLastError();
        return 0;
    }
    km_win_saved_error = 0;
    return (int32_t)ok;
#else
    (void)lpAddress;
    (void)dwSize;
    (void)flNewProtect;
    (void)lpflOldProtect;
    errno = ENOSYS;
    return 0;
#endif
}

void memmap2WindowsGetSystemInfo(void* lpSystemInfo) {
#ifdef _WIN32
    if (lpSystemInfo != NULL) {
        GetSystemInfo((LPSYSTEM_INFO)lpSystemInfo);
    }
#else
    (void)lpSystemInfo;
    errno = ENOSYS;
#endif
}

int64_t memmap2WindowsFileLen(void* hFile) {
#ifdef _WIN32
    LARGE_INTEGER size;
    if (!GetFileSizeEx((HANDLE)hFile, &size)) {
        km_win_saved_error = (uint32_t)GetLastError();
        return -1;
    }
    km_win_saved_error = 0;
    return (int64_t)size.QuadPart;
#else
    (void)hFile;
    errno = ENOSYS;
    return -1;
#endif
}

void* memmap2WindowsOpenPath(const void* widePath, int32_t openFlags) {
#ifdef _WIN32
    if (widePath == NULL) {
        km_win_saved_error = ERROR_INVALID_PARAMETER;
        return (void*)(intptr_t)-1;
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
        (LPCWSTR)widePath,
        access,
        share,
        NULL,
        disposition,
        FILE_ATTRIBUTE_NORMAL,
        NULL
    );
    if (h == INVALID_HANDLE_VALUE) {
        km_win_saved_error = (uint32_t)GetLastError();
        return (void*)(intptr_t)-1;
    }
    km_win_saved_error = 0;
    return (void*)h;
#else
    (void)widePath;
    (void)openFlags;
    errno = ENOSYS;
    return (void*)(intptr_t)-1;
#endif
}

int32_t memmap2WindowsSetFileLen(void* hFile, uint64_t len) {
#ifdef _WIN32
    LARGE_INTEGER dist;
    LARGE_INTEGER zero;
    dist.QuadPart = (LONGLONG)len;
    zero.QuadPart = 0;
    if (!SetFilePointerEx((HANDLE)hFile, dist, NULL, FILE_BEGIN)) {
        km_win_saved_error = (uint32_t)GetLastError();
        return 0;
    }
    if (!SetEndOfFile((HANDLE)hFile)) {
        km_win_saved_error = (uint32_t)GetLastError();
        return 0;
    }
    (void)SetFilePointerEx((HANDLE)hFile, zero, NULL, FILE_BEGIN);
    km_win_saved_error = 0;
    return 1;
#else
    (void)hFile;
    (void)len;
    errno = ENOSYS;
    return 0;
#endif
}
