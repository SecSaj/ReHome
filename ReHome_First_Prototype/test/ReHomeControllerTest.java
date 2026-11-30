
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.Scanner;

import org.junit.jupiter.api.Test;

/**
 * Tests the ReHomeController using JUnit 5.
 *
 * These tests verify that user actions travel through
 * the console view and controller into the model.
 *
 * Scripted console input is used to simulate user
 * interactions without requiring manual keyboard input.
 *
 * The tests cover the main application workflow,
 * cancellation, input validation, error recovery,
 * pickup confirmation, and no-show handling.
 *
 * Core model and queue behavior is tested separately
 * in ReHomeModelTest and LinkedQueueTest.
 */
public class ReHomeControllerTest
{
    /**
     * Tests a complete application workflow.
     *
     * The test adds an item, joins two students to its
     * waitlist, displays the next student, records a pass,
     * and claims the item.
     *
     * It verifies that the console displays the correct
     * results and the model marks the item as claimed.
     */
    @Test
    public void testEndToEndMenu()
    {
        String input =
            "1\nDesk Lamp\nWorking\nDorm\n"
                + "4\n1\nLiam\n4\n1\nLuc\n"
                + "5\n1\n6\n1\nLiam\n"
                + "7\n1\nLuc\n2\n0\n";

        ByteArrayOutputStream result =
            new ByteArrayOutputStream();

        ConsoleView view = new ConsoleView(
            new Scanner(input),
            new PrintStream(result));

        ReHomeModel model = new ReHomeModel();

        new ReHomeController(model, view).run();

        String output = result.toString();

        assertTrue(output.contains("Added item #1"));
        assertTrue(output.contains("Position: 2"));
        assertTrue(output.contains("Next student: Liam"));
        assertTrue(output.contains("Liam passed"));
        assertTrue(output.contains("claimed by Luc"));
        assertTrue(output.contains("No available items"));

        assertTrue(
            model.getItemSnapshot(1).isClaimed());
    }


    /**
     * Tests that waitlist cancellation is connected
     * through the controller to the model.
     *
     * The test creates a three-person waitlist,
     * removes a middle student, and then removes
     * the front student.
     *
     * It verifies that FIFO order is preserved
     * and the updated waitlist is displayed.
     */
    @Test
    public void testCancelMenuIsConnectedToModel()
    {
        String input =
            "1\nLamp\nGood\nDorm\n"
                + "4\n1\nLiam\n"
                + "4\n1\nLuc\n"
                + "4\n1\nTayshaun\n"
                + "8\n1\nlUc\n"
                + "8\n1\nLiam\n"
                + "5\n1\n0\n";

        ByteArrayOutputStream result =
            new ByteArrayOutputStream();

        ReHomeModel model = new ReHomeModel();

        ConsoleView view = new ConsoleView(
            new Scanner(input),
            new PrintStream(result));

        new ReHomeController(model, view).run();

        String output = result.toString();

        assertTrue(
            output.contains(
                "8. Cancel Waitlist Request"));

        assertTrue(
            output.contains(
                "Cancelled request for lUc"));

        assertTrue(
            output.contains(
                "Cancelled request for Liam"));

        assertTrue(
            output.contains(
                "Next student: Tayshaun"));

        assertTrue(
            output.contains(
                "Waitlist order: Liam -> Tayshaun"));

        assertTrue(
            output.contains(
                "Waitlist order: Tayshaun"));

        assertEquals(
            Arrays.asList("Tayshaun"),
            model.getItemSnapshot(1).getWaitingNames());
    }


    /**
     * Tests the application's recovery from repeated
     * invalid user input.
     *
     * The test includes nonnumeric menu choices,
     * unsupported menu options, blank required fields,
     * invalid item IDs, duplicate waitlist requests,
     * and cancellation errors.
     *
     * The application must continue running after
     * these errors without losing valid model data.
     */
    @Test
    public void testRepeatedBadInputAndSameFieldRetries()
    {
        String input =
            "letters\n99\n"
                + "1\n  \n\nBook\nGood\nBooks\n"
                + "4\nabc\n999\nLiam\n"
                + "4\n1\n  \nLuc\n"
                + "4\n1\nLuc\n"
                + "8\n1\nNobody\n"
                + "8\n1\nLuc\n"
                + "5\n1\n0\n";

        ByteArrayOutputStream result =
            new ByteArrayOutputStream();

        ReHomeModel model = new ReHomeModel();

        ConsoleView view = new ConsoleView(
            new Scanner(input),
            new PrintStream(result));

        new ReHomeController(model, view).run();

        String output = result.toString();

        assertTrue(
            output.contains("Enter a whole number"));

        assertTrue(
            output.contains("Choose a menu option"));

        assertTrue(
            output.contains(
                "Please enter 1 to 60 characters"));

        assertTrue(
            output.contains("Unknown item ID: 999"));

        assertTrue(
            output.contains("already waiting"));

        assertTrue(
            output.contains(
                "That student is not waiting"));

        assertTrue(
            output.contains(
                "Cancelled request for Luc"));

        assertTrue(
            output.contains("Nobody is waiting"));

        assertEquals(
            "Book",
            model.getItemSnapshot(1).getName());

        assertTrue(
            model.getItemSnapshot(1)
                .getWaitingNames().isEmpty());
    }


    /**
     * Tests controller methods called directly
     * without using the main menu.
     *
     * The test verifies that adding items, searching,
     * cancellation errors, and pass errors produce
     * appropriate output.
     *
     * Invalid operations must not remove valid items
     * or damage the model's state.
     */
    @Test
    public void testDirectCallbacksAndErrors()
    {
        ByteArrayOutputStream result =
            new ByteArrayOutputStream();

        ReHomeModel model = new ReHomeModel();

        ConsoleView view = new ConsoleView(
            new Scanner(""),
            new PrintStream(result));

        ReHomeController controller =
            new ReHomeController(model, view);

        controller.onAddItem(
            "Lamp", "Great light", "Dorm");

        controller.onAddItem(
            "Textbook", "Algebra", "Books");

        controller.onSearch("lamp", "dorm");
        controller.onSearch("not found", "");

        controller.onCancel(1, "Not waiting");
        controller.onCancel(0, "A");
        controller.onCancel(1, "  ");

        controller.onPass(1, "No one");
        controller.onQuit();

        String output = result.toString();

        assertTrue(
            output.contains("#1 - Lamp"));

        assertTrue(
            output.contains("No matching items"));

        assertTrue(
            output.contains(
                "That student is not waiting"));

        assertTrue(
            output.contains("Unknown item ID: 0"));

        assertTrue(
            output.contains("Nobody is waiting"));

        assertEquals(
            2,
            model.getAvailableItems().size());
    }


    /**
     * Tests that invalid item IDs and an exhausted
     * input source do not crash the application.
     *
     * The test enters an invalid numeric value,
     * then an unknown item ID, before the input ends.
     *
     * The controller should display the errors
     * and exit normally.
     */
    @Test
    public void testInvalidIdThenEofGracefullyExits()
    {
        ByteArrayOutputStream result =
            new ByteArrayOutputStream();

        ReHomeModel model = new ReHomeModel();

        String input =
            "5\nnot-a-number\n1\n";

        ConsoleView view = new ConsoleView(
            new Scanner(input),
            new PrintStream(result));

        new ReHomeController(model, view).run();

        String output = result.toString();

        assertTrue(
            output.contains("Enter a whole number"));

        assertTrue(
            output.contains("Unknown item ID: 1"));

        assertTrue(
            output.contains("Input ended"));

        assertTrue(
            model.getAvailableItems().isEmpty());
    }


    /**
     * Tests the pickup confirmation and no-show
     * feature through the console menu.
     *
     * The test creates a waitlist, claims an item,
     * records a no-show, and verifies that the next
     * student becomes eligible to claim it.
     *
     * It also checks that invalid pickup selections
     * are rejected without terminating the program.
     *
     * The second student then claims the item
     * and successfully completes pickup.
     */
    @Test
    public void testPickupMenuFlowAndBadChoiceRecovery()
    {
        String input =
            "1\nLamp\nGood\nDorm\n"
                + "4\n1\nLiam\n"
                + "4\n1\nLuc\n"
                + "7\n1\nLiam\n"
                + "9\n1\n999\n2\n"
                + "5\n1\n"
                + "7\n1\nLuc\n"
                + "9\n1\n1\n"
                + "0\n";

        ByteArrayOutputStream output =
            new ByteArrayOutputStream();

        ReHomeModel model = new ReHomeModel();

        ConsoleView view = new ConsoleView(
            new Scanner(input),
            new PrintStream(output));

        new ReHomeController(model, view).run();

        assertTrue(
            output.toString().contains(
                "Choose 1 for completed or 2 for no-show"));

        assertTrue(
            output.toString().contains(
                "Liam did not pick up"));

        assertTrue(
            output.toString().contains(
                "Next student: Luc"));

        assertTrue(
            output.toString().contains(
                "Pickup confirmed for Luc"));

        assertTrue(
            model.getItemSnapshot(1)
                .isPickupConfirmed());
    }


    /**
     * Tests error handling when recording pickup
     * for an item that has not been claimed
     * or an item ID that does not exist.
     *
     * Invalid pickup operations should display
     * an error message without changing the
     * item's availability or crashing the program.
     */
    @Test
    public void testPickupErrorsDoNotChangeItem()
    {
        ByteArrayOutputStream output =
            new ByteArrayOutputStream();

        ReHomeModel model = new ReHomeModel();

        ConsoleView view = new ConsoleView(
            new Scanner(""),
            new PrintStream(output));

        ReHomeController controller =
            new ReHomeController(model, view);

        int id = model.addItem("Lamp", "", "");

        controller.onRecordPickup(id, false);

        assertTrue(
            output.toString().contains(
                "has not been claimed"));

        assertFalse(
            model.getItemSnapshot(id).isClaimed());

        controller.onRecordPickup(999, false);

        assertTrue(
            output.toString().contains(
                "Unknown item ID"));
    }
}
