import java.io.IOException;
import java.io.RandomAccessFile;

public class Disk extends UserProcess {

    // these are operations that Disk can perform
    public enum DiskMessageType {
        Read,
        Write,
        GetSize
    }

    // each disk block has 4096 bytes
    private static final int BLOCK_SIZE = 4096;

    // the number of blocks in simulated disk
    private static final int NUMBER_OF_BLOCKS = 100;

    // RandomAccessFile represents simulated disk
    private RandomAccessFile diskFile;

    public Disk() {

        // this creates the UserProcess with name Disk
        super("Disk");

        try {

            /*
             * this will open or create file that'll
             * represent simulated disk
             *
             * "rw" = reading and writing
             */
            diskFile = new RandomAccessFile(
                    "disk.dat",
                    "rw"
            );

            /*
             * it sets total disk capacity
             *
             * 100 blocks * 4096 bytes = 409600 bytes
             */
            diskFile.setLength(
                    (long) NUMBER_OF_BLOCKS * BLOCK_SIZE
            );
        } catch (IOException e) {

            throw new RuntimeException(
                    "Unable to initialize simulated disk",
                    e
            );
        }
    }

    /*
     * it reads one block from simulated disk
     *
     * each block has 4096 bytes
     * block number determines where reading begins
     */
    private byte[] readBlock(int blockNumber)
            throws IOException {

        /*
         * it checks whether the requested block exists
         *
         * valid block numbers are 0 through 99 because the disk has 100 blocks
         */
        if (blockNumber < 0 ||
                blockNumber >= NUMBER_OF_BLOCKS) {

            throw new IOException(
                    "Invalid disk block number: " + blockNumber
            );
        }

        /*
         * calculates where block begins
         *
         * examples:
         * block 0 starts at byte 0
         * block 1 starts at byte 4096
         * block2 starts at byte 8192
         */
        long position =
                (long) blockNumber * BLOCK_SIZE;

        /*
         * it moves the file pointer to beginning of the
         * requested block
         */
        diskFile.seek(position);

        /*
         * it creates a byte array large enough to hold
         * exactly one block
         */
        byte[] data = new byte[BLOCK_SIZE];

        /*
         * it reads all 4096 bytes into array
         */
        diskFile.readFully(data);

        /*
         * it returns block contents
         */
        return data;
    }

    /*
     * this writes one block of data to simulated disk
     *
     * each block must contain exactly 4096 bytes
     */
    private void writeBlock(int blockNumber, byte[] data)
            throws IOException {

        /*
         * it checks whether requested block number
         * is within disk's valid range
         *
         * disk has 100 blocks, so valid block
         * numbers are 0 through 99
         */
        if (blockNumber < 0 ||
                blockNumber >= NUMBER_OF_BLOCKS) {

            throw new IOException(
                    "Invalid disk block number: " + blockNumber
            );
        }

        /*
         * it checks whether data exists and contains
         * exactly 4096 bytes
         */
        if (data == null || data.length != BLOCK_SIZE) {

            throw new IOException(
                    "Data must contain exactly 4096 bytes"
            );
        }

        /*
         * it calculates starting byte position
         * of the requested block
         */
        long position =
                (long) blockNumber * BLOCK_SIZE;

        /*
         * it moves file pointer to beginning
         * of the selected block
         */
        diskFile.seek(position);

        /*
         * it writes all 4096 bytes into disk file
         */
        diskFile.write(data);
    }

    @Override
    public void run() {

        // wait till kernel finishes scheduling disk
        acquire();

        // disk continuously waits for requests
        while (true) {

            // enable process to yield when neccessary
            cooperate();

            // disk requests will be processed right here
            Message message = getMessage();

            if (message == null) {
                continue;
            }

            // gets requested disk operation
            int messageTypeNumber = message.getWhat();

            // makes sure operation number is valid
            if (messageTypeNumber < 0 ||
                    messageTypeNumber >= DiskMessageType.values().length) {
                continue;
            }

            DiskMessageType messageType =
                    DiskMessageType.values()[messageTypeNumber];

            switch (messageType) {

                case GetSize:

                    /*
                     * GetSize returns total number of
                     * blocks in simulated disk
                     *
                     * disk currently contains 100 blocks
                     * of 4096 bytes each
                     */
                    Message response = new Message(
                            message.getSenderPid(),
                            DiskMessageType.GetSize.ordinal(),
                            NUMBER_OF_BLOCKS
                    );

                    // it sends the response to requesting process
                    sendMessage(response);

                    break;

                case Read:

                    try {

                        /*
                         * the requesting process places block
                         * number inside message data[0]
                         */
                        int blockNumber =
                                (int) message.getData()[0];

                        /*
                         * it reads requested 4096-byte block
                         */
                        byte[] blockData =
                                readBlock(blockNumber);

                        /*
                         * it sends block contents back
                         * to requesting process
                         */
                        Message readResponse = new Message(
                                message.getSenderPid(),
                                DiskMessageType.Read.ordinal(),
                                blockData
                        );

                        sendMessage(readResponse);

                    } catch (IOException | ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * it sends an error response if block is
                         * invalid or request is malformed
                         */
                        Message errorResponse = new Message(
                                message.getSenderPid(),
                                DiskMessageType.Read.ordinal(),
                                "ERROR: " + e.getMessage()
                        );

                        sendMessage(errorResponse);
                    }

                    // we'll implement Read next
                    break;

                case Write:

                    try {

                        /*
                         * data[0] contains block number
                         *
                         * data[1] contains byte array
                         * that should be written
                         */
                        int blockNumber =
                                (int) message.getData()[0];

                        byte[] blockData =
                                (byte[]) message.getData()[1];

                        /*
                         * it writes block to simulated disk
                         */
                       writeBlock(blockNumber, blockData);

                       /*
                        * a successful write doesn't require
                        * a response message
                        */

                    } catch (IOException | ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * it sends an error message back to
                         * process that requested the write
                         *
                         */
                        Message errorResponse = new Message(
                                message.getSenderPid(),
                                DiskMessageType.Write.ordinal(),
                                "ERROR: " + e.getMessage()
                        );

                        sendMessage(errorResponse);
                    }


                    break;

            }
        }
    }
}
