import java.util.Arrays;

public class Allocation {

    /*
     * starting virtual address of allocation
     */
    private final int virtualAddress;

    /*
     * the physical page numbers assigned
     * to the allocation
     */
    private final int[] pages;

    public Allocation(int virtualAddress, int[] pages) {

        if (virtualAddress < 0 ||
                virtualAddress % Memory.BLOCK_SIZE != 0) {

            throw new IllegalArgumentException(
                    "Allocation address must be page aligned"
            );
        }

        if (pages == null || pages.length == 0) {

            throw new IllegalArgumentException(
                    "Allocation must contain at least one page"
            );
        }

        this.virtualAddress = virtualAddress;

        /*
         * it stores a copy of the physical page numbers
         */
        this.pages = Arrays.copyOf(
                pages,
                pages.length
        );
    }

    public int getVirtualAddress() {
        return virtualAddress;
    }

    /*
     * it returns a copy so callers can't
     * modify the allocation's page numbers.
     */
    public int[] getPages() {
        return Arrays.copyOf(pages, pages.length);
    }
}
