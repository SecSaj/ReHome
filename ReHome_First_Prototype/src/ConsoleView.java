
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Provides the console-based user interface for ReHome.
 *
 * This class collects user input and displays information
 * received from the controller. It does not access or
 * modify the model's items or linked queues directly.
 *
 * Input methods handle formatting errors and allow users
 * to retry without terminating the application.
 */
public class ConsoleView
{
    /** Scanner used to read console input. */
    private final Scanner scanner;

    /** Output stream used to display messages. */
    private final PrintStream out;


    /**
     * Creates a console view using standard input and output.
     */
    public ConsoleView()
    {
        this(new Scanner(System.in), System.out);
    }


    /**
     * Creates a console view with specified input and output.
     *
     * This constructor also allows the console interface
     * to be tested using predefined input and captured output.
     *
     * @param scanner
     *            the Scanner supplying user input
     * @param out
     *            the PrintStream receiving console output
     * @throws IllegalArgumentException
     *             if either argument is null
     */
    public ConsoleView(Scanner scanner, PrintStream out)
    {
        if (scanner == null || out == null)
        {
            throw new IllegalArgumentException(
                "Input and output are required.");
        }

        this.scanner = scanner;
        this.out = out;
    }


    /**
     * Displays the main ReHome menu and reads a numeric choice.
     *
     * Invalid numeric input is re-prompted. The controller
     * determines whether the selected menu option is supported.
     *
     * @return the user's numeric menu selection
     */
    public int readMenuChoice()
    {
        out.println();
        out.println("=== ReHome (Final Build) ===");
        out.println("1. Add Item");
        out.println("2. View Available Items");
        out.println("3. Search Items");
        out.println("4. Join Waitlist");
        out.println("5. Show Next Student");
        out.println("6. Pass Student");
        out.println("7. Claim Item");
        out.println("8. Cancel Waitlist Request");
        out.println("9. Record Pickup or No-Show");
        out.println("0. Quit");

        return readNumber("Choose: ");
    }


    /**
     * Prompts the user to enter a numeric item ID.
     *
     * The model determines whether the entered ID
     * identifies an existing item.
     *
     * @return the entered item ID
     */
    public int readItemId()
    {
        return readNumber("Item ID: ");
    }


    /**
     * Prompts the user to enter a new item's name.
     *
     * The name must contain between 1 and 60 characters.
     *
     * @return the validated and trimmed item name
     */
    public String readItemName()
    {
        return readText("Item name: ", 1, 60);
    }


    /**
     * Prompts the user to enter an optional description.
     *
     * Descriptions may be empty but cannot exceed
     * 200 characters.
     *
     * @return the entered description, possibly empty
     */
    public String readDescription()
    {
        return readText("Description (optional): ", 0, 200);
    }


    /**
     * Prompts the user to enter an optional item category.
     *
     * This method is also used when filtering items
     * by category during a search.
     *
     * @return the entered category, possibly empty
     */
    public String readCategory()
    {
        return readText("Category (optional): ", 0, 30);
    }


    /**
     * Prompts for the name of a student joining
     * or canceling a waitlist request.
     *
     * The name must contain between 1 and 60 characters.
     *
     * @return the validated and trimmed student name
     */
    public String readStudentName()
    {
        return readText("Student name: ", 1, 60);
    }


    /**
     * Prompts for the student currently being offered an item.
     *
     * The model checks whether the entered name still
     * matches the front student in the item's waitlist.
     *
     * @return the expected front student's name
     */
    public String readExpectedFront()
    {
        return readText(
            "Name of student being offered this item: ",
            1,
            60);
    }


    /**
     * Prompts for a keyword used to search available items.
     *
     * An empty keyword means that no keyword filter
     * should be applied.
     *
     * @return the entered keyword, possibly empty
     */
    public String readKeyword()
    {
        return readText(
            "Search keyword (blank for any): ",
            0,
            200);
    }


    /**
     * Prompts the donor to record the pickup outcome.
     *
     * The donor enters 1 when the item was successfully
     * picked up or 2 when the student did not show up.
     *
     * Invalid choices are rejected and the prompt
     * repeats until a valid selection is entered.
     *
     * @return true if pickup was completed,
     *         false if the student did not show up
     */
    public boolean readPickupCompleted()
    {
        while (true)
        {
            int choice = readNumber(
                "Pickup result (1 = completed, 2 = no-show): ");

            if (choice == 1)
            {
                return true;
            }

            if (choice == 2)
            {
                return false;
            }

            showError(
                "Choose 1 for completed or 2 for no-show.");
        }
    }


    /**
     * Displays a collection of available item snapshots.
     *
     * Each listing includes its ID, name, category,
     * description, and number of waiting students.
     *
     * The snapshots contain copies of model data,
     * so the view cannot modify the original listings.
     *
     * @param items
     *            the item snapshots to display
     */
    public void showItems(ArrayList<ItemSnapshot> items)
    {
        if (items.isEmpty())
        {
            out.println(
                "No available items or matching items.");
            return;
        }

        for (ItemSnapshot item : items)
        {
            out.println(
                "#" + item.getId() + " - "
                    + item.getName() + " ["
                    + item.getCategory() + "]");

            out.println(
                "  " + item.getDescription());

            out.println(
                "  Waiting: "
                    + item.getWaitingNames().size());
        }
    }


    /**
     * Displays the current front student and remaining
     * offer time for a selected item.
     *
     * If the waitlist is empty, an appropriate message
     * is displayed instead.
     *
     * @param student
     *            the current front student's name,
     *            or null if nobody is waiting
     * @param remainingSeconds
     *            the number of seconds remaining
     *            in the current offer
     */
    public void showNext(
        String student, long remainingSeconds)
    {
        if (student == null)
        {
            out.println("Nobody is waiting.");
        }
        else
        {
            out.println(
                "Next student: " + student);

            out.println(
                "Offer time remaining: "
                    + remainingSeconds
                    + " second(s).");
        }
    }


    /**
     * Displays the current waitlist in FIFO order.
     *
     * The controller supplies a list of names from
     * a fresh ItemSnapshot. The view does not store
     * or modify the actual linked queue.
     *
     * @param names
     *            the ordered student names to display
     */
    public void showWaitlist(ArrayList<String> names)
    {
        if (names.isEmpty())
        {
            out.println("Waitlist: empty");
        }
        else
        {
            out.println(
                "Waitlist order: "
                    + String.join(" -> ", names));
        }
    }


    /**
     * Displays an item's availability and pickup status.
     *
     * A listing may be available, claimed with pickup
     * pending, or claimed with pickup completed.
     *
     * @param item
     *            the snapshot containing the current
     *            item and pickup information
     */
    public void showItemStatus(ItemSnapshot item)
    {
        String status;

        if (item.isPickupConfirmed())
        {
            status = "Pickup completed";
        }
        else if (item.isClaimed())
        {
            status = "Claimed, pickup pending";
        }
        else
        {
            status = "Available";
        }

        out.println(
            "Item #" + item.getId() + ": " + status);
    }


    /**
     * Displays an informational message to the user.
     *
     * @param message
     *            the message to display
     */
    public void showMessage(String message)
    {
        out.println(message);
    }


    /**
     * Displays an error message without terminating
     * the application.
     *
     * @param message
     *            the explanation of the error
     */
    public void showError(String message)
    {
        out.println("Error: " + message);
    }


    /**
     * Displays a prompt and reads one complete line.
     *
     * @param prompt
     *            the text displayed before reading
     * @return the entered line of text
     * @throws NoSuchElementException
     *             if the input source has ended
     */
    private String readLine(String prompt)
    {
        out.print(prompt);
        out.flush();

        if (!scanner.hasNextLine())
        {
            throw new NoSuchElementException(
                "Input ended.");
        }

        return scanner.nextLine();
    }


    /**
     * Reads and validates a text entry.
     *
     * This method rejects blank required values,
     * excessively long entries, and invalid control
     * characters. Invalid input causes the same
     * prompt to be displayed again.
     *
     * The model performs its own validation separately
     * so its rules remain enforced when methods are
     * called without using the console interface.
     *
     * @param prompt
     *            the text displayed before reading
     * @param min
     *            the minimum allowed length
     * @param max
     *            the maximum allowed length
     * @return the validated and trimmed input
     * @throws NoSuchElementException
     *             if the input source has ended
     */
    private String readText(
        String prompt, int min, int max)
    {
        while (true)
        {
            String raw = readLine(prompt);
            boolean invalidCharacter = false;

            for (int i = 0; i < raw.length(); i++)
            {
                char c = raw.charAt(i);

                if (Character.isISOControl(c)
                    || Character.isSurrogate(c)
                    || Character.getType(c) == Character.FORMAT)
                {
                    invalidCharacter = true;
                    break;
                }
            }

            String clean = raw.trim();

            if (invalidCharacter)
            {
                showError(
                    "Please use printable characters only.");
            }
            else if (clean.length() < min
                || clean.length() > max)
            {
                showError(
                    "Please enter " + min + " to "
                        + max + " characters.");
            }
            else
            {
                return clean;
            }
        }
    }


    /**
     * Reads a numeric entry from the console.
     *
     * If the input cannot be converted to an integer,
     * an error is displayed and the prompt repeats.
     *
     * @param prompt
     *            the text displayed before reading
     * @return the entered integer
     * @throws NoSuchElementException
     *             if the input source has ended
     */
    private int readNumber(String prompt)
    {
        while (true)
        {
            String text = readLine(prompt).trim();

            try
            {
                return Integer.parseInt(text);
            }
            catch (NumberFormatException exception)
            {
                showError(
                    "Enter a whole number, please.");
            }
        }
    }
}
