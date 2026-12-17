public class MemoryTest2 extends UserProcess {

    public MemoryTest2() {

        super("MemoryTest2");
    }

    @Override
    public void run() {

        /*
         * it waits until Kernel schedules this process
         */
        acquire();

        /*
         * TEST 1:
         * it requests two pages of memory
         */
        Message allocateRequest = new Message(
                0,
                Kernel.KernelMessageType.allocate.ordinal(),
                2
        );

        sendMessage(allocateRequest);

        Message allocateResponse = getMessage();

        if (allocateResponse == null) {
            return;
        }

        int virtualAddress =
                (int) allocateResponse.getData()[0];

        if (virtualAddress == -1) {

            System.out.println(
                    "MemoryTest2: Allocation failed"
            );

            return;
        }

        System.out.println(
                "MemoryTest2: Allocated virtual address = "
                        + virtualAddress
        );

        /*
         * TEST 2:
         * it stores values in both pages
         */
        int firstPage = virtualAddress;

        int secondPage =
                virtualAddress + Memory.BLOCK_SIZE;

        store(firstPage, 100);
        store(secondPage, 200);

        /*
         * TEST 3:
         * it reads values back
         */
        int firstValue = load(firstPage);
        int secondValue = load(secondPage);

        System.out.println(
                "MemoryTest2: Page 1 value = " + firstValue
        );

        System.out.println(
                "MemoryTest2: Page 2 value = " + secondValue
        );

        /*
         * TEST 4:
         * it verfies that both values are correct
         */
        boolean valuesMatch =
                firstValue == 100 &&
                secondValue == 200;

        System.out.println(
                "MemoryTest2: Values match = " + valuesMatch
        );

        /*
         * TEST 5:
         * it repeatedly yields and verifies that
         * this process's memory remains unchanged
         */
        boolean contextSwitchPassed = true;

        for (int i = 0; i < 20; i++) {

            /*
             * it enables process to yield when its
             * scheduling quantum expires
             */
            cooperate();

            /*
             * it verifies both values remain correct
             */
            int currentFirst = load(firstPage);
            int currentSecond = load(secondPage);

            if (currentFirst != 100 ||
                    currentSecond != 200) {

                contextSwitchPassed = false;

                System.out.println(
                        "MemoryTest2: Mismatch at iteration " + i
                );

                break;
            }
        }

        System.out.println(
                "MemoryTest2: Context switch test passed = "
                        + contextSwitchPassed
        );

        /*
         * TEST:
         * explicitly request rescheduling
         *
         * unlike cooperate(), this doesn't depend
         * on quantum expiring
         */
        Message yieldRequest = new Message(
                0,
                Kernel.KernelMessageType.reschedule.ordinal(),
                PCB.ProcessState.QuantumExpired
        );

        /*
         * it gives up hardware ownership
         */
        Hardware.getInstance().relinquishProcess();

        /*
         * it asks Kernel to reschedule this process
         */
        setForKernel(yieldRequest);

        /*
         * it waits until Kernel schedules us again
         */
        acquire();

        /*
         * process has resumed
         *
         * it checks that memory is preserved
         */
        int afterYieldFirst = load(firstPage);
        int afterYieldSecond = load(secondPage);

        boolean yieldTestPassed =
                afterYieldFirst == 100 &&
                afterYieldSecond == 200;


        System.out.println(
                "MemoryTest2: Explicit yield test passed = "
                        + yieldTestPassed
        );

         /*
         * TEST 5:
         * it frees both pages
         */
        Message freeRequest = new Message(
                0,
                Kernel.KernelMessageType.free.ordinal(),
                virtualAddress
        );

        sendMessage(freeRequest);

        Message freeResponse = getMessage();

        if (freeResponse == null) {
            return;
        }

        boolean freed =
                (boolean) freeResponse.getData()[0];


        System.out.println(
                "MemoryTest2: Freed successfully = " + freed
        );

        /*
         * it requests process termination
         */
        Message exitMessage = new Message(
                0,
                Kernel.KernelMessageType.exit.ordinal()
        );

        setForKernel(exitMessage);

    }
}
