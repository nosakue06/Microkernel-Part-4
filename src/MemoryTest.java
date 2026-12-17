public class MemoryTest extends UserProcess {

    public MemoryTest() {

        // it creates the UserProcess
        super("MemoryTest");
    }

    @Override
    public void run() {

        /*
         * it waits until Kernel schedules
         * this process for first time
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
         * it waits for Kernel to return
         * allocated virtual address
         */
        Message allocateResponse = getMessage();

        if (allocateResponse == null) {
            return;
        }

        int virtualAddress =
                (int) allocateResponse.getData()[0];

        /*
         * the -1 means allocation failed
         */
        if (virtualAddress == -1) {

            System.out.println(
                    "MemoryTest: Allocation failed"
            );

            return;
        }

        System.out.println(
                "MemoryTest: Allocated virtual address = "
                        + virtualAddress
        );

        /*
         * TEST 2:
         * stores integer 42
         */
        store(virtualAddress, 42);

        /*
         * TEST 3:
         * it reads the integer back
         */
        int value = load(virtualAddress);

        System.out.println(
                "MemoryTest: Read value = " + value
        );

        /*
         * TEST 5:
         * it requests three additional pages of memory
         */
        Message allocateThreePages = new Message(
                0,
                Kernel.KernelMessageType.allocate.ordinal(),
                3
        );

        sendMessage(allocateThreePages);

        /*
         * wait for the Kernel's allocation response
         */
        Message threePageResponse = getMessage();

        if (threePageResponse == null) {
            return;
        }

        int threePageAddress =
                (int) threePageResponse.getData()[0];

        if (threePageAddress == -1) {

            System.out.println(
                    "MemoryTest: Three-page allocation failed"
            );

            return;
        }

        System.out.println(
                "MemoryTest: Three-page allocation address = "
                        + threePageAddress
        );

        /*
         * it calculates starting address of each
         * allocated virtual page
         */
        int firstPage = threePageAddress;

        int secondPage =
                threePageAddress + Memory.BLOCK_SIZE;

        int thirdPage =
                threePageAddress + 2 * Memory.BLOCK_SIZE;

        /*
         * TEST 6:
         * it writes a different integer to each page
         */
        store(firstPage, 10);
        store(secondPage, 20);
        store(thirdPage, 30);

        /*
         * TEST 7:
         * it reads all three values back
         */
        int firstValue = load(firstPage);
        int secondValue = load(secondPage);
        int thirdValue = load(thirdPage);

        System.out.println(
                "MemoryTest: Page 1 value = " + firstValue
        );

        System.out.println(
                "MemoryTest: Page 2 value = " + secondValue
        );

        System.out.println(
                "MemoryTest: Page 3 value = " + thirdValue
        );

        /*
         * it checks whether all the values match
         */
        boolean allValuesMatch =
                firstValue == 10 &&
                secondValue == 20 &&
                thirdValue == 30;

        System.out.println(
                "MemoryTest: Three-page test passed = "
                        + allValuesMatch
        );

        /*
         * TEST 8:
         * it frees entire three-page allocation
         * using starting virtual address
         */
        Message freeThreePages = new Message(
                0,
                Kernel.KernelMessageType.free.ordinal(),
                threePageAddress
        );

        sendMessage(freeThreePages);

        Message freeThreeResponse = getMessage();

        if (freeThreeResponse == null) {
            return;
        }

        boolean threePagesFreed =
                (boolean) freeThreeResponse.getData()[0];

        System.out.println(
                "MemoryTest: Three pages freed = "
                        + threePagesFreed
        );

        /*
         * TEST 4:
         * it frees allocation
         */
        Message freeRequest = new Message(
                0,
                Kernel.KernelMessageType.free.ordinal(),
                virtualAddress
        );

        sendMessage(freeRequest);

        /*
         * it waits for Kernel to confirm
         * whether freeing succeeded
         */
        Message freeResponse = getMessage();

        if (freeResponse == null) {
            return;
        }

        boolean freed =
                (boolean) freeResponse.getData()[0];

        System.out.println(
                "MemoryTest: Freed successfully = "
                        + freed
        );

        /*
         * it tells Kernel process has finished
         */
        Message exitMessage = new Message(
                0,
                Kernel.KernelMessageType.exit.ordinal()
        );

        setForKernel(exitMessage);
    }
}
