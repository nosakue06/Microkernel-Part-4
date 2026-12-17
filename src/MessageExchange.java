public class MessageExchange extends Process {

    // it stores the PCBs for all the processes known to the system
    // each PCB gives MessageExchange access to a process
    // its PID, and its backlog of these undelivered messages
    private PCB[] processes;

    public MessageExchange() {

        // it gives this process the name "MessageExchange"
        // and it creates/starts its thread through the process constructor
        super("MessageExchange");

        // it stores references to the PCBs in the system
        //
        // the purpose of the 100 is simply the chosen maximum capacity here
        this.processes = new PCB[100];

        /*
         * MessageExchange is now fully initialized.
         * therefore, its thread can safely start.
         */
        startThread();
    }

    @Override
    public void run() {

        /*
         * it gives the constructor a moment to finish before this
         * the thread starts working with the PCB array
         */
        try {
            Thread.sleep(10);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
            return;
        }

        // MessageExchange should continue running forever
        while (true) {

            // it looks through every PCB in the system
            for (PCB senderPCB : processes) {

                // it ignores unused positions in the array
                if (senderPCB == null) {
                    continue;
                }

                /*
                 * this checks whether this process is a UserProcess
                 *
                 * the UserProcesses have the special "forKernel"
                 * message location
                 */
                if (senderPCB.getProcess()
                        instanceof UserProcess) {

                    UserProcess userProcess =
                            (UserProcess)
                                    senderPCB.getProcess();


                    /*
                     * look at special Kernel message w/o removing
                     * it yet
                     *
                     * this matters for exit just because the process
                     * may still have normal messages waiting in its
                     * outgoing queue
                     *
                     */
                    Message kernelMessage =
                            userProcess.getForKernel();

                    if (kernelMessage != null) {

                        /*
                         * determine whether special message is
                         * an EXIT request
                         */
                        boolean isExitMessage =
                                kernelMessage.getWhat()
                                        ==
                                        Kernel.KernelMessageType
                                                .exit
                                                .ordinal();

                    /*
                     * normal special Kernel message can be
                     delivered immediately. an EXIT message, must wait
                     until the UserProcess's normal outgoing queue has
                     been completely drained.
                     */
                        boolean canSendToKernel =
                                !isExitMessage ||
                                        userProcess
                                                .getOutgoingMessages()
                                                .isEmpty();

                        if (canSendToKernel) {

                            /*
                             * now message is safe to send, remove from
                             * forKernel
                             */
                            kernelMessage =
                                    userProcess.takeForKernel();

                            /*
                             * MessageExchange knows which PCB this
                             * message came from, so fill in sender PID
                             */
                            kernelMessage.setSenderPid(
                                    senderPCB.getPid()
                            );


                            // kernel will always have PID 0.
                            PCB kernelPCB =
                                    findPCBByPid(0);

                            if (kernelPCB != null) {

                                /*
                                 * it will deliver the special message
                                 * directly into Kernel's inbox
                                 */
                                boolean deliveredToKernel =
                                        kernelPCB
                                                .getProcess()
                                                .getIncomingMessages()
                                                .writeMessage(
                                                        kernelMessage
                                                );

                                /*
                                 * if kernel's inbox happens to be full,
                                 * don't lose this reschedule request
                                 *
                                 * put it back into forkernel so that
                                 * MessageExchange can try again during
                                 * next scan
                                 */
                                if (!deliveredToKernel) {

                                    userProcess.setForKernel(
                                            kernelMessage
                                    );
                                }
                            }
                        }
                    }
                }

                /*
                 * first, it tries to deliver any messages that
                 * were previously placed in this process's backlog
                 */
                deliverBacklog(senderPCB);

                /*
                 * it checks whether this process has placed a message
                 * in its outgoing queue
                 */
                var outgoingMessage =
                        senderPCB
                                .getProcess()
                                .getOutgoingMessages()
                                .getMessage();

                // if there's no outgoing message, move to the next PCB
                if (outgoingMessage.isEmpty()) {
                    continue;
                }

                // it gets the actual Message from the Optional
                Message message =
                        outgoingMessage.get();

                /*
                 * MessageExchange does know which PCB the message
                 * came from
                 * because of that, it can fill the sender PID
                 */
                message.setSenderPid(
                        senderPCB.getPid()
                );

                /*
                 * if process had stopped because its outgoing queue
                 * was full, MessageExchange has now removed one message.
                 * therefore, the space exists again and the process
                 * can now become Runnable.
                 */
                if (senderPCB.getProcessState()
                        == PCB.ProcessState.OutboxFull) {

                    senderPCB.setProcessState(
                            PCB.ProcessState.Runnable
                    );
                }

                /*
                 * it uses the target PID stored inside the Message
                 * to find the receiving process
                 */
                PCB recipientPCB =
                        findPCBByPid(
                                message.getTargetPid()
                        );

                // if no PCB has that PID, we can't deliver the message
                if (recipientPCB == null) {
                    continue;
                }

                /*
                 * if recipient already has older messages waiting in
                 * its backlog, this new message must go behind them.
                 * otherwise, a newer message could reach inbox before an
                 * older backlogged message and break FIFO order
                 */
                if (!recipientPCB
                        .getMessageBacklog()
                        .isEmpty()) {

                    /*
                     * put new message at the END of backlog
                     */

                    recipientPCB
                            .getMessageBacklog()
                            .addLast(message);

                    /*
                     * try delivering backlog now. deliverBacklog() always
                     * works from front, so oldest message is delivered first
                     */
                    deliverBacklog(recipientPCB);

                } else {

                    /*
                     * there's no older backlogged messages, so
                     * we can try using normal direct delivery
                     */
                    boolean delivered =
                            recipientPCB
                                    .getProcess()
                                    .getIncomingMessages()
                                    .writeMessage(message);

                    if (delivered) {

                        /*
                         * if recipient was waiting because its
                         * inbox was empty, it can run again.
                         */
                        if (recipientPCB.getProcessState()
                                ==
                                PCB.ProcessState.InboxEmpty) {

                            recipientPCB.setProcessState(
                                    PCB.ProcessState.Runnable
                            );
                        }
                    } else {
                        /*
                         * the inbox is full
                         *
                         * put message at the END of backlog. any future messages
                         * will also be placed behind it until backlog is empty
                         */
                        recipientPCB
                                .getMessageBacklog()
                                .addLast(message);
                    }
                }
            }

            /*
             * it pauses after scanning all the PCBs.
             *
             * this gives other process threads time to run
             * instead of MessageExchange constantly using the CPU
             */
            try {

                Thread.sleep(1);

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    /*
     * it adds a PCB to the first available position
     * in the processes array
     */
    protected boolean addPCB(PCB pcb) {

        for (int i = 0;
             i < processes.length;
             i++) {

            if (processes[i] == null) {

                processes[i] = pcb;

                return true;
            }
        }

        // the PCB array is full
        return false;
    }

    /*
     * it searches for a PCB using its process ID
     *
     * the messages store the target PID, so MessageExchange
     * uses this method to find the recipient
     */
    protected PCB findPCBByPid(int pid) {

        for (PCB pcb : processes) {

            if (pcb != null &&
                    pcb.getPid() == pid) {

                return pcb;
            }
        }

        // there is no process with this PID exists
        return null;
    }

    /*
     * it searches for a PCB using the process's name
     *
     * it's useful when the kernel handles
     * requests such as locating "Console"
     */
    protected PCB findPCBByProcessName(
            String name) {

        for (PCB pcb : processes) {

            if (pcb != null &&
                    pcb.getProcess()
                            .getProcessName()
                            .equals(name)) {
                return pcb;
            }
        }

        // there is no process with this name exists
        return null;
    }

    /*
     * this will return the PCB stored at a particular array position
     *
     * the kernel will use this when performing round-robin scheduling
     */
    protected PCB getPCBAt(int index) {

        if (index < 0 ||
                index >= processes.length) {

            return null;
        }

        return processes[index];
    }

    /*
     * this returns the size of PCB array
     *
     * the kernel needs this so that its round-robin scheduler
     * knows how many positions it can search
     */
    protected int getPCBArrayLength() {

        return processes.length;
    }

    /*
     * remove PCB from a particular array position
     *
     * the kernel will use this when UserProcess exits
     */
    protected void removePCBAt(int index) {

        if (index >= 0 &&
                index < processes.length) {

            processes[index] = null;
        }
    }

    /*
     * it attempts to deliver messages that couldn't be
     * delivered earlier because this process's inbox was full
     */
    private void deliverBacklog(
            PCB recipientPCB) {

        /*
         * continue while there are still messages waiting
         * in the backlog
         */
        while (!recipientPCB
                .getMessageBacklog()
                .isEmpty()) {

            // look at oldest waiting message
            Message message =
                    recipientPCB
                            .getMessageBacklog()
                            .peekFirst();

            /*
             * try to place that message into recipient's incoming
             * queue
             */
            boolean delivered =
                    recipientPCB.getProcess()
                                .getIncomingMessages()
                                .writeMessage(message);

            /*
             * if incoming queue is still full, stop trying for now
             */
            if (!delivered) {
                return;
            }

            /*
             * because the delivery succeeded, remove message from
             * backlog
             */
            recipientPCB
                    .getMessageBacklog()
                    .removeFirst();

            /*
             * if process had stopped because its inbox was empty,
             * receiving a message makes it Runnable again.
             */
            if (recipientPCB.getProcessState()
                    == PCB.ProcessState.InboxEmpty) {

                recipientPCB.setProcessState(
                        PCB.ProcessState.Runnable
                );
            }
        }
    }
}

