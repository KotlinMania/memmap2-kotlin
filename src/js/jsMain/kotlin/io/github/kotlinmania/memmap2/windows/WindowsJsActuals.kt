@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.memmap2.windows

import io.github.kotlinmania.rustlang.core.ptr.MutPtr

private val windowsNapiAddon: dynamic =
    js(
        "(function() { " +
            "if (typeof globalThis !== 'undefined' && typeof globalThis.__km_napi_memmap2 !== 'undefined') return globalThis.__km_napi_memmap2; " +
            "if (typeof process === 'undefined' || !process.versions || !process.versions.node) return null; " +
            "var mod = process.getBuiltinModule ? process.getBuiltinModule('module') : (process.mainModule && process.mainModule.constructor); " +
            "var req = (mod && mod.createRequire) ? mod.createRequire((process.cwd ? process.cwd() : '.') + '/package.json') : (process.mainModule ? process.mainModule.require : null); " +
            "if (!req) return null; " +
            "try { var pkg = req('@kotlinmania/memmap2-native-bindings'); if (typeof globalThis !== 'undefined') globalThis.__km_napi_memmap2 = pkg; return pkg; } catch (_) {} " +
            "var fs = req('fs'); var path = req('path'); var dir = process.cwd ? process.cwd() : '.'; " +
            "var rels = ['memmap2_native.node', 'build/node-ffi/memmap2_native.node', 'build/node-ffi/release/memmap2_native.node', 'build/node-ffi/debug/memmap2_native.node', 'src/js/node-memmap2/build/Release/memmap2_native.node', 'src/js/node-memmap2/build/Debug/memmap2_native.node', 'src/js/node-memmap2/dist/build/Release/memmap2_native.node', 'src/js/node-memmap2/dist/build/Debug/memmap2_native.node']; " +
            "for (var d = 0; d < 8; d++) { for (var i = 0; i < rels.length; i++) { var c = path.resolve(dir, rels[i]); if (fs.existsSync(c)) { var loaded = req(c); if (typeof globalThis !== 'undefined') globalThis.__km_napi_memmap2 = loaded; return loaded; } } var parent = path.dirname(dir); if (parent === dir) break; dir = parent; } " +
            "if (typeof globalThis !== 'undefined') globalThis.__km_napi_memmap2 = null; return null; " +
            "})()",
    )

internal actual fun windowsLastError(): Dword =
    if (windowsNapiAddon != null) (windowsNapiAddon.memmap2WindowsLastError() as Int).toUInt() else 50u

internal actual fun getCurrentProcess(): Handle =
    if (windowsNapiAddon != null) {
        MutPtr((windowsNapiAddon.memmap2WindowsGetCurrentProcess() as String).toLong())
    } else {
        MutPtr(0L)
    }

internal actual fun closeHandle(hObject: Handle): Bool =
    if (windowsNapiAddon != null) {
        windowsNapiAddon.memmap2WindowsCloseHandle(hObject.rawAddress.toString()) as Int
    } else {
        0
    }

internal actual fun duplicateHandle(
    hSourceProcessHandle: Handle,
    hSourceHandle: Handle,
    hTargetProcessHandle: Handle,
    lpTargetHandle: Lphandle,
    dwDesiredAccess: Dword,
    bInheritHandle: Bool,
    dwOptions: Dword,
): Bool =
    if (windowsNapiAddon != null) {
        windowsNapiAddon.memmap2WindowsDuplicateHandle(
            hSourceProcessHandle.rawAddress.toString(),
            hSourceHandle.rawAddress.toString(),
            hTargetProcessHandle.rawAddress.toString(),
            lpTargetHandle.rawAddress.toString(),
            dwDesiredAccess.toInt(),
            bInheritHandle,
            dwOptions.toInt(),
        ) as Int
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
    if (windowsNapiAddon != null) {
        MutPtr(
            (
                windowsNapiAddon.memmap2WindowsCreateFileMappingW(
                    hFile.rawAddress.toString(),
                    lpFileMappingAttributes.rawAddress.toString(),
                    flProtect.toInt(),
                    dwMaximumSizeHigh.toInt(),
                    dwMaximumSizeLow.toInt(),
                    lpName.rawAddress.toString(),
                ) as String
            ).toLong(),
        )
    } else {
        MutPtr(0L)
    }

internal actual fun flushFileBuffers(hFile: Handle): Bool =
    if (windowsNapiAddon != null) {
        windowsNapiAddon.memmap2WindowsFlushFileBuffers(hFile.rawAddress.toString()) as Int
    } else {
        0
    }

internal actual fun flushViewOfFile(
    lpBaseAddress: Lpcvoid,
    dwNumberOfBytesToFlush: SizeT,
): Bool =
    if (windowsNapiAddon != null) {
        windowsNapiAddon.memmap2WindowsFlushViewOfFile(
            lpBaseAddress.rawAddress.toString(),
            dwNumberOfBytesToFlush.toString(),
        ) as Int
    } else {
        0
    }

internal actual fun unmapViewOfFile(lpBaseAddress: Lpcvoid): Bool =
    if (windowsNapiAddon != null) {
        windowsNapiAddon.memmap2WindowsUnmapViewOfFile(lpBaseAddress.rawAddress.toString()) as Int
    } else {
        0
    }

internal actual fun mapViewOfFile(
    hFileMappingObject: Handle,
    dwDesiredAccess: Dword,
    dwFileOffsetHigh: Dword,
    dwFileOffsetLow: Dword,
    dwNumberOfBytesToMap: SizeT,
): Lpvoid =
    if (windowsNapiAddon != null) {
        MutPtr(
            (
                windowsNapiAddon.memmap2WindowsMapViewOfFile(
                    hFileMappingObject.rawAddress.toString(),
                    dwDesiredAccess.toInt(),
                    dwFileOffsetHigh.toInt(),
                    dwFileOffsetLow.toInt(),
                    dwNumberOfBytesToMap.toString(),
                ) as String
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
    if (windowsNapiAddon != null) {
        windowsNapiAddon.memmap2WindowsVirtualProtect(
            lpAddress.rawAddress.toString(),
            dwSize.toString(),
            flNewProtect.toInt(),
            lpflOldProtect.rawAddress.toString(),
        ) as Int
    } else {
        0
    }

internal actual fun getSystemInfo(lpSystemInfo: LpsystemInfo) {
    if (windowsNapiAddon != null) {
        windowsNapiAddon.memmap2WindowsGetSystemInfo(lpSystemInfo.rawAddress.toString())
    }
}

internal actual fun windowsFileLen(hFile: Handle): Long =
    if (windowsNapiAddon != null) {
        (windowsNapiAddon.memmap2WindowsFileLen(hFile.rawAddress.toString()) as String).toLong()
    } else {
        -1L
    }

internal actual fun windowsOpenPath(
    widePath: Lpcwstr,
    openFlags: Int,
): Handle =
    if (windowsNapiAddon != null) {
        MutPtr((windowsNapiAddon.memmap2WindowsOpenPath(widePath.rawAddress.toString(), openFlags) as String).toLong())
    } else {
        MutPtr(-1L)
    }

internal actual fun windowsSetFileLen(
    hFile: Handle,
    len: ULong,
): Bool =
    if (windowsNapiAddon != null) {
        windowsNapiAddon.memmap2WindowsSetFileLen(hFile.rawAddress.toString(), len.toString()) as Int
    } else {
        0
    }
