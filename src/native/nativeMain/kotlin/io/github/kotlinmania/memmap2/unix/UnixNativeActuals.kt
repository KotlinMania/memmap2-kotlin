@file:OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.memmap2.unix

import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixCloseFd
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixFileLen
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixHostKind
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixLastErrno
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixMadvise
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixMlock
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixMmap
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixMprotect
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixMremap
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixMsync
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixMunlock
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixMunmap
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixOpenPath
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixPageSize
import io.github.kotlinmania.memmap2.unix.cinterop.memmap2UnixSetFileLen
import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toCPointer
import kotlinx.cinterop.toLong

internal actual fun unixHostKind(): Int = memmap2UnixHostKind()

internal actual fun unixLastErrno(): Int = memmap2UnixLastErrno()

internal actual fun unixPageSize(): Long = memmap2UnixPageSize()

internal actual fun unixMmap(
    addr: MutPtr,
    len: ULong,
    prot: Int,
    flags: Int,
    fd: Int,
    offset: Long,
): MutPtr =
    MutPtr(
        memmap2UnixMmap(
            addr.rawAddress.toCPointer<ByteVar>(),
            len,
            prot,
            flags,
            fd,
            offset,
        )?.toLong() ?: 0L,
    )

internal actual fun unixMunmap(
    addr: MutPtr,
    len: ULong,
): Int = memmap2UnixMunmap(addr.rawAddress.toCPointer<ByteVar>(), len)

internal actual fun unixMsync(
    addr: MutPtr,
    len: ULong,
    flags: Int,
): Int = memmap2UnixMsync(addr.rawAddress.toCPointer<ByteVar>(), len, flags)

internal actual fun unixMprotect(
    addr: MutPtr,
    len: ULong,
    prot: Int,
): Int = memmap2UnixMprotect(addr.rawAddress.toCPointer<ByteVar>(), len, prot)

internal actual fun unixMadvise(
    addr: MutPtr,
    len: ULong,
    advice: Int,
): Int = memmap2UnixMadvise(addr.rawAddress.toCPointer<ByteVar>(), len, advice)

internal actual fun unixMremap(
    oldAddr: MutPtr,
    oldSize: ULong,
    newSize: ULong,
    flags: Int,
): MutPtr =
    MutPtr(
        memmap2UnixMremap(
            oldAddr.rawAddress.toCPointer<ByteVar>(),
            oldSize,
            newSize,
            flags,
        )?.toLong() ?: 0L,
    )

internal actual fun unixMlock(
    addr: ConstPtr,
    len: ULong,
): Int = memmap2UnixMlock(addr.rawAddress.toCPointer<ByteVar>(), len)

internal actual fun unixMunlock(
    addr: ConstPtr,
    len: ULong,
): Int = memmap2UnixMunlock(addr.rawAddress.toCPointer<ByteVar>(), len)

internal actual fun unixFileLen(fd: Int): Long = memmap2UnixFileLen(fd)

internal actual fun unixOpenPath(
    path: ConstPtr,
    openFlags: Int,
    mode: Int,
): Int = memmap2UnixOpenPath(path.rawAddress.toCPointer<ByteVar>(), openFlags, mode)

internal actual fun unixCloseFd(fd: Int): Int = memmap2UnixCloseFd(fd)

internal actual fun unixSetFileLen(
    fd: Int,
    len: ULong,
): Int = memmap2UnixSetFileLen(fd, len)
