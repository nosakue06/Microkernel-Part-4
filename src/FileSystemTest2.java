import java.nio.charset.StandardCharsets;

public class FileSystemTest2 extends UserProcess {

    public FileSystemTest2() {

        // this creates this UserProcess
        super("FileSystemTest2");
    }

    @Override
    public void run() {

        // it waits until kernel schedules the process
        acquire();

        /*
         * it waits until FileSystemTest tells us
         * that /projects/notes.txt was created
         *
         * this prevents FileSystem2 from attempting
         * to read file too early
         */
        Message readyMessage = getMessage();

        if (readyMessage == null) {
            return;
        }

        System.out.println(
                "FileSystemTest2: Received ready signal"
        );

        /*
         * it locates FileSystem process
         */
        Message locateRequest = new Message(
                0,
                Kernel.KernelMessageType.locate.ordinal(),
                "FileSystem"
        );

        sendMessage(locateRequest);

        /*
         * it waits for kernel to return FileSystem's PID
         */
        Message locateResponse = getMessage();

        if (locateResponse == null) {
            return;
        }

        int fileSystemPid =
                (int) locateResponse.getData()[0];

        if (fileSystemPid == -1) {
            System.out.println(
                    "FileSystemTest2: FileSystem not found"
            );
            return;
        }

        /*
         * FileSystemTest's current directory
         * should still remain /projects
         */
        Message changeDirectory = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType
                        .SetDirectory.ordinal(),
                "/"
        );

        sendMessage(changeDirectory);
        cooperate();

        /*
         * it reads file using relative path
         * from root.
         *
         * file was created by FileSystemTest
         * is /projects/notes.txt
         */
        Message readRequest = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType
                        .ReadFile.ordinal(),
                "projects/notes.txt"
        );

        sendMessage(readRequest);

        Message response = getMessage();

        if (response == null) {
            return;
        }

        Object result = response.getData()[0];

        if (result instanceof byte[]) {

            String contents = new String(
                    (byte[]) result,
                    StandardCharsets.UTF_8
            );

            System.out.println(
                    "FileSystemTest2: Root-relative contents = "
                            + contents
            );

        } else {

            System.out.println(
                    "FileSystemTest2: Read result = "
                            + result
            );
        }

        /*
         * TEST:
         * create notes.txt in root directory
         *
         * FileSystemTest2's current directory is this: "/"
         * FileSystemTest's current directory is this: "/projects"
         */
        Message createRootFile = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.AddFile.ordinal(),
                "notes.txt",
                "Root directory test".getBytes(StandardCharsets.UTF_8)
        );

        sendMessage(createRootFile);
        cooperate();

        /*
         * it reads notes.txt using same relative filename
         *
         * because FileSystemTest2 is in the root, this should return
         * root file, not /projects/notes.txt
         */
        Message readRootFile = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.ReadFile.ordinal(),
                "notes.txt"
        );

        sendMessage(readRootFile);

        Message rootFileResponse = getMessage();

        if (rootFileResponse == null) {
            return;
        }

        Object rootFileResult = rootFileResponse.getData()[0];

        if (rootFileResult instanceof byte[]) {

            String rootContents = new String(
                    (byte[]) rootFileResult,
                    StandardCharsets.UTF_8
            );

            System.out.println(
                    "FileSystemTest2: Root notes.txt contents = "
                            + rootContents
            );

        } else {

            System.out.println(
                    "FileSystemTest2: Root notes.txt error = "
                            + rootFileResult
            );
        }



        /*
         * tell kernel this test process is finished
         */
        Message exitMessage = new Message(
                0,
                Kernel.KernelMessageType.exit.ordinal()
        );

        setForKernel(exitMessage);

    }
}
