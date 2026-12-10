package sudoku.storage;

/** A save file or grid file couldn't be read or written, or its contents are invalid. */
public class StorageException extends RuntimeException {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
