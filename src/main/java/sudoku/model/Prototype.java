package sudoku.model;

/**
 * Prototype pattern: an object that can produce an independent copy of itself.
 *
 * <p>Implementations must return a <b>deep</b> copy: changing the copy must
 * never change the original. Quick games rely on this so the stored
 * prototype board is never modified.
 *
 * @param <T> the type being copied
 */
public interface Prototype<T> {

    /** Returns a deep, independent copy of this object. */
    T copy();
}
