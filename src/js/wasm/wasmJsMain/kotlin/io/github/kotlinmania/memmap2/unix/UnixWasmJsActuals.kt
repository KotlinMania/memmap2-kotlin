@file:OptIn(ExperimentalUnsignedTypes::class, ExperimentalWasmJsInterop::class)

package io.github.kotlinmania.memmap2.unix

import io.github.kotlinmania.rustlang.core.ptr.ConstPtr
import io.github.kotlinmania.rustlang.core.ptr.MutPtr

@JsFun(
    "() => { " +
        "if (typeof globalThis.__km_napi_memmap2 !== 'undefined') return globalThis.__km_napi_memmap2 !== null; " +
        "if (typeof process === 'undefined' || !process.versions || !process.versions.node) { globalThis.__km_napi_memmap2 = null; return false; } " +
        "var mod = process.getBuiltinModule ? process.getBuiltinModule('module') : (process.mainModule && process.mainModule.constructor); " +
        "var req = (mod && mod.createRequire) ? mod.createRequire((process.cwd ? process.cwd() : '.') + '/package.json') : (process.mainModule ? process.mainModule.require : null); " +
        "if (!req) { globalThis.__km_napi_memmap2 = null; return false; } " +
        "try { globalThis.__km_napi_memmap2 = req('@kotlinmania/memmap2-native-bindings'); return true; } catch (_) {} " +
        "var fs = req('fs'); var path = req('path'); var dir = process.cwd ? process.cwd() : '.'; " +
        "var rels = ['memmap2_native.node', 'build/node-ffi/memmap2_native.node', 'build/node-ffi/release/memmap2_native.node', 'build/node-ffi/debug/memmap2_native.node', 'src/js/node-memmap2/build/Release/memmap2_native.node', 'src/js/node-memmap2/build/Debug/memmap2_native.node', 'src/js/node-memmap2/dist/build/Release/memmap2_native.node', 'src/js/node-memmap2/dist/build/Debug/memmap2_native.node']; " +
        "for (var d = 0; d < 8; d++) { for (var i = 0; i < rels.length; i++) { var c = path.resolve(dir, rels[i]); if (fs.existsSync(c)) { globalThis.__km_napi_memmap2 = req(c); return true; } } var parent = path.dirname(dir); if (parent === dir) break; dir = parent; } " +
        "globalThis.__km_napi_memmap2 = null; return false; " +
        "}",
)
private external fun initUnixNapiAddon(): Boolean

@JsFun("() => typeof globalThis !== 'undefined' && globalThis.kmCoreNapiV2 != null")
private external fun wasmIsKmCoreNapiActive(): Boolean

private val unixNapiAvailable: Boolean = initUnixNapiAddon()

@JsFun("() => globalThis.__km_napi_memmap2.memmap2UnixHostKind()")
private external fun wasmMemmap2UnixHostKind(): Int

@JsFun("() => globalThis.__km_napi_memmap2.memmap2UnixLastErrno()")
private external fun wasmMemmap2UnixLastErrno(): Int

@JsFun("() => globalThis.__km_napi_memmap2.memmap2UnixPageSize()")
private external fun wasmMemmap2UnixPageSize(): String

@JsFun("(p0, p1, p2, p3, p4, p5) => globalThis.__km_napi_memmap2.memmap2UnixMmap(p0, p1, p2, p3, p4, p5)")
private external fun wasmMemmap2UnixMmap(
    p0: String,
    p1: String,
    p2: Int,
    p3: Int,
    p4: Int,
    p5: String,
): String

@JsFun("(p0, p1) => globalThis.__km_napi_memmap2.memmap2UnixMunmap(p0, p1)")
private external fun wasmMemmap2UnixMunmap(
    p0: String,
    p1: String,
): Int

@JsFun("(p0, p1, p2) => globalThis.__km_napi_memmap2.memmap2UnixMsync(p0, p1, p2)")
private external fun wasmMemmap2UnixMsync(
    p0: String,
    p1: String,
    p2: Int,
): Int

@JsFun("(p0, p1, p2) => globalThis.__km_napi_memmap2.memmap2UnixMprotect(p0, p1, p2)")
private external fun wasmMemmap2UnixMprotect(
    p0: String,
    p1: String,
    p2: Int,
): Int

@JsFun("(p0, p1, p2) => globalThis.__km_napi_memmap2.memmap2UnixMadvise(p0, p1, p2)")
private external fun wasmMemmap2UnixMadvise(
    p0: String,
    p1: String,
    p2: Int,
): Int

@JsFun("(p0, p1, p2, p3) => globalThis.__km_napi_memmap2.memmap2UnixMremap(p0, p1, p2, p3)")
private external fun wasmMemmap2UnixMremap(
    p0: String,
    p1: String,
    p2: String,
    p3: Int,
): String

@JsFun("(p0, p1) => globalThis.__km_napi_memmap2.memmap2UnixMlock(p0, p1)")
private external fun wasmMemmap2UnixMlock(
    p0: String,
    p1: String,
): Int

@JsFun("(p0, p1) => globalThis.__km_napi_memmap2.memmap2UnixMunlock(p0, p1)")
private external fun wasmMemmap2UnixMunlock(
    p0: String,
    p1: String,
): Int

@JsFun("(p0) => globalThis.__km_napi_memmap2.memmap2UnixFileLen(p0)")
private external fun wasmMemmap2UnixFileLen(p0: Int): String

@JsFun("(p0, p1, p2) => globalThis.__km_napi_memmap2.memmap2UnixOpenPath(p0, p1, p2)")
private external fun wasmMemmap2UnixOpenPath(
    p0: String,
    p1: Int,
    p2: Int,
): Int

@JsFun("(p0) => globalThis.__km_napi_memmap2.memmap2UnixCloseFd(p0)")
private external fun wasmMemmap2UnixCloseFd(p0: Int): Int

@JsFun("(p0, p1) => globalThis.__km_napi_memmap2.memmap2UnixSetFileLen(p0, p1)")
private external fun wasmMemmap2UnixSetFileLen(
    p0: Int,
    p1: String,
): Int

internal actual fun unixHostKind(): Int =
    if (unixNapiAvailable && wasmIsKmCoreNapiActive()) wasmMemmap2UnixHostKind() else 0

internal actual fun unixLastErrno(): Int = if (unixNapiAvailable) wasmMemmap2UnixLastErrno() else 38

internal actual fun unixPageSize(): Long =
    if (unixNapiAvailable) wasmMemmap2UnixPageSize().toLong() else 4096L

internal actual fun unixMmap(
    addr: MutPtr,
    len: ULong,
    prot: Int,
    flags: Int,
    fd: Int,
    offset: Long,
): MutPtr =
    if (unixNapiAvailable) {
        MutPtr(
            wasmMemmap2UnixMmap(
                addr.rawAddress.toString(),
                len.toString(),
                prot,
                flags,
                fd,
                offset.toString(),
            ).toLong(),
        )
    } else {
        MutPtr(-1L)
    }

internal actual fun unixMunmap(
    addr: MutPtr,
    len: ULong,
): Int =
    if (unixNapiAvailable) wasmMemmap2UnixMunmap(addr.rawAddress.toString(), len.toString()) else -1

internal actual fun unixMsync(
    addr: MutPtr,
    len: ULong,
    flags: Int,
): Int =
    if (unixNapiAvailable) wasmMemmap2UnixMsync(addr.rawAddress.toString(), len.toString(), flags) else -1

internal actual fun unixMprotect(
    addr: MutPtr,
    len: ULong,
    prot: Int,
): Int =
    if (unixNapiAvailable) wasmMemmap2UnixMprotect(addr.rawAddress.toString(), len.toString(), prot) else -1

internal actual fun unixMadvise(
    addr: MutPtr,
    len: ULong,
    advice: Int,
): Int =
    if (unixNapiAvailable) wasmMemmap2UnixMadvise(addr.rawAddress.toString(), len.toString(), advice) else -1

internal actual fun unixMremap(
    oldAddr: MutPtr,
    oldSize: ULong,
    newSize: ULong,
    flags: Int,
): MutPtr =
    if (unixNapiAvailable) {
        MutPtr(
            wasmMemmap2UnixMremap(
                oldAddr.rawAddress.toString(),
                oldSize.toString(),
                newSize.toString(),
                flags,
            ).toLong(),
        )
    } else {
        MutPtr(-1L)
    }

internal actual fun unixMlock(
    addr: ConstPtr,
    len: ULong,
): Int =
    if (unixNapiAvailable) wasmMemmap2UnixMlock(addr.rawAddress.toString(), len.toString()) else -1

internal actual fun unixMunlock(
    addr: ConstPtr,
    len: ULong,
): Int =
    if (unixNapiAvailable) wasmMemmap2UnixMunlock(addr.rawAddress.toString(), len.toString()) else -1

internal actual fun unixFileLen(fd: Int): Long =
    if (unixNapiAvailable) wasmMemmap2UnixFileLen(fd).toLong() else -1L

internal actual fun unixOpenPath(
    path: ConstPtr,
    openFlags: Int,
    mode: Int,
): Int =
    if (unixNapiAvailable) wasmMemmap2UnixOpenPath(path.rawAddress.toString(), openFlags, mode) else -1

internal actual fun unixCloseFd(fd: Int): Int =
    if (unixNapiAvailable) wasmMemmap2UnixCloseFd(fd) else -1

internal actual fun unixSetFileLen(
    fd: Int,
    len: ULong,
): Int =
    if (unixNapiAvailable) wasmMemmap2UnixSetFileLen(fd, len.toString()) else -1
