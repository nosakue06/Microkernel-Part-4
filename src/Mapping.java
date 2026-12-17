public class Mapping {

    /*
     * it's the starting virtual address
     * of a memory page
     */
    private final int virtualAddress;

    /*
     * the starting physical address of
     * corresponding memory page
     */
    private final int physicalAddress;

    public Mapping(
            int virtualAddress,
            int physicalAddress) {

        /*
         * the memory mappings must begin
         * at those page-aligned addresses.
         */
        if (virtualAddress < 0 ||
                physicalAddress < 0 ||
                virtualAddress % Memory.BLOCK_SIZE != 0 ||
                physicalAddress % Memory.BLOCK_SIZE != 0) {

            throw new IllegalArgumentException(
                    "Memory mappings must be page aligned"
            );
        }

        this.virtualAddress = virtualAddress;
        this.physicalAddress = physicalAddress;
    }

    /*
     * it returns virtual page's
     * starting address
     */
    public int getVirtualAddress() {
        return virtualAddress;
    }

    /*
     * it returns physical page's
     * starting address
     */
    public int getPhysicalAddress() {
        return physicalAddress;
    }
}
