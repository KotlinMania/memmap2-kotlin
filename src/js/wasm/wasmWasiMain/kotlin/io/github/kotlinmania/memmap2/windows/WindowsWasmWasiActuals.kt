@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.memmap2.windows

import io.github.kotlinmania.rustlang.core.ptr.MutPtr

internal actual fun windowsLastError(): Dword = 50u

internal actual fun getCurrentProcess(): Handle = MutPtr(0L)

internal actual fun closeHandle(hObject: Handle): Bool = 0

internal actual fun duplicateHandle(
    hSourceProcessHandle: Handle,
    hSourceHandle: Handle,
    hTargetProcessHandle: Handle,
    lpTargetHandle: Lphandle,
    dwDesiredAccess: Dword,
    bInheritHandle: Bool,
    dwOptions: Dword,
): Bool = 0

internal actual fun createFileMappingW(
    hFile: Handle,
    lpFileMappingAttributes: LpsecurityAttributes,
    flProtect: Dword,
    dwMaximumSizeHigh: Dword,
    dwMaximumSizeLow: Dword,
    lpName: Lpcwstr,
): Handle = MutPtr(0L)

internal actual fun flushFileBuffers(hFile: Handle): Bool = 0

internal actual fun flushViewOfFile(
    lpBaseAddress: Lpcvoid,
    dwNumberOfBytesToFlush: SizeT,
): Bool = 0

internal actual fun unmapViewOfFile(lpBaseAddress: Lpcvoid): Bool = 0

internal actual fun mapViewOfFile(
    hFileMappingObject: Handle,
    dwDesiredAccess: Dword,
    dwFileOffsetHigh: Dword,
    dwFileOffsetLow: Dword,
    dwNumberOfBytesToMap: SizeT,
): Lpvoid = MutPtr(0L)

internal actual fun windowsVirtualProtect(
    lpAddress: Lpvoid,
    dwSize: SizeT,
    flNewProtect: Dword,
    lpflOldProtect: Pdword,
): Bool = 0

internal actual fun getSystemInfo(lpSystemInfo: LpsystemInfo) {
    if (lpSystemInfo.rawAddress == 0L) return
}

internal actual fun windowsFileLen(hFile: Handle): Long = -1L

internal actual fun windowsOpenPath(
    widePath: Lpcwstr,
    openFlags: Int,
): Handle = MutPtr(-1L)

internal actual fun windowsSetFileLen(
    hFile: Handle,
    len: ULong,
): Bool = 0
