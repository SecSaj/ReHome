
/**
 * Internal model data for one free item and its waiting students. Only
 * ReHomeModel changes an Item's queue, status, or deadline.
 */
class Item
{
    /** Permanent numeric identifier for the listing. */
    final int id;

    /** Validated item name. */
    final String name;

    /** Optional item description. */
    final String description;

    /** Optional item category. */
    final String category;

    /** FIFO students awaiting this listing. */
    final LinkedQueue<String> waitlist;

    /** Whether the current offer was accepted as a claim. */
    boolean claimed;

    /** Whether a donor verified successful pickup. */
    boolean pickupConfirmed;

    /** Epoch-millisecond deadline, or zero if no offer is active. */
    long offerDeadlineMillis;

    /**
     * Creates an unclaimed listing with an empty FIFO waitlist and no deadline.
     * The model validates all supplied values before calling this constructor.
     *
     * @param id
     *            stable numeric listing ID
     * @param name
     *            validated item name
     * @param description
     *            validated optional description
     * @param category
     *            validated optional category
     */
    Item(int id, String name, String description, String category)
    {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.waitlist = new LinkedQueue<String>();
        this.claimed = false;
        this.pickupConfirmed = false;
        this.offerDeadlineMillis = 0L;
    }


    /**
     * Produces a read-only representation of the current item state.
     *
     * @return a snapshot containing a copy of the waitlist names
     */
    ItemSnapshot snapshot()
    {
        return new ItemSnapshot(
            id,
            name,
            description,
            category,
            claimed,
            pickupConfirmed,
            offerDeadlineMillis,
            waitlist.toList());
    }
}
