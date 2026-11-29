#if canImport(Testing)
import Testing
import Memmap2

@Suite("Memmap2 Module Smoke Tests")
struct Memmap2ModuleSmokeTests {
    @Test("Memmap2 swift module imported cleanly")
    func testSwiftModuleLoads() throws {
        let empty = Mmap()
        #expect(empty.isEmpty())
        empty.close()
    }
}
#elseif canImport(XCTest)
import XCTest
import Memmap2

final class Memmap2ModuleSmokeTests: XCTestCase {
    func testSwiftModuleLoads() throws {
        let empty = Mmap()
        XCTAssertTrue(empty.isEmpty())
        empty.close()
    }
}
#endif
