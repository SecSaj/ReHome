
import java.util.ArrayList;

/**
 * Represents a read-only snapshot of an item's information in the ReHome
 * application. The controller and console use this class to display item
 * details without directly accessing or modifying the actual Item or its linked
 * FIFO waitlist.
 */
public class ItemSnapshot
{
    /** The item's permanent identification number. */
    private final int id;

    /** The name of the donated item. */
    private final String name;

    /** The description of the item. */
    private final String description;

    /** The category assigned to the item. */
    private final String category;

    /** Whether a student has claimed the item. */
    private final boolean claimed;

    /** Whether the donor has confirmed pickup. */
    private final boolean pickupConfirmed;

    /** The deadline for the current offer in milliseconds. */
    private final long offerDeadlineMillis;

    /** An independent copy of the item's waiting students. */
    private final ArrayList<String> waitingNames;

    /**
     * Creates a snapshot containing the item's current information and an
     * independent copy of its waitlist. Changes to the returned waiting-name
     * list do not affect the original linked queue.
     *
     * @param id
     *            the item's permanent identification number
     * @param name
     *            the name of the item
     * @param description
     *            the description of the item
     * @param category
     *            the category of the item
     * @param claimed
     *            whether the item has been claimed
     * @param pickupConfirmed
     *            whether pickup has been confirmed
     * @param offerDeadlineMillis
     *            the current deadline in milliseconds, or zero if no offer is
     *            active
     * @param waitingNames
     *            the students waiting in FIFO order
     */
    ItemSnapshot(
        int id,
        String name,
        String description,
        String category,
        boolean claimed,
        boolean pickupConfirmed,
        long offerDeadlineMillis,
        ArrayList<String> waitingNames)
    {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.claimed = claimed;
        this.pickupConfirmed = pickupConfirmed;
        this.offerDeadlineMillis = offerDeadlineMillis;
        this.waitingNames = new ArrayList<String>(waitingNames);
    }


    /**
     * Returns the item's permanent identification number.
     *
     * @return the item ID
     */
    public int getId()
    {
        return id;
    }


    /**
     * Returns the name of the item.
     *
     * @return the item name
     */
    public String getName()
    {
        return name;
    }


    /**
     * Returns the item's description.
     *
     * @return the description, which may be empty
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Returns the item's category.
     *
     * @return the category, which may be empty
     */
    public String getCategory()
    {
        return category;
    }


    /**
     * Checks whether the item has been claimed.
     *
     * @return true if claimed, false otherwise
     */
    public boolean isClaimed()
    {
        return claimed;
    }


    /**
     * Checks whether the donor has confirmed successful pickup of the item.
     *
     * @return true if pickup is confirmed, false otherwise
     */
    public boolean isPickupConfirmed()
    {
        return pickupConfirmed;
    }


    /**
     * Returns the deadline for the current offer.
     *
     * @return the deadline in milliseconds, or zero if no offer is active
     */
    public long getOfferDeadlineMillis()
    {
        return offerDeadlineMillis;
    }


    /**
     * Returns an independent copy of the students waiting for the item in FIFO
     * order. Modifying the returned list does not affect the original item or
     * its linked queue.
     *
     * @return a copy of the waiting student names
     */
    public ArrayList<String> getWaitingNames()
    {
        return new ArrayList<String>(waitingNames);
    }
}
