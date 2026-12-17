public class CacheTest extends UserProcess {

    public CacheTest() {

        super("CacheTest");
    }

    @Override
    public void run() {

        // it waits until Kernel schedules process
        acquire();

        /*
         * it requests one page of virtual memory
         */
        Message allocateRequest = new Message(
                0,
                Kernel.KernelMessageType.allocate.ordinal(),
                1
        );

        sendMessage(allocateRequest);

        Message response = getMessage();

        if (response == null) {
            return;
        }

        int baseAddress = (int) response.getData()[0];

        if (baseAddress == -1) {
            System.out.println("CacheTest: Allocation failed");
            return;
        }

        /*
         * it writes to 80 different cache lines
         *
         * this exceeds capacities of L1, L2, and L3
         *
         */
        int numberOfLines = 80;

        for (int i = 0; i < numberOfLines; i++) {

            int address =
                    baseAddress + i * Memory.CACHE_LINE_SIZE;

            store(address, 1000 + i);

            cooperate();
        }

        /*
         * read all those values back
         */
        boolean allMatch = true;

        for (int i = 0; i < numberOfLines; i++) {

            int address =
                    baseAddress + i * Memory.CACHE_LINE_SIZE;

            int actual = load(address);
            int expected = 1000 + i;

            if (actual != expected) {
                allMatch = false;

                System.out.println(
                        "CacheTest: Mismatch at address "
                                + address
                                + ", expected " + expected
                                + ", got " + actual
                );
            }

            cooperate();
        }

        System.out.println(
                "CacheTest: All 80 values match = " + allMatch
        );

        /*
         * it frees allocation
         */
        Message freeRequest = new Message(
                0,
                Kernel.KernelMessageType.free.ordinal(),
                baseAddress
        );

        sendMessage(freeRequest);

        Message freeResponse = getMessage();

        if (freeResponse != null) {

            System.out.println(
                    "CacheTest: Freed successfully = "
                            + freeResponse.getData()[0]
            );

            /*
             * it requests process termination
             */
            setForKernel(
                    new Message(
                            0,
                            Kernel.KernelMessageType.exit.ordinal()
                    )
            );
        }
    }
}

