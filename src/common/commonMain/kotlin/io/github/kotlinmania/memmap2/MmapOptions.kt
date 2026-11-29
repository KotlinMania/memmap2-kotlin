package io.github.kotlinmania.memmap2

import io.github.kotlinmania.io.files.Path
import io.github.kotlinmania.rustlang.core.result.Result

/**
 * Builder providing advanced options and flags for configuring memory map creation.
 */
public class MmapOptions(
    private var offsetValue: Long = 0L,
    private var lenValue: Long? = null,
    private var hugeValue: Int? = null,
    private var stackValue: Boolean = false,
    private var populateValue: Boolean = false,
) {
    /**
     * Configures the memory map to start at byte [offset] from the beginning of the file.
     */
    public fun offset(offset: Long): MmapOptions {
        offsetValue = offset
        return this
    }

    public fun offset(offset: Int): MmapOptions = offset(offset.toLong())

    /**
     * Configures the created memory mapped buffer to be [len] bytes long.
     */
    public fun len(len: Long): MmapOptions {
        lenValue = len
        return this
    }

    public fun len(len: Int): MmapOptions = len(len.toLong())

    /**
     * Configures the anonymous memory map to be suitable for a process or thread stack.
     */
    public fun stack(): MmapOptions {
        stackValue = true
        return this
    }

    /**
     * Configures the anonymous memory map to be allocated using huge pages.
     */
    public fun huge(pageBits: Int? = null): MmapOptions {
        hugeValue = (pageBits ?: 0) and 0xff
        return this
    }

    public fun hugePageBits(pageBits: UByte): MmapOptions = huge(pageBits.toInt())

    /**
     * Populate (prefault) page tables for a mapping.
     */
    public fun populate(): MmapOptions {
        populateValue = true
        return this
    }

    public fun clone(): MmapOptions =
        MmapOptions(
            offsetValue = offsetValue,
            lenValue = lenValue,
            hugeValue = hugeValue,
            stackValue = stackValue,
            populateValue = populateValue,
        )

    /**
     * Returns the configured length, or computes the remaining length of [file] from the configured offset.
     */
    public fun getLen(file: MmapAsRawDesc): MmapLenResult = MmapLenResult.fromRust(resolveLen(file.asRawDesc()))

    public fun getLen(path: Path): MmapLenResult = getLen(path.asRawDesc())

    public fun getLenPath(path: String): MmapLenResult = getLen(path.asRawDesc())

    internal fun resolveLen(desc: MmapRawDescriptor): IoResult<Long> {
        if (offsetValue < 0L) {
            return Result.Err(
                MemmapError.new(
                    ErrorKind.InvalidData,
                    "memory map offset cannot be negative",
                ),
            )
        }
        val configured = lenValue
        if (configured != null) {
            if (configured < 0L) {
                return Result.Err(
                    MemmapError.new(
                        ErrorKind.InvalidData,
                        "memory map length overflows isize",
                    ),
                )
            }
            return Result.Ok(configured)
        }
        val totalLen =
            when (val res = OsMmap.fileLen(desc)) {
                is Result.Ok -> res.value
                is Result.Err -> return Result.Err(res.error)
            }
        if (totalLen < offsetValue) {
            return Result.Err(
                MemmapError.new(
                    ErrorKind.InvalidData,
                    "memory map offset is larger than length",
                ),
            )
        }
        return Result.Ok(totalLen - offsetValue)
    }

    /**
     * Creates a read-only memory map backed by [file].
     */
    public fun map(file: MmapAsRawDesc): MmapResult =
        MmapResult.fromRust(mapWithAccess(MapAccessKind.ReadOnly, file.asRawDesc()).map { Mmap(it) })

    public fun map(path: Path): MmapResult = map(path.asRawDesc())

    public fun mapPath(path: String): MmapResult = map(path.asRawDesc())

    /**
     * Creates a readable and executable memory map backed by [file].
     */
    public fun mapExec(file: MmapAsRawDesc): MmapResult =
        MmapResult.fromRust(mapWithAccess(MapAccessKind.Exec, file.asRawDesc()).map { Mmap(it) })

    public fun mapExec(path: Path): MmapResult = mapExec(path.asRawDesc())

    public fun mapExecPath(path: String): MmapResult = mapExec(path.asRawDesc())

    /**
     * Creates a writable memory map backed by [file].
     */
    public fun mapMut(file: MmapAsRawDesc): MmapMutResult =
        MmapMutResult.fromRust(mapWithAccess(MapAccessKind.ReadWrite, file.asRawDesc()).map { MmapMut(it) })

    public fun mapMut(path: Path): MmapMutResult = mapMut(path.asRawDesc())

    public fun mapMutPath(path: String): MmapMutResult = mapMut(path.asRawDesc())

    /**
     * Creates a copy-on-write memory map backed by [file].
     */
    public fun mapCopy(file: MmapAsRawDesc): MmapMutResult =
        MmapMutResult.fromRust(mapWithAccess(MapAccessKind.Copy, file.asRawDesc()).map { MmapMut(it) })

    public fun mapCopy(path: Path): MmapMutResult = mapCopy(path.asRawDesc())

    public fun mapCopyPath(path: String): MmapMutResult = mapCopy(path.asRawDesc())

    /**
     * Creates a copy-on-write read-only memory map backed by [file].
     */
    public fun mapCopyReadOnly(file: MmapAsRawDesc): MmapResult =
        MmapResult.fromRust(mapWithAccess(MapAccessKind.CopyReadOnly, file.asRawDesc()).map { Mmap(it) })

    public fun mapCopyReadOnly(path: Path): MmapResult = mapCopyReadOnly(path.asRawDesc())

    public fun mapCopyReadOnlyPath(path: String): MmapResult = mapCopyReadOnly(path.asRawDesc())

    /**
     * Creates an anonymous memory map.
     */
    public fun mapAnon(): MmapMutResult {
        val length = lenValue ?: 0L
        val hugeBits = hugeValue?.toUByte()
        return MmapMutResult.fromRust(
            OsMmap.mapAnon(length, stackValue, populateValue, hugeBits).map { MmapMut(it) },
        )
    }

    /**
     * Creates a raw writable memory map backed by [file].
     */
    public fun mapRaw(file: MmapAsRawDesc): MmapRawResult =
        MmapRawResult.fromRust(mapWithAccess(MapAccessKind.ReadWrite, file.asRawDesc()).map { MmapRaw(it) })

    public fun mapRaw(path: Path): MmapRawResult = mapRaw(path.asRawDesc())

    public fun mapRawPath(path: String): MmapRawResult = mapRaw(path.asRawDesc())

    /**
     * Creates a raw read-only memory map backed by [file].
     */
    public fun mapRawReadOnly(file: MmapAsRawDesc): MmapRawResult =
        MmapRawResult.fromRust(mapWithAccess(MapAccessKind.ReadOnly, file.asRawDesc()).map { MmapRaw(it) })

    public fun mapRawReadOnly(path: Path): MmapRawResult = mapRawReadOnly(path.asRawDesc())

    public fun mapRawReadOnlyPath(path: String): MmapRawResult = mapRawReadOnly(path.asRawDesc())

    private fun mapWithAccess(
        kind: MapAccessKind,
        desc: MmapRawDescriptor,
    ): IoResult<PlatformMmapInner> {
        val resolvedLen =
            when (val lenRes = resolveLen(desc)) {
                is Result.Ok -> lenRes.value
                is Result.Err -> return Result.Err(lenRes.error)
            }
        return OsMmap.mapFile(
            kind = kind,
            len = resolvedLen,
            desc = desc,
            offset = offsetValue,
            populate = populateValue,
        )
    }

    override fun toString(): String =
        "MmapOptions(offset=$offsetValue, len=$lenValue, huge=$hugeValue, stack=$stackValue, populate=$populateValue)"

    public companion object {
        /**
         * Creates a new set of options for configuring and creating a memory map.
         */
        public fun new(): MmapOptions = MmapOptions()
    }
}
