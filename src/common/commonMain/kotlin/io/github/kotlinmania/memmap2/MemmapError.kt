package io.github.kotlinmania.memmap2

import io.github.kotlinmania.memmap2.unix.unixHostKind
import io.github.kotlinmania.memmap2.unix.unixLastErrno
import io.github.kotlinmania.memmap2.windows.windowsLastError
import io.github.kotlinmania.rustlang.core.result.Result as RustResult

internal typealias IoResult<T> = RustResult<T, MemmapError>

internal class MemmapException(
    message: String,
) : RuntimeException(message)

/**
 * Operating system and validation error categories for memory map operations.
 */
public enum class ErrorKind {
    NotFound,
    PermissionDenied,
    ConnectionRefused,
    ConnectionReset,
    ConnectionAborted,
    NotConnected,
    AddrInUse,
    AddrNotAvailable,
    BrokenPipe,
    AlreadyExists,
    WouldBlock,
    InvalidInput,
    InvalidData,
    TimedOut,
    WriteZero,
    Interrupted,
    Unsupported,
    UnexpectedEof,
    OutOfMemory,
    Other,
}

/**
 * Structured error value returned by fallible memory map operations.
 */
public class MemmapError internal constructor(
    public val kind: ErrorKind,
    public val message: String,
    public val rawOsError: Int? = null,
) {
    public fun kind(): ErrorKind = kind

    public fun rawOsError(): Int? = rawOsError

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MemmapError) return false
        return kind == other.kind && message == other.message && rawOsError == other.rawOsError
    }

    override fun hashCode(): Int {
        var result = kind.hashCode()
        result = 31 * result + message.hashCode()
        result = 31 * result + (rawOsError ?: 0)
        return result
    }

    override fun toString(): String =
        if (rawOsError != null) {
            "$message (os error $rawOsError, kind=$kind)"
        } else {
            "$message (kind=$kind)"
        }

    public companion object {
        public fun new(
            kind: ErrorKind,
            message: String,
        ): MemmapError = MemmapError(kind = kind, message = message, rawOsError = null)

        public fun fromRawOsError(code: Int): MemmapError {
            val hostKind = unixHostKind()
            val kind =
                if (hostKind == 1) {
                    decodeWindowsErrorKind(code)
                } else {
                    decodePosixErrorKind(code, hostKind)
                }
            return MemmapError(
                kind = kind,
                message = "os error $code",
                rawOsError = code,
            )
        }

        public fun lastOsError(): MemmapError =
            if (unixHostKind() == 1) {
                fromRawOsError(windowsLastError().toInt())
            } else {
                fromRawOsError(unixLastErrno())
            }

        internal fun lastWindowsError(): MemmapError =
            fromRawOsError(windowsLastError().toInt())

        private fun decodePosixErrorKind(
            code: Int,
            hostKind: Int,
        ): ErrorKind {
            val isDarwin = hostKind == 2
            return when (code) {
                1 -> ErrorKind.PermissionDenied
                2 -> ErrorKind.NotFound
                4 -> ErrorKind.Interrupted
                9 -> ErrorKind.InvalidInput
                11 -> if (isDarwin) ErrorKind.Other else ErrorKind.WouldBlock
                12 -> ErrorKind.OutOfMemory
                13 -> ErrorKind.PermissionDenied
                17 -> ErrorKind.AlreadyExists
                22 -> ErrorKind.InvalidInput
                32 -> ErrorKind.BrokenPipe
                35 -> if (isDarwin) ErrorKind.WouldBlock else ErrorKind.Other
                38 -> if (isDarwin) ErrorKind.Other else ErrorKind.Unsupported
                60 -> if (isDarwin) ErrorKind.TimedOut else ErrorKind.Other
                78 -> if (isDarwin) ErrorKind.Unsupported else ErrorKind.Other
                95 -> if (isDarwin) ErrorKind.Other else ErrorKind.Unsupported
                102 -> if (isDarwin) ErrorKind.Unsupported else ErrorKind.Other
                110 -> if (isDarwin) ErrorKind.Other else ErrorKind.TimedOut
                else -> ErrorKind.Other
            }
        }

        private fun decodeWindowsErrorKind(code: Int): ErrorKind =
            when (code) {
                2, 3 -> ErrorKind.NotFound
                5 -> ErrorKind.PermissionDenied
                6, 87, 1006 -> ErrorKind.InvalidInput
                8, 14, 1455 -> ErrorKind.OutOfMemory
                50, 120 -> ErrorKind.Unsupported
                80, 183 -> ErrorKind.AlreadyExists
                109, 232 -> ErrorKind.BrokenPipe
                else -> ErrorKind.Other
            }
    }
}

/**
 * Concrete outcome of fallible operations returning an immutable [Mmap].
 */
public class MmapResult internal constructor(
    public val value: Mmap?,
    public val error: MemmapError?,
) {
    init {
        require((value == null) != (error == null)) {
            "MmapResult must carry exactly one of value or error"
        }
    }

    public val isSuccess: Boolean
        get() = error == null

    public val isFailure: Boolean
        get() = error != null

    public fun isOk(): Boolean = error == null

    public fun isErr(): Boolean = error != null

    public fun getOrNull(): Mmap? = value

    public fun errorOrNull(): MemmapError? = error

    public fun getOrThrow(): Mmap {
        val current = value
        if (current != null) return current
        throw MemmapException(checkNotNull(error).toString())
    }

    public fun unwrap(): Mmap = getOrThrow()

    public fun expect(message: String): Mmap {
        val current = value
        if (current != null) return current
        throw MemmapException("$message: ${checkNotNull(error)}")
    }

    public fun unwrapErr(): MemmapError =
        error ?: throw MemmapException("called unwrapErr on a successful MmapResult: $value")

    internal fun toRust(): IoResult<Mmap> {
        val current = value
        return if (current != null) {
            RustResult.Ok(current)
        } else {
            RustResult.Err(checkNotNull(error))
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MmapResult) return false
        return value == other.value && error == other.error
    }

    override fun hashCode(): Int = 31 * (value?.hashCode() ?: 0) + (error?.hashCode() ?: 0)

    override fun toString(): String =
        if (value != null) "Ok($value)" else "Err($error)"

    public companion object {
        public fun ok(value: Mmap): MmapResult = MmapResult(value = value, error = null)

        public fun err(error: MemmapError): MmapResult = MmapResult(value = null, error = error)

        internal fun fromRust(result: IoResult<Mmap>): MmapResult =
            when (result) {
                is RustResult.Ok -> ok(result.value)
                is RustResult.Err -> err(result.error)
            }
    }
}

/**
 * Concrete outcome of fallible operations returning a mutable [MmapMut].
 */
public class MmapMutResult internal constructor(
    public val value: MmapMut?,
    public val error: MemmapError?,
) {
    init {
        require((value == null) != (error == null)) {
            "MmapMutResult must carry exactly one of value or error"
        }
    }

    public val isSuccess: Boolean
        get() = error == null

    public val isFailure: Boolean
        get() = error != null

    public fun isOk(): Boolean = error == null

    public fun isErr(): Boolean = error != null

    public fun getOrNull(): MmapMut? = value

    public fun errorOrNull(): MemmapError? = error

    public fun getOrThrow(): MmapMut {
        val current = value
        if (current != null) return current
        throw MemmapException(checkNotNull(error).toString())
    }

    public fun unwrap(): MmapMut = getOrThrow()

    public fun expect(message: String): MmapMut {
        val current = value
        if (current != null) return current
        throw MemmapException("$message: ${checkNotNull(error)}")
    }

    public fun unwrapErr(): MemmapError =
        error ?: throw MemmapException("called unwrapErr on a successful MmapMutResult: $value")

    internal fun toRust(): IoResult<MmapMut> {
        val current = value
        return if (current != null) {
            RustResult.Ok(current)
        } else {
            RustResult.Err(checkNotNull(error))
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MmapMutResult) return false
        return value == other.value && error == other.error
    }

    override fun hashCode(): Int = 31 * (value?.hashCode() ?: 0) + (error?.hashCode() ?: 0)

    override fun toString(): String =
        if (value != null) "Ok($value)" else "Err($error)"

    public companion object {
        public fun ok(value: MmapMut): MmapMutResult = MmapMutResult(value = value, error = null)

        public fun err(error: MemmapError): MmapMutResult = MmapMutResult(value = null, error = error)

        internal fun fromRust(result: IoResult<MmapMut>): MmapMutResult =
            when (result) {
                is RustResult.Ok -> ok(result.value)
                is RustResult.Err -> err(result.error)
            }
    }
}

/**
 * Concrete outcome of fallible operations returning a raw [MmapRaw].
 */
public class MmapRawResult internal constructor(
    public val value: MmapRaw?,
    public val error: MemmapError?,
) {
    init {
        require((value == null) != (error == null)) {
            "MmapRawResult must carry exactly one of value or error"
        }
    }

    public val isSuccess: Boolean
        get() = error == null

    public val isFailure: Boolean
        get() = error != null

    public fun isOk(): Boolean = error == null

    public fun isErr(): Boolean = error != null

    public fun getOrNull(): MmapRaw? = value

    public fun errorOrNull(): MemmapError? = error

    public fun getOrThrow(): MmapRaw {
        val current = value
        if (current != null) return current
        throw MemmapException(checkNotNull(error).toString())
    }

    public fun unwrap(): MmapRaw = getOrThrow()

    public fun expect(message: String): MmapRaw {
        val current = value
        if (current != null) return current
        throw MemmapException("$message: ${checkNotNull(error)}")
    }

    public fun unwrapErr(): MemmapError =
        error ?: throw MemmapException("called unwrapErr on a successful MmapRawResult: $value")

    internal fun toRust(): IoResult<MmapRaw> {
        val current = value
        return if (current != null) {
            RustResult.Ok(current)
        } else {
            RustResult.Err(checkNotNull(error))
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MmapRawResult) return false
        return value == other.value && error == other.error
    }

    override fun hashCode(): Int = 31 * (value?.hashCode() ?: 0) + (error?.hashCode() ?: 0)

    override fun toString(): String =
        if (value != null) "Ok($value)" else "Err($error)"

    public companion object {
        public fun ok(value: MmapRaw): MmapRawResult = MmapRawResult(value = value, error = null)

        public fun err(error: MemmapError): MmapRawResult = MmapRawResult(value = null, error = error)

        internal fun fromRust(result: IoResult<MmapRaw>): MmapRawResult =
            when (result) {
                is RustResult.Ok -> ok(result.value)
                is RustResult.Err -> err(result.error)
            }
    }
}

/**
 * Concrete outcome of fallible unit-returning memory map operations.
 */
public class MmapUnitResult internal constructor(
    public val error: MemmapError?,
) {
    public val isSuccess: Boolean
        get() = error == null

    public val isFailure: Boolean
        get() = error != null

    public fun isOk(): Boolean = error == null

    public fun isErr(): Boolean = error != null

    public fun errorOrNull(): MemmapError? = error

    public fun getOrThrow() {
        val currentError = error
        if (currentError != null) {
            throw MemmapException(currentError.toString())
        }
    }

    public fun unwrap() {
        getOrThrow()
    }

    public fun expect(message: String) {
        val currentError = error
        if (currentError != null) {
            throw MemmapException("$message: $currentError")
        }
    }

    public fun unwrapErr(): MemmapError =
        error ?: throw MemmapException("called unwrapErr on a successful MmapUnitResult")

    internal fun toRust(): IoResult<Unit> =
        if (error == null) RustResult.Ok(Unit) else RustResult.Err(error)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MmapUnitResult) return false
        return error == other.error
    }

    override fun hashCode(): Int = error?.hashCode() ?: 1

    override fun toString(): String =
        if (error == null) "Ok(())" else "Err($error)"

    public companion object {
        public fun ok(): MmapUnitResult = MmapUnitResult(error = null)

        public fun err(error: MemmapError): MmapUnitResult = MmapUnitResult(error = error)

        internal fun fromRust(result: IoResult<Unit>): MmapUnitResult =
            when (result) {
                is RustResult.Ok -> ok()
                is RustResult.Err -> err(result.error)
            }
    }
}

/**
 * Concrete outcome of fallible length queries on [MmapOptions].
 */
public class MmapLenResult internal constructor(
    public val value: Long?,
    public val error: MemmapError?,
) {
    init {
        require((value == null) != (error == null)) {
            "MmapLenResult must carry exactly one of value or error"
        }
    }

    public val isSuccess: Boolean
        get() = error == null

    public val isFailure: Boolean
        get() = error != null

    public fun isOk(): Boolean = error == null

    public fun isErr(): Boolean = error != null

    public fun getOrNull(): Long? = value

    public fun errorOrNull(): MemmapError? = error

    public fun getOrThrow(): Long {
        val current = value
        if (current != null) return current
        throw MemmapException(checkNotNull(error).toString())
    }

    public fun unwrap(): Long = getOrThrow()

    public fun expect(message: String): Long {
        val current = value
        if (current != null) return current
        throw MemmapException("$message: ${checkNotNull(error)}")
    }

    public fun unwrapErr(): MemmapError =
        error ?: throw MemmapException("called unwrapErr on a successful MmapLenResult: $value")

    internal fun toRust(): IoResult<Long> {
        val current = value
        return if (current != null) {
            RustResult.Ok(current)
        } else {
            RustResult.Err(checkNotNull(error))
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MmapLenResult) return false
        return value == other.value && error == other.error
    }

    override fun hashCode(): Int = 31 * (value?.hashCode() ?: 0) + (error?.hashCode() ?: 0)

    override fun toString(): String =
        if (value != null) "Ok($value)" else "Err($error)"

    public companion object {
        public fun ok(value: Long): MmapLenResult = MmapLenResult(value = value, error = null)

        public fun err(error: MemmapError): MmapLenResult = MmapLenResult(value = null, error = error)

        internal fun fromRust(result: IoResult<Long>): MmapLenResult =
            when (result) {
                is RustResult.Ok -> ok(result.value)
                is RustResult.Err -> err(result.error)
            }
    }
}
