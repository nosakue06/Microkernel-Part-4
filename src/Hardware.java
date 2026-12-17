import java.util.concurrent.ConcurrentHashMap;

public class Hardware {

    /*
     * hardware is considered to be a singleton
     *
     * only one hardware object should exist
     * in entire microkernel
     */
    private static final Hardware INSTANCE = new Hardware();

    /*
     * the cache configurations which are required
     * by the assignment
     */
    private static final int L1_LINES = 8;
    private static final int L2_LINES = 32;
    private static final int L3_LINES = 64;

    /*
     * the number of ways per cache set
     *
     * L1: fully associative
     * L2: 2-way set associative
     * L3: direct mapped
     */
    private static final int L1_WAYS  = 8;
    private static final int L2_WAYS  = 2;
    private static final int L3_WAYS  = 1;

    /*
     * the TLB which contains two entries
     */
    private static final int TLB_SIZE = 2;

    // simulated main memory
    private final Memory mainMemory;

    // three cache levels
    private final Cache l1;
    private final Cache l2;
    private final Cache l3;

    /*
     * that's the active process's virtual-to-physical
     * address mappings
     */
    private Mapping[] mappings;

    /*
     * TLB caches recently used mappings
     */
    private final Mapping[] tlb;

    /*
     * round-robin replacement position for TLB
     */
     private int nextTlbVictim;

    /*
     * it tracks which UserProcess is currently authorized
     * to access simulated memory
     */
    private int activeProcessPid = -1;

    /*
     * it associates each java UserProcess thread with
     * its own process ID
     */
    private final ConcurrentHashMap<Thread, Integer>
            processThreadIds = new ConcurrentHashMap<>();


     /*
      * the private constructor prevents other
      * classes from creating those Hardware objects
      */
    private Hardware() {

        // it creates simulated physical memory
        mainMemory = new Memory();

        /*
         * it constructs cache hierarchy from
         * bottom upward
         */
        l3 = new Cache(
                L3_LINES,
                L3_WAYS,
                mainMemory
        );

        l2 = new Cache(
                L2_LINES,
                L2_WAYS,
                l3
        );

        l1 = new Cache(
                L1_LINES,
                L1_WAYS,
                l2
        );

        /*
         * initially, there's no active
         * virtual-to-physical mappings
         */
        mappings = new Mapping[0];

        // initialize TLB
        tlb = new Mapping[TLB_SIZE];

        nextTlbVictim = 0;
    }

    /*
     * it returns one Hardware instance
     */
    public static Hardware getInstance() {
        return INSTANCE;
    }

    /*
     * register java thread that belongs to
     * a UserProcess
     *
     * kernel calls this after creating process's
     * PCB
     */
    public void registerProcess(
            Thread thread,
            int pid) {

        if (thread == null || pid < 0) {
            throw new IllegalArgumentException(
                    "Invalid process registration"
            );
        }

        processThreadIds.put(thread, pid);
    }

    /*
     * this is called by Kernel when switching
     * to another process
     *
     * it installs the process's mappings and
     * records process as active owner
     */
    public synchronized void activateProcess(
            int pid,
            Mapping[] newMappings) {

        /*
         * it flushes caches and install selected
         * process's mappings
         */
        remap(newMappings);

        /*
         * it records new process owner
         */
        activeProcessPid = pid;

    }

    /*
     * remove UserProcess's permission
     * to access simulated memory
     *
     * that's called when process voluntarily
     * yields or blocks
     */
    public synchronized void relinquishProcess() {

        /*
         * it identifies java thread
         * that requests to relinquish ownership
         */
        Integer callingPid =
                processThreadIds.get(Thread.currentThread());

        /*
         * only currently active process
         * may relinquish its own ownership
         */
        if (callingPid != null &&
                callingPid == activeProcessPid) {

            /*
             * it prevents further memory accesses
             * until Kernel schedules a process
             */
            activeProcessPid = -1;
        }
    }

    /*
     * it verifies that calling java thread
     * belongs to currently scheduled process
     */
    private void verifyProcessOwnership()
            throws MemoryAccessViolation {

        Integer callingPid =
                processThreadIds.get(Thread.currentThread());

        /*
         * it rejects unregistered threads and processes
         * that don't own CPU
         */
        if (callingPid == null ||
                callingPid != activeProcessPid) {

            throw new MemoryAccessViolation(
                    "Process is not authorized to access memory"
            );
        }
    }

    /*
     * it translates a virtual address into physical address
     */
    private int translateAddress(int virtualAddress)
        throws MemoryAccessViolation {

        /*
         * it rejects negative virtual addresses
         */
        if (virtualAddress < 0) {
            throw new MemoryAccessViolation(virtualAddress);
        }

        /*
         * it calculates beginning of virtual memory
         * page
         */
        int pageSize = Memory.BLOCK_SIZE;

        int virtualPageBase =
                (virtualAddress / pageSize) * pageSize;

        int offset =
                virtualAddress % pageSize;

        /*
         * first: search TLB
         */
        for (Mapping entry : tlb) {

            if (entry != null &&
                    entry.getVirtualAddress() == virtualPageBase) {

                return entry.getPhysicalAddress() + offset;
            }
        }

        /*
         *  TLB miss:
         *  search active mapping table
         */
        for (Mapping mapping : mappings) {

            if (mapping.getVirtualAddress()
                    == virtualPageBase) {

                /*
                 * it caches mapping in TLB
                 */
                tlb[nextTlbVictim] = mapping;

                nextTlbVictim =
                        (nextTlbVictim + 1) % TLB_SIZE;

                return mapping.getPhysicalAddress() + offset;
            }
        }

        /*
         * no mapping exists for virtual page
         *
         * this is considered to be a memory access violation
         */
        throw new MemoryAccessViolation(virtualAddress);
    }

    /*
     * it loads one integer from a virtual address
     */
    public synchronized int load(int vaddress)
            throws MemoryAccessViolation {

        verifyProcessOwnership();

        int physicalAddress =
                translateAddress(vaddress);

        /*
         * its Hardware only directly accesses L1
         *
         * L1 handles access to those lower levels
         */
        return l1.load(physicalAddress);
    }

    /*
     * it stores one integer at virtual address
     */
    public synchronized void store(
            int vaddress,
            int value)
            throws MemoryAccessViolation {

        verifyProcessOwnership();

        int physicalAddress =
                translateAddress(vaddress);

        l1.store(physicalAddress, value);
    }

    /*
     * it replaces active process's
     * virtual-to-physical mappings
     *
     * kernel calls this when switching
     * between those processes
     */
    public synchronized void remap(Mapping[] newMappings) {

        /*
         * it writes modified data through
         * cache hierarchy
         */
        l1.flush();

        /*
         * it clears all three cache levels
         */
        l1.clear();
        l2.clear();
        l3.clear();

        /*
         * clear TLB
         */
        for (int i = 0; i < tlb.length; i++) {
            tlb[i] = null;
        }

        nextTlbVictim = 0;

        /*
         * replace active mappings
         */
        if (newMappings == null) {
            mappings = new Mapping[0];
        } else {
            mappings = newMappings.clone();
        }
    }
}
