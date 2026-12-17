import java.util.Optional;

public class MessageQueue {

    // this is an array that stores the messages in the ring buffer
    private Message[] messages;

    // this head points to where the next message will be ADDED
    private int head;

    // this tail points to where the next message will be REMOVED
    private int tail;

    // this keeps track of how many messages are currently in the queue
    private int count;


    public MessageQueue(int size) {

        // this creates a message array with the given capacity
        messages = new Message[size];

        // the queue starts empty, so both head and tail begin at index 0
        head = 0;
        tail = 0;

        // there are no messages in the queue yet
        count = 0;
    }

    protected synchronized boolean writeMessage(Message m) {

        // if count equals the size of the array, the queue is full
        // and the new message can't be added
        if (count == messages.length) {
            return false;
        }

        // this stores the new message at current head position
        messages[head] = m;

        // it increases the # of messages in the queue
        count++;

        // it moves head to the next position
        // the modulo (%) wraps head back to 0 when it does reach the end
        head = (head + 1) % messages.length;

        // the message was successfully added
        return true;
    }

    protected synchronized Optional<Message> getMessage() {

        // if the count is 0, the queue is empty
        if (count == 0) {
            return Optional.empty();
        }

        // get the oldest message from the current tail position
        Message message = messages[tail];

        /*
         * it clears old array position since this
         * message has now been removed
         */
        messages[tail] = null;

        // it moves tail to next position
        // the modulo (%) wraps tail back to 0 when it does reach the end
        tail = (tail + 1) % messages.length;

        // one message that has been removed, so decrease the count
        count--;

        // it returns the message inside an Optional
        return Optional.of(message);
    }

    /*
     * it returns true when there's no messages
     * currently waiting in queue
     */
    protected synchronized boolean isEmpty() {

        return count == 0;
    }
}
