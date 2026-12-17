import java.util.Arrays;

public class Memory {

    /*
     * # of integers in one memory block
     *
     * this'll also be the page size
     * when implementing memory allocation
     *
     */
    public static final int BLOCK_SIZE = 4096;

    /*
     * total # of blocks in memory
     */
    public static final int NUMBER_OF_BLOCKS = 100;

    /*
     * each cache line holds 8 integers
     */
    public static final int CACHE_LINE_SIZE = 8;

    /*
     * it's a simulated physical memory
     *
     * each element represents one integer
     * at physical memory address
     */
    private final int[] memory;

    public Memory() {

        /*
         * allocate simulated memory
         *
         * 100 blocks x 4096 integers
         */
        memory = new int[
               BLOCK_SIZE * NUMBER_OF_BLOCKS
        ];
    }

    /*
     * read entire cache line from memory
     */
    public int[] loadLine(int baseAddress) {

        validateAddress(baseAddress);

        /*
         * return copy of requested cache line
         */
        return Arrays.copyOfRange(
                memory,
                baseAddress,
                baseAddress + CACHE_LINE_SIZE
        );
    }

    /*
     * write entire cache line into memory
     */
    public void storeLine(
            int baseAddress,
            int[] value) {

        validateAddress(baseAddress);

        /*
         * a store must contain exactly
         * one cache line of integers
         */
        if (value == null ||
                value.length != CACHE_LINE_SIZE) {

            throw new IllegalArgumentException(
                    "Cache line must contain exactly "
                            + CACHE_LINE_SIZE
                            + " integers"
            );
        }

        /*
         * it copies supplied integers into
         * physical memory
         */
        System.arraycopy(
                value,
                0,
                memory,
                baseAddress,
                CACHE_LINE_SIZE
        );
    }

    /*
     * check that physical address is
     * valid and cache-line aligned
     */
    private void validateAddress(int baseAddress) {

        /*
         * a cache line must begin at address divisible
         * by its size
         */
        if (baseAddress < 0 ||
                baseAddress % CACHE_LINE_SIZE != 0) {

            throw new IllegalArgumentException(
                    "Invalid or unaligned memory address: "
                            + baseAddress
            );
        }

        /*
         * entire cache line must fit inside physical memory
         */
        if (baseAddress >
                memory.length - CACHE_LINE_SIZE) {

            throw new IllegalArgumentException(
                    "Memory address is out of bounds: "
                            + baseAddress
            );
        }
    }
}
