public class Kernel extends Process {

    /* these are the types of requests that can be sent to kernel
     *
     * ordinal() gives each enum value an integer:
     *
     * createProcess = 0
     * locate        = 1
     * reschedule    = 2
     * exit          = 3
     */
    public enum KernelMessageType {
        createProcess,
        locate,
        reschedule,
        exit,
        allocate,
        free
    }

    // MessageExchange is responsible for moving messages
    // between all of these registered processes
    private final MessageExchange messageExchange;

    /*
     * it remembers where the previous round-robin
     * scheduling search ended
     *
     * prevents every search from starting from
     * the beginning of PCB array
     */
    private int lastScheduledIndex;

    /*
     * it tracks the UserProcess that's currently
     * selected by kernel's scheduler
     *
     * the null means no UserProcess has been
     * selected yet
     */
    private PCB currentlyRunningPCB;

    /*
     * it tracks which physical memory pages
     * are currently allocated
     *
     * false = available
     * true = allocated to a process
     */
    private final boolean[] physicalPagesInUse;


    public Kernel(Process[] startingProcesses) {

        // create/start kernel process
        super("Kernel");

        /*
         * initially, all those physical memory pages
         * are available
         */
        this.physicalPagesInUse =
                new boolean[Memory.NUMBER_OF_BLOCKS];

        /*
         * this is to create Kernel's PCB first
         *
         * PCB.nextPid starts at 0, so the first PCB created
         * receives PID 0
         */
        PCB kernelPCB = new PCB(this);

        /*
         * this creates the MessageExchange that'll handle
         * communication between those processes
         */
        this.messageExchange =
                new MessageExchange();

        /*
         * this registers the kernel with MessageExchange
         *
         * this is vital because other processes send
         * messages to PID 0 when they want the kernel
         */
        messageExchange.addPCB(kernelPCB);

        /*
         * it creates a PCB for every process that should
         * already exist when the operating system starts
         */
        for (Process process : startingProcesses) {

            PCB pcb = new PCB(process);

            // it registers that PCB so MessageExchange
            // knows about the process
            messageExchange.addPCB(pcb);

            if (process instanceof UserProcess) {

                Hardware.getInstance().registerProcess(
                        process.getThread(),
                        pcb.getPid()
                );
            }
        }

        /*
         * it starts the round-robin search position
         * at -1
         */
        this.lastScheduledIndex = -1;

        /*
         * there is no UserProcess has been scheduled yet
         */
        this.currentlyRunningPCB = null;

        /*
         * the kernel is now completely initialized,
         * so its java thread can safely begin
         */
        startThread();

        /*
         * it starts first UserProcess
         *
         * all UserProcesses begin blocked at acquire(),
         * so scheduler must release first Runnable process
         */
        scheduleNextProcess();
    }

    /*
     * install memory mappings belongs
     * to selected process
     *
     * each PCB stores its own allocations
     * generateMappings() converts those
     * allocations into those virtual-to-physical mappings
     */
    private void activateProcessMemory(PCB pcb) {

        /*
         * it gets selected process's
         * memory mappings
         */
        Mapping[] mappings =
                pcb.generateMappings();

//        /*
//         * it flushes previous mappings and install
//         * selected process's mappings
//         */
//        Hardware.getInstance().remap(mappings);

        Hardware.getInstance().activateProcess(
                pcb.getPid(),
                mappings
        );
    }

    /*
     * this finds next Runnable UserProcess using
     * round-robin scheduling
     */
    private void scheduleNextProcess() {

        int size =
                messageExchange.getPCBArrayLength();

    /*
     * it looks for a normal Runnable UserProcess
     * that has actual work to perform
     */
     PCB idlePCB = null;
     int idleIndex = -1;

    /*
     * it checks at most every position once.
     *
     * offset begins at 1 because we want to continue after
     * previous scheduled position
     */
     for (int offset = 1;
          offset <= size;
          offset++) {

         /*
          * % size causes search to wrap around when it reaches
          * the end of PCB array
          */
         int index =
                 (lastScheduledIndex + offset) % size;

         PCB pcb =
                 messageExchange.getPCBAt(index);

         // that ignores empty PCB positions
         if (pcb == null) {
             continue;
         }

         /*
          * the kernel and MessageExchange are processes, but they
          * shouldn't participate in user-process scheduling
          */
         if (!(pcb.getProcess() instanceof UserProcess)) {
             continue;
         }


         /*
          * only Runnable process can be scheduled
          */
         if (pcb.getProcessState()
                 != PCB.ProcessState.Runnable) {

             continue;
         }

         /*
          * Idle should only run if there's no other
          * Runnable UserProcesses
          */
         if (pcb.getProcess() instanceof Idle) {

             idlePCB = pcb;
             idleIndex = index;

             continue;
         }

         /*
          * recall where scheduling search ended
          */
         lastScheduledIndex = index;

         /*
          * install selected process's memory mappings
          * before enabling it to execute
          */
         activateProcessMemory(pcb);

         /*
          * record which PCB is scheduled currently
          */
         currentlyRunningPCB = pcb;

         /*
          * mark selected process as Running
          */
         pcb.setProcessState(
                 PCB.ProcessState.Running
         );

         /*
          * it gets UserProcess that is represented
          * by PCB
          */
         UserProcess userProcess =
                 (UserProcess) pcb.getProcess();

         /*
          * it resumes selected process
          */
         userProcess.release();

         /*
          * it stops scheduling after selecting one
          * UserProcess
          *
          * this prevents Kernel from activating
          * another process's memory mappings during
          * same scheduling call
          */
         return;

     }

     /*
      * if no normal Runnable UserProcess was found,
      * schedule Idle as fallback
      */
      if (idlePCB != null) {

          lastScheduledIndex = idleIndex;

          /*
           * install Idle's memory mappings
           */
          activateProcessMemory(idlePCB);

          /*
           * it records Idle as currently scheduled process
           */
          currentlyRunningPCB = idlePCB;

          /*
           * Idle is now executing too, so it should also
           * be marked Running
           */
          idlePCB.setProcessState(
                  PCB.ProcessState.Running
          );

          UserProcess idleProcess =
                  (UserProcess) idlePCB.getProcess();

          idleProcess.release();
      }
}

    /*
     * it finds requested # of available
     * physical memory pages
     *
     * it returns an array of physical page numbers
     *
     * it returns null if there aren't enough
     * available pages
     */
    private int[] findFreePages(int numberOfPages) {

        /*
         * it rejects invalid allocation sizes
         */
        if (numberOfPages <= 0) {
            return null;
        }

        int[] pages = new int[numberOfPages];

        int found = 0;

        /*
         * it searches physical memory for pages
         * that aren't currently allocated
         */
        for (int i = 0;
             i < physicalPagesInUse.length;
             i++) {

            if (!physicalPagesInUse[i]) {

                pages[found] = i;
                found++;

                if (found == numberOfPages) {
                    return pages;
                }
            }
        }

        /*
         * there's not enough pages were available
         */
        return null;
    }

    @Override
    public void run() {

        // kernel continuously waits for requests
        while (true) {

            /*
             * it waits until another process sends a message
             * to the kernel
             */
            Message message = getMessage();

            // if thread was interrupted and no message was
            // returned, start loop again
            if (message == null) {
                continue;
            }

            /*
             * the message.getWhat() contains an integer
             *
             * it converts that integer back into one of
             * their KernelMessageType enum values
             */
            int messageTypeNumber =
                    message.getWhat();

            /*
             * to make sure the number is actually a valid
             * KernelMessageType before using it
             */
            if (messageTypeNumber < 0 ||
                    messageTypeNumber
                            >= KernelMessageType.values().length) {

                continue;
            }

            KernelMessageType messageType =
                    KernelMessageType.values()
                            [messageTypeNumber];

            /*
             * it decides what the kernel should do
             * based on the type of request
             */
            switch (messageType) {

                case createProcess:

                    /*
                     * process object that should be created
                     * is stored inside data[0]
                     */
                    Process newProcess =
                            (Process) message.getData()[0];

                    /*
                     * it gives the process its own PCB and therefore
                     * its own PID
                     */
                    PCB newPCB =
                            new PCB(newProcess);

                    /*
                     * it registers it with MessageExchange so that
                     * it can both send and receive messages
                     */
                    messageExchange.addPCB(newPCB);

                    /*
                     * it registers new process's java thread with
                     * simulated hardware
                     */
                    if (newProcess instanceof UserProcess) {

                        Hardware.getInstance().registerProcess(
                                newProcess.getThread(),
                                newPCB.getPid()
                        );
                    }

                    break;


                case locate:

                    /*
                     * the data[0] contains the name of the process
                     * that the sender wants to locate
                     *
                     * example:
                     * "Console"
                     */
                    String processName =
                            (String) message.getData()[0];

                    /*
                     * it asks MessageExchange to find the PCB
                     * that belongs to that process name
                     */
                    PCB foundPCB =
                            messageExchange
                                    .findPCBByProcessName(
                                            processName
                                    );

                    /*
                     * it uses -1 if no process with that name exists
                     */
                    int foundPid = -1;

                    if (foundPCB != null) {
                        foundPid =
                                foundPCB.getPid();
                    }

                    /*
                     * it sends the PID back to the process
                     * that originally requested the lookup
                     *
                     * targetPid = original sender
                     * what      = locate
                     * data      = PID that was found
                     */
                    Message response =
                            new Message(
                                    message.getSenderPid(),
                                    KernelMessageType
                                            .locate
                                            .ordinal(),
                                    foundPid
                            );

                    sendMessage(response);

                    break;

                case reschedule:

                    /*
                     * find PCB belonging to UserProcess
                     * asking to stop
                     */
                    PCB reschedulingPCB =
                            messageExchange.findPCBByPid(
                                    message.getSenderPid()
                            );


                    if (reschedulingPCB != null) {

                        /*
                         * data[0] tells kernel why process is yielding
                         *
                         * examples include: QuantumExpired, InboxEmpty,
                         * OutboxFull
                         */
                        PCB.ProcessState reason =
                                (PCB.ProcessState)
                                        message.getData()[0];

                        /*
                         * handles reason for giving up CPU
                         */
                        switch (reason) {

                            case QuantumExpired:

                                /*
                                 * process used its quantum. it isn't
                                 * blocked on anything, so put it back
                                 * into Runnable pool
                                 */
                                reschedulingPCB.setProcessState(
                                        PCB.ProcessState.Runnable
                                );

                                break;

                            case InboxEmpty:

                                /*
                                 * process needs a message before
                                 * it can continue. MessageExchange
                                 * will change it back to Runnable
                                 * when message arrives
                                 */
                                if(reschedulingPCB
                                       .getProcess()
                                       .getIncomingMessages()
                                        .isEmpty()) {

                                    /*
                                     * inbox really still empty. process must remain
                                     * blocked until MessageExchange delivers something
                                     */
                                    reschedulingPCB.setProcessState(
                                            PCB.ProcessState.InboxEmpty
                                    );
                                } else {

                                    /*
                                     * a message arrived after process requested
                                     * rescheduling. can run again instead of becoming
                                     * stuck in InboxEmpty.
                                     */
                                    reschedulingPCB.setProcessState(
                                            PCB.ProcessState.Runnable
                                    );
                                }

                                break;

                            case OutboxFull:

                                /*
                                 * process needs space in its outgoing
                                 * queue before it can continue. MessageExchange
                                 * will chance it back to Runnable after removing
                                 * message
                                 */
                                reschedulingPCB.setProcessState(
                                        PCB.ProcessState.OutboxFull
                                );

                                break;

                            default:

                                /*
                                 * running and runnable aren't reasons for
                                 * requesting reschedule
                                 */
                                break;
                        }
                    }

                    /*
                     * previous process has relinquished
                     * its simulated CPU ownership
                     */
                    currentlyRunningPCB = null;

                    /*
                     * exiting process is gone, so schedule another
                     * Runnable UserProcess
                     */

                    scheduleNextProcess();

                    break;

                case exit:

                    /*
                     * get PID of the process that requested
                     * to exit
                     */
                    int exitingPid =
                            message.getSenderPid();

                    /*
                     * searches for PCB that belongs to
                     * exiting process
                     */
                    for (int i = 0;
                         i < messageExchange.getPCBArrayLength();
                         i++) {

                        PCB pcb =
                                messageExchange.getPCBAt(i);


                        if (pcb != null &&
                                pcb.getPid() == exitingPid) {

                            /*
                             * it clears active hardware mappings only
                             * if exiting process is the one that's currently
                             * selected by scheduler
                             *
                             * flushes dirty cache lines before its
                             * physical pages become available
                             */
                            if (currentlyRunningPCB == pcb) {

                                Hardware.getInstance().activateProcess(
                                        -1,
                                        new Mapping[0]
                                );

                                currentlyRunningPCB = null;
                            }

                            /*
                             * STEP 2:
                             * it frees every allocation that
                             * belongs to this process
                             */
                            for (Allocation allocation :
                                    pcb.getAllocations()) {


                                /*
                                 * it retrieves physical pages
                                 * in allocation
                                 */
                                int[] pages =
                                        allocation.getPages();

                                /*
                                 * it marks every physical page
                                 * as available again
                                 */
                                for (int page : pages) {

                                    physicalPagesInUse[page] = false;
                                }


                                /*
                                 * it removes allocation
                                 * from PCB
                                 */
                                pcb.removeAllocation(
                                        allocation.getVirtualAddress()
                                );
                            }

                            /*
                             * STEP 3:
                             * it removes the process's PCB
                             * from MessageExchange
                             */
                            messageExchange.removePCBAt(i);


                            break;

                        }
                    }

                    /*
                     * schedule another process only when there's
                     * no UserProcess currently selected
                     *
                     * if another process is already running,
                     * leave memory mappings unchanged
                     */
                    if (currentlyRunningPCB == null) {
                        scheduleNextProcess();
                    }

                    break;


                case allocate:

                    /*
                     * get PID of process requesting memory
                     */
                    int requestingPid =
                            message.getSenderPid();

                    /*
                     * it finds the PCB belonging to requesting
                     * process
                     */
                    PCB requestingPCB =
                            messageExchange.findPCBByPid(
                                    requestingPid
                            );

                    /*
                     * data[0] contains number of pages requested
                     */
                    int requestedPages =
                            (int) message.getData()[0];

                    /*
                     * -1 indicates an allocation failure
                     */
                    int allocatedAddress = -1;

                    /*
                     * only allocated memory if requesting
                     * process exists
                     */
                    if (requestingPCB != null) {

                        /*
                         * it finds enough available
                         * physical pages
                         */
                        int[] freePages =
                                findFreePages(requestedPages);

                        if (freePages != null) {

                            /*
                             * mark selected physical pages
                             * as allocated
                             */
                            for (int page : freePages) {
                                physicalPagesInUse[page] = true;
                            }


                            /*
                             * it stores allocation in
                             * process's PCB
                             *
                             * this determines its
                             * starting virtual address
                             */
                            allocatedAddress =
                                    requestingPCB.addAllocation(
                                            freePages
                                    );

                            /*
                             * if process currently owns the simulated
                             * CPU, install updated memory mappings
                             */
                            if (currentlyRunningPCB == requestingPCB) {

                                Hardware.getInstance().activateProcess(
                                        requestingPid,
                                        requestingPCB.generateMappings()
                                );
                            }
                        }
                    }

                    /*
                     * it sends starting virtual address
                     * back to requesting process
                     *
                     * -1 means that the allocation failed
                     */
                    Message allocationResponse = new Message(
                            requestingPid,
                            KernelMessageType.allocate.ordinal(),
                            allocatedAddress
                    );

                    sendMessage(allocationResponse);

                    break;

                case free:

                    /*
                     * get PID of the process
                     * requesting to free memory
                     */
                    int freeingPid =
                            message.getSenderPid();

                    /*
                     * finds PCB belonging to
                     * requesting process
                     */
                    PCB freeingPCB =
                            messageExchange.findPCBByPid(
                                    freeingPid
                            );

                    /*
                     * data[0] contains starting
                     * virtual address of allocation
                     * that should be freed
                     */
                    int virtualAddressToFree =
                            (int) message.getData()[0];

                    /*
                     * it tracks whether operation was successful
                     */
                    boolean freedSuccessfully = false;

                    /*
                     * it makes sure process exists
                     */
                    if (freeingPCB != null) {

                        /*
                         * it finds allocation beginning
                         * at requested virtual address
                         */
                        Allocation allocation =
                                freeingPCB.findAllocation(
                                        virtualAddressToFree
                                );

                        if (allocation != null) {

                            /*
                             * it retrieves every physical page
                             * belonging to the allocation
                             */
                            int[] pages = allocation.getPages();


                            /*
                             * it removes allocation from PCB
                             */
                            freeingPCB.removeAllocation(
                                    virtualAddressToFree
                            );

                            /*
                             * flush dirty cache lines and update active
                             * process's mappings
                             */
                            if (currentlyRunningPCB == freeingPCB) {

                                Hardware.getInstance().activateProcess(
                                        freeingPid,
                                        freeingPCB.generateMappings()
                                );
                            }

                            /*
                             * it releases physical pages
                             */
                            for (int page : pages) {
                                physicalPagesInUse[page] = false;
                            }


                            /*
                             * the memory was successfully freed
                             */

                            freedSuccessfully = true;

                        }
                    }

                    /*
                     * it returns whether freeing succeeded
                     */
                    Message freeResponse = new Message(
                            freeingPid,
                            KernelMessageType.free.ordinal(),
                            freedSuccessfully
                    );

                    sendMessage(freeResponse);

                    break;
            }
        }
    }
}
