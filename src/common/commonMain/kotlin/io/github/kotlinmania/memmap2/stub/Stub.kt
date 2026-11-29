// port-lint: source stub.rs
package io.github.kotlinmania.memmap2.stub

import io.github.kotlinmania.memmap2.ErrorKind
import io.github.kotlinmania.memmap2.IoResult
import io.github.kotlinmania.memmap2.MemmapError
import io.github.kotlinmania.memmap2.MemmapException
import io.github.kotlinmania.memmap2.PlatformMmapInner
import io.github.kotlinmania.memmap2.RemapOptions
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Uninhabited marker type representing an unreachable state on unsupported platforms.
 */
internal sealed class Never private constructor()

/**
 * Platform implementation for targets without Unix or Windows virtual memory syscalls.
 */
internal class MmapInner private constructor(
    private val never: Never,
) : PlatformMmapInner {
    override fun flush(
        offset: Long,
        len: Long,
    ): IoResult<Unit> = unreachable(never)

    override fun flushAsync(
        offset: Long,
        len: Long,
    ): IoResult<Unit> = unreachable(never)

    override fun makeReadOnly(): IoResult<Unit> = unreachable(never)

    override fun makeExec(): IoResult<Unit> = unreachable(never)

    override fun makeMut(): IoResult<Unit> = unreachable(never)

    override fun advise(
        advice: Int,
        offset: Long,
        len: Long,
    ): IoResult<Unit> = unreachable(never)

    override fun lock(): IoResult<Unit> = unreachable(never)

    override fun unlock(): IoResult<Unit> = unreachable(never)

    override fun remap(
        newLen: Long,
        options: RemapOptions,
    ): IoResult<Unit> = unreachable(never)

    override fun ptr(): Long = ptrConst().rawAddress

    override fun mutPtr(): Long = mutPtrRaw().rawAddress

    override fun len(): Long = lenUsize()

    override fun get(index: Long): Byte = unreachable(never)

    override fun set(
        index: Long,
        value: Byte,
    ): Unit = unreachable(never)

    override fun asByteArray(): ByteArray = unreachable(never)

    override fun copyFrom(
        src: ByteArray,
        offset: Long,
        srcOffset: Int,
        len: Int,
    ): Unit = unreachable(never)

    override fun copyTo(
        dest: ByteArray,
        destOffset: Int,
        startIndex: Long,
        endIndex: Long,
    ): Unit = unreachable(never)

    override fun close(): Unit = unreachable(never)

    internal fun ptrConst(): ConstPtr = unreachable(never)

    internal fun mutPtrRaw(): MutPtr = unreachable(never)

    internal fun lenUsize(): Long = unreachable(never)

    private fun <T> unreachable(marker: Never): T =
        throw MemmapException("unreachable state: $marker")

    internal companion object {
        internal fun new(): IoResult<MmapInner> =
            Result.Err(
                MemmapError.new(
                    ErrorKind.Other,
                    "platform not supported",
                ),
            )

        internal fun map(
            len: Long,
            file: Any?,
            offset: Long,
            populate: Boolean,
        ): IoResult<MmapInner> = new()

        internal fun mapExec(
            len: Long,
            file: Any?,
            offset: Long,
            populate: Boolean,
        ): IoResult<MmapInner> = new()

        internal fun mapMut(
            len: Long,
            file: Any?,
            offset: Long,
            populate: Boolean,
        ): IoResult<MmapInner> = new()

        internal fun mapCopy(
            len: Long,
            file: Any?,
            offset: Long,
            populate: Boolean,
        ): IoResult<MmapInner> = new()

        internal fun mapCopyReadOnly(
            len: Long,
            file: Any?,
            offset: Long,
            populate: Boolean,
        ): IoResult<MmapInner> = new()

        internal fun mapAnon(
            len: Long,
            stack: Boolean,
            populate: Boolean,
            huge: UByte?,
        ): IoResult<MmapInner> = new()
    }
}

internal fun fileLen(file: Any?): IoResult<Long> =
    Result.Err(
        MemmapError.new(
            ErrorKind.Other,
            "platform not supported",
        ),
    )
