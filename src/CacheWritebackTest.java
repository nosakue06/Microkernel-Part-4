public class CacheWritebackTest {

    public static void main(String[] args) {

        /*
         * create separate simulated memory
         * and cache hierarchy for testing
         */
        Memory memory = new Memory();

        Cache l3 = new Cache(64, 1, memory);
        Cache l2 = new Cache(32, 2, l3);
        Cache l1 = new Cache(8, 8, l2);

        /*
         * TEST 1:
         * writes value through L1
         */
        int address = 0;
        int expected = 12345;

        l1.store(address, expected);

        /*
         * flush all dirty cache lines down to the
         * MainMemory
         */
        l1.flush();

        /*
         * it reads directly from MainMemory
         */
        int[] memoryLine = memory.loadLine(0);

        System.out.println(
                "CacheWritebackTest: Memory value = "
                        + memoryLine[0]
        );

        System.out.println(
                "CacheWritebackTest: Flush passed = "
                        + (memoryLine[0] == expected)
        );

        /*
         * TEST 2:
         * it forces L3 collisions
         *
         * with 64 direct-mapped lines,
         * addresses are separated by 64 cache lines
         * map to same L3 index
         */
        int stride =
                64 * Memory.CACHE_LINE_SIZE;

        for (int i = 0; i < 10; i++) {

            int testAddress = i * stride;

            l1.store(testAddress, 2000 + i);
        }

        /*
         * it flushes again after replacements
         */
        l1.flush();

        /*
         * it checks that all written values reached
         * MainMemory
         */
        boolean allMatch = true;

        for (int i  = 0; i < 10; i++) {

            int testAddress = i * stride;

            int[] line = memory.loadLine(testAddress);

            if (line[0] != 2000 + i) {

                allMatch = false;

                System.out.println(
                        "CacheWritebackTest: Mismatch at "
                                + testAddress
                );
            }
        }

        System.out.println(
                "CacheWritebackTest: Collision test passed = "
                        + allMatch
        );
    }
}
