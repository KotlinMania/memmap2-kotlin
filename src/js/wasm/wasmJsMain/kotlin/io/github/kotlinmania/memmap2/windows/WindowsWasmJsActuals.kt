@file:OptIn(ExperimentalUnsignedTypes::class, ExperimentalWasmJsInterop::class)

package io.github.kotlinmania.memmap2.windows

import io.github.kotlinmania.rustlang.core.ptr.MutPtr

@JsFun(
    "() => { " +
        "if (typeof globalThis.__km_napi_memmap2 !== 'undefined') return globalThis.__km_napi_memmap2 !== null; " +
        "if (typeof process === 'undefined' || !process.versions || !process.versions.node) { globalThis.__km_napi_memmap2 = null; return false; } " +
        "var mod = process.getBuiltinModule ? process.getBuiltinModule('module') : (process.mainModule && process.mainModule.constructor); " +
        "var req = (mod && mod.createRequire) ? mod.createRequire((process.cwd ? process.cwd() : '.') + '/package.json') : (process.mainModule ? process.mainModule.require : null); " +
        "if (!req) { globalThis.__km_napi_memmap2 = null; return false; } " +
        "try { globalThis.__km_napi_memmap2 = req('@kotlinmania/memmap2-native-bindings'); return true; } catch (_) {} " +
        "var fs = req('fs'); var path = req('path'); var dir = process.cwd ? process.cwd() : '.'; " +
        "var rels = ['memmap2_native.node', 'build/node-ffi/memmap2_native.node', 'build/node-ffi/release/memmap2_native.node', 'build/node-ffi/debug/memmap2_native.node', 'src/js/node-memmap2/build/Release/memmap2_native.node', 'src/js/node-memmap2/build/Debug/memmap2_native.node', 'src/js/node-memmap2/dist/build/Release/memmap2_native.node', 'src/js/node-memmap2/dist/build/Debug/memmap2_native.node']; " +
        "for (var d = 0; d < 8; d++) { for (var i = 0; i < rels.length; i++) { var c = path.resolve(dir, rels[i]); if (fs.existsSync(c)) { globalThis.__km_napi_memmap2 = req(c); return true; } } var parent = path.dirname(dir); if (parent === dir) break; dir = parent; } " +
        "globalThis.__km_napi_memmap2 = null; return false; " +
        "}",
)
private external fun initWindowsNapiAddon(): Boolean

private val windowsNapiAvailable: Boolean = initWindowsNapiAddon()

@JsFun("() => globalThis.__km_napi_memmap2.memmap2WindowsLastError()")
private external fun wasmMemmap2WindowsLastError(): Int

@JsFun("() => globalThis.__km_napi_memmap2.memmap2WindowsGetCurrentProcess()")
private external fun wasmMemmap2WindowsGetCurrentProcess(): String

@JsFun("(p0) => globalThis.__km_napi_memmap2.memmap2WindowsCloseHandle(p0)")
private external fun wasmMemmap2WindowsCloseHandle(p0: String): Int

@JsFun("(p0, p1, p2, p3, p4, p5, p6) => globalThis.__km_napi_memmap2.memmap2WindowsDuplicateHandle(p0, p1, p2, p3, p4, p5, p6)")
private external fun wasmMemmap2WindowsDuplicateHandle(
    p0: String,
    p1: String,
    p2: String,
    p3: String,
    p4: Int,
    p5: Int,
    p6: Int,
): Int

@JsFun("(p0, p1, p2, p3, p4, p5) => globalThis.__km_napi_memmap2.memmap2WindowsCreateFileMappingW(p0, p1, p2, p3, p4, p5)")
private external fun wasmMemmap2WindowsCreateFileMappingW(
    p0: String,
    p1: String,
    p2: Int,
    p3: Int,
    p4: Int,
    p5: String,
): String

@JsFun("(p0) => globalThis.__km_napi_memmap2.memmap2WindowsFlushFileBuffers(p0)")
private external fun wasmMemmap2WindowsFlushFileBuffers(p0: String): Int

@JsFun("(p0, p1) => globalThis.__km_napi_memmap2.memmap2WindowsFlushViewOfFile(p0, p1)")
private external fun wasmMemmap2WindowsFlushViewOfFile(
    p0: String,
    p1: String,
): Int

@JsFun("(p0) => globalThis.__km_napi_memmap2.memmap2WindowsUnmapViewOfFile(p0)")
private external fun wasmMemmap2WindowsUnmapViewOfFile(p0: String): Int

@JsFun("(p0, p1, p2, p3, p4) => globalThis.__km_napi_memmap2.memmap2WindowsMapViewOfFile(p0, p1, p2, p3, p4)")
private external fun wasmMemmap2WindowsMapViewOfFile(
    p0: String,
    p1: Int,
    p2: Int,
    p3: Int,
    p4: String,
): String

@JsFun("(p0, p1, p2, p3) => globalThis.__km_napi_memmap2.memmap2WindowsVirtualProtect(p0, p1, p2, p3)")
private external fun wasmMemmap2WindowsVirtualProtect(
    p0: String,
    p1: String,
    p2: Int,
    p3: String,
): Int

@JsFun("(p0) => globalThis.__km_napi_memmap2.memmap2WindowsGetSystemInfo(p0)")
private external fun wasmMemmap2WindowsGetSystemInfo(p0: String)

@JsFun("(p0) => globalThis.__km_napi_memmap2.memmap2WindowsFileLen(p0)")
private external fun wasmMemmap2WindowsFileLen(p0: String): String

@JsFun("(p0, p1) => globalThis.__km_napi_memmap2.memmap2WindowsOpenPath(p0, p1)")
private external fun wasmMemmap2WindowsOpenPath(
    p0: String,
    p1: Int,
): String

@JsFun("(p0, p1) => globalThis.__km_napi_memmap2.memmap2WindowsSetFileLen(p0, p1)")
private external fun wasmMemmap2WindowsSetFileLen(
    p0: String,
    p1: String,
): Int

internal actual fun windowsLastError(): Dword =
    if (windowsNapiAvailable) wasmMemmap2WindowsLastError().toUInt() else 50u

internal actual fun getCurrentProcess(): Handle =
    if (windowsNapiAvailable) MutPtr(wasmMemmap2WindowsGetCurrentProcess().toLong()) else MutPtr(0L)

internal actual fun closeHandle(hObject: Handle): Bool =
    if (windowsNapiAvailable) wasmMemmap2WindowsCloseHandle(hObject.rawAddress.toString()) else 0

internal actual fun duplicateHandle(
    hSourceProcessHandle: Handle,
    hSourceHandle: Handle,
    hTargetProcessHandle: Handle,
    lpTargetHandle: Lphandle,
    dwDesiredAccess: Dword,
    bInheritHandle: Bool,
    dwOptions: Dword,
): Bool =
    if (windowsNapiAvailable) {
        wasmMemmap2WindowsDuplicateHandle(
            hSourceProcessHandle.rawAddress.toString(),
            hSourceHandle.rawAddress.toString(),
            hTargetProcessHandle.rawAddress.toString(),
            lpTargetHandle.rawAddress.toString(),
            dwDesiredAccess.toInt(),
            bInheritHandle,
            dwOptions.toInt(),
        )
    } else {
        0
    }

internal actual fun createFileMappingW(
    hFile: Handle,
    lpFileMappingAttributes: LpsecurityAttributes,
    flProtect: Dword,
    dwMaximumSizeHigh: Dword,
    dwMaximumSizeLow: Dword,
    lpName: Lpcwstr,
): Handle =
    if (windowsNapiAvailable) {
        MutPtr(
            wasmMemmap2WindowsCreateFileMappingW(
                hFile.rawAddress.toString(),
                lpFileMappingAttributes.rawAddress.toString(),
                flProtect.toInt(),
                dwMaximumSizeHigh.toInt(),
                dwMaximumSizeLow.toInt(),
                lpName.rawAddress.toString(),
            ).toLong(),
        )
    } else {
        MutPtr(0L)
    }

internal actual fun flushFileBuffers(hFile: Handle): Bool =
    if (windowsNapiAvailable) wasmMemmap2WindowsFlushFileBuffers(hFile.rawAddress.toString()) else 0

internal actual fun flushViewOfFile(
    lpBaseAddress: Lpcvoid,
    dwNumberOfBytesToFlush: SizeT,
): Bool =
    if (windowsNapiAvailable) {
        wasmMemmap2WindowsFlushViewOfFile(
            lpBaseAddress.rawAddress.toString(),
            dwNumberOfBytesToFlush.toString(),
        )
    } else {
        0
    }

internal actual fun unmapViewOfFile(lpBaseAddress: Lpcvoid): Bool =
    if (windowsNapiAvailable) wasmMemmap2WindowsUnmapViewOfFile(lpBaseAddress.rawAddress.toString()) else 0

internal actual fun mapViewOfFile(
    hFileMappingObject: Handle,
    dwDesiredAccess: Dword,
    dwFileOffsetHigh: Dword,
    dwFileOffsetLow: Dword,
    dwNumberOfBytesToMap: SizeT,
): Lpvoid =
    if (windowsNapiAvailable) {
        MutPtr(
            wasmMemmap2WindowsMapViewOfFile(
                hFileMappingObject.rawAddress.toString(),
                dwDesiredAccess.toInt(),
                dwFileOffsetHigh.toInt(),
                dwFileOffsetLow.toInt(),
                dwNumberOfBytesToMap.toString(),
            ).toLong(),
        )
    } else {
        MutPtr(0L)
    }

internal actual fun windowsVirtualProtect(
    lpAddress: Lpvoid,
    dwSize: SizeT,
    flNewProtect: Dword,
    lpflOldProtect: Pdword,
): Bool =
    if (windowsNapiAvailable) {
        wasmMemmap2WindowsVirtualProtect(
            lpAddress.rawAddress.toString(),
            dwSize.toString(),
            flNewProtect.toInt(),
            lpflOldProtect.rawAddress.toString(),
        )
    } else {
        0
    }

internal actual fun getSystemInfo(lpSystemInfo: LpsystemInfo) {
    if (windowsNapiAvailable) {
        wasmMemmap2WindowsGetSystemInfo(lpSystemInfo.rawAddress.toString())
    }
}

internal actual fun windowsFileLen(hFile: Handle): Long =
    if (windowsNapiAvailable) wasmMemmap2WindowsFileLen(hFile.rawAddress.toString()).toLong() else -1L

internal actual fun windowsOpenPath(
    widePath: Lpcwstr,
    openFlags: Int,
): Handle =
    if (windowsNapiAvailable) {
        MutPtr(wasmMemmap2WindowsOpenPath(widePath.rawAddress.toString(), openFlags).toLong())
    } else {
        MutPtr(-1L)
    }

internal actual fun windowsSetFileLen(
    hFile: Handle,
    len: ULong,
): Bool =
    if (windowsNapiAvailable) {
        wasmMemmap2WindowsSetFileLen(hFile.rawAddress.toString(), len.toString())
    } else {
        0
    }
