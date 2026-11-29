#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#ifndef _FILE_OFFSET_BITS
#define _FILE_OFFSET_BITS 64
#endif

#include <napi.h>
#include <cerrno>
#include <cstddef>
#include <cstdint>
#include <cstdlib>
#include <cstring>
#include <string>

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

struct KmNapiRegistrarNode {
    void (*register_fn)(Napi::Env, Napi::Object);
    KmNapiRegistrarNode* next;
};
#if defined(__GNUC__) || defined(__clang__)
__attribute__((visibility("hidden")))
#endif
extern KmNapiRegistrarNode* km_napi_registrar_head;

namespace {

static thread_local int32_t km_unix_napi_saved_errno = 0;

[[maybe_unused]] static inline int64_t km_napi_arg_i64(const Napi::Value& v) {
    if (v.IsNull() || v.IsUndefined()) return 0;
    if (v.IsString()) {
        std::string s = v.As<Napi::String>().Utf8Value();
        return static_cast<int64_t>(std::strtoll(s.c_str(), nullptr, 10));
    }
    if (v.IsNumber()) return v.As<Napi::Number>().Int64Value();
    return 0;
}

[[maybe_unused]] static inline uint64_t km_napi_arg_u64(const Napi::Value& v) {
    if (v.IsNull() || v.IsUndefined()) return 0;
    if (v.IsString()) {
        std::string s = v.As<Napi::String>().Utf8Value();
        return static_cast<uint64_t>(std::strtoull(s.c_str(), nullptr, 10));
    }
    if (v.IsNumber()) return static_cast<uint64_t>(v.As<Napi::Number>().Int64Value());
    return 0;
}

static Napi::Value memmap2UnixHostKind_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
#if defined(_WIN32)
    return Napi::Number::New(env, 1);
#elif defined(__APPLE__)
    return Napi::Number::New(env, 2);
#elif defined(__ANDROID__)
    return Napi::Number::New(env, 4);
#elif defined(__linux__)
    return Napi::Number::New(env, 3);
#else
    return Napi::Number::New(env, 5);
#endif
}

static Napi::Value memmap2UnixLastErrno_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int32_t err = km_unix_napi_saved_errno != 0 ? km_unix_napi_saved_errno : static_cast<int32_t>(errno);
    return Napi::Number::New(env, err);
}

static Napi::Value memmap2UnixPageSize_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
#ifdef _WIN32
    SYSTEM_INFO sysInfo;
    GetSystemInfo(&sysInfo);
    return Napi::String::New(env, std::to_string(static_cast<int64_t>(sysInfo.dwPageSize)));
#else
    long ps = sysconf(_SC_PAGESIZE);
    int64_t out = ps > 0 ? static_cast<int64_t>(ps) : 4096;
    return Napi::String::New(env, std::to_string(out));
#endif
}

static Napi::Value memmap2UnixMmap_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* addr = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t len = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
    int32_t prot = static_cast<int32_t>(info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0);
    int32_t flags = static_cast<int32_t>(info.Length() > 3 ? info[3].ToNumber().Int32Value() : 0);
    int32_t fd = static_cast<int32_t>(info.Length() > 4 ? info[4].ToNumber().Int32Value() : -1);
    int64_t offset = info.Length() > 5 ? km_napi_arg_i64(info[5]) : 0;
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)prot;
    (void)flags;
    (void)fd;
    (void)offset;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::String::New(env, "-1");
#else
    errno = 0;
    void* res = mmap(addr, static_cast<size_t>(len), prot, flags, fd, static_cast<off_t>(offset));
    if (res == MAP_FAILED) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::String::New(env, "-1");
    }
    km_unix_napi_saved_errno = 0;
    return Napi::String::New(env, std::to_string(static_cast<int64_t>(reinterpret_cast<uintptr_t>(res))));
#endif
}

static Napi::Value memmap2UnixMunmap_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* addr = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t len = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
#ifdef _WIN32
    (void)addr;
    (void)len;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::Number::New(env, -1);
#else
    errno = 0;
    int res = munmap(addr, static_cast<size_t>(len));
    if (res != 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::Number::New(env, -1);
    }
    km_unix_napi_saved_errno = 0;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2UnixMsync_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* addr = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t len = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
    int32_t flags = static_cast<int32_t>(info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0);
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)flags;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::Number::New(env, -1);
#else
    errno = 0;
    int res = msync(addr, static_cast<size_t>(len), flags);
    if (res != 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::Number::New(env, -1);
    }
    km_unix_napi_saved_errno = 0;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2UnixMprotect_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* addr = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t len = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
    int32_t prot = static_cast<int32_t>(info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0);
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)prot;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::Number::New(env, -1);
#else
    errno = 0;
    int res = mprotect(addr, static_cast<size_t>(len), prot);
    if (res != 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::Number::New(env, -1);
    }
    km_unix_napi_saved_errno = 0;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2UnixMadvise_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* addr = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t len = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
    int32_t advice = static_cast<int32_t>(info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0);
#ifdef _WIN32
    (void)addr;
    (void)len;
    (void)advice;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::Number::New(env, -1);
#else
    errno = 0;
    int res = madvise(addr, static_cast<size_t>(len), advice);
    if (res != 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::Number::New(env, -1);
    }
    km_unix_napi_saved_errno = 0;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2UnixMremap_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* oldAddr = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t oldSize = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
    uint64_t newSize = info.Length() > 2 ? km_napi_arg_u64(info[2]) : 0;
    int32_t flags = static_cast<int32_t>(info.Length() > 3 ? info[3].ToNumber().Int32Value() : 0);
#if defined(__linux__)
    errno = 0;
    void* res = mremap(oldAddr, static_cast<size_t>(oldSize), static_cast<size_t>(newSize), flags);
    if (res == MAP_FAILED) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::String::New(env, "-1");
    }
    km_unix_napi_saved_errno = 0;
    return Napi::String::New(env, std::to_string(static_cast<int64_t>(reinterpret_cast<uintptr_t>(res))));
#else
    (void)oldAddr;
    (void)oldSize;
    (void)newSize;
    (void)flags;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::String::New(env, "-1");
#endif
}

static Napi::Value memmap2UnixMlock_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    const void* addr = reinterpret_cast<const void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t len = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
#ifdef _WIN32
    (void)addr;
    (void)len;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::Number::New(env, -1);
#else
    errno = 0;
    int res = mlock(addr, static_cast<size_t>(len));
    if (res != 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::Number::New(env, -1);
    }
    km_unix_napi_saved_errno = 0;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2UnixMunlock_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    const void* addr = reinterpret_cast<const void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t len = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
#ifdef _WIN32
    (void)addr;
    (void)len;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::Number::New(env, -1);
#else
    errno = 0;
    int res = munlock(addr, static_cast<size_t>(len));
    if (res != 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::Number::New(env, -1);
    }
    km_unix_napi_saved_errno = 0;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2UnixFileLen_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int32_t fd = static_cast<int32_t>(info.Length() > 0 ? info[0].ToNumber().Int32Value() : -1);
#ifdef _WIN32
    (void)fd;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::String::New(env, "-1");
#else
    struct stat st;
    errno = 0;
    if (fstat(fd, &st) != 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::String::New(env, "-1");
    }
    km_unix_napi_saved_errno = 0;
    return Napi::String::New(env, std::to_string(static_cast<int64_t>(st.st_size)));
#endif
}

static Napi::Value memmap2UnixOpenPath_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    const char* path = reinterpret_cast<const char*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    int32_t openFlags = static_cast<int32_t>(info.Length() > 1 ? info[1].ToNumber().Int32Value() : 0);
    int32_t mode = static_cast<int32_t>(info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0666);
#ifdef _WIN32
    (void)path;
    (void)openFlags;
    (void)mode;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::Number::New(env, -1);
#else
    if (path == nullptr) {
        errno = EINVAL;
        km_unix_napi_saved_errno = EINVAL;
        return Napi::Number::New(env, -1);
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
    int fd = open(path, flags, static_cast<mode_t>(mode));
    if (fd < 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::Number::New(env, -1);
    }
    km_unix_napi_saved_errno = 0;
    return Napi::Number::New(env, fd);
#endif
}

static Napi::Value memmap2UnixCloseFd_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int32_t fd = static_cast<int32_t>(info.Length() > 0 ? info[0].ToNumber().Int32Value() : -1);
#ifdef _WIN32
    (void)fd;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::Number::New(env, -1);
#else
    errno = 0;
    int res = close(fd);
    if (res != 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::Number::New(env, -1);
    }
    km_unix_napi_saved_errno = 0;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2UnixSetFileLen_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    int32_t fd = static_cast<int32_t>(info.Length() > 0 ? info[0].ToNumber().Int32Value() : -1);
    uint64_t len = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
#ifdef _WIN32
    (void)fd;
    (void)len;
    errno = ENOSYS;
    km_unix_napi_saved_errno = ENOSYS;
    return Napi::Number::New(env, -1);
#else
    errno = 0;
    int res = ftruncate(fd, static_cast<off_t>(len));
    if (res != 0) {
        km_unix_napi_saved_errno = static_cast<int32_t>(errno);
        return Napi::Number::New(env, -1);
    }
    km_unix_napi_saved_errno = 0;
    return Napi::Number::New(env, 0);
#endif
}

static void register_unix_napi(Napi::Env env, Napi::Object exports) {
    exports.Set("memmap2UnixHostKind", Napi::Function::New(env, memmap2UnixHostKind_napi));
    exports.Set("memmap2UnixLastErrno", Napi::Function::New(env, memmap2UnixLastErrno_napi));
    exports.Set("memmap2UnixPageSize", Napi::Function::New(env, memmap2UnixPageSize_napi));
    exports.Set("memmap2UnixMmap", Napi::Function::New(env, memmap2UnixMmap_napi));
    exports.Set("memmap2UnixMunmap", Napi::Function::New(env, memmap2UnixMunmap_napi));
    exports.Set("memmap2UnixMsync", Napi::Function::New(env, memmap2UnixMsync_napi));
    exports.Set("memmap2UnixMprotect", Napi::Function::New(env, memmap2UnixMprotect_napi));
    exports.Set("memmap2UnixMadvise", Napi::Function::New(env, memmap2UnixMadvise_napi));
    exports.Set("memmap2UnixMremap", Napi::Function::New(env, memmap2UnixMremap_napi));
    exports.Set("memmap2UnixMlock", Napi::Function::New(env, memmap2UnixMlock_napi));
    exports.Set("memmap2UnixMunlock", Napi::Function::New(env, memmap2UnixMunlock_napi));
    exports.Set("memmap2UnixFileLen", Napi::Function::New(env, memmap2UnixFileLen_napi));
    exports.Set("memmap2UnixOpenPath", Napi::Function::New(env, memmap2UnixOpenPath_napi));
    exports.Set("memmap2UnixCloseFd", Napi::Function::New(env, memmap2UnixCloseFd_napi));
    exports.Set("memmap2UnixSetFileLen", Napi::Function::New(env, memmap2UnixSetFileLen_napi));
}

static KmNapiRegistrarNode registrar_node = { &register_unix_napi, nullptr };
struct KmNapiAutoRegister {
    KmNapiAutoRegister() {
        registrar_node.next = km_napi_registrar_head;
        km_napi_registrar_head = &registrar_node;
    }
};
static KmNapiAutoRegister auto_register_instance;

} // namespace

#ifdef KM_NAPI_STANDALONE_MODULE
#if defined(__GNUC__) || defined(__clang__)
__attribute__((visibility("hidden")))
#endif
KmNapiRegistrarNode* km_napi_registrar_head = nullptr;
static Napi::Object KmNapiStandaloneInit(Napi::Env env, Napi::Object exports) {
    for (KmNapiRegistrarNode* cur = km_napi_registrar_head; cur != nullptr; cur = cur->next) {
        cur->register_fn(env, exports);
    }
    return exports;
}
NODE_API_MODULE(NODE_GYP_MODULE_NAME, KmNapiStandaloneInit)
#endif
