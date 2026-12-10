package sudoku.model;

/** Where a cell's value came from. Decides whether the player may edit it. */
public enum CellOrigin {

    /** Part of the original puzzle. Locked. */
    GIVEN,

    /** Filled in by a hint. Locked, just like a given. */
    HINT,

    /** Belongs to the player: either empty or entered by the player. Editable. */
    USER;

    /** True for origins the player can't change (givens and hints). */
    public boolean isLocked() {
        return this == GIVEN || this == HINT;
    }
}
