@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.memmap2.unix

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

internal object Memmap2AndroidJniLoader {
    init {
        System.loadLibrary("memmap2_jni")
    }

    fun ensureLoaded() {
        // Triggers single loadLibrary initialization.
    }
}

private object UnixJniBridge {
    init {
        Memmap2AndroidJniLoader.ensureLoaded()
    }

    @JvmStatic
    external fun memmap2UnixHostKind(): Int

    @JvmStatic
    external fun memmap2UnixLastErrno(): Int

    @JvmStatic
    external fun memmap2UnixPageSize(): Long

    @JvmStatic
    external fun memmap2UnixMmap(
        addr: Long,
        len: Long,
        prot: Int,
        flags: Int,
        fd: Int,
        offset: Long,
    ): Long

    @JvmStatic
    external fun memmap2UnixMunmap(
        addr: Long,
        len: Long,
    ): Int

    @JvmStatic
    external fun memmap2UnixMsync(
        addr: Long,
        len: Long,
        flags: Int,
    ): Int

    @JvmStatic
    external fun memmap2UnixMprotect(
        addr: Long,
        len: Long,
        prot: Int,
    ): Int

    @JvmStatic
    external fun memmap2UnixMadvise(
        addr: Long,
        len: Long,
        advice: Int,
    ): Int

    @JvmStatic
    external fun memmap2UnixMremap(
        oldAddr: Long,
        oldSize: Long,
        newSize: Long,
        flags: Int,
    ): Long

    @JvmStatic
    external fun memmap2UnixMlock(
        addr: Long,
        len: Long,
    ): Int

    @JvmStatic
    external fun memmap2UnixMunlock(
        addr: Long,
        len: Long,
    ): Int

    @JvmStatic
    external fun memmap2UnixFileLen(fd: Int): Long

    @JvmStatic
    external fun memmap2UnixOpenPath(
        path: Long,
        openFlags: Int,
        mode: Int,
    ): Int

    @JvmStatic
    external fun memmap2UnixCloseFd(fd: Int): Int

    @JvmStatic
    external fun memmap2UnixSetFileLen(
        fd: Int,
        len: Long,
    ): Int
}

internal actual fun unixHostKind(): Int = UnixJniBridge.memmap2UnixHostKind()

internal actual fun unixLastErrno(): Int = UnixJniBridge.memmap2UnixLastErrno()

internal actual fun unixPageSize(): Long = UnixJniBridge.memmap2UnixPageSize()

internal actual fun unixMmap(
    addr: MutPtr,
    len: ULong,
    prot: Int,
    flags: Int,
    fd: Int,
    offset: Long,
): MutPtr =
    MutPtr(
        UnixJniBridge.memmap2UnixMmap(
            addr.rawAddress,
            len.toLong(),
            prot,
            flags,
            fd,
            offset,
        ),
    )

internal actual fun unixMunmap(
    addr: MutPtr,
    len: ULong,
): Int = UnixJniBridge.memmap2UnixMunmap(addr.rawAddress, len.toLong())

internal actual fun unixMsync(
    addr: MutPtr,
    len: ULong,
    flags: Int,
): Int = UnixJniBridge.memmap2UnixMsync(addr.rawAddress, len.toLong(), flags)

internal actual fun unixMprotect(
    addr: MutPtr,
    len: ULong,
    prot: Int,
): Int = UnixJniBridge.memmap2UnixMprotect(addr.rawAddress, len.toLong(), prot)

internal actual fun unixMadvise(
    addr: MutPtr,
    len: ULong,
    advice: Int,
): Int = UnixJniBridge.memmap2UnixMadvise(addr.rawAddress, len.toLong(), advice)

internal actual fun unixMremap(
    oldAddr: MutPtr,
    oldSize: ULong,
    newSize: ULong,
    flags: Int,
): MutPtr =
    MutPtr(
        UnixJniBridge.memmap2UnixMremap(
            oldAddr.rawAddress,
            oldSize.toLong(),
            newSize.toLong(),
            flags,
        ),
    )

internal actual fun unixMlock(
    addr: ConstPtr,
    len: ULong,
): Int = UnixJniBridge.memmap2UnixMlock(addr.rawAddress, len.toLong())

internal actual fun unixMunlock(
    addr: ConstPtr,
    len: ULong,
): Int = UnixJniBridge.memmap2UnixMunlock(addr.rawAddress, len.toLong())

internal actual fun unixFileLen(fd: Int): Long = UnixJniBridge.memmap2UnixFileLen(fd)

internal actual fun unixOpenPath(
    path: ConstPtr,
    openFlags: Int,
    mode: Int,
): Int = UnixJniBridge.memmap2UnixOpenPath(path.rawAddress, openFlags, mode)

internal actual fun unixCloseFd(fd: Int): Int = UnixJniBridge.memmap2UnixCloseFd(fd)

internal actual fun unixSetFileLen(
    fd: Int,
    len: ULong,
): Int = UnixJniBridge.memmap2UnixSetFileLen(fd, len.toLong())
