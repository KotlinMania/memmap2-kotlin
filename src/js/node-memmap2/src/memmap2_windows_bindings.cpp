#ifndef _GNU_SOURCE
#define _GNU_SOURCE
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

#ifdef _WIN32
static thread_local uint32_t km_win_napi_saved_error = 0;
#endif

[[maybe_unused]] static inline uint64_t km_napi_arg_u64(const Napi::Value& v) {
    if (v.IsNull() || v.IsUndefined()) return 0;
    if (v.IsString()) {
        std::string s = v.As<Napi::String>().Utf8Value();
        return static_cast<uint64_t>(std::strtoull(s.c_str(), nullptr, 10));
    }
    if (v.IsNumber()) return static_cast<uint64_t>(v.As<Napi::Number>().Int64Value());
    return 0;
}

static Napi::Value memmap2WindowsLastError_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
#ifdef _WIN32
    uint32_t err = km_win_napi_saved_error != 0 ? km_win_napi_saved_error : static_cast<uint32_t>(GetLastError());
    return Napi::Number::New(env, static_cast<int32_t>(err));
#else
    return Napi::Number::New(env, static_cast<int32_t>(ENOSYS));
#endif
}

static Napi::Value memmap2WindowsGetCurrentProcess_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
#ifdef _WIN32
    void* res = reinterpret_cast<void*>(GetCurrentProcess());
    return Napi::String::New(env, std::to_string(static_cast<int64_t>(reinterpret_cast<uintptr_t>(res))));
#else
    errno = ENOSYS;
    return Napi::String::New(env, "0");
#endif
}

static Napi::Value memmap2WindowsCloseHandle_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* hObject = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
#ifdef _WIN32
    BOOL ok = CloseHandle(reinterpret_cast<HANDLE>(hObject));
    if (!ok) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::Number::New(env, 0);
    }
    km_win_napi_saved_error = 0;
    return Napi::Number::New(env, static_cast<int32_t>(ok));
#else
    (void)hObject;
    errno = ENOSYS;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2WindowsDuplicateHandle_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* hSourceProcessHandle = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    void* hSourceHandle = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0));
    void* hTargetProcessHandle = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 2 ? km_napi_arg_u64(info[2]) : 0));
    void* lpTargetHandle = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 3 ? km_napi_arg_u64(info[3]) : 0));
    uint32_t dwDesiredAccess = static_cast<uint32_t>(info.Length() > 4 ? info[4].ToNumber().Int32Value() : 0);
    int32_t bInheritHandle = static_cast<int32_t>(info.Length() > 5 ? info[5].ToNumber().Int32Value() : 0);
    uint32_t dwOptions = static_cast<uint32_t>(info.Length() > 6 ? info[6].ToNumber().Int32Value() : 0);
#ifdef _WIN32
    BOOL ok = DuplicateHandle(
        reinterpret_cast<HANDLE>(hSourceProcessHandle),
        reinterpret_cast<HANDLE>(hSourceHandle),
        reinterpret_cast<HANDLE>(hTargetProcessHandle),
        reinterpret_cast<LPHANDLE>(lpTargetHandle),
        static_cast<DWORD>(dwDesiredAccess),
        static_cast<BOOL>(bInheritHandle),
        static_cast<DWORD>(dwOptions)
    );
    if (!ok) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::Number::New(env, 0);
    }
    km_win_napi_saved_error = 0;
    return Napi::Number::New(env, static_cast<int32_t>(ok));
#else
    (void)hSourceProcessHandle;
    (void)hSourceHandle;
    (void)hTargetProcessHandle;
    (void)lpTargetHandle;
    (void)dwDesiredAccess;
    (void)bInheritHandle;
    (void)dwOptions;
    errno = ENOSYS;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2WindowsCreateFileMappingW_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* hFile = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    void* lpFileMappingAttributes = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0));
    uint32_t flProtect = static_cast<uint32_t>(info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0);
    uint32_t dwMaximumSizeHigh = static_cast<uint32_t>(info.Length() > 3 ? info[3].ToNumber().Int32Value() : 0);
    uint32_t dwMaximumSizeLow = static_cast<uint32_t>(info.Length() > 4 ? info[4].ToNumber().Int32Value() : 0);
    const void* lpName = reinterpret_cast<const void*>(static_cast<uintptr_t>(info.Length() > 5 ? km_napi_arg_u64(info[5]) : 0));
#ifdef _WIN32
    HANDLE h = CreateFileMappingW(
        reinterpret_cast<HANDLE>(hFile),
        reinterpret_cast<LPSECURITY_ATTRIBUTES>(lpFileMappingAttributes),
        static_cast<DWORD>(flProtect),
        static_cast<DWORD>(dwMaximumSizeHigh),
        static_cast<DWORD>(dwMaximumSizeLow),
        reinterpret_cast<LPCWSTR>(lpName)
    );
    if (h == nullptr) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::String::New(env, "0");
    }
    km_win_napi_saved_error = 0;
    return Napi::String::New(env, std::to_string(static_cast<int64_t>(reinterpret_cast<uintptr_t>(h))));
#else
    (void)hFile;
    (void)lpFileMappingAttributes;
    (void)flProtect;
    (void)dwMaximumSizeHigh;
    (void)dwMaximumSizeLow;
    (void)lpName;
    errno = ENOSYS;
    return Napi::String::New(env, "0");
#endif
}

static Napi::Value memmap2WindowsFlushFileBuffers_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* hFile = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
#ifdef _WIN32
    BOOL ok = FlushFileBuffers(reinterpret_cast<HANDLE>(hFile));
    if (!ok) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::Number::New(env, 0);
    }
    km_win_napi_saved_error = 0;
    return Napi::Number::New(env, static_cast<int32_t>(ok));
#else
    (void)hFile;
    errno = ENOSYS;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2WindowsFlushViewOfFile_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    const void* lpBaseAddress = reinterpret_cast<const void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t dwNumberOfBytesToFlush = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
#ifdef _WIN32
    BOOL ok = FlushViewOfFile(lpBaseAddress, static_cast<SIZE_T>(dwNumberOfBytesToFlush));
    if (!ok) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::Number::New(env, 0);
    }
    km_win_napi_saved_error = 0;
    return Napi::Number::New(env, static_cast<int32_t>(ok));
#else
    (void)lpBaseAddress;
    (void)dwNumberOfBytesToFlush;
    errno = ENOSYS;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2WindowsUnmapViewOfFile_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    const void* lpBaseAddress = reinterpret_cast<const void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
#ifdef _WIN32
    BOOL ok = UnmapViewOfFile(lpBaseAddress);
    if (!ok) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::Number::New(env, 0);
    }
    km_win_napi_saved_error = 0;
    return Napi::Number::New(env, static_cast<int32_t>(ok));
#else
    (void)lpBaseAddress;
    errno = ENOSYS;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2WindowsMapViewOfFile_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* hFileMappingObject = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint32_t dwDesiredAccess = static_cast<uint32_t>(info.Length() > 1 ? info[1].ToNumber().Int32Value() : 0);
    uint32_t dwFileOffsetHigh = static_cast<uint32_t>(info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0);
    uint32_t dwFileOffsetLow = static_cast<uint32_t>(info.Length() > 3 ? info[3].ToNumber().Int32Value() : 0);
    uint64_t dwNumberOfBytesToMap = info.Length() > 4 ? km_napi_arg_u64(info[4]) : 0;
#ifdef _WIN32
    LPVOID p = MapViewOfFile(
        reinterpret_cast<HANDLE>(hFileMappingObject),
        static_cast<DWORD>(dwDesiredAccess),
        static_cast<DWORD>(dwFileOffsetHigh),
        static_cast<DWORD>(dwFileOffsetLow),
        static_cast<SIZE_T>(dwNumberOfBytesToMap)
    );
    if (p == nullptr) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::String::New(env, "0");
    }
    km_win_napi_saved_error = 0;
    return Napi::String::New(env, std::to_string(static_cast<int64_t>(reinterpret_cast<uintptr_t>(p))));
#else
    (void)hFileMappingObject;
    (void)dwDesiredAccess;
    (void)dwFileOffsetHigh;
    (void)dwFileOffsetLow;
    (void)dwNumberOfBytesToMap;
    errno = ENOSYS;
    return Napi::String::New(env, "0");
#endif
}

static Napi::Value memmap2WindowsVirtualProtect_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* lpAddress = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t dwSize = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
    uint32_t flNewProtect = static_cast<uint32_t>(info.Length() > 2 ? info[2].ToNumber().Int32Value() : 0);
    void* lpflOldProtect = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 3 ? km_napi_arg_u64(info[3]) : 0));
#ifdef _WIN32
    BOOL ok = VirtualProtect(
        lpAddress,
        static_cast<SIZE_T>(dwSize),
        static_cast<DWORD>(flNewProtect),
        reinterpret_cast<PDWORD>(lpflOldProtect)
    );
    if (!ok) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::Number::New(env, 0);
    }
    km_win_napi_saved_error = 0;
    return Napi::Number::New(env, static_cast<int32_t>(ok));
#else
    (void)lpAddress;
    (void)dwSize;
    (void)flNewProtect;
    (void)lpflOldProtect;
    errno = ENOSYS;
    return Napi::Number::New(env, 0);
#endif
}

static Napi::Value memmap2WindowsGetSystemInfo_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* lpSystemInfo = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
#ifdef _WIN32
    if (lpSystemInfo != nullptr) {
        GetSystemInfo(reinterpret_cast<LPSYSTEM_INFO>(lpSystemInfo));
    }
#else
    (void)lpSystemInfo;
    errno = ENOSYS;
#endif
    return env.Undefined();
}

static Napi::Value memmap2WindowsFileLen_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* hFile = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
#ifdef _WIN32
    LARGE_INTEGER size;
    if (!GetFileSizeEx(reinterpret_cast<HANDLE>(hFile), &size)) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::String::New(env, "-1");
    }
    km_win_napi_saved_error = 0;
    return Napi::String::New(env, std::to_string(static_cast<int64_t>(size.QuadPart)));
#else
    (void)hFile;
    errno = ENOSYS;
    return Napi::String::New(env, "-1");
#endif
}

static Napi::Value memmap2WindowsOpenPath_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    const void* widePath = reinterpret_cast<const void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    int32_t openFlags = static_cast<int32_t>(info.Length() > 1 ? info[1].ToNumber().Int32Value() : 0);
#ifdef _WIN32
    if (widePath == nullptr) {
        km_win_napi_saved_error = ERROR_INVALID_PARAMETER;
        return Napi::String::New(env, "-1");
    }
    DWORD access = 0;
    if ((openFlags & 1) != 0) access |= GENERIC_READ;
    if ((openFlags & 2) != 0) access |= GENERIC_WRITE;
    if ((openFlags & 16) != 0) access |= GENERIC_EXECUTE;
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
        reinterpret_cast<LPCWSTR>(widePath),
        access,
        share,
        nullptr,
        disposition,
        FILE_ATTRIBUTE_NORMAL,
        nullptr
    );
    if (h == INVALID_HANDLE_VALUE) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::String::New(env, "-1");
    }
    km_win_napi_saved_error = 0;
    return Napi::String::New(env, std::to_string(static_cast<int64_t>(reinterpret_cast<uintptr_t>(h))));
#else
    (void)widePath;
    (void)openFlags;
    errno = ENOSYS;
    return Napi::String::New(env, "-1");
#endif
}

static Napi::Value memmap2WindowsSetFileLen_napi(const Napi::CallbackInfo& info) {
    Napi::Env env = info.Env();
    void* hFile = reinterpret_cast<void*>(static_cast<uintptr_t>(info.Length() > 0 ? km_napi_arg_u64(info[0]) : 0));
    uint64_t len = info.Length() > 1 ? km_napi_arg_u64(info[1]) : 0;
#ifdef _WIN32
    LARGE_INTEGER dist;
    LARGE_INTEGER zero;
    dist.QuadPart = static_cast<LONGLONG>(len);
    zero.QuadPart = 0;
    if (!SetFilePointerEx(reinterpret_cast<HANDLE>(hFile), dist, nullptr, FILE_BEGIN)) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::Number::New(env, 0);
    }
    if (!SetEndOfFile(reinterpret_cast<HANDLE>(hFile))) {
        km_win_napi_saved_error = static_cast<uint32_t>(GetLastError());
        return Napi::Number::New(env, 0);
    }
    (void)SetFilePointerEx(reinterpret_cast<HANDLE>(hFile), zero, nullptr, FILE_BEGIN);
    km_win_napi_saved_error = 0;
    return Napi::Number::New(env, 1);
#else
    (void)hFile;
    (void)len;
    errno = ENOSYS;
    return Napi::Number::New(env, 0);
#endif
}

static void register_windows_napi(Napi::Env env, Napi::Object exports) {
    exports.Set("memmap2WindowsLastError", Napi::Function::New(env, memmap2WindowsLastError_napi));
    exports.Set("memmap2WindowsGetCurrentProcess", Napi::Function::New(env, memmap2WindowsGetCurrentProcess_napi));
    exports.Set("memmap2WindowsCloseHandle", Napi::Function::New(env, memmap2WindowsCloseHandle_napi));
    exports.Set("memmap2WindowsDuplicateHandle", Napi::Function::New(env, memmap2WindowsDuplicateHandle_napi));
    exports.Set("memmap2WindowsCreateFileMappingW", Napi::Function::New(env, memmap2WindowsCreateFileMappingW_napi));
    exports.Set("memmap2WindowsFlushFileBuffers", Napi::Function::New(env, memmap2WindowsFlushFileBuffers_napi));
    exports.Set("memmap2WindowsFlushViewOfFile", Napi::Function::New(env, memmap2WindowsFlushViewOfFile_napi));
    exports.Set("memmap2WindowsUnmapViewOfFile", Napi::Function::New(env, memmap2WindowsUnmapViewOfFile_napi));
    exports.Set("memmap2WindowsMapViewOfFile", Napi::Function::New(env, memmap2WindowsMapViewOfFile_napi));
    exports.Set("memmap2WindowsVirtualProtect", Napi::Function::New(env, memmap2WindowsVirtualProtect_napi));
    exports.Set("memmap2WindowsGetSystemInfo", Napi::Function::New(env, memmap2WindowsGetSystemInfo_napi));
    exports.Set("memmap2WindowsFileLen", Napi::Function::New(env, memmap2WindowsFileLen_napi));
    exports.Set("memmap2WindowsOpenPath", Napi::Function::New(env, memmap2WindowsOpenPath_napi));
    exports.Set("memmap2WindowsSetFileLen", Napi::Function::New(env, memmap2WindowsSetFileLen_napi));
}

static KmNapiRegistrarNode registrar_node = { &register_windows_napi, nullptr };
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
