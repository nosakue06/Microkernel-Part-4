import java.util.Arrays;

public class File extends FileSystemEntry {

    // each block has 4096 bytes
    private static final int BLOCK_SIZE = 4096;

    // it stores actual contents of file
    private byte[] data;

    // it stores size of file in blocks
    private int sizeInBlocks;

    public File(String name, byte[] data) {

        /*
         * the FileSystemEntry handles file's name,
         * creation date, and last modified date
         */
        super(name);

        /*
         * it stores a copy of file's contents
         *
         * if no data is provided, create empty
         * byte array
         */
        if (data == null) {
            this.data = new byte[0];
        } else {
            this.data = Arrays.copyOf(data, data.length);
        }

        // this calculates file's size in blocks
        updateSizeInBlocks();
    }

    /*
     * this calculates how many 4096-byte blocks
     * are needed to store file
     */
    private void updateSizeInBlocks() {

        /*
         * it rounds up because even a partially
         * filled block counts as just one block
         *
         * an empty file uses those zero blocks
         */
        sizeInBlocks =
                (data.length + BLOCK_SIZE - 1) / BLOCK_SIZE;
    }

    // it returns file's size in blocks
    public int getSizeInBlocks() {
        return sizeInBlocks;
    }

    /*
     * it returns a copy of file's contents
     *
     * this prevents outside code from directly
     * changing the stored byte array
     */
    public byte[] getData() {
        return Arrays.copyOf(data, data.length);
    }

    /*
     * it replaces file's existing contents
     * with new byte array
     */
    public void setData(byte[] newData) {

        if (newData == null) {
            this.data = new byte[0];
        } else {
            this.data = Arrays.copyOf(
                    newData,
                    newData.length
            );
        }

        // it recalculates size in blocks
        updateSizeInBlocks();

        // it records that file was modified
        updateLastModifiedDate();
    }
}


