import java.util.Arrays;

public class Message {

    // PID of the process that sent this message
    // will be filled in by MessageExchange
    private int senderPid;

    // PID of the process should receive this message
    private int targetPid;

    // it identifies what type of message/request this is
    private int what;

    // it stores any additional info that is being sent
    // with the message
    private Object[] data;

    // this is a constructor that creates a message that has no additional data
    public Message(int targetPid, int what) {
        this.targetPid = targetPid;
        this.what = what;
        this.data = new Object[0];
    }

    // this is a constructor that creates a message that has one data object
    public Message(int targetPid, int what, Object data1) {
        this.targetPid = targetPid;
        this.what = what;
        this.data = new Object[]{data1};
    }

    // this is a constructor that creates a message that has two data objects
    public Message(int targetPid, int what, Object data1, Object data2) {
        this.targetPid = targetPid;
        this.what = what;
        this.data = new Object[]{data1, data2};
    }

    // it returns the PID of the process that sent the message
    public int getSenderPid() {
        return senderPid;
    }

    // it sets the PID of the process that sent the message
    public void setSenderPid(int senderPid) {
        this.senderPid = senderPid;
    }

    // it returns the PID of the process receiving the message
    public int getTargetPid() {
        return targetPid;
    }

    // it returns the value that identifies the message type
    public int getWhat() {
        return what;
    }

    // it returns any additional data stored in the message
    public Object[] getData() {
        return data;
    }

    // it returns the message info in a readable format
    // it's useful for debugging and seeing what a message contains
    @Override
    public String toString() {
        return "Message{" +
                "senderPid=" + senderPid +
                ", targetPid=" + targetPid +
                ", what=" + what +
                ", data=" + Arrays.toString(data) +
                '}';
    }
}
