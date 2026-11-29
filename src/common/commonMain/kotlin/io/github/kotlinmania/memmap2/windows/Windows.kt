// port-lint: source windows.rs
@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.memmap2.windows

import io.github.kotlinmania.memmap2.ErrorKind
import io.github.kotlinmania.memmap2.IoResult
import io.github.kotlinmania.memmap2.MemmapError
import io.github.kotlinmania.memmap2.PlatformMmapInner
import io.github.kotlinmania.memmap2.RemapOptions
import io.github.kotlinmania.rustlang.core.intrinsics.KmResourceCleaner
import io.github.kotlinmania.rustlang.core.intrinsics.kmAllocZeroed
import io.github.kotlinmania.rustlang.core.intrinsics.kmDealloc
import io.github.kotlinmania.rustlang.core.intrinsics.kmLoadU8
import io.github.kotlinmania.rustlang.core.intrinsics.kmRegisterResourceCleaner
import io.github.kotlinmania.rustlang.core.intrinsics.kmStoreU8
import io.github.kotlinmania.rustlang.core.mem.PrimitiveLayouts
import io.github.kotlinmania.rustlang.core.mem.TypeLayout
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import kotlin.math.max

internal typealias Bool = Int
internal typealias Word = UShort
internal typealias Dword = UInt
internal typealias Wchar = UShort
internal typealias Handle = MutPtr
internal typealias Lphandle = MutPtr
internal typealias Lpvoid = MutPtr
internal typealias Lpcvoid = ConstPtr
internal typealias UlongPtr = ULong
internal typealias SizeT = UlongPtr
internal typealias Lpcwstr = ConstPtr
internal typealias Pdword = MutPtr
internal typealias DwordPtr = UlongPtr
internal typealias LpsecurityAttributes = MutPtr
internal typealias LpsystemInfo = MutPtr

internal val INVALID_HANDLE_VALUE: Handle = MutPtr(-1L)

internal const val DUPLICATE_SAME_ACCESS: Dword = 0x00000002u

internal const val STANDARD_RIGHTS_REQUIRED: Dword = 0x000F0000u
internal const val SECTION_QUERY: Dword = 0x0001u
internal const val SECTION_MAP_WRITE: Dword = 0x0002u
internal const val SECTION_MAP_READ: Dword = 0x0004u
internal const val SECTION_MAP_EXECUTE: Dword = 0x0008u
internal const val SECTION_EXTEND_SIZE: Dword = 0x0010u
internal const val SECTION_MAP_EXECUTE_EXPLICIT: Dword = 0x0020u
internal val SECTION_ALL_ACCESS: Dword =
    STANDARD_RIGHTS_REQUIRED or
        SECTION_QUERY or
        SECTION_MAP_WRITE or
        SECTION_MAP_READ or
        SECTION_MAP_EXECUTE or
        SECTION_EXTEND_SIZE

internal const val PAGE_READONLY: Dword = 0x02u
internal const val PAGE_READWRITE: Dword = 0x04u
internal const val PAGE_WRITECOPY: Dword = 0x08u
internal const val PAGE_EXECUTE_READ: Dword = 0x20u
internal const val PAGE_EXECUTE_READWRITE: Dword = 0x40u
internal const val PAGE_EXECUTE_WRITECOPY: Dword = 0x80u

internal const val FILE_MAP_WRITE: Dword = SECTION_MAP_WRITE
internal const val FILE_MAP_READ: Dword = SECTION_MAP_READ
internal val FILE_MAP_ALL_ACCESS: Dword = SECTION_ALL_ACCESS
internal const val FILE_MAP_EXECUTE: Dword = SECTION_MAP_EXECUTE_EXPLICIT
internal const val FILE_MAP_COPY: Dword = 0x00000001u

internal expect fun windowsLastError(): Dword

internal expect fun getCurrentProcess(): Handle

internal expect fun closeHandle(hObject: Handle): Bool

internal expect fun duplicateHandle(
    hSourceProcessHandle: Handle,
    hSourceHandle: Handle,
    hTargetProcessHandle: Handle,
    lpTargetHandle: Lphandle,
    dwDesiredAccess: Dword,
    bInheritHandle: Bool,
    dwOptions: Dword,
): Bool

internal expect fun createFileMappingW(
    hFile: Handle,
    lpFileMappingAttributes: LpsecurityAttributes,
    flProtect: Dword,
    dwMaximumSizeHigh: Dword,
    dwMaximumSizeLow: Dword,
    lpName: Lpcwstr,
): Handle

internal expect fun flushFileBuffers(hFile: Handle): Bool

internal expect fun flushViewOfFile(
    lpBaseAddress: Lpcvoid,
    dwNumberOfBytesToFlush: SizeT,
): Bool

internal expect fun unmapViewOfFile(lpBaseAddress: Lpcvoid): Bool

internal expect fun mapViewOfFile(
    hFileMappingObject: Handle,
    dwDesiredAccess: Dword,
    dwFileOffsetHigh: Dword,
    dwFileOffsetLow: Dword,
    dwNumberOfBytesToMap: SizeT,
): Lpvoid

internal expect fun windowsVirtualProtect(
    lpAddress: Lpvoid,
    dwSize: SizeT,
    flNewProtect: Dword,
    lpflOldProtect: Pdword,
): Bool

internal expect fun getSystemInfo(lpSystemInfo: LpsystemInfo)

internal expect fun windowsFileLen(hFile: Handle): Long

internal expect fun windowsOpenPath(
    widePath: Lpcwstr,
    openFlags: Int,
): Handle

internal expect fun windowsSetFileLen(
    hFile: Handle,
    len: ULong,
): Bool

internal class SecurityAttributes(
    var nLength: Dword,
    var lpSecurityDescriptor: Lpvoid,
    var bInheritHandle: Bool,
) {
    internal companion object {
        internal fun typeLayout(): TypeLayout<SecurityAttributes> =
            object : TypeLayout<SecurityAttributes> {
                override val alignBytes: Long = 8L
                override val sizeBytes: Long = 24L

                override fun readNative(addr: Long): SecurityAttributes =
                    SecurityAttributes(
                        PrimitiveLayouts.U32.readNative(addr),
                        PrimitiveLayouts.mutPtrLayout(64).readNative(addr + 8L),
                        PrimitiveLayouts.I32.readNative(addr + 16L),
                    )

                override fun writeNative(
                    addr: Long,
                    value: SecurityAttributes,
                ) {
                    PrimitiveLayouts.U32.writeNative(addr, value.nLength)
                    PrimitiveLayouts.mutPtrLayout(64).writeNative(addr + 8L, value.lpSecurityDescriptor)
                    PrimitiveLayouts.I32.writeNative(addr + 16L, value.bInheritHandle)
                }

                override fun readBytes(
                    buf: ByteArray,
                    offset: Int,
                ): SecurityAttributes =
                    SecurityAttributes(
                        PrimitiveLayouts.U32.readBytes(buf, offset),
                        PrimitiveLayouts.mutPtrLayout(64).readBytes(buf, offset + 8),
                        PrimitiveLayouts.I32.readBytes(buf, offset + 16),
                    )

                override fun writeBytes(
                    buf: ByteArray,
                    offset: Int,
                    value: SecurityAttributes,
                ) {
                    PrimitiveLayouts.U32.writeBytes(buf, offset, value.nLength)
                    PrimitiveLayouts.mutPtrLayout(64).writeBytes(buf, offset + 8, value.lpSecurityDescriptor)
                    PrimitiveLayouts.I32.writeBytes(buf, offset + 16, value.bInheritHandle)
                }
            }
    }
}

internal class SystemInfo(
    var wProcessorArchitecture: Word,
    var wReserved: Word,
    var dwPageSize: Dword,
    var lpMinimumApplicationAddress: Lpvoid,
    var lpMaximumApplicationAddress: Lpvoid,
    var dwActiveProcessorMask: DwordPtr,
    var dwNumberOfProcessors: Dword,
    var dwProcessorType: Dword,
    var dwAllocationGranularity: Dword,
    var wProcessorLevel: Word,
    var wProcessorRevision: Word,
) {
    internal companion object {
        internal fun typeLayout(): TypeLayout<SystemInfo> =
            object : TypeLayout<SystemInfo> {
                override val alignBytes: Long = 8L
                override val sizeBytes: Long = 48L

                override fun readNative(addr: Long): SystemInfo =
                    SystemInfo(
                        PrimitiveLayouts.U16.readNative(addr),
                        PrimitiveLayouts.U16.readNative(addr + 2L),
                        PrimitiveLayouts.U32.readNative(addr + 4L),
                        PrimitiveLayouts.mutPtrLayout(64).readNative(addr + 8L),
                        PrimitiveLayouts.mutPtrLayout(64).readNative(addr + 16L),
                        PrimitiveLayouts.U64.readNative(addr + 24L),
                        PrimitiveLayouts.U32.readNative(addr + 32L),
                        PrimitiveLayouts.U32.readNative(addr + 36L),
                        PrimitiveLayouts.U32.readNative(addr + 40L),
                        PrimitiveLayouts.U16.readNative(addr + 44L),
                        PrimitiveLayouts.U16.readNative(addr + 46L),
                    )

                override fun writeNative(
                    addr: Long,
                    value: SystemInfo,
                ) {
                    PrimitiveLayouts.U16.writeNative(addr, value.wProcessorArchitecture)
                    PrimitiveLayouts.U16.writeNative(addr + 2L, value.wReserved)
                    PrimitiveLayouts.U32.writeNative(addr + 4L, value.dwPageSize)
                    PrimitiveLayouts.mutPtrLayout(64).writeNative(addr + 8L, value.lpMinimumApplicationAddress)
                    PrimitiveLayouts.mutPtrLayout(64).writeNative(addr + 16L, value.lpMaximumApplicationAddress)
                    PrimitiveLayouts.U64.writeNative(addr + 24L, value.dwActiveProcessorMask)
                    PrimitiveLayouts.U32.writeNative(addr + 32L, value.dwNumberOfProcessors)
                    PrimitiveLayouts.U32.writeNative(addr + 36L, value.dwProcessorType)
                    PrimitiveLayouts.U32.writeNative(addr + 40L, value.dwAllocationGranularity)
                    PrimitiveLayouts.U16.writeNative(addr + 44L, value.wProcessorLevel)
                    PrimitiveLayouts.U16.writeNative(addr + 46L, value.wProcessorRevision)
                }

                override fun readBytes(
                    buf: ByteArray,
                    offset: Int,
                ): SystemInfo =
                    SystemInfo(
                        PrimitiveLayouts.U16.readBytes(buf, offset),
                        PrimitiveLayouts.U16.readBytes(buf, offset + 2),
                        PrimitiveLayouts.U32.readBytes(buf, offset + 4),
                        PrimitiveLayouts.mutPtrLayout(64).readBytes(buf, offset + 8),
                        PrimitiveLayouts.mutPtrLayout(64).readBytes(buf, offset + 16),
                        PrimitiveLayouts.U64.readBytes(buf, offset + 24),
                        PrimitiveLayouts.U32.readBytes(buf, offset + 32),
                        PrimitiveLayouts.U32.readBytes(buf, offset + 36),
                        PrimitiveLayouts.U32.readBytes(buf, offset + 40),
                        PrimitiveLayouts.U16.readBytes(buf, offset + 44),
                        PrimitiveLayouts.U16.readBytes(buf, offset + 46),
                    )

                override fun writeBytes(
                    buf: ByteArray,
                    offset: Int,
                    value: SystemInfo,
                ) {
                    PrimitiveLayouts.U16.writeBytes(buf, offset, value.wProcessorArchitecture)
                    PrimitiveLayouts.U16.writeBytes(buf, offset + 2, value.wReserved)
                    PrimitiveLayouts.U32.writeBytes(buf, offset + 4, value.dwPageSize)
                    PrimitiveLayouts.mutPtrLayout(64).writeBytes(buf, offset + 8, value.lpMinimumApplicationAddress)
                    PrimitiveLayouts.mutPtrLayout(64).writeBytes(buf, offset + 16, value.lpMaximumApplicationAddress)
                    PrimitiveLayouts.U64.writeBytes(buf, offset + 24, value.dwActiveProcessorMask)
                    PrimitiveLayouts.U32.writeBytes(buf, offset + 32, value.dwNumberOfProcessors)
                    PrimitiveLayouts.U32.writeBytes(buf, offset + 36, value.dwProcessorType)
                    PrimitiveLayouts.U32.writeBytes(buf, offset + 40, value.dwAllocationGranularity)
                    PrimitiveLayouts.U16.writeBytes(buf, offset + 44, value.wProcessorLevel)
                    PrimitiveLayouts.U16.writeBytes(buf, offset + 46, value.wProcessorRevision)
                }
            }
    }
}

internal class Filetime(
    var dwLowDateTime: Dword,
    var dwHighDateTime: Dword,
) {
    fun clone(): Filetime = Filetime(dwLowDateTime = dwLowDateTime, dwHighDateTime = dwHighDateTime)
}

internal fun emptySlicePtr(): Lpvoid {
    val align = max(allocationGranularity(), 1L)
    return MutPtr(align)
}

internal fun protectionSupported(
    handle: Handle,
    protection: Dword,
): Boolean {
    val mapping = createFileMappingW(handle, MutPtr(0L), protection, 0u, 0u, ConstPtr(0L))
    if (mapping.rawAddress == 0L) {
        return false
    }
    closeHandle(mapping)
    return true
}

internal fun allocationGranularity(): Long {
    val layout = SystemInfo.typeLayout()
    val infoAddr = kmAllocZeroed(layout.sizeBytes, layout.alignBytes)
    try {
        getSystemInfo(MutPtr(infoAddr))
        return layout.readNative(infoAddr).dwAllocationGranularity.toLong()
    } finally {
        kmDealloc(infoAddr, layout.sizeBytes, layout.alignBytes)
    }
}

internal fun fileLen(handle: Handle): IoResult<Long> {
    val size = windowsFileLen(handle)
    return if (size < 0L) {
        Result.Err(MemmapError.lastWindowsError())
    } else {
        Result.Ok(size)
    }
}

internal fun openPath(
    path: String,
    openFlags: Int,
): IoResult<Handle> {
    val unitCount = path.length + 1
    val byteSize = unitCount.toLong() * 2L
    val buf = kmAllocZeroed(byteSize, 2L)
    try {
        for (i in path.indices) {
            PrimitiveLayouts.U16.writeNative(buf + i.toLong() * 2L, path[i].code.toUShort())
        }
        PrimitiveLayouts.U16.writeNative(buf + path.length.toLong() * 2L, 0u)
        val handle = windowsOpenPath(ConstPtr(buf), openFlags)
        return if (handle.rawAddress == INVALID_HANDLE_VALUE.rawAddress) {
            Result.Err(MemmapError.lastWindowsError())
        } else {
            Result.Ok(handle)
        }
    } finally {
        kmDealloc(buf, byteSize, 2L)
    }
}

internal fun setFileLen(
    handle: Handle,
    len: Long,
): IoResult<Unit> {
    if (len < 0L) {
        return Result.Err(MemmapError.new(ErrorKind.InvalidInput, "file length cannot be negative"))
    }
    return if (windowsSetFileLen(handle, len.toULong()) != 0) {
        Result.Ok(Unit)
    } else {
        Result.Err(MemmapError.lastWindowsError())
    }
}

internal class WindowsMappingState(
    var handle: Handle?,
    var ptr: Lpvoid,
    var len: Long,
    var copy: Boolean,
    var unmapped: Boolean = false,
) {
    fun unmapIfNeeded() {
        if (unmapped) return
        unmapped = true
        if (ptr.rawAddress == emptySlicePtr().rawAddress) {
            return
        }
        val gran = max(allocationGranularity(), 1L).toULong()
        val alignment = (ptr.rawAddress.toULong() % gran).toLong()
        val basePtr = ConstPtr(ptr.rawAddress - alignment)
        unmapViewOfFile(basePtr)
        val ownedHandle = handle
        if (ownedHandle != null) {
            closeHandle(ownedHandle)
        }
    }
}

/**
 * Thin Win32 wrapper around file mapping and view system calls.
 */
internal class MmapInner private constructor(
    private val state: WindowsMappingState,
) : PlatformMmapInner {
    private val cleaner: KmResourceCleaner =
        kmRegisterResourceCleaner(this) {
            state.unmapIfNeeded()
        }

    override fun flush(
        offset: Long,
        len: Long,
    ): IoResult<Unit> {
        when (val asyncRes = flushAsync(offset, len)) {
            is Result.Ok -> Unit
            is Result.Err -> return Result.Err(asyncRes.error)
        }
        val ownedHandle = state.handle
        if (ownedHandle != null) {
            val ok = flushFileBuffers(ownedHandle)
            if (ok == 0) {
                return Result.Err(MemmapError.lastWindowsError())
            }
        }
        return Result.Ok(Unit)
    }

    override fun flushAsync(
        offset: Long,
        len: Long,
    ): IoResult<Unit> {
        if (state.ptr.rawAddress == emptySlicePtr().rawAddress) {
            return Result.Ok(Unit)
        }
        val result = flushViewOfFile(ConstPtr(state.ptr.rawAddress + offset), len.toULong())
        return if (result != 0) {
            Result.Ok(Unit)
        } else {
            Result.Err(MemmapError.lastWindowsError())
        }
    }

    internal fun virtualProtect(protect: Dword): IoResult<Unit> {
        if (state.ptr.rawAddress == emptySlicePtr().rawAddress) {
            return Result.Ok(Unit)
        }
        val gran = max(allocationGranularity(), 1L).toULong()
        val alignment = (state.ptr.rawAddress.toULong() % gran).toLong()
        val alignedPtr = MutPtr(state.ptr.rawAddress - alignment)
        val alignedLen = (state.len + alignment).toULong()
        val oldAddr = kmAllocZeroed(4L, 4L)
        try {
            val result = windowsVirtualProtect(alignedPtr, alignedLen, protect, MutPtr(oldAddr))
            return if (result != 0) {
                Result.Ok(Unit)
            } else {
                Result.Err(MemmapError.lastWindowsError())
            }
        } finally {
            kmDealloc(oldAddr, 4L, 4L)
        }
    }

    override fun makeReadOnly(): IoResult<Unit> = virtualProtect(PAGE_READONLY)

    override fun makeExec(): IoResult<Unit> =
        if (state.copy) {
            virtualProtect(PAGE_EXECUTE_WRITECOPY)
        } else {
            virtualProtect(PAGE_EXECUTE_READ)
        }

    override fun makeMut(): IoResult<Unit> =
        if (state.copy) {
            virtualProtect(PAGE_WRITECOPY)
        } else {
            virtualProtect(PAGE_READWRITE)
        }

    override fun advise(
        advice: Int,
        offset: Long,
        len: Long,
    ): IoResult<Unit> =
        Result.Err(MemmapError.new(ErrorKind.Unsupported, "advise is only supported on Unix"))

    override fun lock(): IoResult<Unit> =
        Result.Err(MemmapError.new(ErrorKind.Unsupported, "lock is only supported on Unix"))

    override fun unlock(): IoResult<Unit> =
        Result.Err(MemmapError.new(ErrorKind.Unsupported, "unlock is only supported on Unix"))

    override fun remap(
        newLen: Long,
        options: RemapOptions,
    ): IoResult<Unit> =
        Result.Err(MemmapError.new(ErrorKind.Unsupported, "remap is only supported on Linux"))

    override fun ptr(): Long = state.ptr.rawAddress

    override fun mutPtr(): Long = state.ptr.rawAddress

    override fun len(): Long = state.len

    override fun get(index: Long): Byte {
        if (index < 0L || index >= state.len) {
            throw IndexOutOfBoundsException("index $index out of bounds for length ${state.len}")
        }
        return kmLoadU8(state.ptr.rawAddress + index).toByte()
    }

    override fun set(
        index: Long,
        value: Byte,
    ) {
        if (index < 0L || index >= state.len) {
            throw IndexOutOfBoundsException("index $index out of bounds for length ${state.len}")
        }
        kmStoreU8(state.ptr.rawAddress + index, value.toUByte())
    }

    override fun asByteArray(): ByteArray {
        val count = state.len.toInt()
        val out = ByteArray(count)
        val base = state.ptr.rawAddress
        for (i in 0 until count) {
            out[i] = kmLoadU8(base + i.toLong()).toByte()
        }
        return out
    }

    override fun copyFrom(
        src: ByteArray,
        offset: Long,
        srcOffset: Int,
        len: Int,
    ) {
        if (srcOffset < 0 || len < 0 || srcOffset + len > src.size) {
            throw IndexOutOfBoundsException("source range $srcOffset..${srcOffset + len} out of bounds for ${src.size}")
        }
        if (offset < 0L || offset + len.toLong() > state.len) {
            throw IndexOutOfBoundsException("target range $offset..${offset + len} out of bounds for ${state.len}")
        }
        val base = state.ptr.rawAddress + offset
        for (i in 0 until len) {
            kmStoreU8(base + i.toLong(), src[srcOffset + i].toUByte())
        }
    }

    override fun copyTo(
        dest: ByteArray,
        destOffset: Int,
        startIndex: Long,
        endIndex: Long,
    ) {
        val copyLen = endIndex - startIndex
        if (startIndex < 0L || endIndex < startIndex || endIndex > state.len) {
            throw IndexOutOfBoundsException("source range $startIndex..$endIndex out of bounds for ${state.len}")
        }
        if (destOffset < 0 || destOffset.toLong() + copyLen > dest.size.toLong()) {
            throw IndexOutOfBoundsException("destination offset $destOffset with length $copyLen out of bounds for ${dest.size}")
        }
        val count = copyLen.toInt()
        val base = state.ptr.rawAddress + startIndex
        for (i in 0 until count) {
            dest[destOffset + i] = kmLoadU8(base + i.toLong()).toByte()
        }
    }

    internal fun drop() {
        cleaner.cleanNow()
    }

    override fun close() {
        drop()
    }

    internal companion object {
        internal fun new(
            handle: Handle,
            protect: Dword,
            access: Dword,
            offset: ULong,
            len: Long,
            copy: Boolean,
        ): IoResult<MmapInner> {
            val gran = max(allocationGranularity(), 1L).toULong()
            val alignment = offset % gran
            val alignedOffset = offset - alignment
            val alignedLen = len + alignment.toLong()
            if (alignedLen == 0L) {
                return Result.Ok(
                    MmapInner(
                        WindowsMappingState(
                            handle = null,
                            ptr = emptySlicePtr(),
                            len = 0L,
                            copy = copy,
                        ),
                    ),
                )
            }

            val mapping = createFileMappingW(handle, MutPtr(0L), protect, 0u, 0u, ConstPtr(0L))
            if (mapping.rawAddress == 0L) {
                return Result.Err(MemmapError.lastWindowsError())
            }

            val offsetHigh = ((alignedOffset shr 16) shr 16).toUInt()
            val offsetLow = (alignedOffset and 0xffffffffuL).toUInt()
            val mappedPtr = mapViewOfFile(mapping, access, offsetHigh, offsetLow, alignedLen.toULong())
            closeHandle(mapping)
            if (mappedPtr.rawAddress == 0L) {
                return Result.Err(MemmapError.lastWindowsError())
            }

            val targetHandleSlot = kmAllocZeroed(8L, 8L)
            val duplicatedHandle: Handle
            try {
                val currentProcess = getCurrentProcess()
                val ok =
                    duplicateHandle(
                        currentProcess,
                        handle,
                        currentProcess,
                        MutPtr(targetHandleSlot),
                        0u,
                        0,
                        DUPLICATE_SAME_ACCESS,
                    )
                if (ok == 0) {
                    val savedError = MemmapError.lastWindowsError()
                    unmapViewOfFile(ConstPtr(mappedPtr.rawAddress))
                    return Result.Err(savedError)
                }
                duplicatedHandle = PrimitiveLayouts.mutPtrLayout(64).readNative(targetHandleSlot)
            } finally {
                kmDealloc(targetHandleSlot, 8L, 8L)
            }

            return Result.Ok(
                MmapInner(
                    WindowsMappingState(
                        handle = duplicatedHandle,
                        ptr = MutPtr(mappedPtr.rawAddress + alignment.toLong()),
                        len = len,
                        copy = copy,
                    ),
                ),
            )
        }

        internal fun map(
            len: Long,
            handle: Handle,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val effectiveLen = if (populate) len else len
            val write = protectionSupported(handle, PAGE_READWRITE)
            val exec = protectionSupported(handle, PAGE_EXECUTE_READ)
            var access = FILE_MAP_READ
            val protection =
                if (write && exec) {
                    access = access or FILE_MAP_WRITE or FILE_MAP_EXECUTE
                    PAGE_EXECUTE_READWRITE
                } else if (write) {
                    access = access or FILE_MAP_WRITE
                    PAGE_READWRITE
                } else if (exec) {
                    access = access or FILE_MAP_EXECUTE
                    PAGE_EXECUTE_READ
                } else {
                    PAGE_READONLY
                }

            val inner =
                when (val res = new(handle, protection, access, offset, effectiveLen, false)) {
                    is Result.Ok -> res.value
                    is Result.Err -> return Result.Err(res.error)
                }
            if (write || exec) {
                when (val roRes = inner.makeReadOnly()) {
                    is Result.Ok -> Unit
                    is Result.Err -> {
                        inner.close()
                        return Result.Err(roRes.error)
                    }
                }
            }
            return Result.Ok(inner)
        }

        internal fun mapExec(
            len: Long,
            handle: Handle,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val effectiveLen = if (populate) len else len
            val write = protectionSupported(handle, PAGE_READWRITE)
            var access = FILE_MAP_READ or FILE_MAP_EXECUTE
            val protection =
                if (write) {
                    access = access or FILE_MAP_WRITE
                    PAGE_EXECUTE_READWRITE
                } else {
                    PAGE_EXECUTE_READ
                }

            val inner =
                when (val res = new(handle, protection, access, offset, effectiveLen, false)) {
                    is Result.Ok -> res.value
                    is Result.Err -> return Result.Err(res.error)
                }
            if (write) {
                when (val execRes = inner.makeExec()) {
                    is Result.Ok -> Unit
                    is Result.Err -> {
                        inner.close()
                        return Result.Err(execRes.error)
                    }
                }
            }
            return Result.Ok(inner)
        }

        internal fun mapMut(
            len: Long,
            handle: Handle,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val effectiveLen = if (populate) len else len
            val exec = protectionSupported(handle, PAGE_EXECUTE_READ)
            var access = FILE_MAP_READ or FILE_MAP_WRITE
            val protection =
                if (exec) {
                    access = access or FILE_MAP_EXECUTE
                    PAGE_EXECUTE_READWRITE
                } else {
                    PAGE_READWRITE
                }

            val inner =
                when (val res = new(handle, protection, access, offset, effectiveLen, false)) {
                    is Result.Ok -> res.value
                    is Result.Err -> return Result.Err(res.error)
                }
            if (exec) {
                when (val mutRes = inner.makeMut()) {
                    is Result.Ok -> Unit
                    is Result.Err -> {
                        inner.close()
                        return Result.Err(mutRes.error)
                    }
                }
            }
            return Result.Ok(inner)
        }

        internal fun mapCopy(
            len: Long,
            handle: Handle,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val effectiveLen = if (populate) len else len
            val exec = protectionSupported(handle, PAGE_EXECUTE_READWRITE)
            var access = FILE_MAP_COPY
            val protection =
                if (exec) {
                    access = access or FILE_MAP_EXECUTE
                    PAGE_EXECUTE_WRITECOPY
                } else {
                    PAGE_WRITECOPY
                }

            val inner =
                when (val res = new(handle, protection, access, offset, effectiveLen, true)) {
                    is Result.Ok -> res.value
                    is Result.Err -> return Result.Err(res.error)
                }
            if (exec) {
                when (val mutRes = inner.makeMut()) {
                    is Result.Ok -> Unit
                    is Result.Err -> {
                        inner.close()
                        return Result.Err(mutRes.error)
                    }
                }
            }
            return Result.Ok(inner)
        }

        internal fun mapCopyReadOnly(
            len: Long,
            handle: Handle,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val effectiveLen = if (populate) len else len
            val write = protectionSupported(handle, PAGE_READWRITE)
            val exec = protectionSupported(handle, PAGE_EXECUTE_READ)
            var access = FILE_MAP_COPY
            val protection =
                if (exec) {
                    access = access or FILE_MAP_EXECUTE
                    PAGE_EXECUTE_WRITECOPY
                } else {
                    PAGE_WRITECOPY
                }

            val inner =
                when (val res = new(handle, protection, access, offset, effectiveLen, true)) {
                    is Result.Ok -> res.value
                    is Result.Err -> return Result.Err(res.error)
                }
            if (write || exec) {
                when (val roRes = inner.makeReadOnly()) {
                    is Result.Ok -> Unit
                    is Result.Err -> {
                        inner.close()
                        return Result.Err(roRes.error)
                    }
                }
            }
            return Result.Ok(inner)
        }

        internal fun mapAnon(
            len: Long,
            stack: Boolean,
            populate: Boolean,
            huge: UByte?,
        ): IoResult<MmapInner> {
            val effectiveLen = if (stack || populate || huge != null) len else len
            val mappedLen = max(effectiveLen, 1L).toULong()
            val sizeHigh = ((mappedLen shr 16) shr 16).toUInt()
            val sizeLow = (mappedLen and 0xffffffffuL).toUInt()
            val mapping =
                createFileMappingW(
                    INVALID_HANDLE_VALUE,
                    MutPtr(0L),
                    PAGE_EXECUTE_READWRITE,
                    sizeHigh,
                    sizeLow,
                    ConstPtr(0L),
                )
            if (mapping.rawAddress == 0L) {
                return Result.Err(MemmapError.lastWindowsError())
            }
            val access = FILE_MAP_ALL_ACCESS or FILE_MAP_EXECUTE
            val mappedPtr = mapViewOfFile(mapping, access, 0u, 0u, mappedLen)
            closeHandle(mapping)
            if (mappedPtr.rawAddress == 0L) {
                return Result.Err(MemmapError.lastWindowsError())
            }
            val oldAddr = kmAllocZeroed(4L, 4L)
            try {
                val result = windowsVirtualProtect(mappedPtr, mappedLen, PAGE_READWRITE, MutPtr(oldAddr))
                return if (result != 0) {
                    Result.Ok(
                        MmapInner(
                            WindowsMappingState(
                                handle = null,
                                ptr = mappedPtr,
                                len = effectiveLen,
                                copy = false,
                            ),
                        ),
                    )
                } else {
                    val savedError = MemmapError.lastWindowsError()
                    unmapViewOfFile(ConstPtr(mappedPtr.rawAddress))
                    Result.Err(savedError)
                }
            } finally {
                kmDealloc(oldAddr, 4L, 4L)
            }
        }
    }
}
