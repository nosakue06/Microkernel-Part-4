import java.util.Arrays;

public class CacheLine {

    /*
     * physical starting address of data stored
     * in cache line
     */
    private int baseAddress;

    /*
     * it stores one cache line of integers
     *
     * cache line size = 8 integers
     */
    private int[] data;

    /*
     * indicates whether cache line currently
     * contains valid data
     */
    private boolean valid;

    /*
     * it indicates whether cached data
     * has been modified
     *
     * dirty data must be written back
     * before cache line is replaced
     */
    private boolean dirty;

    public CacheLine() {

        // no valid memory address initially
        this.baseAddress = -1;

        // allocate space for just one cache line
        this.data = new int[Memory.CACHE_LINE_SIZE];

        // the newly created cache lines are empty
        this.valid = false;

        // there isn't any data that has been modified yet
        this.dirty = false;
    }

    // return physical base address
    public int getBaseAddress() {
        return baseAddress;
    }

    // return copy of cached data
    public int[] getData() {
        return Arrays.copyOf(data, data.length);
    }

    // it checks whether line contains valid data
    public boolean isValid() {
        return valid;
    }

    // check whether the line has already been modified
    public boolean isDirty() {
        return dirty;
    }
    /*
     * mark cache line as clean after modified
     * data has been written to next memory level
     */
    public void markClean() {
        dirty = false;
    }

    /*
     * replace contents of this cache line
     *
     * newly loaded data is clean because it does
     * match the next memory level
     */
    public void setLine(int baseAddress, int[] newData) {

        if (newData == null ||
                newData.length != Memory.CACHE_LINE_SIZE) {

            throw new IllegalArgumentException(
                    "Invalid cache line data"
            );
        }

        this.baseAddress = baseAddress;

        this.data = Arrays.copyOf(
                newData,
                newData.length
        );

        this.valid = true;
        this.dirty = false;
    }

    /*
     * read one integer from cache line
     *
     * offset identifies integer's position
     * within the line
     */
    public int read(int offset) {

        if (!valid ||
                offset < 0 ||
                offset >= data.length) {

            throw new IllegalArgumentException(
                    "Invalid cache line read"
            );
        }

        return data[offset];
    }

    /*
     * write one integer into cache line
     *
     * the line considers to be "dirty" because its data
     * no longer necessarily matches memory
     */
    public void write(int offset, int value) {

        if (!valid ||
                offset < 0 ||
                offset >= data.length) {

            throw new IllegalArgumentException(
                    "Invalid cache line write"
            );
        }

        data[offset] = value;

        // this line needs writeback
        dirty = true;
    }

    /*
     * it marks the cache line as invalid
     *
     * cache must write back dirty data before
     * calling this method
     */
    public void invalidate() {

        valid = false;
        dirty = false;
        baseAddress = -1;
    }
}
