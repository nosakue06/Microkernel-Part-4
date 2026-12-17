public class Main {

    public static void main(String[] args) {

        /*
         * starts with special UserProcesses Idle and Init
         *
         * the Idle gives the scheduler something to run
         * when no other UserProcess can make progress.
         *
         * Init is responsible for asking the kernel to create,
         * console, helloworld, and goodbye world
         */

        Process[] startingProcesses = {
                new Init(),
                new Idle()
        };

        // it creates the Kernel and gives it the starting processes
        // after this, the process threads handle the rest of work
        new Kernel(startingProcesses);
    }
}
