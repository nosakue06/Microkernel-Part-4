public class MemoryViolationTest extends UserProcess {

    public MemoryViolationTest() {

        super("MemoryViolationTest");
    }

    @Override
    public void run() {

        /*
         * it waits until Kernel schedules this process
         * for first time
         */
        acquire();

        /*
         * TEST 1:
         * it requests one page of memory
         */
        Message allocateRequest = new Message(
                0,
                Kernel.KernelMessageType.allocate.ordinal(),
                1
        );

        sendMessage(allocateRequest);

        /*
         * it waits for allocation response
         */
        Message allocateResponse = getMessage();

        if (allocateResponse == null) {
            return;
        }

        int virtualAddress =
                (int) allocateResponse.getData()[0];

        if (virtualAddress == -1) {
            System.out.println(
                    "MemoryViolationTest: Allocation failed"
            );
            return;
        }

        System.out.println(
                "MemoryViolationTest: Allocated address = "
                        + virtualAddress
        );

        /*
         * TEST 2:
         * it access a valid address first
         */
        store(virtualAddress, 55);

        int value = load(virtualAddress);

        System.out.println(
                "MemoryViolationTest: Valid read = "
                        + value
        );

        /*
         * TEST 3:
         * it deliberately access address outside
         * allocated page
         */
        int invalidAddress =
                virtualAddress + Memory.BLOCK_SIZE;

        System.out.println(
                "MemoryViolationTest: Attempting invalid address = "
                        + invalidAddress
        );

        /*
         * this should trigger MemoryAccessViolation
         *
         * UserProcess.store() will request
         * termination and throw ProcessTerminationException
         */
        try {

            store(invalidAddress, 99);

        } catch (ProcessTerminationException e) {

            /*
             * exit request has already been submitted by store()
             *
             * end java thread w/o printing an uncaught stack trace
             */
            System.out.println(
                    "MemoryViolationTest: Process termination requested"
            );

            return;
        }

        /*
         * this line shouldn't execute
         */
        System.out.println(
                "MemoryViolationTest: ERROR - invalid access succeeded"
        );
    }
}
