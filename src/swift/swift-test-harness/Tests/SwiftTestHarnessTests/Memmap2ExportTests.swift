import Foundation
import Testing
import Memmap2

@Suite("Memmap2 Swift Export Behavioral Tests")
struct Memmap2ExportTests {
    @Test func anonymousMappingReadWriteAndProtectionTransitions() throws {
        let anonOutcome = MmapMut.Companion.shared.mapAnon(len: Int32(64))
        #expect(anonOutcome.isSuccess)
        let mmapMut = try #require(anonOutcome.getOrNull())
        #expect(mmapMut.len() == 64)
        #expect(!mmapMut.isEmpty())
        #expect(mmapMut.asPtr() != 0)

        mmapMut.set(index: Int32(0), value: Int8(42))
        mmapMut.set(index: Int32(63), value: Int8(99))
        #expect(mmapMut.get(index: Int32(0)) == 42)
        #expect(mmapMut.get(index: Int32(63)) == 99)

        let adviseOutcome = mmapMut.advise(advice: .Random)
        #expect(adviseOutcome.isSuccess)

        let roOutcome = mmapMut.makeReadOnly()
        #expect(roOutcome.isSuccess)
        let mmapRo = try #require(roOutcome.getOrNull())
        #expect(mmapRo.get(index: Int32(0)) == 42)
        #expect(mmapRo.get(index: Int32(63)) == 99)

        let mutAgainOutcome = mmapRo.makeMut()
        #expect(mutAgainOutcome.isSuccess)
        let mmapMutAgain = try #require(mutAgainOutcome.getOrNull())
        mmapMutAgain.set(index: Int32(1), value: Int8(7))
        #expect(mmapMutAgain.get(index: Int32(1)) == 7)
        mmapMutAgain.close()
    }

    @Test func fileBackedMappingCopyOnWriteAndRawView() throws {
        let tempUrl = FileManager.default.temporaryDirectory
            .appendingPathComponent("memmap2-swift-\(UUID().uuidString).bin")
        defer {
            try? FileManager.default.removeItem(at: tempUrl)
        }

        let fileOutcome = MemmapFile.Companion.shared.openReadWrite(
            path: tempUrl.path,
            create: true,
            truncate: true
        )
        #expect(fileOutcome.isSuccess)
        let file = try #require(fileOutcome.getOrNull())
        #expect(file.setLen(len: Int64(32)).isSuccess)

        let mutOutcome = MmapMut.Companion.shared.mapMut(file: file)
        #expect(mutOutcome.isSuccess)
        let mutMap = try #require(mutOutcome.getOrNull())
        mutMap.set(index: Int32(0), value: Int8(65))
        mutMap.set(index: Int32(1), value: Int8(66))
        mutMap.set(index: Int32(2), value: Int8(67))
        #expect(mutMap.flush().isSuccess)
        mutMap.close()

        let copyOutcome = MmapOptions.Companion.shared.new().mapCopy(file: file)
        #expect(copyOutcome.isSuccess)
        let copyMap = try #require(copyOutcome.getOrNull())
        copyMap.set(index: Int32(0), value: Int8(90))
        #expect(copyMap.get(index: Int32(0)) == 90)

        let roOutcome = Mmap.Companion.shared.map(file: file)
        #expect(roOutcome.isSuccess)
        let roMap = try #require(roOutcome.getOrNull())
        #expect(roMap.get(index: Int32(0)) == 65)
        #expect(roMap.get(index: Int32(1)) == 66)
        #expect(roMap.get(index: Int32(2)) == 67)
        roMap.close()
        copyMap.close()

        let rawOutcome = MmapRaw.Companion.shared.mapRawReadOnly(file: file)
        #expect(rawOutcome.isSuccess)
        let rawMap = try #require(rawOutcome.getOrNull())
        #expect(rawMap.len() == 32)
        #expect(rawMap.readByte(offset: Int64(0)) == 65)
        rawMap.close()
        file.close()
    }

    @Test func errorKindsAndOptionsValidation() throws {
        #expect(Advice.Normal.value == 0)
        #expect(UncheckedAdvice.DontNeed.value == 4)
        #expect(RemapOptions.Companion.shared.new().mayMove(mayMove: true).isMayMove())

        let overflow = MmapMut.Companion.shared.mapAnon(len: Int64(-1))
        #expect(overflow.isFailure)
        let err = try #require(overflow.errorOrNull())
        #expect(err.kind == .InvalidData)

        let missing = Mmap.Companion.shared.mapPath(path: "/nonexistent/memmap2-swift-\(UUID().uuidString)")
        #expect(missing.isFailure)
        let missingErr = try #require(missing.errorOrNull())
        #expect(missingErr.kind == .NotFound)
    }
}
