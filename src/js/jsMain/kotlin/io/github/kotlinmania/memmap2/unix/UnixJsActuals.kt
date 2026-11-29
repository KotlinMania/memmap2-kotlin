@file:OptIn(ExperimentalUnsignedTypes::class)

package io.github.kotlinmania.memmap2.unix

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

private val unixNapiAddon: dynamic =
    js(
        "(function() { " +
            "if (typeof globalThis !== 'undefined' && typeof globalThis.__km_napi_memmap2 !== 'undefined') return globalThis.__km_napi_memmap2; " +
            "if (typeof process === 'undefined' || !process.versions || !process.versions.node) return null; " +
            "var mod = process.getBuiltinModule ? process.getBuiltinModule('module') : (process.mainModule && process.mainModule.constructor); " +
            "var req = (mod && mod.createRequire) ? mod.createRequire((process.cwd ? process.cwd() : '.') + '/package.json') : (process.mainModule ? process.mainModule.require : null); " +
            "if (!req) return null; " +
            "try { var pkg = req('@kotlinmania/memmap2-native-bindings'); if (typeof globalThis !== 'undefined') globalThis.__km_napi_memmap2 = pkg; return pkg; } catch (_) {} " +
            "var fs = req('fs'); var path = req('path'); var dir = process.cwd ? process.cwd() : '.'; " +
            "var rels = ['memmap2_native.node', 'build/node-ffi/memmap2_native.node', 'build/node-ffi/release/memmap2_native.node', 'build/node-ffi/debug/memmap2_native.node', 'src/js/node-memmap2/build/Release/memmap2_native.node', 'src/js/node-memmap2/build/Debug/memmap2_native.node', 'src/js/node-memmap2/dist/build/Release/memmap2_native.node', 'src/js/node-memmap2/dist/build/Debug/memmap2_native.node']; " +
            "for (var d = 0; d < 8; d++) { for (var i = 0; i < rels.length; i++) { var c = path.resolve(dir, rels[i]); if (fs.existsSync(c)) { var loaded = req(c); if (typeof globalThis !== 'undefined') globalThis.__km_napi_memmap2 = loaded; return loaded; } } var parent = path.dirname(dir); if (parent === dir) break; dir = parent; } " +
            "if (typeof globalThis !== 'undefined') globalThis.__km_napi_memmap2 = null; return null; " +
            "})()",
    )

private fun isKmCoreNapiActive(): Boolean =
    js("Boolean(typeof globalThis !== 'undefined' && globalThis.kmCoreNapiV2 != null)") as Boolean

internal actual fun unixHostKind(): Int =
    if (unixNapiAddon != null && isKmCoreNapiActive()) (unixNapiAddon.memmap2UnixHostKind() as Int) else 0

internal actual fun unixLastErrno(): Int =
    if (unixNapiAddon != null) (unixNapiAddon.memmap2UnixLastErrno() as Int) else 38

internal actual fun unixPageSize(): Long =
    if (unixNapiAddon != null) (unixNapiAddon.memmap2UnixPageSize() as String).toLong() else 4096L

internal actual fun unixMmap(
    addr: MutPtr,
    len: ULong,
    prot: Int,
    flags: Int,
    fd: Int,
    offset: Long,
): MutPtr =
    if (unixNapiAddon != null) {
        MutPtr(
            (
                unixNapiAddon.memmap2UnixMmap(
                    addr.rawAddress.toString(),
                    len.toString(),
                    prot,
                    flags,
                    fd,
                    offset.toString(),
                ) as String
            ).toLong(),
        )
    } else {
        MutPtr(-1L)
    }

internal actual fun unixMunmap(
    addr: MutPtr,
    len: ULong,
): Int =
    if (unixNapiAddon != null) {
        unixNapiAddon.memmap2UnixMunmap(addr.rawAddress.toString(), len.toString()) as Int
    } else {
        -1
    }

internal actual fun unixMsync(
    addr: MutPtr,
    len: ULong,
    flags: Int,
): Int =
    if (unixNapiAddon != null) {
        unixNapiAddon.memmap2UnixMsync(addr.rawAddress.toString(), len.toString(), flags) as Int
    } else {
        -1
    }

internal actual fun unixMprotect(
    addr: MutPtr,
    len: ULong,
    prot: Int,
): Int =
    if (unixNapiAddon != null) {
        unixNapiAddon.memmap2UnixMprotect(addr.rawAddress.toString(), len.toString(), prot) as Int
    } else {
        -1
    }

internal actual fun unixMadvise(
    addr: MutPtr,
    len: ULong,
    advice: Int,
): Int =
    if (unixNapiAddon != null) {
        unixNapiAddon.memmap2UnixMadvise(addr.rawAddress.toString(), len.toString(), advice) as Int
    } else {
        -1
    }

internal actual fun unixMremap(
    oldAddr: MutPtr,
    oldSize: ULong,
    newSize: ULong,
    flags: Int,
): MutPtr =
    if (unixNapiAddon != null) {
        MutPtr(
            (
                unixNapiAddon.memmap2UnixMremap(
                    oldAddr.rawAddress.toString(),
                    oldSize.toString(),
                    newSize.toString(),
                    flags,
                ) as String
            ).toLong(),
        )
    } else {
        MutPtr(-1L)
    }

internal actual fun unixMlock(
    addr: ConstPtr,
    len: ULong,
): Int =
    if (unixNapiAddon != null) {
        unixNapiAddon.memmap2UnixMlock(addr.rawAddress.toString(), len.toString()) as Int
    } else {
        -1
    }

internal actual fun unixMunlock(
    addr: ConstPtr,
    len: ULong,
): Int =
    if (unixNapiAddon != null) {
        unixNapiAddon.memmap2UnixMunlock(addr.rawAddress.toString(), len.toString()) as Int
    } else {
        -1
    }

internal actual fun unixFileLen(fd: Int): Long =
    if (unixNapiAddon != null) (unixNapiAddon.memmap2UnixFileLen(fd) as String).toLong() else -1L

internal actual fun unixOpenPath(
    path: ConstPtr,
    openFlags: Int,
    mode: Int,
): Int =
    if (unixNapiAddon != null) {
        unixNapiAddon.memmap2UnixOpenPath(path.rawAddress.toString(), openFlags, mode) as Int
    } else {
        -1
    }

internal actual fun unixCloseFd(fd: Int): Int =
    if (unixNapiAddon != null) (unixNapiAddon.memmap2UnixCloseFd(fd) as Int) else -1

internal actual fun unixSetFileLen(
    fd: Int,
    len: ULong,
): Int =
    if (unixNapiAddon != null) {
        unixNapiAddon.memmap2UnixSetFileLen(fd, len.toString()) as Int
    } else {
        -1
    }
