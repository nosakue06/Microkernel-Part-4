import java.nio.charset.StandardCharsets;

public class FileSystemTest extends UserProcess {

    public FileSystemTest() {

        // this creates this UserProcess
        super("FileSystemTest");
    }

    @Override
    public void run() {

        // it waits until kernel schedules the process
        acquire();

        /*
         * it asks kernel to locate FileSystem
         */
        Message locateFileSystem = new Message(
                0,
                Kernel.KernelMessageType.locate.ordinal(),
                "FileSystem"
        );

        sendMessage(locateFileSystem);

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
                    "FileSystemTest: FileSystem not found"
            );

            return;
        }

        System.out.println(
                "FileSystemTest: FileSystem found at PID "
                        + fileSystemPid
        );

        /*
         * TEST 1:
         * create a directory called /documents
         */

        Message createDirectory = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType
                        .AddDirectory.ordinal(),
                "/documents"
        );

        sendMessage(createDirectory);
        cooperate();


        /*
         * TEST 2:
         * it creates a file inside /documents
         */
        byte[] originalData =
                "Hello from FileSystemTest!"
                        .getBytes(StandardCharsets.UTF_8);



        Message createFile = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType
                        .AddFile.ordinal(),
                "/documents/notes.txt",
                originalData
        );

        sendMessage(createFile);
        cooperate();

        /*
         * TEST 3:
         * read file back
         *
         * requests from process are queued
         * in order, so AddDirectory and AddFile
         * should be processed before ReadFile
         */
        Message readRequest = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType
                        .ReadFile.ordinal(),
                "/documents/notes.txt"
        );

        sendMessage(readRequest);

        /*
         * ReadFile returns response containing
         * the requested file contents
         */
        Message readResponse = getMessage();

        if (readResponse == null) {
            return;
        }

        /*
         * check whether FileSystem returned file data or
         * an error string
         */
        Object result = readResponse.getData()[0];

        if (result instanceof byte[]) {

            /*
             * it converts result into byte array
             */
            byte[] returnedData = (byte[]) result;

            String contents = new String(
                    returnedData,
                    StandardCharsets.UTF_8
            );

            System.out.println(
                    "FileSystemTest: ReadFile contents = "
                            + contents
            );

        } else {

            System.out.println(
                    "FileSystemTest: ReadFile result = "
                            + result
            );
        }

        /*
         * TEST 4:
         * it replaces contents of notes.txt
         */
        byte[] updatedData =
                "This file has been updated!"
                        .getBytes(StandardCharsets.UTF_8);

        Message writeRequest = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.WriteFile.ordinal(),
                "/documents/notes.txt",
                updatedData
        );

        sendMessage(writeRequest);
        cooperate();

        /*
         * TEST 5:
         * read file again to verify that
         * its contents changed
         */
        Message readUpdatedRequest = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.ReadFile.ordinal(),
                "/documents/notes.txt"
        );

        sendMessage(readUpdatedRequest);

        Message updatedResponse = getMessage();

        if (updatedResponse != null) {

            Object updatedResult =
                    updatedResponse.getData()[0];

            if (updatedResult instanceof byte[]) {

                String updatedContents = new String(
                        (byte[]) updatedResult,
                        StandardCharsets.UTF_8
                );

                System.out.println(
                        "FileSystemTest: Updated contents = "
                                + updatedContents
                );

            } else {

                System.out.println(
                        "FileSystemTest: Update result = "
                                + updatedResult
                );
            }
        }

        /*
         * TEST 6:
         *
         * it lists the contents of /documents
         *
         * we expect to get notes.txt
         */
        Message listRequest = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.List.ordinal(),
                "/documents"
        );

        sendMessage(listRequest);

        /*
         * FileSystem sends a message for
         * each directory entry, followed by
         * LIST_COMPLETE
         */
        System.out.println(
                "FileSystemTest: Listing /documents"
        );

        while (true) {

            Message listResponse = getMessage();

            if (listResponse == null) {
                return;
            }

            Object listResult = listResponse.getData()[0];

            /*
             * it stops when FileSystem reports listing is finished
             */
            if ("LIST_COMPLETE".equals(listResult)) {
                break;
            }

            /*
             * it prints the info about each
             * file or subdirectory
             */
            System.out.println(
                    "FileSystemTest: " + listResult
            );

            cooperate();
        }

        /*
         * TEST 7:
         * it removes notes.txt from /documents
         */
        Message removeFileRequest = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.RemoveFile.ordinal(),
                "/documents/notes.txt"
        );

        // it asks FileSystem to remove file
        sendMessage(removeFileRequest);

        cooperate();

        /*
         * TEST 8:
         * list /documents again to verify
         * that notes.txt was removed
         */
        Message listAfterRemoval = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.List.ordinal(),
                "/documents"
        );

        sendMessage(listAfterRemoval);

        System.out.println(
                "FileSystemTest: Listing /documents after removal"
        );

        /*
         * it counts remaining directory entries
         */
        int remainingEntries = 0;

        while (true) {

            Message listResponse = getMessage();

            if (listResponse == null) {
                return;
            }

            Object listResult = listResponse.getData()[0];

            /*
             * it stops when directory
             * listing is complete
             */
            if ("LIST_COMPLETE".equals(listResult)) {
                break;
            }

            /*
             * it displays any remaining entries
             */
            System.out.println(
                    "FileSystemTest: " + listResult
            );

            remainingEntries++;

            cooperate();
        }

        /*
         * it confirms whether directory is empty
         */
        System.out.println(
                "FileSystemTest: Remaining entries = "
                        + remainingEntries
        );

        /*
         * TEST 9:
         * it removes the now-empty /documents directory
         */
        Message removeDirectoryRequest = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.RemoveDirectory.ordinal(),
                "/documents"
        );

        sendMessage(removeDirectoryRequest);
        cooperate();

        /*
         * TEST 10:
         * list root directory to confirm
         * that /documents was removed
         */
        Message listRootRequest = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.List.ordinal(),
                "/"
        );

        sendMessage(listRootRequest);

        System.out.println(
                "FileSystemTest: Listing root after directory removal"
        );

        boolean documentsStillExists = false;

        while (true) {

            Message rootListResponse = getMessage();

            if (rootListResponse == null) {
                return;
            }

            Object listResult = rootListResponse.getData()[0];

            if ("LIST_COMPLETE".equals(listResult)) {
                break;
            }

            System.out.println(
                    "FileSystemTest: " + listResult
            );

            if (result instanceof String &&
                    ((String) result).contains("Name: documents")) {

                documentsStillExists = true;
            }

            cooperate();
        }

        /*
         * it confirms directory is gone
         */
        System.out.println(
                "FileSystemTest: documents removed = "
                        + !documentsStillExists
        );

        /*
         * TEST 11:
         * create new directory called /projects
         */
        Message createProjects = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.AddDirectory.ordinal(),
                "/projects"
        );

        sendMessage(createProjects);
        cooperate();

        /*
         * TEST 12:
         * it changes this process's current working
         * directory to /projects
         */
        Message changeDirectory = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.SetDirectory.ordinal(),
                "/projects"
        );

        sendMessage(changeDirectory);
        cooperate();

        /*
         * TEST 13:
         * it creates a file using relative path
         *
         * because current directory is /projects,
         * notes.txt should be created at:
         *
         * /projects/notes.txt
         */
        Message createRelativeFile = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.AddFile.ordinal(),
                "notes.txt",
                "Relative path test".getBytes(
                        StandardCharsets.UTF_8
                )
        );

        sendMessage(createRelativeFile);
        cooperate();

        /*
         * TEST 14:
         * it reads file using a relative path
         */

        Message readRelativeFile = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.ReadFile.ordinal(),
                "./notes.txt"
        );

        sendMessage(readRelativeFile);

        Message relativeResponse = getMessage();

        if (relativeResponse == null) {
            return;
        }

        Object relativeResult = relativeResponse.getData()[0];

        if (relativeResult instanceof byte[]) {

            String contents = new String(
                    (byte[]) relativeResult,
                    StandardCharsets.UTF_8
            );

            System.out.println(
                    "FileSystemTest: Relative path contents = "
                            + contents
            );

        } else {

            System.out.println(
                    "FileSystemTest: Relative path error = "
                            + relativeResult
            );
        }

        /*
         * TEST 15:
         * it uses .. to navigate to parent directory
         *
         * current directory: /projects
         * ../projects/notes.txt resolves to:
         * /projects/notes.txt
         */

        Message readParentPath = new Message(
                fileSystemPid,
                FileSystem.FileSystemMessageType.ReadFile.ordinal(),
                "../projects/notes.txt"
        );

        sendMessage(readParentPath);

        Message parentResponse = getMessage();

        if (parentResponse == null) {
            return;
        }

        Object parentResult = parentResponse.getData()[0];

        if (parentResult instanceof byte[]) {

            System.out.println(
                    "FileSystemTest: Parent path contents = "
                            + new String(
                            (byte[]) parentResult,
                            StandardCharsets.UTF_8
                    )
            );

        } else {

            System.out.println(
                    "FileSystemTest: Parent path error = "
                            + parentResult
            );
        }

        /*
         * it locates FileSystemTest2 so we can tell
         * it that file is ready
         */
        Message locateTest2 = new Message(
                0,
                Kernel.KernelMessageType.locate.ordinal(),
                "FileSystemTest2"
        );

        sendMessage(locateTest2);

        Message test2Response = getMessage();

        if (test2Response == null) {
            return;
        }

        int test2Pid = (int) test2Response.getData()[0];

        if (test2Pid != -1) {

            /*
             * it tells FileSystemTest2 that file is
             * ready to be read
             */
            Message readySignal = new Message(
                    test2Pid,
                    0,
                    "FILE_READY"
            );

            sendMessage(readySignal);

            System.out.println(
                    "FileSystemTest: Sent ready signal to FileSystemTest2"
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
