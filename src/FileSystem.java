import java.util.ArrayList;
import java.util.HashMap;

public class FileSystem extends UserProcess {

    /*
     * these are operations that other processes
     * can request from FileSystem
     */
    public enum FileSystemMessageType {
        SetDirectory,
        AddFile,
        AddDirectory,
        RemoveFile,
        RemoveDirectory,
        List,
        ReadFile,
        WriteFile
    }

    /*
     * root directory - starting point of entire file system
     */
    private final Directory root;

    /*
     * each client process has its own CWD (current working directory)
     *
     * key: process ID (PID)
     * value: current Directory object
     */
    private final HashMap<Integer, Directory>
            currentDirectories;

    public FileSystem() {

        // it creates FileSystem UserProcess
        super("FileSystem");

        /*
         * creates root directory
         *
         * every file and subdirectory will
         * eventually exist underneath the root
         */
        this.root = new Directory("/");

        /*
         * this creates map that remembers each process's
         * current working directory
         */
        this.currentDirectories = new HashMap<>();

    }

    /*
     * it returns current directory belonging
     * to the specified client process
     *
     * if client has never contacted the
     * FileSystem before, its default is the root
     */
    private Directory getCurrentDirectory(int pid) {

        return currentDirectories.computeIfAbsent(
                pid,
                key -> root
        );
    }

    /*
     * it resolves a path to an existing
     * file or directory
     *
     * absolute paths - begin at root
     * relative paths - begin at the client's current directory
     * client's current directory
     *
     * "." means current directory
     * ".." means parent directory
     *
     */
    private FileSystemEntry resolvePath(
            int pid,
            String path) {

        // reject missing or empty paths
        if (path == null || path.isEmpty()) {
            return null;
        }

        /*
         * decide where the traversal begins
         */
        Directory current;

        if (path.startsWith("/")) {

            current = root;
        } else {

            current = getCurrentDirectory(pid);
        }

        /*
         * the root refers directly to the root
         */
        if (path.equals("/")) {
            return root;
        }

        /*
         * split the path into components
         */
        String[] components = path.split("/");

        FileSystemEntry entry = current;

        /*
         * it processes each component in order
         */
        for (int i = 0; i < components.length; i++) {

            String component = components[i];

            /*
             * ignore empty components and ".".
             */
            if (component.isEmpty() ||
                    component.equals(".")) {

                continue;
            }

            /*
             * ".." moves to parent
             *
             * if already at the root, remain there
             */
            if (component.equals("..")) {

                if (current.getParent() != null) {

                    current = current.getParent();
                }

                entry = current;
                continue;
            }

            /*
             * because a file can contain children,
             * the current entry must be a directory before
             * searching for another component
             */
            if (!(entry instanceof Directory)) {
                return null;
            }

            /*
             * find next entry
             */
            entry = current.findEntry(component);

            if (entry == null) {
                return null;
            }

            /*
             * if entry is a directory, update
             * current directory
             */
            if (entry instanceof Directory) {

                current = (Directory) entry;
            }

            /*
             * if entry is a file, check
             * whether any more path components
             * still need to be processed
             */
            else {

                for(int j = i + 1;
                    j < components.length;
                    j++) {

                    /*
                     * ignore the empty trailing
                     * components, but reject
                     * any meaningful component
                     * after a file
                     */
                    if (!components[j].isEmpty()) {
                        return null;
                    }
                }

                /*
                 * the file is considered to be the final entry
                 */
                return entry;
            }
        }

        return entry;
    }

    /*
     * find directory that should contain
     * final entry of a path
     */
    private Directory resolveParentDirectory(
            int pid,
            String path) {

        if (path == null || path.isEmpty()) {
            return null;
        }

        /*
         * it removes trailing slashes
         */
        String normalized = path;

        while (normalized.length() > 1 &&
                normalized.endsWith("/")) {

            normalized =
                    normalized.substring(
                            0,
                            normalized.length() - 1
                    );
        }

        /*
         * find final slash
         */
        int lastSlash =
                normalized.lastIndexOf('/');

        /*
         * no slash - parent is the client's current directory
         */
        if (lastSlash == -1) {

            return getCurrentDirectory(pid);
        }

        /*
         * a slash at index 0 - the parent is root
         */
        if (lastSlash == 0) {

            return root;
        }

        /*
         * everything before last slash is parent path
         */
        String parentPath =
                normalized.substring(
                        0,
                        lastSlash
                );

        /*
         * it resolves that parent path
         */
        FileSystemEntry parentEntry =
                resolvePath(pid, parentPath);

        /*
         * parent must be a directory
         */
        if (parentEntry instanceof Directory) {

            return (Directory) parentEntry;
        }

        return null;

    }

    /*
     * get final name from a path. this'll be useful
     * for AddFile, AddDirectory, and removal operations
     */
    private String getEntryName(String path) {

        if (path == null || path.isEmpty()) {
            return null;
        }

        /*
         * it removes trailing slashes
         */
        String normalized = path;

        while (normalized.length() > 1 &&
                normalized.endsWith("/")) {

            normalized =
                    normalized.substring(
                            0,
                            normalized.length() - 1
                    );
        }

        /*
         * find last slash
         */
        int lastSlash =
                normalized.lastIndexOf('/');

        /*
         * return everything after it
         */
        return normalized.substring(
                lastSlash + 1
        );

    }

    /*
     * it changes current working directory
     * for specific client process. each
     * process is identified by its PID
     */
    private String setDirectory(int pid, String path) {

        /*
         * find file or directory
         * represented by requested path
         */
        FileSystemEntry entry =
                resolvePath(pid, path);

        /*
         * if nothing exists at this path, return
         * error message
         */
        if (entry == null) {

            return "ERROR: Path does not exist: " + path;
        }

        /*
         * the requested path must refer to a directory,
         * not regular file
         */
        if (!(entry instanceof Directory)) {

            return "ERROR: Path is not a directory: " + path;
        }

        /*
         * it updates only this client's current
         * working directory
         */
        currentDirectories.put(
                pid,
                (Directory) entry
        );

        /*
         * null - operation succeeded
         *
         * successful setdirectory operations
         * don't send a response
         */
        return null;
    }

    /*
     * create new directory at requested path
     *
     * returns null when it's successful
     * returns an error message when it's unsuccessful
     */
    private String addDirectory(int pid, String path) {

        /*
         * make sure path exists as valid string
         */
        if (path == null || path.isEmpty()) {

            return "ERROR: Directory path cannot be empty";
        }

        /*
         * find parent directory where new directory should
         * be created
         */
        Directory parent =
                resolveParentDirectory(pid, path);

        if (parent == null) {

            return "ERROR: Parent directory does not exist: "
                    + path;
        }

        /*
         * it extracts name of new directory
         */
        String directoryName =
                getEntryName(path);

        /*
         * it rejects invalid directory names
         *
         * "." and ".." have special meanings
         * in unix-style paths
         */
        if (directoryName == null ||
                 directoryName.isEmpty() ||
                 directoryName.equals(".") ||
                 directoryName.equals("..")) {

           return "ERROR: Invalid directory name";

        }

        /*
         * it prevents duplicate names in
         * the same parent directory
         */
        if (parent.findEntry(directoryName) != null) {

            return "ERROR: Entry already exists: "
                    + directoryName;
        }

        /*
         * it creates new Directory object
         */
        Directory newDirectory =
                new Directory(directoryName);

        /*
         * it adds it to parent directory
         *
         * Directory.addEntry() also records
         * new directory's parent reference
         */
        boolean added =
                parent.addEntry(newDirectory);

        if (!added) {

            return "ERROR: Unable to create directory: "
                    + directoryName;
        }

        /*
         * directory was created successfully
         *
         * no response message is required
         */
        return null;
    }

    /*
     * create a new file at requested path
     *
     * returns null when it's successful
     * returns an error message when it's unsuccessful
     */
    private String addFile(int pid, String path, byte[] data) {

        /*
         * make sure file path is valid
         */
        if (path == null || path.isEmpty()) {

            return "ERROR: File path cannot be empty";
        }

        /*
         * find directory where new file should
         * be created
         */
        Directory parent =
                resolveParentDirectory(pid, path);

        if (parent == null) {

            return "ERROR: Parent directory does not exist: "
                    + path;
        }

        /*
         * extracts name of file
         */
        String fileName =
                getEntryName(path);

        /*
         * it rejects invalid names
         *
         * "." and ".." - directories
         * in unix-style path processing
         */
        if (fileName == null ||
                fileName.isEmpty() ||
                fileName.equals(".") ||
                fileName.equals("..")) {

            return "ERROR: Invalid file name";

        }

        /*
         * it prevents duplicate files or directories with
         * same name
         */
        if (parent.findEntry(fileName) != null) {

            return "ERROR: Entry already exists: "
                    + fileName;
        }

        /*
         * it makes sure file contents exist
         *
         * empty byte array is allowed, but a missing
         * array is treated as an invalid request
         */
        if (data == null) {

            return "ERROR: File data cannot be null";
        }

        /*
         * it creates new file
         *
         * file constructor stores a copy
         * of byte array and calculates its size
         * in blocks
         */
        File newFile = new File(fileName, data);

        /*
         * it adds it to parent directory
         */
        boolean added =
                parent.addEntry(newFile);

        if (!added) {

            return "ERROR: Unable to create file: "
                    + fileName;
        }

        /*
         * file was created successfully
         *
         * no response message is required
         */
        return null;
    }

    /*
     * removes an existing file from file system
     *
     * returns null when it's successful
     * returns an error message when its unsuccessful
     */
    private String removeFile(int pid, String path) {

        /*
         * make sure path is valid
         */
        if (path == null || path.isEmpty()) {

            return "ERROR: File path cannot be empty";
        }

        /*
         * find existing file using its path
         */
         FileSystemEntry entry =
                resolvePath(pid, path);

         /*
          * if nothing exists at path, return error
          */

        if (entry == null) {

            return "ERROR: File does not exist: " + path;
        }

        /*
         * make sure entry is actually a file
         */
        if (!(entry instanceof File)) {

            return "ERROR: Path is not a file: " + path;
        }

        /*
         * find directory that has the file
         */
        Directory parent =
                resolveParentDirectory(pid, path);

        if (parent == null) {

            return "ERROR: Parent directory not found: " + path;
        }


        /*
         * extracts name of file
         */
        String fileName =
                getEntryName(path);


        /*
         * it removes file from parent directory
         */
        boolean removed =
                parent.removeEntry(fileName);

        if (!removed) {

            return "ERROR: Unable to remove file: " + path;
        }

        /*
         * file was created successfully
         *
         * no response message is required
         */
        return null;
    }

    /*
     * removes an existing directory from file system
     *
     * directory must be empty before it can be removed
     *
     * returns null when it's successful
     * returns an error message when it's unsuccessful
     */
    private String removeDirectory(int pid, String path) {

        /*
         * make sure path is valid
         */
        if (path == null || path.isEmpty()) {

            return "ERROR: Directory path cannot be empty";
        }

        /*
         * find directory represented by this path
         */
        FileSystemEntry entry =
                resolvePath(pid, path);

        if (entry == null) {

            return "ERROR: Directory does not exist: " + path;
        }

        /*
         * make sure entry is actually a directory
         */
        if (!(entry instanceof Directory)) {
            return "ERROR: Path is not a directory: " + path;
        }

        Directory directory = (Directory) entry;

        /*
         * root directory must never be removed
         */
        if (directory == root) {
            return "ERROR: Cannot remove root directory";
        }

        /*
         * for assignment 3, it requires directories
         * to be empty before removal
         */
        if (!directory.isEmpty()) {
            return "ERROR: Directory is not empty: " + path;
        }

        /*
         * don't remove directory that's currently
         * being used by client process
         */
        for (Directory current : currentDirectories.values()) {

            if (current == directory) {
                return "ERROR: Directory is currently in use";
            }
        }

        /*
         * find directory that contains the one we
         * want to remove
         *
         * use actual parent reference, rather than
         * reparsing original path
         */
        Directory parent = directory.getParent();

        if (parent == null) {
            return "ERROR: Parent directory not found";
        }

        /*
         * it removes the directory from its parent
         *
         * Directory.removeEntry() also clears
         * the removed directory's parent reference
         */
        boolean removed =
                parent.removeEntry(directory.getName());

        if (!removed) {
            return "ERROR: Unable to remove directory: " + path;
        }

        /*
         * directory was created successfully
         *
         * no response is required
         */
        return null;
    }

    /*
     * it lists the contents of existing directory
     *
     * each entry includes:
     * - type (File or Directory)
     * - name
     * - creation date
     * - last modified date
     * - size in blocks (for files)
     *
     * returns an ArrayList of formatted strings
     *
     * throws an exception if requested path
     * doesn't refer to a valid directory
     */
    private ArrayList<String> listDirectory(
            int pid,
            String path) {

        /*
         * find file or directory represented by this path
         */
        FileSystemEntry entry =
                resolvePath(pid, path);

        /*
         * path must exist and must refer
         * to a directory
         */
        if (!(entry instanceof Directory)) {

            throw new IllegalArgumentException(
                    "ERROR: Directory does not exist: " + path
            );
        }

        Directory directory = (Directory) entry;

        /*
         * it creates a list to hold the formatted
         * info about each entry
         */
        ArrayList<String> results =
                new ArrayList<>();


        /*
         * examine every file and subdirectory that's
         * inside requested directory
         */
        for (FileSystemEntry child : directory.getEntries()) {

            String type;

            /*
             * it determines whether this entry
             * is a File or Directory
             */
            if (child instanceof Directory) {
                type = "Directory";
            } else {
                type = "File";
            }

            /*
             * start building entry description
             */
            String description =
                    "Type: " + type
                            + ", Name: " + child.getName()
                            + ", Created: " + child.getCreationDate()
                            + ", Modified: " + child.getLastModifiedDate();

            /*
             * the files must also display their size
             * in blocks
             */
            if (child instanceof File) {

                File file = (File) child;

                description +=
                        ", Size: " + file.getSizeInBlocks()
                                + " blocks";
            }

            /*
             * add formatted entry to results
             */
            results.add(description);
        }

        return results;
    }

    /*
     * read contents of existing file
     *
     * path can be absolute or relative
     *
     * it returns file's contents as a byte array.
     * it throws an exception if file doesn't exist
     * or path refers to a directory
     *
     */
    private byte[] readFile(int pid, String path) {

        /*
         * find file or directory represented by this requested path
         */
        FileSystemEntry entry =
                resolvePath(pid, path);

        /*
         * make sure path exists
         */
        if (entry == null) {

            throw new IllegalArgumentException(
                    "File does not exist: " + path
            );
        }

        /*
         * make sure requested entry is actually a file
         */
        if (!(entry instanceof File)) {

            throw new IllegalArgumentException(
                    "Path is not a file: " + path
            );
        }

        /*
         * it converts the entry into a File object
         */
        File file = (File) entry;

        /*
         * it returns a copy of the file's contents
         *
         * File.getData() already returns defensive copy
         * of its byte array
         */

        return file.getData();
    }

    /*
     * it replaces the contents of an existing file
     *
     * path can be absolute or relative
     *
     * returns null when its successful
     * returns an error message when its unsuccessful
     *
     */
    private String writeFile(int pid, String path, byte[] data) {

        /*
         * make sure file path is valid
         */
        if (path == null || path.isEmpty()) {

            return "ERROR: File path cannot be empty";
        }

        /*
         * it makes sure new data exists
         *
         * an empty byte array is enabled,
         * but null is considered to be invalid
         */
        if (data == null) {

            return "ERROR: File data cannot be null";
        }

        /*
         * find file represented by this path
         */
        FileSystemEntry entry =
                resolvePath(pid, path);


        /*
         * it checks whether file exists
         */
        if (entry == null) {

            return "ERROR: File does not exist: " + path;
        }

        /*
         * make sure path refers to a file,
         * not a directory
         */
        if (!(entry instanceof File)) {

            return "ERROR: Path is not a file: " + path;
        }

        /*
         * it converts the entry into a File object
         */
        File file = (File) entry;


        /*
         * it replaces existing file contents
         *
         * File.setData() also:
         * - copies new byte array
         * - recalculates size in blocks
         * - updates last modified date
         */
        file.setData(data);

        /*
         * file was successfully updated
         *
         * no response message is required
         */
        return null;
    }

    @Override
    public void run() {

        /*
         * it waits until kernel schedules the
         * FileSystem for first time
         */
        acquire();

        /*
         * the FileSystem continuously waits
         * for requests from the other processes
         */
        while (true) {

            // it checks whether its quantum expired
            cooperate();

            // it waits for next FileSystem request
            Message message = getMessage();

            if (message == null) {
                continue;
            }

            /*
             * it determines which file-system operation
             * the requesting process wants
             */
            int messageTypeNumber =
                    message.getWhat();

            /*
             * it ignores invalid operation numbers
             */
            if (messageTypeNumber < 0 ||
                    messageTypeNumber >=
                            FileSystemMessageType.values().length) {
                continue;
            }

            FileSystemMessageType messageType =
                    FileSystemMessageType.values()
                            [messageTypeNumber];

            /*
             * it gets process ID of client that sent
             * this request
             */
            int senderPid =
                    message.getSenderPid();

            /*
             * it makes sure the client has current
             * working directory
             */
            Directory currentDirectory =
                    getCurrentDirectory(senderPid);

            /*
             * we'll implement each operation
             * in next steps
             */
            switch (messageType) {

                case SetDirectory:

                    /*
                     * data[0] contains directory path that's
                     * requested by client process
                     */
                    try {

                        String path =
                                (String) message.getData()[0];

                        /*
                         * attempt to change this client's
                         * current working directory
                         */
                        String error =
                                setDirectory(senderPid, path);

                        /*
                         * only send response when something
                         * went wrong
                         */
                        if (error != null) {

                            Message errorResponse = new Message(
                                    senderPid,
                                    FileSystemMessageType.SetDirectory.ordinal(),
                                    error
                            );

                            sendMessage(errorResponse);
                        }

                    } catch (ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * it reports malformed requests
                         */
                        Message errorResponse = new Message(
                                senderPid,
                                FileSystemMessageType.SetDirectory.ordinal(),
                                "ERROR: Invalid SetDirectory request"
                        );

                        sendMessage(errorResponse);
                    }

                    break;

                case AddFile:

                    try {

                        /*
                         * data[0] has file path
                         *
                         * data[1] has byte array that
                         * should be stored in file
                         */
                        String path =
                                (String) message.getData()[0];

                        byte[] fileData =
                                (byte[]) message.getData()[1];

                        /*
                         * Attempt to create file
                         */
                        String error =
                                addFile(senderPid, path, fileData);

                        /*
                         * only send response if
                         * the operation failed
                         */
                        if (error != null) {

                            Message errorResponse = new Message(
                                    senderPid,
                                    FileSystemMessageType.AddFile.ordinal(),
                                    error
                            );

                            sendMessage(errorResponse);
                        }

                    } catch (ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * report malformed requests
                         */
                        Message errorResponse = new Message(
                                senderPid,
                                FileSystemMessageType.AddFile.ordinal(),
                                "ERROR: Invalid AddFile request"
                        );

                        sendMessage(errorResponse);

                    }

                    break;

                case AddDirectory:

                    try {

                        /*
                         * the client provides path in
                         * message data[0]
                         */
                        String path =
                                (String) message.getData()[0];


                        /*
                         * Attempt to create directory
                         */
                        String error =
                                addDirectory(senderPid, path);

                        /*
                         * successful AddDirectory requests
                         * don't send a response
                         *
                         * only errors are reported
                         */
                        if (error != null) {

                            Message errorResponse = new Message(
                                    senderPid,
                                    FileSystemMessageType.AddDirectory.ordinal(),
                                    error
                            );

                            sendMessage(errorResponse);
                        }

                    } catch (ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * report malformed request
                         */
                        Message errorResponse = new Message(
                                senderPid,
                                FileSystemMessageType.AddDirectory.ordinal(),
                                "ERROR: Invalid AddDirectory request"
                        );

                        sendMessage(errorResponse);

                    }

                    break;

                case RemoveFile:

                    try {

                        /*
                         * data[0] has the path of
                         * file that should be removed
                         */
                        String path =
                                (String) message.getData()[0];

                        /*
                         * Attempt to remove file
                         */
                        String error =
                                removeFile(senderPid, path);

                        /*
                         * only send response if
                         * removal failed
                         */
                        if (error != null) {

                            Message errorResponse = new Message(
                                    senderPid,
                                    FileSystemMessageType.RemoveFile.ordinal(),
                                    error
                            );

                            sendMessage(errorResponse);
                        }

                    } catch (ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * report malformed requests
                         */
                        Message errorResponse = new Message(
                                senderPid,
                                FileSystemMessageType.RemoveFile.ordinal(),
                                "ERROR: Invalid RemoveFile request"
                        );

                        sendMessage(errorResponse);

                    }

                    break;

                case RemoveDirectory:

                    try {

                        /*
                         * data[0] contains path of directory to remove
                         */

                        String path =
                                (String) message.getData()[0];

                        /*
                         * attempt to remove directory
                         */
                        String error =
                                removeDirectory(senderPid, path);

                        /*
                         * send response only
                         * when something goes wrong
                         */
                        if (error != null) {

                            Message errorResponse = new Message(
                                    senderPid,
                                    FileSystemMessageType.RemoveDirectory.ordinal(),
                                    error
                            );

                            sendMessage(errorResponse);
                        }

                    } catch (ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * it reports malformed requests
                         */
                        Message errorResponse = new Message(
                                senderPid,
                                FileSystemMessageType.RemoveDirectory.ordinal(),
                                "ERROR: Invalid RemoveDirectory request"
                        );

                        sendMessage(errorResponse);
                    }

                    break;

                case List:

                    try {

                        /*
                         * data[0] contains directory path
                         */

                        String path =
                                (String) message.getData()[0];

                        /*
                         * retrieve formatted directory entries
                         */
                        ArrayList<String> entries =
                                listDirectory(senderPid, path);

                        /*
                         * send one message that contains one
                         * string for each directory entry
                         */
                        for (String entryDescription : entries) {

                            Message response = new Message(
                                    senderPid,
                                    FileSystemMessageType.List.ordinal(),
                                    entryDescription
                            );

                            sendMessage(response);

                            cooperate();
                        }

                        /*
                         * tells requesting process that
                         * all directory entries have been sent
                         *
                         * it's important because directory
                         * could have zero, one, or many entries
                         */
                        Message completeResponse = new Message(
                                senderPid,
                                FileSystemMessageType.List.ordinal(),
                                "LIST_COMPLETE"
                        );

                        sendMessage(completeResponse);

                    } catch (IllegalArgumentException |
                             ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * it sends an error response if path
                         * is invalid or request is malformed
                         */
                        Message errorResponse = new Message(
                                senderPid,
                                FileSystemMessageType.List.ordinal(),
                                "ERROR: " + e.getMessage()
                        );

                        sendMessage(errorResponse);
                    }

                    break;

                case ReadFile:

                    try {

                        /*
                         * data[0] contains path of the
                         * file the client wants to read
                         */

                        String path =
                                (String) message.getData()[0];

                        /*
                         * retrieve file's contents
                         */
                        byte[] fileData =
                                readFile(senderPid, path);

                        /*
                         * sends the contents back to
                         * requesting process
                         */
                        Message readResponse = new Message(
                                    senderPid,
                                    FileSystemMessageType.ReadFile.ordinal(),
                                    fileData
                            );

                            sendMessage(readResponse);

                    } catch (IllegalArgumentException |
                             ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * reports an invalid file path
                         * or malformed request
                         */
                        Message errorResponse = new Message(
                                senderPid,
                                FileSystemMessageType.ReadFile.ordinal(),
                                "ERROR: " + e.getMessage()
                        );

                        sendMessage(errorResponse);
                    }

                    break;

                case WriteFile:

                    try {

                        /*
                         * data[0] contains path of the file
                         *
                         * data[1] contains new byte array
                         * that'll replace its contents
                         */

                        String path =
                                (String) message.getData()[0];

                        byte[] newData =
                                (byte[]) message.getData()[1];

                        /*
                         * attempt to replace file contents
                         */
                        String error =
                                writeFile(senderPid, path, newData);

                        /*
                         * successful WriteFile operations
                         * don't send a response
                         *
                         * only errors are reported
                         */
                        if (error != null) {

                            Message errorResponse = new Message(
                                    senderPid,
                                    FileSystemMessageType.WriteFile.ordinal(),
                                    error
                            );

                            sendMessage(errorResponse);

                        }

                    } catch (ClassCastException |
                             ArrayIndexOutOfBoundsException e) {

                        /*
                         * it reports malformed requests
                         */
                        Message errorResponse = new Message(
                                senderPid,
                                FileSystemMessageType.WriteFile.ordinal(),
                                "ERROR: Invalid WriteFile request"
                        );

                        sendMessage(errorResponse);
                    }

                    break;

            }
        }
    }
}



