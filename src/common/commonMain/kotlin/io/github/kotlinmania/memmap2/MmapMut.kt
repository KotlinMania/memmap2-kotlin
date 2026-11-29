package io.github.kotlinmania.memmap2

import io.github.kotlinmania.io.files.Path

/**
 * Handle to a mutable memory mapped buffer.
 */
public class MmapMut internal constructor(
    internal val inner: PlatformMmapInner,
) {
    /**
     * Transitions the memory map to be immutable (read-only).
     */
    public fun makeReadOnly(): MmapResult =
        MmapResult.fromRust(inner.makeReadOnly().map { Mmap(inner) })

    /**
     * Transitions the memory map to be readable and executable.
     */
    public fun makeExec(): MmapResult =
        MmapResult.fromRust(inner.makeExec().map { Mmap(inner) })

    /**
     * Synchronously flushes outstanding memory map modifications to disk.
     */
    public fun flush(): MmapUnitResult =
        MmapUnitResult.fromRust(inner.flush(0L, inner.len()))

    /**
     * Initiates an asynchronous flush of outstanding memory map modifications to disk.
     */
    public fun flushAsync(): MmapUnitResult =
        MmapUnitResult.fromRust(inner.flushAsync(0L, inner.len()))

    /**
     * Synchronously flushes modifications in the given byte range to disk.
     */
    public fun flushRange(
        offset: Long,
        len: Long,
    ): MmapUnitResult =
        MmapUnitResult.fromRust(inner.flush(offset, len))

    public fun flushRange(
        offset: Int,
        len: Int,
    ): MmapUnitResult = flushRange(offset.toLong(), len.toLong())

    /**
     * Initiates an asynchronous flush of modifications in the given byte range to disk.
     */
    public fun flushAsyncRange(
        offset: Long,
        len: Long,
    ): MmapUnitResult =
        MmapUnitResult.fromRust(inner.flushAsync(offset, len))

    public fun flushAsyncRange(
        offset: Int,
        len: Int,
    ): MmapUnitResult = flushAsyncRange(offset.toLong(), len.toLong())

    /**
     * Advises the operating system how this memory map will be accessed.
     */
    public fun advise(advice: Advice): MmapUnitResult =
        MmapUnitResult.fromRust(inner.advise(advice.value, 0L, inner.len()))

    /**
     * Advises the operating system how this memory map will be accessed using unchecked flags.
     */
    public fun uncheckedAdvise(advice: UncheckedAdvice): MmapUnitResult =
        MmapUnitResult.fromRust(inner.advise(advice.value, 0L, inner.len()))

    /**
     * Advises the operating system how the given byte range of this memory map will be accessed.
     */
    public fun adviseRange(
        advice: Advice,
        offset: Long,
        len: Long,
    ): MmapUnitResult =
        MmapUnitResult.fromRust(inner.advise(advice.value, offset, len))

    public fun adviseRange(
        advice: Advice,
        offset: Int,
        len: Int,
    ): MmapUnitResult = adviseRange(advice, offset.toLong(), len.toLong())

    /**
     * Advises the operating system how the given byte range will be accessed using unchecked flags.
     */
    public fun uncheckedAdviseRange(
        advice: UncheckedAdvice,
        offset: Long,
        len: Long,
    ): MmapUnitResult =
        MmapUnitResult.fromRust(inner.advise(advice.value, offset, len))

    public fun uncheckedAdviseRange(
        advice: UncheckedAdvice,
        offset: Int,
        len: Int,
    ): MmapUnitResult = uncheckedAdviseRange(advice, offset.toLong(), len.toLong())

    /**
     * Locks the whole memory map into physical RAM on Unix platforms.
     */
    public fun lock(): MmapUnitResult =
        MmapUnitResult.fromRust(inner.lock())

    /**
     * Unlocks the whole memory map on Unix platforms.
     */
    public fun unlock(): MmapUnitResult =
        MmapUnitResult.fromRust(inner.unlock())

    /**
     * Adjusts the size of the memory mapping on Linux platforms.
     */
    public fun remap(
        newLen: Long,
        options: RemapOptions,
    ): MmapUnitResult =
        MmapUnitResult.fromRust(inner.remap(newLen, options))

    public fun remap(
        newLen: Int,
        options: RemapOptions,
    ): MmapUnitResult = remap(newLen.toLong(), options)

    /**
     * Returns the length in bytes of the memory map as an [Int].
     */
    public fun len(): Int = inner.len().toInt()

    /**
     * Returns the 64-bit length in bytes of the memory map.
     */
    public fun lenLong(): Long = inner.len()

    public val size: Int
        get() = len()

    /**
     * Returns true when the memory map length is zero.
     */
    public fun isEmpty(): Boolean = inner.len() == 0L

    /**
     * Returns the raw virtual memory address of the mapped buffer.
     */
    public fun asPtr(): Long = inner.ptr()

    /**
     * Returns the mutable virtual memory address of the mapped buffer.
     */
    public fun asMutPtr(): Long = inner.mutPtr()

    /**
     * Reads a single byte at [index].
     */
    public operator fun get(index: Int): Byte = inner.get(index.toLong())

    public operator fun get(index: Long): Byte = inner.get(index)

    /**
     * Writes [value] into the mapped buffer at [index].
     */
    public operator fun set(
        index: Int,
        value: Byte,
    ) {
        inner.set(index.toLong(), value)
    }

    public operator fun set(
        index: Long,
        value: Byte,
    ) {
        inner.set(index, value)
    }

    /**
     * Copies the mapped bytes into a newly allocated [ByteArray].
     */
    public fun asByteArray(): ByteArray = inner.asByteArray()

    public fun deref(): ByteArray = asByteArray()

    public fun derefMut(): ByteArray = asByteArray()

    public fun asRef(): ByteArray = asByteArray()

    public fun asMut(): ByteArray = asByteArray()

    /**
     * Copies all bytes from [src] into this mapped buffer starting at [offset].
     */
    public fun copyFromSlice(
        src: ByteArray,
        offset: Int = 0,
    ) {
        inner.copyFrom(src, offset.toLong(), 0, src.size)
    }

    /**
     * Copies [len] bytes from [src] (starting at [srcOffset]) into this mapped buffer at [offset].
     */
    public fun copyFrom(
        src: ByteArray,
        offset: Long = 0L,
        srcOffset: Int = 0,
        len: Int = src.size,
    ) {
        inner.copyFrom(src, offset, srcOffset, len)
    }

    /**
     * Copies a range of mapped bytes into [destination].
     */
    public fun copyTo(
        destination: ByteArray,
        destinationOffset: Int = 0,
        startIndex: Int = 0,
        endIndex: Int = size,
    ) {
        inner.copyTo(destination, destinationOffset, startIndex.toLong(), endIndex.toLong())
    }

    /**
     * Returns a copy of [length] bytes starting at [offset].
     */
    public fun slice(
        offset: Int,
        length: Int,
    ): ByteArray {
        val dest = ByteArray(length)
        copyTo(dest, 0, offset, offset + length)
        return dest
    }

    /**
     * Unmaps the memory mapping immediately if still active.
     */
    public fun close() {
        inner.close()
    }

    override fun toString(): String = "MmapMut(ptr=0x${asPtr().toULong().toString(16)}, len=${lenLong()})"

    public companion object {
        /**
         * Creates a writable memory map backed by [file].
         */
        public fun mapMut(file: MmapAsRawDesc): MmapMutResult =
            MmapOptions.new().mapMut(file)

        public fun mapMut(path: Path): MmapMutResult =
            mapMut(path.asRawDesc())

        public fun mapMutPath(path: String): MmapMutResult =
            mapMut(path.asRawDesc())

        /**
         * Creates an anonymous memory map of [len] bytes.
         */
        public fun mapAnon(len: Long): MmapMutResult =
            MmapOptions.new().len(len).mapAnon()

        public fun mapAnon(len: Int): MmapMutResult =
            mapAnon(len.toLong())

        /**
         * Creates a copy-on-write memory map backed by [file].
         */
        public fun mapCopy(file: MmapAsRawDesc): MmapMutResult =
            MmapOptions.new().mapCopy(file)

        public fun mapCopy(path: Path): MmapMutResult =
            mapCopy(path.asRawDesc())

        public fun mapCopyPath(path: String): MmapMutResult =
            mapCopy(path.asRawDesc())
    }
}
