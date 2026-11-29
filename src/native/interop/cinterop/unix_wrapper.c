#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#ifndef _FILE_OFFSET_BITS
#define _FILE_OFFSET_BITS 64
#endif

#include "unix_wrapper.h"
#include <errno.h>

#if defined(_MSC_VER)
#define KM_UNIX_TLS __declspec(thread)
#elif defined(__STDC_VERSION__) && __STDC_VERSION__ >= 201112L && !defined(__STDC_NO_THREADS__)
#define KM_UNIX_TLS _Thread_local
#else
#define KM_UNIX_TLS __thread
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

static KM_UNIX_TLS int32_t km_unix_saved_errno = 0;

int32_t memmap2UnixHostKind(void) {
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

int32_t memmap2UnixLastErrno(void) {
    if (km_unix_saved_errno != 0) {
        return km_unix_saved_errno;
    }
    return (int32_t)errno;
}

int64_t memmap2UnixPageSize(void) {
#ifdef _WIN32
    SYSTEM_INFO info;
    GetSystemInfo(&info);
    return (int64_t)info.dwPageSize;
#else
    long ps = sysconf(_SC_PAGESIZE);
    if (ps <= 0) {
        return 4096;
    }
    return (int64_t)ps;
#endif
}

void* memmap2UnixMmap(void* addr, uint64_t len, int32_t prot, int32_t flags, int32_t fd, int64_t offset) {
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)prot;
    (void)flags;
    (void)fd;
    (void)offset;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return (void*)(intptr_t)-1;
#else
    errno = 0;
    void* res = mmap(addr, (size_t)len, prot, flags, fd, (off_t)offset);
    if (res == MAP_FAILED) {
        km_unix_saved_errno = (int32_t)errno;
        return (void*)(intptr_t)-1;
    }
    km_unix_saved_errno = 0;
    return res;
#endif
}

int32_t memmap2UnixMunmap(void* addr, uint64_t len) {
#ifdef _WIN32
    (void)addr;
    (void)len;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    errno = 0;
    int res = munmap(addr, (size_t)len);
    if (res != 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return 0;
#endif
}

int32_t memmap2UnixMsync(void* addr, uint64_t len, int32_t flags) {
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)flags;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    errno = 0;
    int res = msync(addr, (size_t)len, flags);
    if (res != 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return 0;
#endif
}

int32_t memmap2UnixMprotect(void* addr, uint64_t len, int32_t prot) {
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)prot;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    errno = 0;
    int res = mprotect(addr, (size_t)len, prot);
    if (res != 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return 0;
#endif
}

int32_t memmap2UnixMadvise(void* addr, uint64_t len, int32_t advice) {
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)advice;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    errno = 0;
    int res = madvise(addr, (size_t)len, advice);
    if (res != 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return 0;
#endif
}

void* memmap2UnixMremap(void* oldAddr, uint64_t oldSize, uint64_t newSize, int32_t flags) {
#if defined(__linux__)
    errno = 0;
    void* res = mremap(oldAddr, (size_t)oldSize, (size_t)newSize, flags);
    if (res == MAP_FAILED) {
        km_unix_saved_errno = (int32_t)errno;
        return (void*)(intptr_t)-1;
    }
    km_unix_saved_errno = 0;
    return res;
#else
    (void)oldAddr;
    (void)oldSize;
    (void)newSize;
    (void)flags;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return (void*)(intptr_t)-1;
#endif
}

int32_t memmap2UnixMlock(const void* addr, uint64_t len) {
#ifdef _WIN32
    (void)addr;
    (void)len;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    errno = 0;
    int res = mlock(addr, (size_t)len);
    if (res != 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return 0;
#endif
}

int32_t memmap2UnixMunlock(const void* addr, uint64_t len) {
#ifdef _WIN32
    (void)addr;
    (void)len;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    errno = 0;
    int res = munlock(addr, (size_t)len);
    if (res != 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return 0;
#endif
}

int64_t memmap2UnixFileLen(int32_t fd) {
#ifdef _WIN32
    (void)fd;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    struct stat st;
    errno = 0;
    if (fstat(fd, &st) != 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return (int64_t)st.st_size;
#endif
}

int32_t memmap2UnixOpenPath(const void* path, int32_t openFlags, int32_t mode) {
#ifdef _WIN32
    (void)path;
    (void)openFlags;
    (void)mode;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    if (path == NULL) {
        errno = EINVAL;
        km_unix_saved_errno = EINVAL;
        return -1;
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
    int fd = open((const char*)path, flags, (mode_t)mode);
    if (fd < 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return (int32_t)fd;
#endif
}

int32_t memmap2UnixCloseFd(int32_t fd) {
#ifdef _WIN32
    (void)fd;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    errno = 0;
    int res = close(fd);
    if (res != 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return 0;
#endif
}

int32_t memmap2UnixSetFileLen(int32_t fd, uint64_t len) {
#ifdef _WIN32
    (void)fd;
    (void)len;
    errno = ENOSYS;
    km_unix_saved_errno = ENOSYS;
    return -1;
#else
    errno = 0;
    int res = ftruncate(fd, (off_t)len);
    if (res != 0) {
        km_unix_saved_errno = (int32_t)errno;
        return -1;
    }
    km_unix_saved_errno = 0;
    return 0;
#endif
}
