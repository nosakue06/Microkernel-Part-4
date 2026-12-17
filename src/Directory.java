import java.util.ArrayList;

public class Directory extends FileSystemEntry  {

    /*
     * it stores files and subdirectories that are
     * contained inside directory
     *
     * the FileSystemEntry is the parent class of both the
     * File and Directory
     */
    private final ArrayList<FileSystemEntry> entries;

    /*
     * it stores directory that has this directory
     *
     * root doesn't have a parent
     */
    private Directory parent;

    public Directory(String name) {

        /*
         * the FileSystemEntry handles directory's name,
         * creation date, and modification date
         */
        super(name);

        // this creates an empty list of entries
        this.entries = new ArrayList<>();

        // no parent when it was first created
        this.parent = null;
    }

    /*
     * adds a file or subdirectory
     *
     * two entries can't have same name within
     * same directory
     */
    public boolean addEntry(FileSystemEntry entry) {

        if (entry == null ||
                findEntry(entry.getName()) != null) {
            return false;
        }

        /*
         * it adds new entry to this directory
         */
        entries.add(entry);

        /*
         * if entry is a subdirectory, record
         * this directory as its parent
         */
        if (entry instanceof Directory) {

            Directory subdirectory =
                    (Directory) entry;

            subdirectory.setParent(this);
        }

        // it updates directory's modification date
        updateLastModifiedDate();

        return true;
    }

    /*
     * it finds a file or subdirectory by name
     *
     * it returns null if no matching entry exists
     */
    public FileSystemEntry findEntry(String name) {

        for (FileSystemEntry entry : entries) {

            if (entry.getName().equals(name)) {
                return entry;
            }
        }

        return null;
    }

    /*
     * it removes file or subdirectory by name
     *
     * the FileSystem will later check whether
     * directory is empty before removing it
     */
    public boolean removeEntry(String name) {

        FileSystemEntry entry =
                findEntry(name);

        if (entry == null) {
            return false;
        }

        /*
         * removes entry
         */
        entries.remove(entry);

        /*
         * if removed entry was a directory,
         * clear its parent reference
         */
        if (entry instanceof Directory) {

            Directory subdirectory =
                    (Directory) entry;

            subdirectory.setParent(null);

        }

        // it updates directory's modification date
        updateLastModifiedDate();

        return true;
    }

    /*
     * it returns a copy of directory's entries
     *
     * prevents outside code from directly
     * changing the internal ArrayList
     */
    public ArrayList<FileSystemEntry> getEntries() {

        return new ArrayList<>(entries);
    }

    /*
     * it checks whether directory has
     * any files or subdirectories
     *
     * this'll be useful for RemoveDirctory
     */
    public boolean isEmpty() {

        return entries.isEmpty();
    }

    /*
     * it returns directory's parent
     *
     * root has no parent
     */
    public Directory getParent() {

        return parent;
    }

    /*
     * it sets parent directory
     */
    public void setParent(Directory parent) {

        this.parent = parent;
    }
}
