public class Idle extends UserProcess {

    public Idle() {

        // it creates the UserProcess with this name: "Idle"
        super("Idle");
    }

    @Override
    public void run() {

        /*
         * it waits until kernel schedules Idle for
         * the first time
         */
        acquire();

        /*
         * Idle never finishes. the purpose of Idle is
         * to provide a process that can run when the other
         * UserProcesses can't currently make progress.
         */
        while (true) {

            /*
             * Idle has no useful work to perform, therefore,
             * would sleep briefly
             */
            try {

                Thread.sleep(1);

            } catch (InterruptedException e) {

                   Thread.currentThread().interrupt();
                   return;
            }

            /*
             * check whether Idle's quantum has expired.
             *
             * once it expires, cooperate() sends a reschedule
             * request to kernel and then waits until Idle is
             * scheduled again.
             */
            cooperate();
        }
    }
}
