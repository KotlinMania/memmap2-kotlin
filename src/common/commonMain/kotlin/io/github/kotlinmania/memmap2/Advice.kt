// port-lint: source advice.rs
package io.github.kotlinmania.memmap2

import io.github.kotlinmania.memmap2.unix.unixHostKind

/**
 * Values supported by [Mmap.advise], [MmapMut.advise], and [MmapRaw.advise].
 */
public enum class Advice(
    public val value: Int,
) {
    /**
     * No special treatment. This is the default.
     */
    Normal(0),

    /**
     * Expect page references in random order.
     */
    Random(1),

    /**
     * Expect page references in sequential order.
     */
    Sequential(2),

    /**
     * Expect access in the near future.
     */
    WillNeed(3),

    /**
     * Linux only: do not make the pages in this range available to the child after a fork.
     */
    DontFork(10),

    /**
     * Linux only: undo the effect of [DontFork], restoring default inheritance across fork.
     */
    DoFork(11),

    /**
     * Linux only: enable Kernel Samepage Merging for the pages in the range.
     */
    Mergeable(12),

    /**
     * Linux only: undo the effect of an earlier [Mergeable] operation.
     */
    Unmergeable(13),

    /**
     * Linux only: enable Transparent Huge Pages for pages in the range.
     */
    HugePage(14),

    /**
     * Linux only: ensure memory in the address range is not backed by transparent hugepages.
     */
    NoHugePage(15),

    /**
     * Linux only: exclude pages in the range from a core dump.
     */
    DontDump(16),

    /**
     * Linux only: undo the effect of an earlier [DontDump].
     */
    DoDump(17),

    /**
     * Linux only: poison the pages in the range and handle subsequent references like corruption.
     */
    HwPoison(100),

    /**
     * Linux only: populate page tables readable, faulting in all pages in the range.
     */
    PopulateRead(22),

    /**
     * Linux only: populate page tables writable, faulting in all pages in the range.
     */
    PopulateWrite(23),

    /**
     * Darwin only: request wired pages in this range be zeroed out when deallocated without unwiring.
     */
    ZeroWiredPages(6),
}

/**
 * Values supported by [Mmap.uncheckedAdvise], [MmapMut.uncheckedAdvise], and [MmapRaw.uncheckedAdvise].
 */
public enum class UncheckedAdvice(
    public val value: Int,
) {
    /**
     * Do not expect access in the near future.
     */
    DontNeed(4),

    /**
     * The application no longer requires the pages in the range (Darwin code 5, Linux code 8).
     */
    Free(if (unixHostKind() == 2) 5 else 8),

    /**
     * Linux only: free up a given range of pages and its associated backing store.
     */
    Remove(9),

    /**
     * Darwin only: behaves like [Free], while accounting freed pages in process RSS.
     */
    FreeReusable(7),

    /**
     * Darwin only: marks a memory region previously freed by [FreeReusable] as non-reusable.
     */
    FreeReuse(8),
}
