public class MemoryReuseTest extends UserProcess {

    public MemoryReuseTest() {

        // it creates the UserProcess
        super("MemoryReuseTest");
    }

    @Override
    public void run() {

        acquire();

        /*
         * it requests one page of memory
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

        int virtualAddress =
                (int) response.getData()[0];


        if (virtualAddress == -1) {
            System.out.println(
                    "MemoryReuseTest: Allocation failed"
            );
            return;
        }

        System.out.println(
                "MemoryReuseTest: Allocated virtual address = "
                        + virtualAddress
        );

        /*
         * TEST 2:
         * stores integer 42
         */
        store(virtualAddress, 42);

        /*
         * it writes and reads a value
         * in newly allocated page
         */
        store(virtualAddress, 777);

        int value = load(virtualAddress);

        System.out.println(
                "MemoryReuseTest: Read value = " + value
        );

        System.out.println(
                "MemoryReuseTest: Values match = "
                        + (value == 777)
        );

        /*
         * it releases allocation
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

            System.out.println(
                    "MemoryReuseTest: Freed successfully = "
                            + freeResponse.getData()[0]
            );

           /*
            * exit normally
            */
           setForKernel(
                   new Message(
                           0,
                           Kernel.KernelMessageType.exit.ordinal()
                   )
           );
      }
}
