@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.memmap2.windows

import io.github.kotlinmania.memmap2.unix.Memmap2AndroidJniLoader
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

private object WindowsJniBridge {
    init {
        Memmap2AndroidJniLoader.ensureLoaded()
    }

    @JvmStatic
    external fun memmap2WindowsLastError(): Int

    @JvmStatic
    external fun memmap2WindowsGetCurrentProcess(): Long

    @JvmStatic
    external fun memmap2WindowsCloseHandle(hObject: Long): Int

    @JvmStatic
    external fun memmap2WindowsDuplicateHandle(
        hSourceProcessHandle: Long,
        hSourceHandle: Long,
        hTargetProcessHandle: Long,
        lpTargetHandle: Long,
        dwDesiredAccess: Int,
        bInheritHandle: Int,
        dwOptions: Int,
    ): Int

    @JvmStatic
    external fun memmap2WindowsCreateFileMappingW(
        hFile: Long,
        lpFileMappingAttributes: Long,
        flProtect: Int,
        dwMaximumSizeHigh: Int,
        dwMaximumSizeLow: Int,
        lpName: Long,
    ): Long

    @JvmStatic
    external fun memmap2WindowsFlushFileBuffers(hFile: Long): Int

    @JvmStatic
    external fun memmap2WindowsFlushViewOfFile(
        lpBaseAddress: Long,
        dwNumberOfBytesToFlush: Long,
    ): Int

    @JvmStatic
    external fun memmap2WindowsUnmapViewOfFile(lpBaseAddress: Long): Int

    @JvmStatic
    external fun memmap2WindowsMapViewOfFile(
        hFileMappingObject: Long,
        dwDesiredAccess: Int,
        dwFileOffsetHigh: Int,
        dwFileOffsetLow: Int,
        dwNumberOfBytesToMap: Long,
    ): Long

    @JvmStatic
    external fun memmap2WindowsVirtualProtect(
        lpAddress: Long,
        dwSize: Long,
        flNewProtect: Int,
        lpflOldProtect: Long,
    ): Int

    @JvmStatic
    external fun memmap2WindowsGetSystemInfo(lpSystemInfo: Long)

    @JvmStatic
    external fun memmap2WindowsFileLen(hFile: Long): Long

    @JvmStatic
    external fun memmap2WindowsOpenPath(
        widePath: Long,
        openFlags: Int,
    ): Long

    @JvmStatic
    external fun memmap2WindowsSetFileLen(
        hFile: Long,
        len: Long,
    ): Int
}

internal actual fun windowsLastError(): Dword = WindowsJniBridge.memmap2WindowsLastError().toUInt()

internal actual fun getCurrentProcess(): Handle =
    MutPtr(WindowsJniBridge.memmap2WindowsGetCurrentProcess())

internal actual fun closeHandle(hObject: Handle): Bool =
    WindowsJniBridge.memmap2WindowsCloseHandle(hObject.rawAddress)

internal actual fun duplicateHandle(
    hSourceProcessHandle: Handle,
    hSourceHandle: Handle,
    hTargetProcessHandle: Handle,
    lpTargetHandle: Lphandle,
    dwDesiredAccess: Dword,
    bInheritHandle: Bool,
    dwOptions: Dword,
): Bool =
    WindowsJniBridge.memmap2WindowsDuplicateHandle(
        hSourceProcessHandle.rawAddress,
        hSourceHandle.rawAddress,
        hTargetProcessHandle.rawAddress,
        lpTargetHandle.rawAddress,
        dwDesiredAccess.toInt(),
        bInheritHandle,
        dwOptions.toInt(),
    )

internal actual fun createFileMappingW(
    hFile: Handle,
    lpFileMappingAttributes: LpsecurityAttributes,
    flProtect: Dword,
    dwMaximumSizeHigh: Dword,
    dwMaximumSizeLow: Dword,
    lpName: Lpcwstr,
): Handle =
    MutPtr(
        WindowsJniBridge.memmap2WindowsCreateFileMappingW(
            hFile.rawAddress,
            lpFileMappingAttributes.rawAddress,
            flProtect.toInt(),
            dwMaximumSizeHigh.toInt(),
            dwMaximumSizeLow.toInt(),
            lpName.rawAddress,
        ),
    )

internal actual fun flushFileBuffers(hFile: Handle): Bool =
    WindowsJniBridge.memmap2WindowsFlushFileBuffers(hFile.rawAddress)

internal actual fun flushViewOfFile(
    lpBaseAddress: Lpcvoid,
    dwNumberOfBytesToFlush: SizeT,
): Bool = WindowsJniBridge.memmap2WindowsFlushViewOfFile(lpBaseAddress.rawAddress, dwNumberOfBytesToFlush.toLong())

internal actual fun unmapViewOfFile(lpBaseAddress: Lpcvoid): Bool =
    WindowsJniBridge.memmap2WindowsUnmapViewOfFile(lpBaseAddress.rawAddress)

internal actual fun mapViewOfFile(
    hFileMappingObject: Handle,
    dwDesiredAccess: Dword,
    dwFileOffsetHigh: Dword,
    dwFileOffsetLow: Dword,
    dwNumberOfBytesToMap: SizeT,
): Lpvoid =
    MutPtr(
        WindowsJniBridge.memmap2WindowsMapViewOfFile(
            hFileMappingObject.rawAddress,
            dwDesiredAccess.toInt(),
            dwFileOffsetHigh.toInt(),
            dwFileOffsetLow.toInt(),
            dwNumberOfBytesToMap.toLong(),
        ),
    )

internal actual fun windowsVirtualProtect(
    lpAddress: Lpvoid,
    dwSize: SizeT,
    flNewProtect: Dword,
    lpflOldProtect: Pdword,
): Bool =
    WindowsJniBridge.memmap2WindowsVirtualProtect(
        lpAddress.rawAddress,
        dwSize.toLong(),
        flNewProtect.toInt(),
        lpflOldProtect.rawAddress,
    )

internal actual fun getSystemInfo(lpSystemInfo: LpsystemInfo) {
    WindowsJniBridge.memmap2WindowsGetSystemInfo(lpSystemInfo.rawAddress)
}

internal actual fun windowsFileLen(hFile: Handle): Long =
    WindowsJniBridge.memmap2WindowsFileLen(hFile.rawAddress)

internal actual fun windowsOpenPath(
    widePath: Lpcwstr,
    openFlags: Int,
): Handle = MutPtr(WindowsJniBridge.memmap2WindowsOpenPath(widePath.rawAddress, openFlags))

internal actual fun windowsSetFileLen(
    hFile: Handle,
    len: ULong,
): Bool = WindowsJniBridge.memmap2WindowsSetFileLen(hFile.rawAddress, len.toLong())
