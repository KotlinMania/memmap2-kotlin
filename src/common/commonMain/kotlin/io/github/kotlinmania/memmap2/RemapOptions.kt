package io.github.kotlinmania.memmap2

/**
 * Options for [Mmap.remap], [MmapMut.remap], and [MmapRaw.remap].
 */
public class RemapOptions(
    private var mayMoveValue: Boolean = false,
) {
    /**
     * Controls whether the memory map can be moved if it cannot be resized in place.
     */
    public fun mayMove(mayMove: Boolean = true): RemapOptions {
        mayMoveValue = mayMove
        return this
    }

    public fun isMayMove(): Boolean = mayMoveValue

    public fun clone(): RemapOptions = RemapOptions(mayMoveValue = mayMoveValue)

    internal fun intoFlags(): Int =
        if (mayMoveValue) {
            1
        } else {
            0
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RemapOptions) return false
        return mayMoveValue == other.mayMoveValue
    }

    override fun hashCode(): Int = mayMoveValue.hashCode()

    override fun toString(): String = "RemapOptions(mayMove=$mayMoveValue)"

    public companion object {
        /**
         * Creates a new set of options for resizing a memory map.
         */
        public fun new(): RemapOptions = RemapOptions()
    }
}
