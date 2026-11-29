package io.github.kotlinmania.memmap2

import io.github.kotlinmania.io.files.Path

/**
 * Handle to a raw pointer-oriented memory mapped buffer.
 */
public class MmapRaw internal constructor(
    internal val inner: PlatformMmapInner,
) {
    /**
     * Returns the raw virtual memory address of the mapped file.
     */
    public fun asPtr(): Long = inner.ptr()

    /**
     * Returns the mutable virtual memory address of the mapped file.
     */
    public fun asMutPtr(): Long = inner.mutPtr()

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

    public fun isEmpty(): Boolean = inner.len() == 0L

    public operator fun get(index: Int): Byte = inner.get(index.toLong())

    public operator fun get(index: Long): Byte = inner.get(index)

    public fun readByte(offset: Long = 0L): Byte = inner.get(offset)

    public fun writeByte(
        offset: Long,
        value: Byte,
    ) {
        inner.set(offset, value)
    }

    public fun copyFromSlice(
        src: ByteArray,
        offset: Int = 0,
    ) {
        inner.copyFrom(src, offset.toLong(), 0, src.size)
    }

    public fun asByteArray(): ByteArray = inner.asByteArray()

    public fun slice(
        offset: Int,
        length: Int,
    ): ByteArray {
        val dest = ByteArray(length)
        inner.copyTo(dest, 0, offset.toLong(), (offset + length).toLong())
        return dest
    }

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
     * Unmaps the memory mapping immediately if still active.
     */
    public fun close() {
        inner.close()
    }

    override fun toString(): String = "MmapRaw(ptr=0x${asPtr().toULong().toString(16)}, len=${lenLong()})"

    public companion object {
        /**
         * Creates a writable raw memory map backed by [file].
         */
        public fun mapRaw(file: MmapAsRawDesc): MmapRawResult =
            MmapOptions.new().mapRaw(file)

        public fun mapRaw(path: Path): MmapRawResult =
            mapRaw(path.asRawDesc())

        public fun mapRawPath(path: String): MmapRawResult =
            mapRaw(path.asRawDesc())

        /**
         * Creates a read-only raw memory map backed by [file].
         */
        public fun mapRawReadOnly(file: MmapAsRawDesc): MmapRawResult =
            MmapOptions.new().mapRawReadOnly(file)

        public fun mapRawReadOnly(path: Path): MmapRawResult =
            mapRawReadOnly(path.asRawDesc())

        public fun mapRawReadOnlyPath(path: String): MmapRawResult =
            mapRawReadOnly(path.asRawDesc())

        /**
         * Converts an immutable [Mmap] into a [MmapRaw].
         */
        public fun from(mmap: Mmap): MmapRaw = MmapRaw(mmap.inner)

        /**
         * Converts a mutable [MmapMut] into a [MmapRaw].
         */
        public fun from(mmapMut: MmapMut): MmapRaw = MmapRaw(mmapMut.inner)
    }
}
