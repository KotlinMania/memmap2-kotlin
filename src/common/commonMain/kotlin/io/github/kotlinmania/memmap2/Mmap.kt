package io.github.kotlinmania.memmap2

import io.github.kotlinmania.io.files.Path

/**
 * Underlying target byte slice representation for dereferencing operations.
 */
public typealias Target = ByteArray

/**
 * Handle to an immutable memory mapped buffer.
 */
public class Mmap internal constructor(
    internal val inner: PlatformMmapInner,
) {
    /**
     * Creates an empty unbacked immutable memory map placeholder.
     */
    public constructor() : this(EmptyMmapInner)

    /**
     * Transitions the memory map to be writable.
     */
    public fun makeMut(): MmapMutResult =
        MmapMutResult.fromRust(inner.makeMut().map { MmapMut(inner) })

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
     * Reads a single byte at [index].
     */
    public operator fun get(index: Int): Byte = inner.get(index.toLong())

    public operator fun get(index: Long): Byte = inner.get(index)

    /**
     * Copies the mapped bytes into a newly allocated [ByteArray].
     */
    public fun asByteArray(): ByteArray = inner.asByteArray()

    public fun deref(): ByteArray = asByteArray()

    public fun asRef(): ByteArray = asByteArray()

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

    override fun toString(): String = "Mmap(ptr=0x${asPtr().toULong().toString(16)}, len=${lenLong()})"

    public companion object {
        /**
         * Creates a read-only memory map backed by [file].
         */
        public fun map(file: MmapAsRawDesc): MmapResult =
            MmapOptions.new().map(file)

        public fun map(path: Path): MmapResult =
            map(path.asRawDesc())

        public fun mapPath(path: String): MmapResult =
            map(path.asRawDesc())
    }
}
