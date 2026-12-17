import java.util.ArrayList;
import java.util.LinkedList;

public class PCB {

    /*
     * it describes why a process can or cannot
     * currently run
     */
    public enum ProcessState {
        Runnable,
        Running,
        InboxEmpty,
        OutboxFull,
        QuantumExpired
    }

    /*
     * it keeps track of next available process ID (PID)
     *
     * the first PCB created receives PID 0
     */
    private static int nextPid = 0;

    /*
     * the unique ID that is
     * assigned to this process
     */
    private final int pid;

    /*
     * the actual process represented
     * by this PCB
     */
    private final Process process;

    /*
     * this tracks current scheduling state of
     * this process
     */
    private ProcessState processState;

    /*
     * it stores messages that couldn't immediately
     * be delivered because the recipient's inbox was full
     */
    private final LinkedList<Message> messageBacklog;

    /*
     * it stores all memory allocations
     * that belongs to this process
     *
     * each allocation contains starting
     * virtual address and physical pages
     */
    private final ArrayList<Allocation> allocations;

    /*
     * it tracks next available virtual address for the process
     */
    private int nextVirtualAddress;

    /*
     * it creates a PCB for given process
     */

    public PCB(Process process) {

        /*
         * this stores the process associated
         * with this PCB
         */
        this.process = process;

        /*
         * it assigns a unique PID, then
         * increment nextPid
         */
        this.pid = nextPid++;

        /*
         * newly created processes begin in
         * Runnable state
         */
        this.processState = ProcessState.Runnable;

        /*
         * it starts with an empty backlog of
         * undelivered messages
         */
        this.messageBacklog = new LinkedList<>();

        /*
         * it's a new process that initially has
         * no memory allocations
         */
        this.allocations = new ArrayList<>();

        /*
         * the virtual memory allocation
         * begins at address 0
         */
        this.nextVirtualAddress = 0;
    }

    /*
     * it returns this process's unique PID
     */
    public int getPid() {
        return pid;
    }

    /*
     * it returns the process associated with the PCB
     */
    public Process getProcess() {
        return process;
    }

    /*
     * returns current scheduling state
     */
    public ProcessState getProcessState() {
        return processState;
    }

    /*
     * it changes current scheduling state
     */
    public void setProcessState(
            ProcessState processState) {

        this.processState = processState;
    }

    /*
     * it returns the list of messages
     * waiting to be delivered
     */
    public LinkedList<Message> getMessageBacklog() {
        return messageBacklog;
    }

    /*
     * it adds a new memory allocation
     *
     * kernel supplies physical page
     * numbers assigned to this process
     *
     * it returns starting virtual address
     * of new allocation
     */
    public int addAllocation(int[] physicalPages) {

        /*
         * it records where new allocation begins
         * in virtual memory
         */
        int startingAddress = nextVirtualAddress;

        /*
         * it creates an allocation object
         * which contains the virtual address
         * and assigned physical pages
         */
        Allocation allocation = new Allocation(
                startingAddress,
                physicalPages
        );

        /*
         * it stores allocation in PCB
         */
        allocations.add(allocation);

        /*
         * it advances the next available virtual address
         *
         * ex: 3 pages x 4096 integers = 12288 address positions
         */
        nextVirtualAddress +=
                physicalPages.length * Memory.BLOCK_SIZE;

        /*
         * it returns beginning of allocated virtual memory
         */
        return startingAddress;
    }

    /*
     * it finds an existing allocation
     * which uses its starting virtual address
     */
    public Allocation findAllocation(
            int virtualAddress) {

        for (Allocation allocation : allocations) {

            if (allocation.getVirtualAddress()
                    == virtualAddress) {

                return allocation;
            }
        }

        /*
         * there is no allocation that begins
         * at the requested address
         */
        return null;
    }

    /*
     * it removes an allocation from PCB
     *
     * the Kernel will separately release
     * its physical pages
     */
    public boolean removeAllocation(
            int virtualAddress) {

        Allocation allocation =
                findAllocation(virtualAddress);

        if (allocation == null) {
            return false;
        }

        return allocations.remove(allocation);
    }

    /*
     * it returns a copy of the allocations
     * that belongs to this process
     */
    public ArrayList<Allocation> getAllocations() {

        return new ArrayList<>(allocations);
    }

    /*
     * it converts all memory allocations
     * into virtual-to-physical mappings
     *
     * each allocated physical page does
     * produce one mapping object
     */
    public Mapping[] generateMappings() {

        /*
         * it stores the generated mappings
         */
        ArrayList<Mapping> mappings =
                new ArrayList<>();

        /*
         * it examines every allocation
         * that belongs to this process
         */
        for (Allocation allocation : allocations) {

            /*
             * it starts virtual address
             * of this allocation
             */
            int startingVirtualAddress =
                    allocation.getVirtualAddress();

            /*
             * the physical page numbers that are
             * assigned to this allocation
             */
            int[] pages = allocation.getPages();

            /*
             * it creates one mapping per page
             */
            for (int i = 0; i < pages.length; i++) {

                /*
                 * it calculates virtual address
                 * of page
                 */
                int virtualAddress =
                        startingVirtualAddress
                        + i * Memory.BLOCK_SIZE;

                /*
                 * it converts physical page
                 * number into physical address
                 */
                int physicalAddress =
                        pages[i] * Memory.BLOCK_SIZE;

                /*
                 * it creates and stores the mapping
                 */
                Mapping mapping = new Mapping(
                        virtualAddress,
                        physicalAddress
                );

                mappings.add(mapping);
            }
        }

        /*
         * it converts the ArrayList into
         * a Mapping array
         */
        return mappings.toArray(new Mapping[0]);
    }
}
