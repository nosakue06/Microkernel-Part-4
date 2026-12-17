public class GoodbyeWorld extends UserProcess {

    public GoodbyeWorld() {

        // it creates the UserProcess with this name: "GoodbyeWorld"
        super("GoodbyeWorld");
    }

    @Override
    public void run() {

        /*
         * wait until the kernel schedules GoodbyeWorld for the
         * first time
         */
        acquire();

        // it asks the Kernel (PID 0) to locate Console process
        Message locateConsole = new Message(
                0,
                Kernel.KernelMessageType.locate.ordinal(),
                "Console"
        );

        sendMessage(locateConsole);

        /*
         * checks whether this process's quantum has expired
         */
        cooperate();

        // it waits for Kernel to send back Console's PID
        Message response = getMessage();

        if (response == null) {
            return;
        }

        // the Kernel places Console's PID inside data[0]
        int consolePid =
                (int) response.getData()[0];

        // it sends "Goodbye World 1" through "Goodbye World 99"
        // to Console process
        for (int i = 1; i <= 99; i++) {

            Message goodbyeMessage = new Message(
                    consolePid,
                    0,
                    "Goodbye World " + i
            );

            /*
             * it sends the message through operating
             * system's messaging system
             *
             * GoodbyeWorld itself doesn't print
             */
            sendMessage(goodbyeMessage);

            /*
             * give scheduler an opportunity to check
             * whether this process's quantum has expired. if
             * it has, then cooperate() asks kernel to reschedule
             * process
             */
            cooperate();
        }

        /*
         * GoodbyeWorld has finished all its work.
         *
         * tell kernel that the process should exit
         */
        Message exitMessage = new Message(
                0,
                Kernel.KernelMessageType.exit.ordinal()
        );

        /*
         * exit is a kernel control message, so place that in
         * the special forKernel location
         */
        setForKernel(exitMessage);
    }
}
