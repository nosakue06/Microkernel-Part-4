public class MemoryAccessViolation extends Exception {

    /*
     * this exception occurs when UserProcess
     * attempts to access virtual memory address
     * that doesn't have a valid physical mapping
     */

    public MemoryAccessViolation(String message) {

        /*
         * it passes the error message to java's exception
         * constructor
         */
        super(message);
    }

    /*
     * this constructor enables us to report
     * exact virtual address that caused memory
     * access violation
     */
    public MemoryAccessViolation(int virtualAddress) {

        super(
                "Memory access violation at virtual address:"
                        + virtualAddress
        );
    }
}
