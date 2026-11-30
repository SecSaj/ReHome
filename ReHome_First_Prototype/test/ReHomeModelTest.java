
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

/**
 * Tests the ReHomeModel class using JUnit 5.
 *
 * These tests verify the application's business logic
 * independently of the controller and console view.
 *
 * The tests cover item creation, searching, FIFO waitlists,
 * passes, claims, cancellation, automatic offer expiration,
 * pickup confirmation, and no-show recovery.
 *
 * Normal operations and invalid inputs are tested to ensure
 * that the model preserves its data and queue behavior.
 *
 * Simulated timestamps are used to test offer deadlines
 * without waiting for real time to pass.
 */
public class ReHomeModelTest
{
    /**
     * Tests the default five-minute offer duration
     * and the initial empty catalog.
     */
    @Test
    public void testDefaultWindowAndEmptyCatalog()
    {
        ReHomeModel model = new ReHomeModel();

        assertTrue(model.getAvailableItems().isEmpty());

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);

        assertEquals(
            310000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests a custom offer duration and verifies that
     * zero or negative durations are rejected.
     */
    @Test
    public void testCustomWindowAndBadDuration()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);

        assertEquals(
            11000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());

        assertThrows(
            IllegalArgumentException.class,
            () -> new ReHomeModel(0));

        assertThrows(
            IllegalArgumentException.class,
            () -> new ReHomeModel(-1));

        assertEquals("Liam", model.peekNext(id));
    }


    /**
     * Tests item creation, validation, and stable IDs.
     *
     * Invalid listings must not consume item IDs.
     */
    @Test
    public void testAddItemValidationAndStableIds()
    {
        ReHomeModel model = new ReHomeModel();

        assertThrows(
            IllegalArgumentException.class,
            () -> model.addItem("  ", "", "Dorm"));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.addItem(
                "Lamp", repeat('x', 201), "Dorm"));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.addItem(
                "Lamp", "OK", repeat('x', 31)));

        assertTrue(model.getAvailableItems().isEmpty());

        assertEquals(
            1,
            model.addItem(" Lamp ", " ", "Dorm"));

        assertEquals(
            2,
            model.addItem("Book", "Calculus", "Books"));

        assertEquals(
            "Lamp",
            model.getItemSnapshot(1).getName());

        assertEquals(
            "",
            model.getItemSnapshot(1).getDescription());
    }


    /**
     * Tests keyword searching and category filtering.
     *
     * Searches must ignore capitalization while
     * preserving permanent item IDs.
     */
    @Test
    public void testSearchKeywordAndCategory()
    {
        ReHomeModel model = new ReHomeModel();

        model.addItem("Desk Lamp", "Bright light", "Dorm");

        model.addItem(
            "Textbook", "Lamp illustrations", "Books");

        model.addItem(
            "Mini Fridge", "Good condition", "Dorm");

        assertEquals(
            1,
            model.searchItems("LaMp", "dOrM").size());

        assertEquals(
            1,
            model.searchItems("lamp", "Dorm")
                .get(0).getId());

        assertEquals(
            2,
            model.searchItems("lamp", "").size());

        assertEquals(
            0,
            model.searchItems("lamp", "Food").size());

        assertEquals(
            3,
            model.getAvailableItems().size());
    }


    /**
     * Tests invalid search filters and unknown item IDs.
     *
     * Invalid requests must not modify existing listings.
     */
    @Test
    public void testBadSearchAndUnknownId()
    {
        ReHomeModel model = new ReHomeModel();

        model.addItem("Lamp", "", "Dorm");

        assertThrows(
            IllegalArgumentException.class,
            () -> model.searchItems(null, ""));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.searchItems("", "Dorm\nOther"));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.getItemSnapshot(999));

        assertEquals(
            1,
            model.getAvailableItems().size());

        assertEquals(
            "Lamp",
            model.getItemSnapshot(1).getName());
    }


    /**
     * Tests that separate items maintain independent
     * FIFO queues and empty waitlists return null.
     */
    @Test
    public void testSeparateQueuesAndPeekEmpty()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int lamp = model.addItem("Lamp", "", "");
        int book = model.addItem("Book", "", "");

        assertNull(model.peekNext(lamp));

        model.joinWaitlist(lamp, "Luc", 10000L);
        model.joinWaitlist(book, "Sajjad", 10000L);

        assertEquals("Luc", model.peekNext(lamp));
        assertEquals("Sajjad", model.peekNext(book));

        assertEquals(
            Arrays.asList("Luc"),
            model.getItemSnapshot(lamp).getWaitingNames());
    }


    /**
     * Tests that duplicate student requests are rejected
     * regardless of capitalization and surrounding spaces.
     *
     * The original queue must remain unchanged.
     */
    @Test
    public void testDuplicateNameDoesNotChangeQueue()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10001L);

        assertThrows(
            IllegalArgumentException.class,
            () -> model.joinWaitlist(
                id, " liAM ", 10002L));

        assertEquals(
            Arrays.asList("Liam", "Luc"),
            model.getItemSnapshot(id).getWaitingNames());

        assertEquals(
            11000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests invalid student names, including blank,
     * overlong, null, and control-character entries.
     *
     * Invalid requests must leave the waitlist empty.
     */
    @Test
    public void testInvalidStudentNamesLeaveQueueUnchanged()
    {
        ReHomeModel model = new ReHomeModel();

        int id = model.addItem("Lamp", "", "");

        String[] badNames = {
            "",
            "  ",
            repeat('a', 61),
            "Name\nOther",
            null
        };

        for (String name : badNames)
        {
            assertThrows(
                IllegalArgumentException.class,
                () -> model.joinWaitlist(
                    id, name, 100L));

            assertNull(model.peekNext(id));

            assertEquals(
                0L,
                model.getItemSnapshot(id)
                    .getOfferDeadlineMillis());
        }
    }


    /**
     * Tests that invalid item names and control
     * characters cannot create listings.
     */
    @Test
    public void testInvalidItemCharacters()
    {
        ReHomeModel model = new ReHomeModel();

        assertThrows(
            IllegalArgumentException.class,
            () -> model.addItem(
                "Lamp" + (char)7, "", ""));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.addItem(null, "", ""));

        assertEquals(
            0,
            model.getAvailableItems().size());

        assertEquals(
            1,
            model.addItem("Lamp", "", ""));
    }


    /**
     * Tests that passing removes only the front student.
     *
     * The next student receives a new full offer window.
     */
    @Test
    public void testPassStudentGivesNextFullWindow()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10001L);

        assertEquals(
            "Liam",
            model.passStudent(id, "Liam", 10500L));

        assertEquals("Luc", model.peekNext(id));

        assertEquals(
            11500L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());

        assertEquals(
            "Luc",
            model.passStudent(id, "Luc", 11000L));

        assertNull(model.peekNext(id));

        assertEquals(
            0L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests that an incorrect expected-front name
     * cannot remove the actual front student.
     */
    @Test
    public void testWrongExpectedFrontIsRejected()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);

        assertThrows(
            IllegalStateException.class,
            () -> model.passStudent(
                id, "Someone Else", 10500L));

        assertEquals("Liam", model.peekNext(id));

        assertEquals(
            11000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests that passing or claiming with an empty
     * waitlist produces an exception without
     * changing item availability.
     */
    @Test
    public void testEmptyPassAndClaim()
    {
        ReHomeModel model = new ReHomeModel();

        int id = model.addItem("Lamp", "", "");

        assertThrows(
            IllegalStateException.class,
            () -> model.passStudent(id, "Liam", 100L));

        assertThrows(
            IllegalStateException.class,
            () -> model.claimItem(id, "Liam", 100L));

        assertNull(model.peekNext(id));

        assertFalse(
            model.getItemSnapshot(id).isClaimed());
    }


    /**
     * Tests that successfully claiming an item makes
     * it unavailable while preserving its waitlist.
     *
     * Further joins and passes must be rejected.
     */
    @Test
    public void testClaimEndsAvailabilityAndPreservesWaitlist()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "Dorm");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10001L);

        assertEquals(
            "Liam",
            model.claimItem(id, "Liam", 10500L));

        assertTrue(
            model.getItemSnapshot(id).isClaimed());

        assertEquals(
            0L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());

        assertEquals(
            Arrays.asList("Liam", "Luc"),
            model.getItemSnapshot(id).getWaitingNames());

        assertTrue(model.getAvailableItems().isEmpty());

        assertTrue(
            model.searchItems("lamp", "Dorm").isEmpty());

        assertThrows(
            IllegalStateException.class,
            () -> model.joinWaitlist(
                id, "Sajjad", 10501L));

        assertThrows(
            IllegalStateException.class,
            () -> model.passStudent(
                id, "Liam", 10501L));

        assertEquals(
            2,
            model.getItemSnapshot(id)
                .getWaitingNames().size());

        assertTrue(
            model.getItemSnapshot(id).isClaimed());
    }


    /**
     * Tests expiration exactly at the offer deadline.
     *
     * Students must not expire before the deadline,
     * and removing the last student clears the timer.
     */
    @Test
    public void testExpireAtBoundaryAndToEmpty()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10001L);

        assertEquals(
            0,
            model.expireOffers(10999L));

        assertEquals("Liam", model.peekNext(id));

        assertEquals(
            1,
            model.expireOffers(11000L));

        assertEquals("Luc", model.peekNext(id));

        assertEquals(
            12000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());

        assertEquals(
            1,
            model.expireOffers(12000L));

        assertNull(model.peekNext(id));

        assertEquals(
            0L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests that late expiration checks process
     * multiple expired offers across separate items.
     */
    @Test
    public void testExpireCatchUpAndIndependentItems()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int lamp = model.addItem("Lamp", "", "");
        int book = model.addItem("Book", "", "");

        model.joinWaitlist(lamp, "A", 10000L);
        model.joinWaitlist(lamp, "B", 10000L);
        model.joinWaitlist(lamp, "C", 10000L);

        model.joinWaitlist(book, "D", 11500L);

        assertEquals(
            2,
            model.expireOffers(12000L));

        assertEquals("C", model.peekNext(lamp));

        assertEquals(
            13000L,
            model.getItemSnapshot(lamp)
                .getOfferDeadlineMillis());

        assertEquals("D", model.peekNext(book));

        assertEquals(
            2,
            model.expireOffers(13000L));

        assertNull(model.peekNext(lamp));
        assertNull(model.peekNext(book));
    }


    /**
     * Tests that a student whose offer expired
     * cannot claim another student's opportunity.
     */
    @Test
    public void testLateClaimIsStale()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10000L);

        assertThrows(
            IllegalStateException.class,
            () -> model.claimItem(
                id, "Liam", 11000L));

        assertFalse(
            model.getItemSnapshot(id).isClaimed());

        assertEquals("Luc", model.peekNext(id));

        assertEquals(
            "Luc",
            model.claimItem(id, "Luc", 11500L));
    }


    /**
     * Tests that invalid timestamps are rejected
     * without incorrectly modifying the waitlist.
     */
    @Test
    public void testInvalidClock()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);

        assertThrows(
            IllegalArgumentException.class,
            () -> model.expireOffers(-1L));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.passStudent(
                id, "Liam", -1L));

        assertEquals("Liam", model.peekNext(id));

        assertEquals(
            11000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests that available-item results are independent
     * lists and cannot modify the model's item collection.
     */
    @Test
    public void testAvailableItemsEmptyAndDefensiveResult()
    {
        ReHomeModel model = new ReHomeModel();

        assertTrue(model.getAvailableItems().isEmpty());

        int id = model.addItem("Lamp", "", "");

        ArrayList<ItemSnapshot> results =
            model.getAvailableItems();

        results.clear();

        assertEquals(
            1,
            model.getAvailableItems().size());

        assertEquals(
            id,
            model.getAvailableItems().get(0).getId());
    }


    /**
     * Tests additional invalid item creation cases,
     * including overlong names, null fields, and
     * invalid control characters.
     */
    @Test
    public void testMoreAddItemBadInputs()
    {
        ReHomeModel model = new ReHomeModel();

        assertThrows(
            IllegalArgumentException.class,
            () -> model.addItem(
                repeat('a', 61), "", ""));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.addItem(
                "Lamp", null, ""));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.addItem(
                "Lamp", "", null));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.addItem(
                "Lamp", "Bad" + (char)1, ""));

        assertEquals(
            1,
            model.addItem("Book", "", ""));
    }


    /**
     * Tests empty search filters and additional
     * invalid filter values.
     */
    @Test
    public void testMoreSearchBadInputs()
    {
        ReHomeModel model = new ReHomeModel();

        model.addItem("Lamp", "", "Dorm");

        assertEquals(
            1,
            model.searchItems("", "").size());

        assertThrows(
            IllegalArgumentException.class,
            () -> model.searchItems("", null));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.searchItems(
                repeat('x', 201), ""));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.searchItems(
                "", repeat('x', 31)));

        assertEquals(
            1,
            model.getAvailableItems().size());
    }


    /**
     * Tests invalid item IDs across the core model
     * operations, including cancellation.
     */
    @Test
    public void testBadItemIdsAcrossCoreMethods()
    {
        ReHomeModel model = new ReHomeModel();

        model.addItem("Lamp", "", "");

        assertThrows(
            IllegalArgumentException.class,
            () -> model.getItemSnapshot(0));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.peekNext(-1));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.joinWaitlist(
                99, "Liam", 100L));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.passStudent(
                99, "Liam", 100L));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.claimItem(
                99, "Liam", 100L));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.cancelWaitlist(
                99, "Liam", 100L));

        assertEquals(
            1,
            model.getAvailableItems().size());
    }


    /**
     * Tests malformed expected-front names and invalid
     * timestamps across core model operations.
     *
     * The active waitlist must remain unchanged.
     */
    @Test
    public void testMoreCoreMethodInvalidArguments()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);

        assertThrows(
            IllegalArgumentException.class,
            () -> model.joinWaitlist(
                id, "Luc", -1L));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.passStudent(
                id, null, 10001L));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.claimItem(
                id, "", 10001L));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.claimItem(
                id, "Liam", -1L));

        assertEquals(
            Arrays.asList("Liam"),
            model.getItemSnapshot(id).getWaitingNames());

        assertEquals(
            11000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests that claimed items reject further
     * waitlist operations and cannot be claimed twice.
     */
    @Test
    public void testClaimedItemRejectsFurtherOperations()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);

        assertEquals(
            "Liam",
            model.claimItem(id, "Liam", 10500L));

        assertThrows(
            IllegalStateException.class,
            () -> model.peekNext(id));

        assertThrows(
            IllegalStateException.class,
            () -> model.claimItem(
                id, "Liam", 10600L));

        assertThrows(
            IllegalStateException.class,
            () -> model.cancelWaitlist(
                id, "Liam", 10600L));

        assertEquals(
            0,
            model.expireOffers(50000L));

        assertTrue(
            model.getItemSnapshot(id).isClaimed());
    }


    /**
     * Tests canceling a middle student with different
     * capitalization and surrounding whitespace.
     *
     * The remaining FIFO order and active deadline
     * must not change.
     */
    @Test
    public void testCancelMiddlePreservesOrderAndDeadline()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10001L);
        model.joinWaitlist(id, "Tayshaun", 10002L);

        assertTrue(
            model.cancelWaitlist(
                id, "  lUC  ", 10500L));

        assertEquals(
            Arrays.asList("Liam", "Tayshaun"),
            model.getItemSnapshot(id).getWaitingNames());

        assertEquals("Liam", model.peekNext(id));

        assertEquals(
            11000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests canceling the front student.
     *
     * The new front student must receive a complete
     * new offer window.
     */
    @Test
    public void testCancelFrontRestartsDeadline()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10001L);

        assertTrue(
            model.cancelWaitlist(
                id, "Liam", 10999L));

        assertEquals("Luc", model.peekNext(id));

        assertEquals(
            11999L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());

        assertEquals(
            0,
            model.expireOffers(11000L));
    }


    /**
     * Tests canceling the last student in a waitlist
     * and adding a replacement student afterward.
     *
     * The current offer deadline must remain unchanged.
     */
    @Test
    public void testCancelTailAndRequeue()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10001L);
        model.joinWaitlist(id, "Tayshaun", 10002L);

        assertTrue(
            model.cancelWaitlist(
                id, "Tayshaun", 10400L));

        assertEquals(
            11000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());

        model.joinWaitlist(id, "Sajjad", 10500L);

        assertEquals(
            Arrays.asList("Liam", "Luc", "Sajjad"),
            model.getItemSnapshot(id).getWaitingNames());
    }


    /**
     * Tests canceling the only waiting student.
     *
     * The deadline must clear and the queue
     * must remain usable for another request.
     */
    @Test
    public void testCancelOnlyStudentAndRejoin()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);

        assertTrue(
            model.cancelWaitlist(
                id, "Liam", 10500L));

        assertNull(model.peekNext(id));

        assertEquals(
            0L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());

        model.joinWaitlist(id, "Liam", 10600L);

        assertEquals(
            11600L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests canceling nonexistent students from
     * empty and nonempty waitlists.
     *
     * The queue and deadline should remain unchanged.
     */
    @Test
    public void testCancelMissingAndEmptyWaitlist()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        assertFalse(
            model.cancelWaitlist(
                id, "Missing", 10000L));

        model.joinWaitlist(id, "Liam", 10000L);

        assertFalse(
            model.cancelWaitlist(
                id, "Luc", 10100L));

        assertEquals(
            Arrays.asList("Liam"),
            model.getItemSnapshot(id).getWaitingNames());

        assertEquals(
            11000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests invalid cancellation names and timestamps.
     *
     * Invalid cancellation requests must not remove
     * students or modify the active offer deadline.
     */
    @Test
    public void testCancelInvalidTextAndTime()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);

        String[] invalidNames = {
            "",
            "  ",
            null,
            repeat('n', 61),
            "Luc\nOther",
            "Bad" + (char)7
        };

        for (String name : invalidNames)
        {
            assertThrows(
                IllegalArgumentException.class,
                () -> model.cancelWaitlist(
                    id, name, 10500L));
        }

        assertThrows(
            IllegalArgumentException.class,
            () -> model.cancelWaitlist(
                id, "Liam", -1L));

        assertEquals(
            Arrays.asList("Liam"),
            model.getItemSnapshot(id).getWaitingNames());

        assertEquals(
            11000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests canceling a request after its offer
     * deadline has already expired.
     *
     * The expired student cannot remove the
     * next student's active offer.
     */
    @Test
    public void testCancelAfterExpiration()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10001L);

        assertFalse(
            model.cancelWaitlist(
                id, "Liam", 11000L));

        assertEquals("Luc", model.peekNext(id));

        assertEquals(
            12000L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests that canceling a request on one listing
     * does not affect another listing's queue.
     */
    @Test
    public void testCancelIndependentListings()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int a = model.addItem("Lamp", "", "");
        int b = model.addItem("Book", "", "");

        model.joinWaitlist(a, "Liam", 10000L);
        model.joinWaitlist(a, "Luc", 10001L);
        model.joinWaitlist(b, "Luc", 10000L);

        assertTrue(
            model.cancelWaitlist(
                a, "Luc", 10500L));

        assertEquals(
            Arrays.asList("Liam"),
            model.getItemSnapshot(a).getWaitingNames());

        assertEquals(
            Arrays.asList("Luc"),
            model.getItemSnapshot(b).getWaitingNames());
    }


    /**
     * Tests the final project's no-show recovery feature.
     *
     * When the claimant does not pick up an item,
     * the item becomes available again and the next
     * student moves to the front of the FIFO waitlist.
     */
    @Test
    public void testNoShowReopensItemAndAdvancesFIFO()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem(
            "Lamp", "Bright", "Dorm");

        model.joinWaitlist(id, "Liam", 10000L);
        model.joinWaitlist(id, "Luc", 10010L);
        model.joinWaitlist(id, "Tayshaun", 10020L);

        model.claimItem(id, "Liam", 10500L);

        assertEquals(
            "Liam",
            model.recordPickup(id, false, 10600L));

        assertFalse(
            model.getItemSnapshot(id).isClaimed());

        assertFalse(
            model.getItemSnapshot(id).isPickupConfirmed());

        assertEquals(
            Arrays.asList("Luc", "Tayshaun"),
            model.getItemSnapshot(id).getWaitingNames());

        assertEquals(
            11600L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());

        assertEquals(
            1,
            model.getAvailableItems().size());

        assertEquals("Luc", model.peekNext(id));
    }


    /**
     * Tests successful pickup confirmation.
     *
     * Once pickup is confirmed, the listing
     * must remain claimed and unavailable.
     * Additional pickup updates are rejected.
     */
    @Test
    public void testSuccessfulPickupIsFinal()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "Dorm");

        model.joinWaitlist(id, "Liam", 10000L);

        model.claimItem(id, "Liam", 10100L);

        assertEquals(
            "Liam",
            model.recordPickup(id, true, 10200L));

        assertTrue(
            model.getItemSnapshot(id).isPickupConfirmed());

        assertTrue(
            model.getItemSnapshot(id).isClaimed());

        assertTrue(
            model.getAvailableItems().isEmpty());

        assertThrows(
            IllegalStateException.class,
            () -> model.recordPickup(
                id, false, 10300L));
    }


    /**
     * Tests a no-show when no other students
     * are waiting for the item.
     *
     * The listing must become available again,
     * clear its deadline, and accept new requests.
     */
    @Test
    public void testNoShowOnlyStudentThenRejoin()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "Dorm");

        model.joinWaitlist(id, "Liam", 10000L);

        model.claimItem(id, "Liam", 10100L);

        model.recordPickup(id, false, 10200L);

        assertTrue(
            model.getItemSnapshot(id)
                .getWaitingNames().isEmpty());

        assertEquals(
            0L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());

        model.joinWaitlist(id, "Luc", 10400L);

        assertEquals("Luc", model.peekNext(id));

        assertEquals(
            11400L,
            model.getItemSnapshot(id).getOfferDeadlineMillis());
    }


    /**
     * Tests invalid pickup operations.
     *
     * Unclaimed items, unknown IDs, and invalid
     * timestamps must be rejected without
     * changing a valid claimed item's state.
     */
    @Test
    public void testInvalidPickupArgumentsAndState()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int id = model.addItem("Lamp", "", "Dorm");

        assertThrows(
            IllegalStateException.class,
            () -> model.recordPickup(
                id, false, 1000L));

        assertThrows(
            IllegalArgumentException.class,
            () -> model.recordPickup(
                999, false, 1000L));

        model.joinWaitlist(id, "Liam", 10000L);

        model.claimItem(id, "Liam", 10100L);

        assertThrows(
            IllegalArgumentException.class,
            () -> model.recordPickup(
                id, false, -1L));

        assertTrue(
            model.getItemSnapshot(id).isClaimed());

        assertEquals(
            Arrays.asList("Liam"),
            model.getItemSnapshot(id).getWaitingNames());
    }


    /**
     * Tests that a no-show on one listing does
     * not affect another item's waiting students
     * or offer deadline.
     */
    @Test
    public void testNoShowIndependentListings()
    {
        ReHomeModel model = new ReHomeModel(1000L);

        int lamp = model.addItem("Lamp", "", "Dorm");
        int book = model.addItem("Book", "", "Books");

        model.joinWaitlist(lamp, "Liam", 10000L);
        model.joinWaitlist(book, "Luc", 10000L);

        model.claimItem(lamp, "Liam", 10100L);

        model.recordPickup(lamp, false, 10200L);

        assertEquals("Luc", model.peekNext(book));

        assertEquals(
            11000L,
            model.getItemSnapshot(book)
                .getOfferDeadlineMillis());
    }


    /**
     * Creates a string containing a character
     * repeated a specified number of times.
     *
     * This helper is used to generate overlong
     * input values for validation tests.
     *
     * @param character
     *            the character to repeat
     * @param count
     *            the number of repetitions
     * @return a string containing the repeated character
     */
    private String repeat(char character, int count)
    {
        StringBuilder builder = new StringBuilder();

        for (int i = 0; i < count; i++)
        {
            builder.append(character);
        }

        return builder.toString();
    }
}
