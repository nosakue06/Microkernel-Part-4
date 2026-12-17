import java.util.Arrays;

public class DiskTest extends UserProcess {

    public DiskTest() {
        super("DiskTest");
    }

    @Override
    public void run() {

        // it waits until kernel schedules the process
        acquire();

        /*
         * it asks kernel to locate disk process
         */
        Message locateDisk = new Message(
                0,
                Kernel.KernelMessageType.locate.ordinal(),
                "Disk"
        );

        sendMessage(locateDisk);

        // wait for the kernel's response
        Message response = getMessage();

        if (response == null) {
            return;
        }

        int diskPid = (int) response.getData()[0];

        if (diskPid == -1) {
            System.out.println("DiskTest: Disk not found");
            return;
        }

        /*
         * it asks disk how many blocks it contains
         */
        Message sizeRequest = new Message(
                diskPid,
                Disk.DiskMessageType.GetSize.ordinal()
        );

        sendMessage(sizeRequest);

        Message sizeResponse = getMessage();

        if (sizeResponse == null) {
            return;
        }

        int numberOfBlocks =
                (int) sizeResponse.getData()[0];

        System.out.println(
                "DiskTest: Disk has "
                        + numberOfBlocks + " blocks"
        );

        /*
         * it creates two different blocks of test data
         */
        byte[] firstBlock = new byte[4096];
        byte[] secondBlock = new byte[4096];

        Arrays.fill(firstBlock, (byte) 65);
        Arrays.fill(secondBlock, (byte) 66);

        /*
         * it writes first block to disk block 0
         */
        Message writeFirst = new Message(
                diskPid,
                Disk.DiskMessageType.Write.ordinal(),
                0,
                firstBlock
        );

        sendMessage(writeFirst);
        cooperate();

        /*
         * it writes second block to disk block 1
         */
        Message writeSecond = new Message(
                diskPid,
                Disk.DiskMessageType.Write.ordinal(),
                1,
                secondBlock
        );

        sendMessage(writeSecond);
        cooperate();

        /*
         * it reads disk block 0
         */
        Message readFirst = new Message(
                diskPid,
                Disk.DiskMessageType.Read.ordinal(),
                0
        );

        sendMessage(readFirst);

        Message firstResponse = getMessage();

        if (firstResponse == null) {
            return;
        }

        byte[] firstRead =
                (byte[]) firstResponse.getData()[0];

        /*
         * it reads disk block 1
         */
        Message readSecond = new Message(
                diskPid,
                Disk.DiskMessageType.Read.ordinal(),
                1
        );

        sendMessage(readSecond);

        Message secondResponse = getMessage();

        if (secondResponse == null) {
            return;
        }

        byte[] secondRead =
                (byte[]) secondResponse.getData()[0];



        /*
         * it compares the original data with data
         * retrieved from the disk
         */
        boolean firstMatches =
                Arrays.equals(firstBlock, firstRead);

        boolean secondMatches =
                Arrays.equals(secondBlock, secondRead);

        System.out.println(
                "DiskTest: Block 0 matches = "
                        + firstMatches
        );

        System.out.println(
                "DiskTest: Block 1 matches = "
                        + secondMatches
        );

        /*
         * this is test 3: invalid block number
         *
         * the disk has 100 blocks, numbered 0-99
         * block 100 is considered to be outside the valid
         * range
         */
        Message invalidRead = new Message(
                diskPid,
                Disk.DiskMessageType.Read.ordinal(),
                100
        );

        // it sends the invalid read request to disk
        sendMessage(invalidRead);

        // it waits for disk to return error response
        Message invalidReadResponse = getMessage();

        if (invalidReadResponse != null) {

            System.out.println(
                    "DiskTest: Invalid read result = "
                             + invalidReadResponse.getData()[0]
            );
        }

        cooperate();

        /*
         * test 4: incorrectly sized write
         *
         * every disk write should and must contain exactly 4,096 bytes
         *
         * we intentionally create an array that contains only 100 bytes
         * to verify disk rejects it
         */
        byte[] invalidBlock = new byte[100];

        Message invalidWrite = new Message(
                diskPid,
                Disk.DiskMessageType.Write.ordinal(),
                2,
                invalidBlock
        );

        // it sends the invalid write request
        sendMessage(invalidWrite);

        // disk should respond because write is invalid
        Message invalidWriteResponse = getMessage();

        if (invalidWriteResponse != null) {

            System.out.println(
                    "DiskTest: Invalid write result = "
                            + invalidWriteResponse.getData()[0]
            );
        }

        cooperate();


        /*
         * DiskTest has finished its work
         * tell kernel that the process can exit
         */
        Message exitMessage = new Message(
                0,
                Kernel.KernelMessageType.exit.ordinal()
        );

        setForKernel(exitMessage);
    }
}
