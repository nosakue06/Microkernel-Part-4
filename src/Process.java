public abstract class Process implements Runnable {

    // this is the maximum # of messages each queue can hold
    private static final int MESSAGE_QUEUE_SIZE = 10;

    // the name of the process
    private final String name;

    // every process has its own java thread. the thread
    // will execute this process's run() method
    private final Thread thread;

    // messages that are being sent to this process are
    // stored here
    private final MessageQueue incomingMessages;

    // messages this process wants to send are stored
    // here
    private final MessageQueue outgoingMessages;

    protected Process(String name) {

        // saves the name given to this process
        this.name = name;

        // creates this process's incoming and outgoing
        // message queues
        this.incomingMessages =
                new MessageQueue(MESSAGE_QUEUE_SIZE);
        this.outgoingMessages =
                new MessageQueue(MESSAGE_QUEUE_SIZE);


        // this creates a new java thread for this process
        //
        // "this" works because process does implement runnable
        // therefore, the thread does know it should eventually
        // execute this object's run() method
        this.thread = new Thread(this);
    }

        // this starts the thread
        // the thread is created in constructor but is
        // deliberately not started there because subclasses
        // must finish initializing their fields first.
        protected void startThread() {
            thread.start();
        }

        protected void sendMessage(Message m) {

            // tries to place the message into the outgoing queue
            //
            // writeMessage() returns:
            // true = the message was successfully added
            // false = the outgoing queue is full
            while (!outgoingMessages.writeMessage(m)) {

                /*
                 * it gives MessageExchange a chance to remove
                 * something from the outgoing queue.
                 *
                 */
                 Thread.yield();
            }
        }

        protected Message getMessage() {

             // keep trying until we successfully receive a message
            while (true) {


                // ask incoming queue for its next message
                //
                // MessageQueue.getMessage() returns an Optional:
                // - Optional containing a Message if one does exist
                // - Optional.empty() if the queue is empty
                var message =
                        incomingMessages.getMessage();

                // check whether Optional actually contains a message
                if (message.isPresent()) {

                    // a message exists, so take it out of Optional
                    // and return it to the process
                    return message.get();
                }

                /*
                 * the base process objects such as kernel
                 * can't use UserProcess scheduling
                 *
                 * yield java thread and try again
                 */
                Thread.yield();

                }
            }

    public String getProcessName() {

        // give caller this process's name
        return name;
    }

        protected MessageQueue getIncomingMessages() {

            // gives kernel-side code access to this process's
            // incoming message queue
            return incomingMessages;
        }

        protected MessageQueue getOutgoingMessages() {

            // gives kernel-side code access to this process's
            // outgoing message queue
            return outgoingMessages;
        }

        protected Thread getThread() {

            // returns the java thread that belongs to this process
            return thread;
        }
    }


