import java.time.LocalDateTime;

public abstract class FileSystemEntry {

    // this is the name of file or directory
    private final String name;

    // this is the date and time when it was created
    private final LocalDateTime creationDate;

    // this is the date and time when it was last modified
    private LocalDateTime lastModifiedDate;

    protected FileSystemEntry(String name) {

        // this saves name of this entry
        this.name = name;

        // this records the current creation time
        this.creationDate = LocalDateTime.now();

        // this is a newly created entry that's also newly modified
        this.lastModifiedDate = creationDate;
    }

    // this returns name of this entry
    public String getName() {
        return name;
    }

    // this returns when entry was created
    public LocalDateTime getCreationDate() {
        return creationDate;
    }

    // this returns when entry was last modified
    public LocalDateTime getLastModifiedDate() {
        return lastModifiedDate;
    }

    // this updates modification time
    protected void updateLastModifiedDate() {
        lastModifiedDate = LocalDateTime.now();
    }
}
