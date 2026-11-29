@file:OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.memmap2.windows

import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsCloseHandle
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsCreateFileMappingW
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsDuplicateHandle
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsFileLen
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsFlushFileBuffers
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsFlushViewOfFile
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsGetCurrentProcess
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsGetSystemInfo
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsLastError
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsMapViewOfFile
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsOpenPath
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsSetFileLen
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsUnmapViewOfFile
import io.github.kotlinmania.memmap2.windows.cinterop.memmap2WindowsVirtualProtect
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toCPointer
import kotlinx.cinterop.toLong

internal actual fun windowsLastError(): Dword = memmap2WindowsLastError()

internal actual fun getCurrentProcess(): Handle =
    MutPtr(memmap2WindowsGetCurrentProcess()?.toLong() ?: 0L)

internal actual fun closeHandle(hObject: Handle): Bool =
    memmap2WindowsCloseHandle(hObject.rawAddress.toCPointer<ByteVar>())

internal actual fun duplicateHandle(
    hSourceProcessHandle: Handle,
    hSourceHandle: Handle,
    hTargetProcessHandle: Handle,
    lpTargetHandle: Lphandle,
    dwDesiredAccess: Dword,
    bInheritHandle: Bool,
    dwOptions: Dword,
): Bool =
    memmap2WindowsDuplicateHandle(
        hSourceProcessHandle.rawAddress.toCPointer<ByteVar>(),
        hSourceHandle.rawAddress.toCPointer<ByteVar>(),
        hTargetProcessHandle.rawAddress.toCPointer<ByteVar>(),
        lpTargetHandle.rawAddress.toCPointer<ByteVar>(),
        dwDesiredAccess,
        bInheritHandle,
        dwOptions,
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
        memmap2WindowsCreateFileMappingW(
            hFile.rawAddress.toCPointer<ByteVar>(),
            lpFileMappingAttributes.rawAddress.toCPointer<ByteVar>(),
            flProtect,
            dwMaximumSizeHigh,
            dwMaximumSizeLow,
            lpName.rawAddress.toCPointer<ByteVar>(),
        )?.toLong() ?: 0L,
    )

internal actual fun flushFileBuffers(hFile: Handle): Bool =
    memmap2WindowsFlushFileBuffers(hFile.rawAddress.toCPointer<ByteVar>())

internal actual fun flushViewOfFile(
    lpBaseAddress: Lpcvoid,
    dwNumberOfBytesToFlush: SizeT,
): Bool =
    memmap2WindowsFlushViewOfFile(lpBaseAddress.rawAddress.toCPointer<ByteVar>(), dwNumberOfBytesToFlush)

internal actual fun unmapViewOfFile(lpBaseAddress: Lpcvoid): Bool =
    memmap2WindowsUnmapViewOfFile(lpBaseAddress.rawAddress.toCPointer<ByteVar>())

internal actual fun mapViewOfFile(
    hFileMappingObject: Handle,
    dwDesiredAccess: Dword,
    dwFileOffsetHigh: Dword,
    dwFileOffsetLow: Dword,
    dwNumberOfBytesToMap: SizeT,
): Lpvoid =
    MutPtr(
        memmap2WindowsMapViewOfFile(
            hFileMappingObject.rawAddress.toCPointer<ByteVar>(),
            dwDesiredAccess,
            dwFileOffsetHigh,
            dwFileOffsetLow,
            dwNumberOfBytesToMap,
        )?.toLong() ?: 0L,
    )

internal actual fun windowsVirtualProtect(
    lpAddress: Lpvoid,
    dwSize: SizeT,
    flNewProtect: Dword,
    lpflOldProtect: Pdword,
): Bool =
    memmap2WindowsVirtualProtect(
        lpAddress.rawAddress.toCPointer<ByteVar>(),
        dwSize,
        flNewProtect,
        lpflOldProtect.rawAddress.toCPointer<ByteVar>(),
    )

internal actual fun getSystemInfo(lpSystemInfo: LpsystemInfo) {
    memmap2WindowsGetSystemInfo(lpSystemInfo.rawAddress.toCPointer<ByteVar>())
}

internal actual fun windowsFileLen(hFile: Handle): Long =
    memmap2WindowsFileLen(hFile.rawAddress.toCPointer<ByteVar>())

internal actual fun windowsOpenPath(
    widePath: Lpcwstr,
    openFlags: Int,
): Handle =
    MutPtr(memmap2WindowsOpenPath(widePath.rawAddress.toCPointer<ByteVar>(), openFlags)?.toLong() ?: -1L)

internal actual fun windowsSetFileLen(
    hFile: Handle,
    len: ULong,
): Bool = memmap2WindowsSetFileLen(hFile.rawAddress.toCPointer<ByteVar>(), len)
