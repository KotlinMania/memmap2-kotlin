// port-lint: source unix.rs
@file:OptIn(ExperimentalUnsignedTypes::class, kotlin.concurrent.atomics.ExperimentalAtomicApi::class)

package io.github.kotlinmania.memmap2.unix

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
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import kotlin.concurrent.atomics.AtomicLong
import kotlin.math.max

internal expect fun unixHostKind(): Int

internal expect fun unixLastErrno(): Int

internal expect fun unixPageSize(): Long

internal expect fun unixMmap(
    addr: MutPtr,
    len: ULong,
    prot: Int,
    flags: Int,
    fd: Int,
    offset: Long,
): MutPtr

internal expect fun unixMunmap(
    addr: MutPtr,
    len: ULong,
): Int

internal expect fun unixMsync(
    addr: MutPtr,
    len: ULong,
    flags: Int,
): Int

internal expect fun unixMprotect(
    addr: MutPtr,
    len: ULong,
    prot: Int,
): Int

internal expect fun unixMadvise(
    addr: MutPtr,
    len: ULong,
    advice: Int,
): Int

internal expect fun unixMremap(
    oldAddr: MutPtr,
    oldSize: ULong,
    newSize: ULong,
    flags: Int,
): MutPtr

internal expect fun unixMlock(
    addr: ConstPtr,
    len: ULong,
): Int

internal expect fun unixMunlock(
    addr: ConstPtr,
    len: ULong,
): Int

internal expect fun unixFileLen(fd: Int): Long

internal expect fun unixOpenPath(
    path: ConstPtr,
    openFlags: Int,
    mode: Int,
): Int

internal expect fun unixCloseFd(fd: Int): Int

internal expect fun unixSetFileLen(
    fd: Int,
    len: ULong,
): Int

internal const val PROT_NONE: Int = 0x00
internal const val PROT_READ: Int = 0x01
internal const val PROT_WRITE: Int = 0x02
internal const val PROT_EXEC: Int = 0x04

internal const val MAP_SHARED: Int = 0x01
internal const val MAP_PRIVATE: Int = 0x02

internal const val MS_ASYNC: Int = 0x01

internal val MAP_ANON: Int
    get() = if (unixHostKind() == 2) 0x1000 else 0x20

internal val MS_SYNC: Int
    get() = if (unixHostKind() == 2) 0x0010 else 0x04

internal val MAP_STACK: Int
    get() = if (unixHostKind() == 3 || unixHostKind() == 4) 0x20000 else 0

internal val MAP_POPULATE: Int
    get() = if (unixHostKind() == 3 || unixHostKind() == 4) 0x8000 else 0

internal val MAP_HUGETLB: Int
    get() = if (unixHostKind() == 3 || unixHostKind() == 4) 0x40000 else 0

internal val MAP_HUGE_MASK: Int
    get() = if (unixHostKind() == 3) 0x3f else 0

internal val MAP_HUGE_SHIFT: Int
    get() = if (unixHostKind() == 3 || unixHostKind() == 4) 26 else 0

internal val MAP_FAILED: MutPtr = MutPtr(-1L)

internal class AdjustedMmapParams(
    val mapLen: Long,
    val mapOffset: Long,
)

internal class MmapParams(
    val ptr: MutPtr,
    val mapLen: Long,
    val offset: Long,
)

internal class UnixMappingState(
    var ptr: MutPtr,
    var len: Long,
    var unmapped: Boolean = false,
) {
    fun asMmapParams(): MmapParams {
        val ps = pageSize().toULong()
        val offset = (ptr.rawAddress.toULong() % ps).toLong()
        val totalLen = len + offset
        return if (totalLen == 0L) {
            MmapParams(ptr = ptr, mapLen = 1L, offset = 0L)
        } else {
            MmapParams(
                ptr = MutPtr(ptr.rawAddress - offset),
                mapLen = totalLen,
                offset = offset,
            )
        }
    }

    fun unmapIfNeeded() {
        if (unmapped) return
        unmapped = true
        val params = asMmapParams()
        unixMunmap(params.ptr, params.mapLen.toULong())
    }
}

private val PAGE_SIZE: AtomicLong = AtomicLong(0L)

internal fun pageSize(): Long {
    val cached = PAGE_SIZE.load()
    if (cached != 0L) {
        return cached
    }
    val detected = unixPageSize().coerceAtLeast(1L)
    PAGE_SIZE.store(detected)
    return detected
}

internal fun fileLen(file: Int): IoResult<Long> {
    val size = unixFileLen(file)
    return if (size < 0L) {
        Result.Err(MemmapError.lastOsError())
    } else {
        Result.Ok(size)
    }
}

internal fun openPath(
    path: String,
    openFlags: Int,
    mode: Int = 438,
): IoResult<Int> {
    val utf8 = path.encodeToByteArray()
    val allocSize = (utf8.size + 1).toLong()
    val buf = kmAllocZeroed(allocSize, 1L)
    try {
        for (i in utf8.indices) {
            kmStoreU8(buf + i.toLong(), utf8[i].toUByte())
        }
        kmStoreU8(buf + utf8.size.toLong(), 0u)
        val fd = unixOpenPath(ConstPtr(buf), openFlags, mode)
        return if (fd < 0) {
            Result.Err(MemmapError.lastOsError())
        } else {
            Result.Ok(fd)
        }
    } finally {
        kmDealloc(buf, allocSize, 1L)
    }
}

internal fun closeFd(fd: Int): IoResult<Unit> =
    if (unixCloseFd(fd) == 0) {
        Result.Ok(Unit)
    } else {
        Result.Err(MemmapError.lastOsError())
    }

internal fun setFileLen(
    fd: Int,
    len: Long,
): IoResult<Unit> {
    if (len < 0L) {
        return Result.Err(MemmapError.new(ErrorKind.InvalidInput, "file length cannot be negative"))
    }
    return if (unixSetFileLen(fd, len.toULong()) == 0) {
        Result.Ok(Unit)
    } else {
        Result.Err(MemmapError.lastOsError())
    }
}

/**
 * Thin POSIX wrapper around virtual memory system calls.
 */
internal class MmapInner private constructor(
    private val state: UnixMappingState,
) : PlatformMmapInner {
    private val cleaner: KmResourceCleaner =
        kmRegisterResourceCleaner(this) {
            state.unmapIfNeeded()
        }

    internal fun asMmapParams(): MmapParams = state.asMmapParams()

    override fun flush(
        offset: Long,
        len: Long,
    ): IoResult<Unit> {
        val ps = pageSize().toULong()
        val addrWithOffset = state.ptr.rawAddress + offset
        val alignment = (addrWithOffset.toULong() % ps).toLong()
        val alignedAddr = MutPtr(addrWithOffset - alignment)
        val alignedLen = (len + alignment).toULong()
        val result = unixMsync(alignedAddr, alignedLen, MS_SYNC)
        return if (result == 0) {
            Result.Ok(Unit)
        } else {
            Result.Err(MemmapError.lastOsError())
        }
    }

    override fun flushAsync(
        offset: Long,
        len: Long,
    ): IoResult<Unit> {
        val ps = pageSize().toULong()
        val addrWithOffset = state.ptr.rawAddress + offset
        val alignment = (addrWithOffset.toULong() % ps).toLong()
        val alignedAddr = MutPtr(addrWithOffset - alignment)
        val alignedLen = (len + alignment).toULong()
        val result = unixMsync(alignedAddr, alignedLen, MS_ASYNC)
        return if (result == 0) {
            Result.Ok(Unit)
        } else {
            Result.Err(MemmapError.lastOsError())
        }
    }

    internal fun mprotect(prot: Int): IoResult<Unit> {
        val ps = pageSize().toULong()
        val alignment = (state.ptr.rawAddress.toULong() % ps).toLong()
        val alignedPtr = MutPtr(state.ptr.rawAddress - alignment)
        val alignedLen = max(state.len + alignment, 1L).toULong()
        return if (unixMprotect(alignedPtr, alignedLen, prot) == 0) {
            Result.Ok(Unit)
        } else {
            Result.Err(MemmapError.lastOsError())
        }
    }

    override fun makeReadOnly(): IoResult<Unit> = mprotect(PROT_READ)

    override fun makeExec(): IoResult<Unit> = mprotect(PROT_READ or PROT_EXEC)

    override fun makeMut(): IoResult<Unit> = mprotect(PROT_READ or PROT_WRITE)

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

    override fun advise(
        advice: Int,
        offset: Long,
        len: Long,
    ): IoResult<Unit> {
        val ps = pageSize().toULong()
        val addrWithOffset = state.ptr.rawAddress + offset
        val alignment = (addrWithOffset.toULong() % ps).toLong()
        val alignedAddr = MutPtr(addrWithOffset - alignment)
        val alignedLen = (len + alignment).toULong()
        return if (unixMadvise(alignedAddr, alignedLen, advice) != 0) {
            Result.Err(MemmapError.lastOsError())
        } else {
            Result.Ok(Unit)
        }
    }

    override fun remap(
        newLen: Long,
        options: RemapOptions,
    ): IoResult<Unit> {
        val currentParams = asMmapParams()
        val adjusted =
            when (val res = adjustMmapParams(newLen, currentParams.offset)) {
                is Result.Ok -> res.value
                is Result.Err -> return Result.Err(res.error)
            }
        val newPtr =
            unixMremap(
                currentParams.ptr,
                currentParams.mapLen.toULong(),
                adjusted.mapLen.toULong(),
                options.intoFlags(),
            )
        return if (newPtr.rawAddress == MAP_FAILED.rawAddress) {
            Result.Err(MemmapError.lastOsError())
        } else {
            state.ptr = MutPtr(newPtr.rawAddress + adjusted.mapOffset)
            state.len = newLen
            Result.Ok(Unit)
        }
    }

    override fun lock(): IoResult<Unit> =
        if (unixMlock(ConstPtr(state.ptr.rawAddress), state.len.toULong()) != 0) {
            Result.Err(MemmapError.lastOsError())
        } else {
            Result.Ok(Unit)
        }

    override fun unlock(): IoResult<Unit> =
        if (unixMunlock(ConstPtr(state.ptr.rawAddress), state.len.toULong()) != 0) {
            Result.Err(MemmapError.lastOsError())
        } else {
            Result.Ok(Unit)
        }

    internal fun drop() {
        cleaner.cleanNow()
    }

    override fun close() {
        drop()
    }

    internal companion object {
        internal fun new(
            len: Long,
            prot: Int,
            flags: Int,
            file: Int,
            offset: ULong,
        ): IoResult<MmapInner> {
            val ps = pageSize().toULong()
            val alignment = offset % ps
            val alignedOffset = offset - alignment
            val adjusted =
                when (val res = adjustMmapParams(len, alignment.toLong())) {
                    is Result.Ok -> res.value
                    is Result.Err -> return Result.Err(res.error)
                }
            val mapped =
                unixMmap(
                    MutPtr(0L),
                    adjusted.mapLen.toULong(),
                    prot,
                    flags,
                    file,
                    alignedOffset.toLong(),
                )
            return if (mapped.rawAddress == MAP_FAILED.rawAddress) {
                Result.Err(MemmapError.lastOsError())
            } else {
                Result.Ok(fromRawParts(mapped, len, adjusted.mapOffset))
            }
        }

        internal fun adjustMmapParams(
            len: Long,
            alignment: Long,
        ): IoResult<AdjustedMmapParams> {
            if (len < 0L || alignment < 0L || Long.MAX_VALUE - alignment < len) {
                return Result.Err(
                    MemmapError.new(
                        ErrorKind.InvalidData,
                        "memory map length overflows isize",
                    ),
                )
            }
            val mapLen = max(len + alignment, 1L)
            return Result.Ok(AdjustedMmapParams(mapLen = mapLen, mapOffset = alignment))
        }

        internal fun fromRawParts(
            ptr: MutPtr,
            len: Long,
            offset: Long,
        ): MmapInner =
            MmapInner(
                UnixMappingState(
                    ptr = MutPtr(ptr.rawAddress + offset),
                    len = len,
                ),
            )

        internal fun map(
            len: Long,
            file: Int,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val populateFlags = if (populate) MAP_POPULATE else 0
            return new(
                len = len,
                prot = PROT_READ,
                flags = MAP_SHARED or populateFlags,
                file = file,
                offset = offset,
            )
        }

        internal fun mapExec(
            len: Long,
            file: Int,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val populateFlags = if (populate) MAP_POPULATE else 0
            return new(
                len = len,
                prot = PROT_READ or PROT_EXEC,
                flags = MAP_SHARED or populateFlags,
                file = file,
                offset = offset,
            )
        }

        internal fun mapMut(
            len: Long,
            file: Int,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val populateFlags = if (populate) MAP_POPULATE else 0
            return new(
                len = len,
                prot = PROT_READ or PROT_WRITE,
                flags = MAP_SHARED or populateFlags,
                file = file,
                offset = offset,
            )
        }

        internal fun mapCopy(
            len: Long,
            file: Int,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val populateFlags = if (populate) MAP_POPULATE else 0
            return new(
                len = len,
                prot = PROT_READ or PROT_WRITE,
                flags = MAP_PRIVATE or populateFlags,
                file = file,
                offset = offset,
            )
        }

        internal fun mapCopyReadOnly(
            len: Long,
            file: Int,
            offset: ULong,
            populate: Boolean,
        ): IoResult<MmapInner> {
            val populateFlags = if (populate) MAP_POPULATE else 0
            return new(
                len = len,
                prot = PROT_READ,
                flags = MAP_PRIVATE or populateFlags,
                file = file,
                offset = offset,
            )
        }

        internal fun mapAnon(
            len: Long,
            stack: Boolean,
            populate: Boolean,
            huge: UByte?,
        ): IoResult<MmapInner> {
            val stackFlags = if (stack) MAP_STACK else 0
            val populateFlags = if (populate) MAP_POPULATE else 0
            val hugetlbFlags = if (huge != null) MAP_HUGETLB else 0
            val offset =
                if (huge != null) {
                    (huge.toULong() and MAP_HUGE_MASK.toULong()) shl MAP_HUGE_SHIFT
                } else {
                    0uL
                }
            return new(
                len = len,
                prot = PROT_READ or PROT_WRITE,
                flags = MAP_PRIVATE or MAP_ANON or stackFlags or populateFlags or hugetlbFlags,
                file = -1,
                offset = offset,
            )
        }
    }
}
