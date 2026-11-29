package io.github.kotlinmania.memmap2

import io.github.kotlinmania.memmap2.unix.unixHostKind
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.memmap2.stub.MmapInner as StubMmapInner
import io.github.kotlinmania.memmap2.stub.fileLen as stubFileLen
import io.github.kotlinmania.memmap2.unix.MmapInner as UnixMmapInner
import io.github.kotlinmania.memmap2.unix.closeFd as unixCloseFdHelper
import io.github.kotlinmania.memmap2.unix.fileLen as unixFileLenHelper
import io.github.kotlinmania.memmap2.unix.openPath as unixOpenPathHelper
import io.github.kotlinmania.memmap2.windows.MmapInner as WindowsMmapInner
import io.github.kotlinmania.memmap2.windows.closeHandle as windowsCloseHandleRaw
import io.github.kotlinmania.memmap2.windows.fileLen as windowsFileLenHelper
import io.github.kotlinmania.memmap2.windows.openPath as windowsOpenPathHelper

/**
 * Internal platform contract implemented by Unix, Windows, and Stub memory mappings.
 */
internal interface PlatformMmapInner {
    fun len(): Long

    fun ptr(): Long

    fun mutPtr(): Long

    fun get(index: Long): Byte

    fun set(
        index: Long,
        value: Byte,
    )

    fun asByteArray(): ByteArray

    fun copyFrom(
        src: ByteArray,
        offset: Long,
        srcOffset: Int,
        len: Int,
    )

    fun copyTo(
        dest: ByteArray,
        destOffset: Int,
        startIndex: Long,
        endIndex: Long,
    )

    fun flush(
        offset: Long,
        len: Long,
    ): IoResult<Unit>

    fun flushAsync(
        offset: Long,
        len: Long,
    ): IoResult<Unit>

    fun makeReadOnly(): IoResult<Unit>

    fun makeExec(): IoResult<Unit>

    fun makeMut(): IoResult<Unit>

    fun advise(
        advice: Int,
        offset: Long,
        len: Long,
    ): IoResult<Unit>

    fun lock(): IoResult<Unit>

    fun unlock(): IoResult<Unit>

    fun remap(
        newLen: Long,
        options: RemapOptions,
    ): IoResult<Unit>

    fun close()
}

/**
 * Empty zero-length inert mapping used solely for the zero-arg [Mmap] constructor.
 */
internal object EmptyMmapInner : PlatformMmapInner {
    override fun len(): Long = 0L

    override fun ptr(): Long = 1L

    override fun mutPtr(): Long = 1L

    override fun get(index: Long): Byte =
        throw IndexOutOfBoundsException("index $index out of bounds for empty Mmap")

    override fun set(
        index: Long,
        value: Byte,
    ): Unit = throw IndexOutOfBoundsException("cannot store $value at index $index in empty Mmap")

    override fun asByteArray(): ByteArray = ByteArray(0)

    override fun copyFrom(
        src: ByteArray,
        offset: Long,
        srcOffset: Int,
        len: Int,
    ) {
        if (len != 0 || offset != 0L || srcOffset < 0 || srcOffset > src.size) {
            throw IndexOutOfBoundsException("cannot copy $len bytes at offset $offset into empty Mmap")
        }
    }

    override fun copyTo(
        dest: ByteArray,
        destOffset: Int,
        startIndex: Long,
        endIndex: Long,
    ) {
        if (startIndex != 0L || endIndex != 0L || destOffset < 0 || destOffset > dest.size) {
            throw IndexOutOfBoundsException("range $startIndex..$endIndex out of bounds for empty Mmap")
        }
    }

    override fun flush(
        offset: Long,
        len: Long,
    ): IoResult<Unit> = Result.Ok(Unit)

    override fun flushAsync(
        offset: Long,
        len: Long,
    ): IoResult<Unit> = Result.Ok(Unit)

    override fun makeReadOnly(): IoResult<Unit> = Result.Ok(Unit)

    override fun makeExec(): IoResult<Unit> = Result.Ok(Unit)

    override fun makeMut(): IoResult<Unit> = Result.Ok(Unit)

    override fun advise(
        advice: Int,
        offset: Long,
        len: Long,
    ): IoResult<Unit> = Result.Ok(Unit)

    override fun lock(): IoResult<Unit> = Result.Ok(Unit)

    override fun unlock(): IoResult<Unit> = Result.Ok(Unit)

    override fun remap(
        newLen: Long,
        options: RemapOptions,
    ): IoResult<Unit> =
        Result.Err(MemmapError.new(ErrorKind.InvalidInput, "cannot remap unbacked empty Mmap"))

    override fun close() {
        // Inert zero-length placeholder requires no OS unmap.
    }
}

internal enum class MapAccessKind {
    ReadOnly,
    Exec,
    ReadWrite,
    Copy,
    CopyReadOnly,
}

internal object OsMmap {
    fun hostKind(): Int = unixHostKind()

    fun isUnix(): Boolean = hostKind() >= 2

    fun isWindows(): Boolean = hostKind() == 1

    fun isLinux(): Boolean = hostKind() == 3 || hostKind() == 4

    fun fileLen(desc: MmapRawDescriptor): IoResult<Long> {
        val hk = hostKind()
        if (hk == 0) {
            return stubFileLen(desc)
        }
        if (hk == 1) {
            val pathStr = desc.path
            if (pathStr != null && desc.raw == -1L) {
                val opened =
                    when (val res = windowsOpenPathHelper(pathStr, 1)) {
                        is Result.Ok -> res.value
                        is Result.Err -> return Result.Err(res.error)
                    }
                return try {
                    windowsFileLenHelper(opened)
                } finally {
                    windowsCloseHandleRaw(opened)
                }
            }
            return windowsFileLenHelper(MutPtr(desc.raw))
        }
        val pathStr = desc.path
        if (pathStr != null && desc.raw == -1L) {
            val fd =
                when (val res = unixOpenPathHelper(pathStr, 1, 438)) {
                    is Result.Ok -> res.value
                    is Result.Err -> return Result.Err(res.error)
                }
            return try {
                unixFileLenHelper(fd)
            } finally {
                unixCloseFdHelper(fd)
            }
        }
        return unixFileLenHelper(desc.raw.toInt())
    }

    fun mapFile(
        kind: MapAccessKind,
        len: Long,
        desc: MmapRawDescriptor,
        offset: Long,
        populate: Boolean,
    ): IoResult<PlatformMmapInner> {
        if (len < 0L || offset < 0L) {
            return Result.Err(
                MemmapError.new(
                    ErrorKind.InvalidData,
                    "memory map length or offset cannot be negative",
                ),
            )
        }
        val hk = hostKind()
        if (hk == 0) {
            return when (kind) {
                MapAccessKind.ReadOnly -> StubMmapInner.map(len, desc, offset, populate)
                MapAccessKind.Exec -> StubMmapInner.mapExec(len, desc, offset, populate)
                MapAccessKind.ReadWrite -> StubMmapInner.mapMut(len, desc, offset, populate)
                MapAccessKind.Copy -> StubMmapInner.mapCopy(len, desc, offset, populate)
                MapAccessKind.CopyReadOnly -> StubMmapInner.mapCopyReadOnly(len, desc, offset, populate)
            }.map { it as PlatformMmapInner }
        }
        if (hk == 1) {
            val openFlags =
                when (kind) {
                    MapAccessKind.ReadOnly, MapAccessKind.Copy, MapAccessKind.CopyReadOnly -> 1
                    MapAccessKind.Exec -> 1 or 16
                    MapAccessKind.ReadWrite -> 1 or 2
                }
            val pathStr = desc.path
            if (pathStr != null && desc.raw == -1L) {
                val handle =
                    when (val res = windowsOpenPathHelper(pathStr, openFlags)) {
                        is Result.Ok -> res.value
                        is Result.Err -> return Result.Err(res.error)
                    }
                return try {
                    dispatchWindowsMap(kind, len, handle, offset, populate)
                } finally {
                    windowsCloseHandleRaw(handle)
                }
            }
            return dispatchWindowsMap(kind, len, MutPtr(desc.raw), offset, populate)
        }
        val openFlags =
            when (kind) {
                MapAccessKind.ReadOnly, MapAccessKind.Exec, MapAccessKind.Copy, MapAccessKind.CopyReadOnly -> 1
                MapAccessKind.ReadWrite -> 1 or 2
            }
        val pathStr = desc.path
        if (pathStr != null && desc.raw == -1L) {
            val fd =
                when (val res = unixOpenPathHelper(pathStr, openFlags, 438)) {
                    is Result.Ok -> res.value
                    is Result.Err -> return Result.Err(res.error)
                }
            return try {
                dispatchUnixMap(kind, len, fd, offset, populate)
            } finally {
                unixCloseFdHelper(fd)
            }
        }
        return dispatchUnixMap(kind, len, desc.raw.toInt(), offset, populate)
    }

    fun mapAnon(
        len: Long,
        stack: Boolean,
        populate: Boolean,
        huge: UByte?,
    ): IoResult<PlatformMmapInner> {
        if (len < 0L) {
            return Result.Err(
                MemmapError.new(
                    ErrorKind.InvalidData,
                    "memory map length overflows isize",
                ),
            )
        }
        return when (hostKind()) {
            0 -> StubMmapInner.mapAnon(len, stack, populate, huge).map { it as PlatformMmapInner }
            1 -> WindowsMmapInner.mapAnon(len, stack, populate, huge).map { it as PlatformMmapInner }
            else -> UnixMmapInner.mapAnon(len, stack, populate, huge).map { it as PlatformMmapInner }
        }
    }

    private fun dispatchUnixMap(
        kind: MapAccessKind,
        len: Long,
        fd: Int,
        offset: Long,
        populate: Boolean,
    ): IoResult<PlatformMmapInner> =
        when (kind) {
            MapAccessKind.ReadOnly -> UnixMmapInner.map(len, fd, offset.toULong(), populate)
            MapAccessKind.Exec -> UnixMmapInner.mapExec(len, fd, offset.toULong(), populate)
            MapAccessKind.ReadWrite -> UnixMmapInner.mapMut(len, fd, offset.toULong(), populate)
            MapAccessKind.Copy -> UnixMmapInner.mapCopy(len, fd, offset.toULong(), populate)
            MapAccessKind.CopyReadOnly -> UnixMmapInner.mapCopyReadOnly(len, fd, offset.toULong(), populate)
        }.map { it as PlatformMmapInner }

    private fun dispatchWindowsMap(
        kind: MapAccessKind,
        len: Long,
        handle: MutPtr,
        offset: Long,
        populate: Boolean,
    ): IoResult<PlatformMmapInner> =
        when (kind) {
            MapAccessKind.ReadOnly -> WindowsMmapInner.map(len, handle, offset.toULong(), populate)
            MapAccessKind.Exec -> WindowsMmapInner.mapExec(len, handle, offset.toULong(), populate)
            MapAccessKind.ReadWrite -> WindowsMmapInner.mapMut(len, handle, offset.toULong(), populate)
            MapAccessKind.Copy -> WindowsMmapInner.mapCopy(len, handle, offset.toULong(), populate)
            MapAccessKind.CopyReadOnly -> WindowsMmapInner.mapCopyReadOnly(len, handle, offset.toULong(), populate)
        }.map { it as PlatformMmapInner }
}
