package io.github.kotlinmania.memmap2

import io.github.kotlinmania.io.files.Path
import io.github.kotlinmania.memmap2.unix.unixHostKind
import io.github.kotlinmania.rustlang.core.intrinsics.KmResourceCleaner
import io.github.kotlinmania.rustlang.core.intrinsics.kmRegisterResourceCleaner
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import io.github.kotlinmania.rustlang.core.result.Result
import io.github.kotlinmania.memmap2.unix.closeFd as unixCloseFdHelper
import io.github.kotlinmania.memmap2.unix.fileLen as unixFileLenHelper
import io.github.kotlinmania.memmap2.unix.openPath as unixOpenPathHelper
import io.github.kotlinmania.memmap2.unix.setFileLen as unixSetFileLenHelper
import io.github.kotlinmania.memmap2.windows.closeHandle as windowsCloseHandleRaw
import io.github.kotlinmania.memmap2.windows.fileLen as windowsFileLenHelper
import io.github.kotlinmania.memmap2.windows.openPath as windowsOpenPathHelper
import io.github.kotlinmania.memmap2.windows.setFileLen as windowsSetFileLenHelper

/**
 * A raw platform descriptor for creating memory maps from OS file descriptors, handles, or paths.
 */
public class MmapRawDescriptor(
    public val raw: Long = -1L,
    public val path: String? = null,
) : MmapAsRawDesc {
    public constructor(fd: Int) : this(fd.toLong(), null)

    public constructor(path: String) : this(-1L, path)

    override fun asRawDesc(): MmapRawDescriptor = this

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MmapRawDescriptor) return false
        return raw == other.raw && path == other.path
    }

    override fun hashCode(): Int = 31 * raw.hashCode() + (path?.hashCode() ?: 0)

    override fun toString(): String =
        if (path != null) "MmapRawDescriptor(path=$path)" else "MmapRawDescriptor(raw=$raw)"
}

/**
 * Interface for types that can be borrowed as a [MmapRawDescriptor].
 */
public interface MmapAsRawDesc {
    public fun asRawDesc(): MmapRawDescriptor
}

internal class MemmapFileState(
    val hostKind: Int,
    val raw: Long,
    var closed: Boolean = false,
) {
    fun closeIfNeeded() {
        if (closed) return
        closed = true
        if (hostKind == 1) {
            windowsCloseHandleRaw(MutPtr(raw))
        } else if (hostKind >= 2) {
            unixCloseFdHelper(raw.toInt())
        }
    }
}

/**
 * Operating-system file handle supporting [MmapAsRawDesc] and sparse truncation via [setLen].
 */
public class MemmapFile internal constructor(
    private val state: MemmapFileState,
) : MmapAsRawDesc {
    private val cleaner: KmResourceCleaner =
        kmRegisterResourceCleaner(this) {
            state.closeIfNeeded()
        }

    public fun rawDescriptorValue(): Long = state.raw

    public fun rawFd(): Int = state.raw.toInt()

    public fun rawHandle(): Long = state.raw

    override fun asRawDesc(): MmapRawDescriptor = MmapRawDescriptor(raw = state.raw, path = null)

    public fun fileLen(): MmapLenResult {
        if (state.closed) {
            return MmapLenResult.err(MemmapError.new(ErrorKind.InvalidInput, "file handle is closed"))
        }
        val res =
            if (state.hostKind == 1) {
                windowsFileLenHelper(MutPtr(state.raw))
            } else if (state.hostKind >= 2) {
                unixFileLenHelper(state.raw.toInt())
            } else {
                Result.Err(MemmapError.new(ErrorKind.Other, "platform not supported"))
            }
        return MmapLenResult.fromRust(res)
    }

    public fun setLen(len: Long): MmapUnitResult {
        if (state.closed) {
            return MmapUnitResult.err(MemmapError.new(ErrorKind.InvalidInput, "file handle is closed"))
        }
        val res =
            if (state.hostKind == 1) {
                windowsSetFileLenHelper(MutPtr(state.raw), len)
            } else if (state.hostKind >= 2) {
                unixSetFileLenHelper(state.raw.toInt(), len)
            } else {
                Result.Err(MemmapError.new(ErrorKind.Other, "platform not supported"))
            }
        return MmapUnitResult.fromRust(res)
    }

    public fun close() {
        cleaner.cleanNow()
    }

    override fun toString(): String = "MemmapFile(raw=${state.raw}, closed=${state.closed})"

    public companion object {
        public fun openReadOnly(path: String): MemmapFileResult =
            openOptions(path = path, read = true, write = false)

        public fun openReadOnly(path: Path): MemmapFileResult =
            openReadOnly(path.toString())

        public fun openReadWrite(
            path: String,
            create: Boolean = false,
            truncate: Boolean = false,
        ): MemmapFileResult =
            openOptions(
                path = path,
                read = true,
                write = true,
                execute = false,
                create = create,
                truncate = truncate,
            )

        public fun openReadWrite(
            path: Path,
            create: Boolean = false,
            truncate: Boolean = false,
        ): MemmapFileResult =
            openReadWrite(path.toString(), create = create, truncate = truncate)

        public fun openOptions(
            path: String,
            read: Boolean = true,
            write: Boolean = false,
            execute: Boolean = false,
            create: Boolean = false,
            truncate: Boolean = false,
            mode: Int = 438,
        ): MemmapFileResult {
            val hk = unixHostKind()
            if (hk == 0) {
                return MemmapFileResult.err(MemmapError.new(ErrorKind.Other, "platform not supported"))
            }
            var flags = 0
            if (read) flags = flags or 1
            if (write) flags = flags or 2
            if (create) flags = flags or 4
            if (truncate) flags = flags or 8
            if (execute) flags = flags or 16
            if (hk == 1) {
                return when (val res = windowsOpenPathHelper(path, flags)) {
                    is Result.Ok ->
                        MemmapFileResult.ok(
                            MemmapFile(MemmapFileState(hostKind = hk, raw = res.value.rawAddress)),
                        )
                    is Result.Err -> MemmapFileResult.err(res.error)
                }
            }
            val effectiveMode = if (execute && mode == 438) 493 else mode
            return when (val res = unixOpenPathHelper(path, flags, effectiveMode)) {
                is Result.Ok ->
                    MemmapFileResult.ok(
                        MemmapFile(MemmapFileState(hostKind = hk, raw = res.value.toLong())),
                    )
                is Result.Err -> MemmapFileResult.err(res.error)
            }
        }

        public fun openOptions(
            path: Path,
            read: Boolean = true,
            write: Boolean = false,
            execute: Boolean = false,
            create: Boolean = false,
            truncate: Boolean = false,
            mode: Int = 438,
        ): MemmapFileResult =
            openOptions(
                path = path.toString(),
                read = read,
                write = write,
                execute = execute,
                create = create,
                truncate = truncate,
                mode = mode,
            )
    }
}

/**
 * Concrete outcome of opening an OS [MemmapFile].
 */
public class MemmapFileResult internal constructor(
    public val value: MemmapFile?,
    public val error: MemmapError?,
) {
    init {
        require((value == null) != (error == null)) {
            "MemmapFileResult must carry exactly one of value or error"
        }
    }

    public val isSuccess: Boolean
        get() = error == null

    public val isFailure: Boolean
        get() = error != null

    public fun isOk(): Boolean = error == null

    public fun isErr(): Boolean = error != null

    public fun getOrNull(): MemmapFile? = value

    public fun errorOrNull(): MemmapError? = error

    public fun getOrThrow(): MemmapFile {
        val current = value
        if (current != null) return current
        throw MemmapException(checkNotNull(error).toString())
    }

    public fun unwrap(): MemmapFile = getOrThrow()

    public fun expect(message: String): MemmapFile {
        val current = value
        if (current != null) return current
        throw MemmapException("$message: ${checkNotNull(error)}")
    }

    public fun unwrapErr(): MemmapError =
        error ?: throw MemmapException("called unwrapErr on a successful MemmapFileResult: $value")

    override fun toString(): String =
        if (value != null) "Ok($value)" else "Err($error)"

    public companion object {
        public fun ok(value: MemmapFile): MemmapFileResult = MemmapFileResult(value = value, error = null)

        public fun err(error: MemmapError): MemmapFileResult = MemmapFileResult(value = null, error = error)
    }
}

public fun Long.asRawDesc(): MmapRawDescriptor = MmapRawDescriptor(raw = this, path = null)

public fun Int.asRawDesc(): MmapRawDescriptor = MmapRawDescriptor(raw = this.toLong(), path = null)

public fun String.asRawDesc(): MmapRawDescriptor = MmapRawDescriptor(raw = -1L, path = this)

public fun Path.asRawDesc(): MmapRawDescriptor = MmapRawDescriptor(raw = -1L, path = this.toString())
