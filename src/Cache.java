public class Cache {

    /*
     * next level in memory hierarchy
     *
     * for L1, this'll be L2
     * for L2, this'll be L3
     * for L3, this'll be MainMemory
     */
    private final Cache nextCache;
    private final Memory mainMemory;

    // # of cache lines
    private final int numberOfLines;

    // # of ways in each set
    private final int associativity;

    // # of sets
    private final int numberOfSets;

    // it stores all cache lines
    private final CacheLine[] lines;

    /*
     * each set has its own replacement counter
     */
    private final int[] replacementCounters;

    /*
     * constructor for cache whose next level
     * is another cache
     */
    public Cache(
            int numberOfLines,
            int associativity,
            Cache nextCache) {

        this(numberOfLines, associativity,
                nextCache, null);
    }

    /*
     * this constructor is for the last cache level,
     * which connects directly to MainMemory
     */
    public Cache(
            int numberOfLines,
            int associativity,
            Memory mainMemory) {

        this(numberOfLines, associativity,
                null, mainMemory);
    }

    /*
     * this is a shared constructor
     */
    public Cache(
            int numberOfLines,
            int associativity,
            Cache nextCache,
            Memory mainMemory) {

        if (numberOfLines <= 0 ||
                associativity <= 0 ||
                numberOfLines % associativity != 0) {

            throw new IllegalArgumentException(
                    "Invalid cache configuration"
            );
        }

        if ((nextCache == null) == (mainMemory == null)) {
            throw new IllegalArgumentException(
                    "Exactly one next level is required"
            );
        }

        this.numberOfLines = numberOfLines;
        this.associativity = associativity;
        this.numberOfSets =
                numberOfLines / associativity;

        this.nextCache = nextCache;
        this.mainMemory = mainMemory;

        this.lines = new CacheLine[numberOfLines];

        for (int i = 0; i < lines.length; i++) {
            lines[i] = new CacheLine();
        }

        this.replacementCounters =
                new int[numberOfSets];

    }

    /*
     * it determines which set contains a physical
     * cache-line address
     */
    private int getSetIndex(int baseAddress) {

        int lineNumber =
                baseAddress / Memory.CACHE_LINE_SIZE;

        return lineNumber % numberOfSets;
    }

    /*
     * it finds a cache line containing the requested
     * physical base address
     */
    private CacheLine findLine(int baseAddress) {

        int setIndex = getSetIndex(baseAddress);

        int start = setIndex * associativity;

        for (int way = 0; way < associativity; way++) {

            CacheLine line = lines[start + way];

            if (line.isValid() &&
                    line.getBaseAddress() == baseAddress) {

                return line;
            }
        }

        return null;
    }

    /*
     * it reads an entire cache line from the next level
     */
    private int[] loadFromNextLevel(int baseAddress) {

        if (nextCache != null) {
            return nextCache.loadLine(baseAddress);
        }

        return mainMemory.loadLine(baseAddress);
    }

    /*
     * it writes an entire cache line to next level
     */
    private void storeToNextLevel(
            int baseAddress,
            int[] data) {

        if (nextCache != null) {
            nextCache.storeLine(baseAddress, data);
        } else {
            mainMemory.storeLine(baseAddress, data);
        }
    }

    /*
     * it finds or load cache line that contains
     * the requested address
     */
    private CacheLine getOrLoadLine(int baseAddress) {

        CacheLine existing = findLine(baseAddress);

        if (existing != null) {
            return existing;
        }

        int setIndex = getSetIndex(baseAddress);
        int start = setIndex * associativity;

        CacheLine victim = null;

        /*
         * it prefers an unused cache line
         */
        for (int way = 0; way < associativity; way++) {

            CacheLine candidate = lines[start + way];

            if (!candidate.isValid()) {
                victim = candidate;
                break;
            }
        }

        /*
         * if set is full, choose the next victim with
         * the use of round-robin
         */
        if (victim == null) {

            int way = replacementCounters[setIndex];

            victim = lines[start + way];

            replacementCounters[setIndex] =
                    (way + 1) % associativity;
        }

        /*
         * it writes back dirty data before replacing
         * victim
         */
        if (victim.isValid() && victim.isDirty()) {

            storeToNextLevel(
                    victim.getBaseAddress(),
                    victim.getData()
            );
        }

        /*
         * it fetches requested line from next level
         */
        int[] data = loadFromNextLevel(baseAddress);

        victim.setLine(baseAddress, data);

        return victim;
    }

    /*
     * load one integer using physical address
     *
     * the hardware will call this on L1
     */
    public int load(int physicalAddress) {

        int baseAddress =
                physicalAddress -
                (physicalAddress % Memory.CACHE_LINE_SIZE);

        int offset =
                physicalAddress % Memory.CACHE_LINE_SIZE;

        CacheLine line = getOrLoadLine(baseAddress);

        return line.read(offset);
    }

    /*
     * it stores integer using physical address
     */
    public void store(int physicalAddress, int value) {

        int baseAddress =
                physicalAddress -
                (physicalAddress % Memory.CACHE_LINE_SIZE);

        int offset =
                physicalAddress % Memory.CACHE_LINE_SIZE;

        CacheLine line = getOrLoadLine(baseAddress);

        line.write(offset, value);
    }

    /*
     * it loads an entire cache line
     *
     * used by cache level above this one
     */
    public int[] loadLine(int baseAddress) {

        validateBaseAddress(baseAddress);

        return getOrLoadLine(baseAddress).getData();
    }

    /*
     * it stores an entire cache line
     *
     * used when cache above writes back a dirty line
     */
    public void storeLine(
            int baseAddress,
            int[] data) {

        validateBaseAddress(baseAddress);

        if (data == null ||
                data.length != Memory.CACHE_LINE_SIZE) {

            throw new IllegalArgumentException(
                    "Invalid cache line data"
            );
        }

        CacheLine line = getOrLoadLine(baseAddress);

        /*
         * it replaces contents and mark dirty
         *
         * individual writes was used so the CacheLine dirty
         * flag becomes true
         */
        for (int i = 0; i < data.length; i++) {
            line.write(i, data[i]);
        }
    }

    /*
     * it writes all dirty lines to next level
     */
    public void flush() {

        for (CacheLine line : lines) {

            if (line.isValid() && line.isDirty()) {

                /*
                 * write modified data to
                 * next cache level
                 */
                storeToNextLevel(
                        line.getBaseAddress(),
                        line.getData()
                );

                /*
                 * modified data has now been written
                 * back
                 */
                line.markClean();
            }
        }

        /*
         * flush the lower levels afterward
         */
        if (nextCache != null) {
            nextCache.flush();
        }
    }

    /*
     * it clears every cache line
     *
     * the hardware will flush before clearing
     */
    public void clear() {

        for (CacheLine line : lines) {
            line.invalidate();
        }

        for (int i = 0; i < replacementCounters.length; i++) {
            replacementCounters[i] = 0;
        }
    }

    /*
     * it validates cache-line alignment
     */
    private void validateBaseAddress(int baseAddress) {

        if (baseAddress < 0 ||
                baseAddress % Memory.CACHE_LINE_SIZE != 0) {

            throw new IllegalArgumentException(
                    "Invalid cache-line address: "
                            + baseAddress
            );
        }
    }
}
