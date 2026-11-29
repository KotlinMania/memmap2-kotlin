@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.memmap2.unix

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

internal actual fun unixHostKind(): Int = 0

internal actual fun unixLastErrno(): Int = 38

internal actual fun unixPageSize(): Long = 4096L

internal actual fun unixMmap(
    addr: MutPtr,
    len: ULong,
    prot: Int,
    flags: Int,
    fd: Int,
    offset: Long,
): MutPtr = MutPtr(-1L)

internal actual fun unixMunmap(
    addr: MutPtr,
    len: ULong,
): Int = -1

internal actual fun unixMsync(
    addr: MutPtr,
    len: ULong,
    flags: Int,
): Int = -1

internal actual fun unixMprotect(
    addr: MutPtr,
    len: ULong,
    prot: Int,
): Int = -1

internal actual fun unixMadvise(
    addr: MutPtr,
    len: ULong,
    advice: Int,
): Int = -1

internal actual fun unixMremap(
    oldAddr: MutPtr,
    oldSize: ULong,
    newSize: ULong,
    flags: Int,
): MutPtr = MutPtr(-1L)

internal actual fun unixMlock(
    addr: ConstPtr,
    len: ULong,
): Int = -1

internal actual fun unixMunlock(
    addr: ConstPtr,
    len: ULong,
): Int = -1

internal actual fun unixFileLen(fd: Int): Long = -1L

internal actual fun unixOpenPath(
    path: ConstPtr,
    openFlags: Int,
    mode: Int,
): Int = -1

internal actual fun unixCloseFd(fd: Int): Int = -1

internal actual fun unixSetFileLen(
    fd: Int,
    len: ULong,
): Int = -1
