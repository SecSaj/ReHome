
import java.util.ArrayList;
import java.util.NoSuchElementException;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Connects user actions from the console view to the
 * ReHome model.
 *
 * The controller handles menu selections, calls model
 * methods, and displays results through ConsoleView.
 * It does not directly modify item data or linked queues.
 *
 * A background Timer checks for expired offers while
 * the console is waiting for user input.
 */
public class ReHomeController
{
    /** The model containing all items and waitlists. */
    private final ReHomeModel model;

    /** The console interface used for input and output. */
    private final ConsoleView view;

    /** Background timer used to check expired offers. */
    private Timer expiryTimer;

    /** Whether the main menu should continue running. */
    private boolean running;


    /**
     * Creates a controller connecting the model and view.
     *
     * @param model
     *            the model managing items and waitlists
     * @param view
     *            the console interface
     * @throws IllegalArgumentException
     *             if either argument is null
     */
    public ReHomeController(ReHomeModel model, ConsoleView view)
    {
        if (model == null || view == null)
        {
            throw new IllegalArgumentException(
                "A model and view are required.");
        }

        this.model = model;
        this.view = view;
    }


    /**
     * Starts the automatic offer timer and processes
     * menu selections until the user quits.
     *
     * The timer checks for expired offers every second.
     * It updates model state without printing into
     * the console while the user is typing.
     *
     * The timer is canceled when the application exits.
     */
    public void run()
    {
        running = true;

        expiryTimer = new Timer("ReHome offer timer", true);

        expiryTimer.scheduleAtFixedRate(new TimerTask()
        {
            @Override
            public void run()
            {
                model.expireOffers(System.currentTimeMillis());
            }
        }, 1000L, 1000L);

        try
        {
            while (running)
            {
                int choice = view.readMenuChoice();

                switch (choice)
                {
                    case 0:
                        onQuit();
                        break;

                    case 1:
                        onAddItem(
                            view.readItemName(),
                            view.readDescription(),
                            view.readCategory());
                        break;

                    case 2:
                        onViewItems();
                        break;

                    case 3:
                        onSearch(
                            view.readKeyword(),
                            view.readCategory());
                        break;

                    case 4:
                        onJoin(
                            view.readItemId(),
                            view.readStudentName());
                        break;

                    case 5:
                        onShowNext(view.readItemId());
                        break;

                    case 6:
                        onPass(
                            view.readItemId(),
                            view.readExpectedFront());
                        break;

                    case 7:
                        onClaim(
                            view.readItemId(),
                            view.readExpectedFront());
                        break;

                    case 8:
                        onCancel(
                            view.readItemId(),
                            view.readStudentName());
                        break;

                    case 9:
                        onRecordPickup(
                            view.readItemId(),
                            view.readPickupCompleted());
                        break;

                    default:
                        view.showError(
                            "Choose a menu option from 0 to 9.");
                        break;
                }
            }
        }
        catch (NoSuchElementException exception)
        {
            view.showMessage(
                "Input ended. Exiting ReHome.");
        }
        finally
        {
            onQuit();
        }
    }


    /**
     * Adds a new donated item through the model.
     *
     * Displays the new item's identification number
     * or an appropriate validation error.
     *
     * @param name
     *            the name of the donated item
     * @param description
     *            the optional item description
     * @param category
     *            the optional item category
     */
    public void onAddItem(
        String name, String description, String category)
    {
        try
        {
            int id = model.addItem(
                name, description, category);

            view.showMessage(
                "Added item #" + id + ".");
        }
        catch (IllegalArgumentException exception)
        {
            view.showError(exception.getMessage());
        }
    }


    /**
     * Displays all currently available items.
     *
     * Processes expired offers before retrieving
     * item snapshots from the model.
     */
    public void onViewItems()
    {
        model.expireOffers(System.currentTimeMillis());

        view.showItems(model.getAvailableItems());
    }


    /**
     * Searches available items using a keyword and category.
     *
     * Displays matching items or an error message
     * if the search parameters are invalid.
     *
     * @param keyword
     *            the keyword to search for
     * @param category
     *            the category used to filter results
     */
    public void onSearch(String keyword, String category)
    {
        try
        {
            model.expireOffers(System.currentTimeMillis());

            ArrayList<ItemSnapshot> matches =
                model.searchItems(keyword, category);

            if (matches.isEmpty())
            {
                view.showMessage("No matching items.");
            }
            else
            {
                view.showItems(matches);
            }
        }
        catch (IllegalArgumentException exception)
        {
            view.showError(exception.getMessage());
        }
    }


    /**
     * Adds a student to an item's waitlist.
     *
     * The model determines whether the request is
     * valid and adds the student in FIFO order.
     * The controller then displays the queue position.
     *
     * @param itemId
     *            the ID of the requested item
     * @param studentName
     *            the name of the student joining
     */
    public void onJoin(int itemId, String studentName)
    {
        try
        {
            model.joinWaitlist(
                itemId,
                studentName,
                System.currentTimeMillis());

            ItemSnapshot snapshot =
                model.getItemSnapshot(itemId);

            view.showMessage(
                "Joined item #" + itemId + ". Position: "
                    + snapshot.getWaitingNames().size() + ".");

            onShowNext(itemId);
        }
        catch (IllegalArgumentException exception)
        {
            view.showError(exception.getMessage());
        }
        catch (IllegalStateException exception)
        {
            view.showError(exception.getMessage());
        }
    }


    /**
     * Displays the student currently at the front
     * of an item's waitlist.
     *
     * The controller processes expired offers and
     * obtains a fresh item snapshot before displaying
     * the student, remaining time, and FIFO order.
     *
     * The view does not store a separate copy of
     * the model's waitlist.
     *
     * @param itemId
     *            the ID of the selected item
     */
    public void onShowNext(int itemId)
    {
        try
        {
            long now = System.currentTimeMillis();

            model.expireOffers(now);

            ItemSnapshot snapshot =
                model.getItemSnapshot(itemId);

            if (snapshot.isClaimed())
            {
                view.showError(
                    "Item unavailable: already claimed.");
            }
            else if (snapshot.getWaitingNames().isEmpty())
            {
                view.showNext(null, 0L);

                view.showWaitlist(
                    snapshot.getWaitingNames());
            }
            else
            {
                ArrayList<String> waitingNames =
                    snapshot.getWaitingNames();

                String front = waitingNames.get(0);

                long deadline =
                    snapshot.getOfferDeadlineMillis();

                long millisecondsLeft =
                    Math.max(0L, deadline - now);

                long secondsLeft =
                    millisecondsLeft / 1000L;

                if (millisecondsLeft % 1000L != 0)
                {
                    secondsLeft++;
                }

                view.showNext(front, secondsLeft);

                view.showWaitlist(waitingNames);
            }
        }
        catch (IllegalArgumentException exception)
        {
            view.showError(exception.getMessage());
        }
        catch (IllegalStateException exception)
        {
            view.showError(exception.getMessage());
        }
    }


    /**
     * Records when the current student passes on an item.
     *
     * The model verifies that the expected student
     * is still at the front of the waitlist.
     * After a successful pass, the next student
     * and remaining waitlist are displayed.
     *
     * @param itemId
     *            the ID of the selected item
     * @param expectedFront
     *            the name of the student passing
     */
    public void onPass(int itemId, String expectedFront)
    {
        try
        {
            String passed = model.passStudent(
                itemId,
                expectedFront,
                System.currentTimeMillis());

            view.showMessage(
                passed + " passed on item #" + itemId + ".");

            onShowNext(itemId);
        }
        catch (IllegalArgumentException exception)
        {
            view.showError(exception.getMessage());
        }
        catch (IllegalStateException exception)
        {
            view.showError(exception.getMessage());
        }
    }


    /**
     * Records a claim by the current front student.
     *
     * The model validates the student's position
     * and marks the item unavailable.
     *
     * The waitlist remains stored so the item can
     * be offered to another student if pickup fails.
     *
     * @param itemId
     *            the ID of the selected item
     * @param expectedFront
     *            the name of the student claiming
     */
    public void onClaim(int itemId, String expectedFront)
    {
        try
        {
            String claimant = model.claimItem(
                itemId,
                expectedFront,
                System.currentTimeMillis());

            view.showMessage(
                "Item #" + itemId
                    + " claimed by " + claimant + ".");
        }
        catch (IllegalArgumentException exception)
        {
            view.showError(exception.getMessage());
        }
        catch (IllegalStateException exception)
        {
            view.showError(exception.getMessage());
        }
    }


    /**
     * Cancels a student's request from an item's waitlist.
     *
     * The controller sends the request to the model,
     * which removes the student while preserving FIFO order.
     *
     * After cancellation, the controller displays
     * the updated waitlist and current front student.
     *
     * @param itemId
     *            the ID of the selected item
     * @param studentName
     *            the name of the student canceling
     */
    public void onCancel(int itemId, String studentName)
    {
        try
        {
            boolean removed = model.cancelWaitlist(
                itemId,
                studentName,
                System.currentTimeMillis());

            if (removed)
            {
                view.showMessage(
                    "Cancelled request for "
                        + studentName.trim()
                        + " from item #" + itemId + ".");
            }
            else
            {
                view.showMessage(
                    "That student is not waiting for item #"
                        + itemId + ".");
            }

            onShowNext(itemId);
        }
        catch (IllegalArgumentException exception)
        {
            view.showError(exception.getMessage());
        }
        catch (IllegalStateException exception)
        {
            view.showError(exception.getMessage());
        }
    }


    /**
     * Records whether a claimed item was picked up.
     *
     * If pickup succeeds, the model marks the pickup
     * as confirmed and the item remains unavailable.
     *
     * If the student does not show up, the model
     * removes that student and makes the item
     * available to the next person in the waitlist.
     *
     * The controller displays the updated item status.
     *
     * @param itemId
     *            the ID of the claimed item
     * @param completed
     *            true if pickup succeeded,
     *            false if the student did not show up
     */
    public void onRecordPickup(int itemId, boolean completed)
    {
        try
        {
            String student = model.recordPickup(
                itemId,
                completed,
                System.currentTimeMillis());

            if (completed)
            {
                view.showMessage(
                    "Pickup confirmed for " + student + ".");
            }
            else
            {
                view.showMessage(
                    student + " did not pick up the item.");
            }

            ItemSnapshot updated =
                model.getItemSnapshot(itemId);

            view.showItemStatus(updated);

            if (!updated.isClaimed())
            {
                onShowNext(itemId);
            }
        }
        catch (IllegalArgumentException exception)
        {
            view.showError(exception.getMessage());
        }
        catch (IllegalStateException exception)
        {
            view.showError(exception.getMessage());
        }
    }


    /**
     * Stops the application menu and cancels
     * the background expiration timer.
     *
     * This method can be called more than once
     * without causing an error.
     */
    public void onQuit()
    {
        running = false;

        if (expiryTimer != null)
        {
            expiryTimer.cancel();
            expiryTimer = null;
        }
    }
}
