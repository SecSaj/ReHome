
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

/**
 * Tests the ItemSnapshot class using JUnit 5.
 *
 * These tests verify that item snapshots contain
 * correct information and protect the model's
 * internal data from outside modification.
 *
 * The tests also check that snapshots remain
 * unchanged when the model updates an item's
 * availability, waitlist, or pickup status.
 */
public class ItemSnapshotTest
{
    /**
     * Tests that the snapshot getters return the
     * correct item information.
     *
     * Also verifies that surrounding spaces are
     * removed and new items begin unclaimed,
     * with pickup unconfirmed and no active deadline.
     */
    @Test
    public void testGettersAndTrimming()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem(
            " Desk Lamp ",
            " Bright ",
            " Dorm ");

        ItemSnapshot original =
            model.getItemSnapshot(id);

        assertEquals(1, original.getId());
        assertEquals("Desk Lamp", original.getName());
        assertEquals("Bright", original.getDescription());
        assertEquals("Dorm", original.getCategory());

        assertFalse(original.isClaimed());
        assertFalse(original.isPickupConfirmed());

        assertEquals(
            0L,
            original.getOfferDeadlineMillis());

        assertTrue(original.getWaitingNames().isEmpty());
    }


    /**
     * Tests that the snapshot returns an independent
     * copy of the item's waiting students.
     *
     * Clearing the returned ArrayList must not
     * modify the snapshot's stored information
     * or the model's actual linked FIFO queue.
     */
    @Test
    public void testWaitingNamesIsARealCopy()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10001L);

        ItemSnapshot snapshot =
            model.getItemSnapshot(id);

        ArrayList<String> copiedNames =
            snapshot.getWaitingNames();

        copiedNames.clear();

        assertEquals(
            Arrays.asList("Liam", "Luc"),
            snapshot.getWaitingNames());

        assertEquals(
            Arrays.asList("Liam", "Luc"),
            model.getItemSnapshot(id).getWaitingNames());
    }


    /**
     * Tests that an existing snapshot does not
     * change when the model updates the item.
     *
     * The test creates a snapshot before one student
     * passes and another claims the item.
     *
     * The original snapshot must preserve its
     * previous availability, deadline, and waitlist.
     */
    @Test
    public void testSnapshotDoesNotChangeWithModel()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10000L);

        ItemSnapshot before =
            model.getItemSnapshot(id);

        model.passStudent(id, "Liam", 10500L);
        model.claimItem(id, "Luc", 11000L);

        assertFalse(before.isClaimed());

        assertEquals(
            11000L,
            before.getOfferDeadlineMillis());

        assertEquals(
            Arrays.asList("Liam", "Luc"),
            before.getWaitingNames());

        assertTrue(
            model.getItemSnapshot(id).isClaimed());
    }


    /**
     * Tests that pickup confirmation is correctly
     * represented in item snapshots.
     *
     * The test verifies that a claimed item initially
     * has pickup unconfirmed.
     *
     * After pickup is confirmed, the model returns
     * an updated snapshot while the earlier snapshot
     * remains unchanged.
     */
    @Test
    public void testPickupStatusSnapshot()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.claimItem(id, "Liam", 10100L);

        ItemSnapshot pending =
            model.getItemSnapshot(id);

        assertTrue(pending.isClaimed());
        assertFalse(pending.isPickupConfirmed());

        model.recordPickup(id, true, 10200L);

        assertFalse(pending.isPickupConfirmed());

        assertTrue(
            model.getItemSnapshot(id).isPickupConfirmed());
    }
}
