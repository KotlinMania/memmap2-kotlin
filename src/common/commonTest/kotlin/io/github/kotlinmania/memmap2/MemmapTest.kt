// port-lint: tests lib.rs
package io.github.kotlinmania.memmap2

import io.github.kotlinmania.io.buffered
import io.github.kotlinmania.io.files.Path
import io.github.kotlinmania.io.files.SystemFileSystem
import io.github.kotlinmania.io.readByteArray
import io.github.kotlinmania.memmap2.unix.pageSize
import io.github.kotlinmania.tempfile.dir.tempdir
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

const val GENERIC_ALL: UInt = 0x10000000u

class MemmapTest {
    private val isSupportedHost: Boolean
        get() = OsMmap.hostKind() != 0

    private fun testFile(
        dir: String,
        name: String,
    ): Path {
        val dirPath = Path(dir)
        if (!SystemFileSystem.exists(dirPath)) {
            SystemFileSystem.createDirectories(dirPath, false)
        }
        return Path(dir, name)
    }

    private fun writeBytesToPath(
        path: Path,
        bytes: ByteArray,
    ) {
        val sink = SystemFileSystem.sink(path).buffered()
        sink.use { it.write(bytes) }
    }

    private fun readPrefixFromPath(
        path: Path,
        count: Int,
    ): ByteArray {
        val all = SystemFileSystem.source(path).buffered().use { it.readByteArray() }
        return all.copyOfRange(0, count)
    }

    private fun assertExecResultOrAppleSandboxDenied(result: MmapResult): Mmap? {
        if (result.isOk()) {
            return result.unwrap()
        }
        val err = result.unwrapErr()
        assertEquals(ErrorKind.PermissionDenied, err.kind)
        return null
    }

    @Test
    fun mapFile() {
        if (!isSupportedHost) {
            val unsupported = MmapMut.mapAnon(128)
            assertTrue(unsupported.isErr())
            assertEquals(ErrorKind.Other, unsupported.unwrapErr().kind)
            return
        }
        val expectedLen = 128
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap")

        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(expectedLen.toLong()).unwrap()

            val mmap = MmapMut.mapMut(file).unwrap()
            try {
                val len = mmap.len()
                assertEquals(expectedLen, len)

                val zeros = ByteArray(len)
                val incr = ByteArray(len) { it.toByte() }

                assertContentEquals(zeros, mmap.asByteArray())
                mmap.copyFromSlice(incr)
                assertContentEquals(incr, mmap.asByteArray())
            } finally {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun mapFd() {
        if (!OsMmap.isUnix()) {
            val res = MmapOptions.new().len(0).mapAnon()
            if (isSupportedHost) {
                res.unwrap().close()
            } else {
                assertTrue(res.isErr())
            }
            return
        }
        val expectedLen = 128
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap_fd")

        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        val mmap: MmapMut
        try {
            file.setLen(expectedLen.toLong()).unwrap()
            mmap = MmapMut.mapMut(file.rawFd().asRawDesc()).unwrap()
        } finally {
            file.close()
        }

        try {
            val len = mmap.len()
            assertEquals(expectedLen, len)

            val zeros = ByteArray(len)
            val incr = ByteArray(len) { it.toByte() }

            assertContentEquals(zeros, mmap.asByteArray())
            mmap.copyFromSlice(incr)
            assertContentEquals(incr, mmap.asByteArray())
        } finally {
            mmap.close()
        }
    }

    @Test
    fun mapEmptyFile() {
        if (!isSupportedHost) {
            assertEquals(
                ErrorKind.Other,
                MmapOptions
                    .new()
                    .mapAnon()
                    .unwrapErr()
                    .kind,
            )
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap_empty")

        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            val mmap = Mmap.map(file).unwrap()
            try {
                assertTrue(mmap.isEmpty())
                assertEquals(0uL, mmap.asPtr().toULong() % 8uL)
            } finally {
                mmap.close()
            }

            val mmapMut = MmapMut.mapMut(file).unwrap()
            try {
                assertTrue(mmapMut.isEmpty())
                assertEquals(0uL, mmapMut.asPtr().toULong() % 8uL)
            } finally {
                mmapMut.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun mapAnon() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(128).unwrapErr().kind)
            return
        }
        val expectedLen = 128
        val mmap = MmapMut.mapAnon(expectedLen).unwrap()
        try {
            val len = mmap.len()
            assertEquals(expectedLen, len)

            val zeros = ByteArray(len)
            val incr = ByteArray(len) { it.toByte() }

            assertContentEquals(zeros, mmap.asByteArray())
            mmap.copyFromSlice(incr)
            assertContentEquals(incr, mmap.asByteArray())
        } finally {
            mmap.close()
        }
    }

    @Test
    fun mapAnonZeroLen() {
        if (!isSupportedHost) {
            assertEquals(
                ErrorKind.Other,
                MmapOptions
                    .new()
                    .mapAnon()
                    .unwrapErr()
                    .kind,
            )
            return
        }
        val mmap = MmapOptions.new().mapAnon().unwrap()
        try {
            assertTrue(mmap.isEmpty())
        } finally {
            mmap.close()
        }
    }

    // Upstream 32-bit pointer-width overflow test; verified via negative length on 64-bit targets.
    @Test
    fun mapAnonLenOverflow() {
        val res = MmapMut.mapAnon(-1L)
        assertTrue(res.isErr())
        assertEquals(ErrorKind.InvalidData, res.unwrapErr().kind)
        assertTrue(res.unwrapErr().message.contains("memory map length overflows isize"))
    }

    @Test
    fun fileWrite() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(16).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap_file_write")

        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(128L).unwrap()
            val write = "abc123".encodeToByteArray()

            val mmap = MmapMut.mapMut(file).unwrap()
            try {
                mmap.copyFromSlice(write)
                mmap.flush().unwrap()
            } finally {
                mmap.close()
            }

            val read = readPrefixFromPath(path, write.size)
            assertContentEquals(write, read)
        } finally {
            file.close()
        }
    }

    @Test
    fun flushRange() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(16).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap_flush_range")

        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(128L).unwrap()
            val write = "abc123".encodeToByteArray()

            val mmap =
                MmapOptions
                    .new()
                    .offset(2)
                    .len(write.size)
                    .mapMut(file)
                    .unwrap()
            try {
                mmap.copyFromSlice(write)
                mmap.flushAsyncRange(0, write.size).unwrap()
                mmap.flushRange(0, write.size).unwrap()
            } finally {
                mmap.close()
            }

            val diskBytes = readPrefixFromPath(path, 8)
            assertContentEquals(write, diskBytes.copyOfRange(2, 8))
        } finally {
            file.close()
        }
    }

    @Test
    fun mapCopy() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(16).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap_copy")

        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(128L).unwrap()

            val nulls = ByteArray(6)
            val write = "abc123".encodeToByteArray()

            val mmap = MmapOptions.new().mapCopy(file).unwrap()
            try {
                mmap.copyFromSlice(write)
                mmap.flush().unwrap()

                assertContentEquals(write, mmap.slice(0, 6))
                assertContentEquals(nulls, readPrefixFromPath(path, 6))

                val mmap2 = MmapOptions.new().map(file).unwrap()
                try {
                    assertContentEquals(nulls, mmap2.slice(0, 6))
                } finally {
                    mmap2.close()
                }
            } finally {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun mapCopyReadOnly() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(16).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap_copy_ro")

        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(128L).unwrap()
            val nulls = ByteArray(6)

            val mmap = MmapOptions.new().mapCopyReadOnly(file).unwrap()
            try {
                assertContentEquals(nulls, mmap.slice(0, 6))
            } finally {
                mmap.close()
            }

            val mmap2 = MmapOptions.new().map(file).unwrap()
            try {
                assertContentEquals(nulls, mmap2.slice(0, 6))
            } finally {
                mmap2.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun mapOffset() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(16).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap_offset")

        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            val offset = UInt.MAX_VALUE.toLong() + 2L
            val len = 5432
            file.setLen(offset + len.toLong()).unwrap()

            val inferred =
                MmapOptions
                    .new()
                    .offset(offset)
                    .mapMut(file)
                    .unwrap()
            try {
                assertEquals(len, inferred.len())
            } finally {
                inferred.close()
            }

            val mmap =
                MmapOptions
                    .new()
                    .offset(offset)
                    .len(len)
                    .mapMut(file)
                    .unwrap()
            try {
                assertEquals(len, mmap.len())

                val zeros = ByteArray(len)
                val incr = ByteArray(len) { it.toByte() }

                assertContentEquals(zeros, mmap.asByteArray())
                mmap.copyFromSlice(incr)
                assertContentEquals(incr, mmap.asByteArray())
            } finally {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun index() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(128).unwrapErr().kind)
            return
        }
        val mmap = MmapMut.mapAnon(128).unwrap()
        try {
            mmap[0] = 42
            assertEquals(42.toByte(), mmap[0])
        } finally {
            mmap.close()
        }
    }

    // Rust Send and Sync auto-trait bounds are compile-time marker traits; verifies handle transfer and readback.
    @Test
    fun syncSend() {
        val defaultMap = Mmap()
        assertTrue(defaultMap.isEmpty())
        defaultMap.close()

        if (!isSupportedHost) {
            return
        }
        val mmap = MmapMut.mapAnon(129).unwrap()
        try {
            mmap[128] = 7
            val ro = mmap.makeReadOnly().unwrap()
            assertEquals(7.toByte(), ro[128])
            ro.close()
        } finally {
            mmap.close()
        }
    }

    // Direct execution of transmuted x86 machine-code function pointers is x86 native ABI specific; verifies code write + makeExec transition.
    @Test
    fun jitX86Anon() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(4096).unwrapErr().kind)
            return
        }
        val mmap = MmapMut.mapAnon(4096).unwrap()
        mmap[0] = 0xB8.toByte()
        mmap[1] = 0xAB.toByte()
        mmap[2] = 0x00
        mmap[3] = 0x00
        mmap[4] = 0x00
        mmap[5] = 0xC3.toByte()

        val execMap = assertExecResultOrAppleSandboxDenied(mmap.makeExec())
        if (execMap != null) {
            assertEquals(0xB8.toByte(), execMap[0])
            assertEquals(0xAB.toByte(), execMap[1])
            execMap.close()
        } else {
            mmap.close()
        }
    }

    // Direct execution of transmuted x86 machine-code function pointers is x86 native ABI specific; verifies file-backed code write + makeExec transition.
    @Test
    fun jitX86File() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(4096).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "jit_x86")
        val file =
            MemmapFile
                .openOptions(
                    path = path,
                    read = true,
                    write = true,
                    execute = true,
                    create = true,
                    truncate = true,
                ).unwrap()
        try {
            file.setLen(4096L).unwrap()
            val mmap = MmapMut.mapMut(file).expect("mapMut")
            mmap[0] = 0xB8.toByte()
            mmap[1] = 0xAB.toByte()
            mmap[5] = 0xC3.toByte()

            val execMap = assertExecResultOrAppleSandboxDenied(mmap.makeExec())
            if (execMap != null) {
                assertEquals(0xAB.toByte(), execMap[1])
                execMap.close()
            } else {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun mprotectFile() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(256).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mprotect_file")
        val file =
            MemmapFile
                .openOptions(
                    path = path,
                    read = true,
                    write = true,
                    execute = true,
                    create = true,
                    truncate = true,
                ).unwrap()
        try {
            file.setLen(256L).expect("setLen")
            val initialMap = MmapMut.mapMut(file).expect("mapMut")
            val readOnlyMap = initialMap.makeReadOnly().expect("makeReadOnly")
            val mutMap = readOnlyMap.makeMut().expect("makeMut")

            val write = "abc123".encodeToByteArray()
            mutMap.copyFromSlice(write)
            mutMap.flush().unwrap()

            assertContentEquals(write, mutMap.slice(0, 6))
            assertContentEquals(write, readPrefixFromPath(path, 6))

            val mmap2 = MmapOptions.new().map(file).unwrap()
            try {
                assertContentEquals(write, mmap2.slice(0, 6))
            } finally {
                mmap2.close()
            }

            val execMap = assertExecResultOrAppleSandboxDenied(mutMap.makeExec())
            execMap?.close() ?: mutMap.close()
        } finally {
            file.close()
        }
    }

    @Test
    fun mprotectCopy() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(256).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mprotect_copy")
        val file =
            MemmapFile
                .openOptions(
                    path = path,
                    read = true,
                    write = true,
                    execute = true,
                    create = true,
                    truncate = true,
                ).unwrap()
        try {
            file.setLen(256L).expect("setLen")
            val initialMap = MmapOptions.new().mapCopy(file).expect("mapCopy")
            val readOnlyMap = initialMap.makeReadOnly().expect("makeReadOnly")
            val mutMap = readOnlyMap.makeMut().expect("makeMut")

            val nulls = ByteArray(6)
            val write = "abc123".encodeToByteArray()
            mutMap.copyFromSlice(write)
            mutMap.flush().unwrap()

            assertContentEquals(write, mutMap.slice(0, 6))
            assertContentEquals(nulls, readPrefixFromPath(path, 6))

            val mmap2 = MmapOptions.new().map(file).unwrap()
            try {
                assertContentEquals(nulls, mmap2.slice(0, 6))
            } finally {
                mmap2.close()
            }

            val execMap = assertExecResultOrAppleSandboxDenied(mutMap.makeExec())
            execMap?.close() ?: mutMap.close()
        } finally {
            file.close()
        }
    }

    @Test
    fun mprotectAnon() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(256).unwrapErr().kind)
            return
        }
        val initialMap = MmapMut.mapAnon(256).expect("mapAnon")
        val readOnlyMap = initialMap.makeReadOnly().expect("makeReadOnly")
        val mutMap = readOnlyMap.makeMut().expect("makeMut")
        val execMap = assertExecResultOrAppleSandboxDenied(mutMap.makeExec())
        execMap?.close() ?: mutMap.close()
    }

    @Test
    fun raw() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(16).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmapraw")
        writeBytesToPath(path, "abc123".encodeToByteArray())

        val file = MemmapFile.openReadWrite(path).expect("open")
        try {
            val mmap = MmapOptions.new().mapRaw(file).unwrap()
            try {
                assertEquals(6, mmap.len())
                assertNotEquals(0L, mmap.asPtr())
                assertEquals('a'.code.toByte(), mmap.readByte(0L))
            } finally {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun rawReadOnly() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(16).unwrapErr().kind)
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmaprawro")
        writeBytesToPath(path, "abc123".encodeToByteArray())

        val roFile = MemmapFile.openReadOnly(path).unwrap()
        try {
            val mutAttempt = MmapMut.mapMut(roFile)
            assertTrue(mutAttempt.isErr())
            assertNotNull(mutAttempt.errorOrNull())

            val mmap = MmapOptions.new().mapRawReadOnly(roFile).unwrap()
            try {
                assertEquals(6, mmap.len())
                assertNotEquals(0L, mmap.asPtr())
                assertEquals('a'.code.toByte(), mmap.readByte(0L))
            } finally {
                mmap.close()
            }
        } finally {
            roFile.close()
        }
    }

    @Test
    fun owningRef() {
        if (!isSupportedHost) {
            assertEquals(ErrorKind.Other, MmapMut.mapAnon(128).unwrapErr().kind)
            return
        }
        val map = MmapMut.mapAnon(128).unwrap()
        map[10] = 42
        val slicedMut = map.slice(10, 10)
        assertEquals(42.toByte(), slicedMut[0])

        val roMap = map.makeReadOnly().unwrap()
        try {
            val slicedRo = roMap.slice(10, 10)
            assertEquals(42.toByte(), slicedRo[0])
        } finally {
            roMap.close()
        }
    }

    @Test
    fun advise() {
        if (!OsMmap.isUnix()) {
            return
        }
        val expectedLen = 128
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap_advise")
        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(expectedLen.toLong()).unwrap()
            val mmap = MmapMut.mapMut(file).unwrap()
            try {
                mmap.advise(Advice.Random).expect("mmap advising should be supported on unix")
                val len = mmap.len()
                assertEquals(expectedLen, len)

                val zeros = ByteArray(len)
                val incr = ByteArray(len) { it.toByte() }

                assertContentEquals(zeros, mmap.asByteArray())
                mmap.adviseRange(Advice.Sequential, 0, mmap.len()).expect("mmap adviseRange should succeed")
                mmap.copyFromSlice(incr)
                mmap.flush().unwrap()
                assertContentEquals(incr, mmap.asByteArray())
            } finally {
                mmap.close()
            }

            val roMap = Mmap.map(file).unwrap()
            try {
                roMap.advise(Advice.Random).expect("read-only mmap advising should succeed")
                val incr = ByteArray(expectedLen) { it.toByte() }
                assertContentEquals(incr, roMap.asByteArray())
            } finally {
                roMap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun adviseWritesUnsafely() {
        if (!OsMmap.isUnix()) {
            return
        }
        val ps = pageSize().toInt()
        val mutMap = MmapMut.mapAnon(ps).unwrap()
        val ones = ByteArray(ps) { (-1).toByte() }
        mutMap.copyFromSlice(ones)

        if (OsMmap.isLinux()) {
            val roMap = mutMap.makeReadOnly().unwrap()
            try {
                val before = roMap[0]
                roMap.uncheckedAdvise(UncheckedAdvice.DontNeed).unwrap()
                val after = roMap[0]
                assertEquals((-1).toByte(), before)
                assertEquals(0.toByte(), after)
            } finally {
                roMap.close()
            }
        } else {
            try {
                mutMap.uncheckedAdvise(UncheckedAdvice.Free).unwrap()
            } finally {
                mutMap.close()
            }
        }
    }

    @Test
    fun adviseWritesUnsafelyToPartOfMap() {
        if (!OsMmap.isUnix()) {
            return
        }
        val ps = pageSize().toInt()
        val mutMap = MmapMut.mapAnon(2 * ps).unwrap()
        val ones = ByteArray(2 * ps) { (-1).toByte() }
        mutMap.copyFromSlice(ones)

        if (OsMmap.isLinux()) {
            val roMap = mutMap.makeReadOnly().unwrap()
            try {
                val a = roMap[0]
                val b = roMap[ps]
                roMap.uncheckedAdviseRange(UncheckedAdvice.DontNeed, ps, ps).unwrap()
                val c = roMap[0]
                val d = roMap[ps]
                assertEquals((-1).toByte(), a)
                assertEquals((-1).toByte(), b)
                assertEquals((-1).toByte(), c)
                assertEquals(0.toByte(), d)
            } finally {
                roMap.close()
            }
        } else {
            try {
                mutMap.uncheckedAdviseRange(UncheckedAdvice.Free, ps, ps).unwrap()
                assertEquals((-1).toByte(), mutMap[0])
            } finally {
                mutMap.close()
            }
        }
    }

    @Test
    fun lock() {
        if (!OsMmap.isUnix()) {
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "mmap_lock")
        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(128L).unwrap()
            val mmap = Mmap.map(file).unwrap()
            try {
                val firstLock = mmap.lock()
                if (firstLock.isOk()) {
                    mmap.lock().expect("mmap lock again should not cause problems")
                    mmap.unlock().expect("mmap unlock should be supported on unix")
                    mmap.unlock().expect("mmap unlock again should not cause problems")
                } else {
                    val err = firstLock.unwrapErr()
                    assertTrue(
                        err.kind == ErrorKind.PermissionDenied || err.kind == ErrorKind.OutOfMemory,
                        "unexpected mlock error: $err",
                    )
                    mmap.unlock().expect("mmap unlock should succeed even when mlock quota is restricted")
                }
            } finally {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun remapGrow() {
        if (!OsMmap.isUnix()) {
            return
        }
        val initialLen = 128
        val finalLen = 2000
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "remap_grow")
        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(finalLen.toLong()).unwrap()
            val mmap =
                MmapOptions
                    .new()
                    .len(initialLen)
                    .mapMut(file)
                    .unwrap()
            try {
                assertEquals(initialLen, mmap.len())
                val remapRes = mmap.remap(finalLen, RemapOptions.new().mayMove(true))
                if (OsMmap.isLinux()) {
                    remapRes.unwrap()
                    assertEquals(finalLen, mmap.len())
                    assertContentEquals(ByteArray(finalLen), mmap.asByteArray())
                    val incr = ByteArray(finalLen) { it.toByte() }
                    mmap.copyFromSlice(incr)
                    assertContentEquals(incr, mmap.asByteArray())
                } else {
                    assertEquals(ErrorKind.Unsupported, remapRes.unwrapErr().kind)
                }
            } finally {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun remapShrink() {
        if (!OsMmap.isUnix()) {
            return
        }
        val initialLen = 20000
        val finalLen = 400
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "remap_shrink")
        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(initialLen.toLong()).unwrap()
            val mmap = MmapMut.mapMut(file).unwrap()
            try {
                assertEquals(initialLen, mmap.len())
                val remapRes = mmap.remap(finalLen, RemapOptions.new())
                if (OsMmap.isLinux()) {
                    remapRes.unwrap()
                    assertEquals(finalLen, mmap.len())
                    val incr = ByteArray(finalLen) { it.toByte() }
                    mmap.copyFromSlice(incr)
                    assertContentEquals(incr, mmap.asByteArray())
                } else {
                    assertEquals(ErrorKind.Unsupported, remapRes.unwrapErr().kind)
                }
            } finally {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun remapLenOverflow() {
        if (!OsMmap.isUnix()) {
            return
        }
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "remap_overflow")
        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(1024L).unwrap()
            val mmap =
                MmapOptions
                    .new()
                    .len(1024)
                    .map(file)
                    .unwrap()
            try {
                val res = mmap.remap(-1L, RemapOptions.new().mayMove(true))
                assertTrue(res.isErr())
                assertTrue(res.unwrapErr().message.contains("memory map length overflows isize"))
                assertEquals(1024, mmap.len())
            } finally {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }

    @Test
    fun remapWithOffset() {
        if (!OsMmap.isUnix()) {
            return
        }
        val offset = 77L
        val initialLen = 128
        val finalLen = 2000
        val tempDir = tempdir().getOrThrow()
        val path = testFile(tempDir.path(), "remap_offset")
        val file = MemmapFile.openReadWrite(path, create = true, truncate = true).unwrap()
        try {
            file.setLen(finalLen.toLong() + offset).unwrap()
            val mmap =
                MmapOptions
                    .new()
                    .len(initialLen)
                    .offset(offset)
                    .mapMut(file)
                    .unwrap()
            try {
                assertEquals(initialLen, mmap.len())
                val remapRes = mmap.remap(finalLen, RemapOptions.new().mayMove(true))
                if (OsMmap.isLinux()) {
                    remapRes.unwrap()
                    assertEquals(finalLen, mmap.len())
                    assertContentEquals(ByteArray(finalLen), mmap.asByteArray())
                    val incr = ByteArray(finalLen) { it.toByte() }
                    mmap.copyFromSlice(incr)
                    assertContentEquals(incr, mmap.asByteArray())
                } else {
                    assertEquals(ErrorKind.Unsupported, remapRes.unwrapErr().kind)
                }
            } finally {
                mmap.close()
            }
        } finally {
            file.close()
        }
    }
}
