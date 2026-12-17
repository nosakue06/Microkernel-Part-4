public class HelloWorld extends UserProcess {

    public HelloWorld() {

        // it creates the UserProcess with name "HelloWorld"
        super("HelloWorld");
    }

    @Override
    public void run() {

        /*
         * it waits until kernel schedules HelloWorld
         * for first time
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
         * it gives scheduler an opportunity to check whether
         * this process's quantum has expired
         */
        cooperate();

        // it waits for Kernel to respond with Console's PID
        Message response = getMessage();

        if (response == null) {
            return;
        }

        // the Kernel sends Console's PID back in data[0]
        int consolePid = (int) response.getData()[0];

        // it sends "Hello World 1" through "Hello World 99"
        // to Console process
        for (int i = 1; i <= 99; i++) {

            Message helloMessage = new Message(
                    consolePid,
                    0,
                    "Hello World " + i
            );

            /*
             * it sends the message through operating system's messaging
             * system. HelloWorld itself doesn't print
             */
            sendMessage(helloMessage);

            /*
             * give scheduler an opportunity to check
             * whether this process's quantum has expired
             */
            cooperate();
        }

        /*
         * HelloWorld has finished all its work.
         *
         * tell kernel that the UserProcess should exit
         */
        Message exitMessage = new Message(
                0,
                Kernel.KernelMessageType.exit.ordinal()
        );

        sendMessage(exitMessage);
    }
}
