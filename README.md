
# ReHome — Deliverable 5: Final Build

**CS 2114 — Software Design & Data Structures — Fall 2026**

**Team:** Sajjad, Liam, Luc, Tayshaun

## Project Overview

ReHome is a Java console application that helps college students give away usable items instead of throwing them away. Students can create listings, search for available items, and join a separate first-in, first-out (FIFO) waitlist for each item. Donors can pass an offer to the next student or mark an item as claimed.

Our Deliverable 4 change was **waitlist cancellation**. A student can cancel a request from the front, middle, or end of a custom singly linked queue without changing the order of the remaining students.

For the Deliverable 5 final build, we also added **pickup confirmation and no-show recovery**. After a student claims an item, the donor can confirm that the pickup happened or report a no-show. A confirmed pickup keeps the item unavailable. A no-show removes the claimant, makes the item available again, and gives the next waiting student a new offer window. We also improved console input retries and added tests for the final functionality.

The project uses a model-view-controller (MVC) design, a custom linked FIFO queue, automatic five-minute offer expiration, and JUnit 5 testing.

## How to Run

### Requirements

- Java JDK (Java 8 or later)
- Eclipse IDE
- JUnit 5 (Jupiter) on the test build path

No Maven, database, internet connection, or external account is required to run the application.

### Compile the Project

Eclipse compiles the Java files automatically when **Project → Build Automatically** is enabled. To rebuild the project manually, select **Project → Clean**, then check the **Problems** view for compiler errors.

### Import into Eclipse

1. Extract the ReHome project ZIP if you received it as an archive.
2. Open Eclipse.
3. Select **File → Import → General → Existing Projects into Workspace**.
4. Choose the extracted ReHome project folder and finish the import.
5. If needed, right-click the project and use **Build Path → Add Libraries → JUnit → JUnit 5**.

### Run the Application

6. Open `src/ReHomeApp.java` in Eclipse.
7. Right-click the file.
8. Select **Run As → Java Application**.
9. Follow the console menu.

The final menu is:

| Option | Action |
| --- | --- |
| 1 | Add Item |
| 2 | View Available Items |
| 3 | Search Items |
| 4 | Join Waitlist |
| 5 | Show Next Student |
| 6 | Pass Student |
| 7 | Claim Item |
| 8 | Cancel Waitlist Request |
| 9 | Record Pickup or No-Show |
| 0 | Quit |

### How Offers, Claims, and Pickups Work

Each item has its own FIFO linked waitlist. The first student receives an offer lasting five minutes by default. When an offer expires, that student is removed and the next student becomes eligible. The background timer checks for expired offers, and the console displays updated queue information when the user requests it; it does not continuously redraw a live countdown while someone is typing.

If the front student passes or cancels their request, the next student receives a new full offer window. Canceling someone in the middle or at the end does not restart the current front student's deadline.

Claiming an item makes it unavailable to other students, but its waitlist is retained until the pickup outcome is recorded. Under menu option **9**, choose **1** to confirm pickup or **2** to record a no-show. A successful pickup is confirmed and the item remains unavailable. After a no-show, the claimant leaves the queue and the item becomes available again; the next student, if there is one, receives a fresh five-minute offer. A no-show is **recorded manually by the donor**, not detected automatically.

### Run the Model Independently

Run `ModelDemo.java` as a Java application to demonstrate model operations without constructing the controller or console view. This helps show that the model is independent of the interface.

### Run JUnit 5 Tests

1. Right-click the ReHome project or the `test` source folder in Eclipse.
2. Select **Run As → JUnit Test**.
3. Review the JUnit results and any failures in the JUnit view.

The four test classes are:

- `LinkedQueueTest.java`
- `ReHomeModelTest.java`
- `ItemSnapshotTest.java`
- `ReHomeControllerTest.java`

The tests cover linked-queue FIFO operations, cancellation from different queue positions, validation and error recovery, deadlines and expiration, defensive snapshots, controller workflows, pickup confirmation, and no-show recovery.

**Final Eclipse test result: 65 tests run, 65 passed, 0 failures, 0 errors (green JUnit bar).**

## Changes in the Final Build (D4 → D5)

| File | Final-build update |
| --- | --- |
| `Item.java` | Added a `pickupConfirmed` field for tracking successful pickup. |
| `ItemSnapshot.java` | Added pickup status to the snapshot and the `isPickupConfirmed()` getter. |
| `ReHomeModel.java` | Added `recordPickup()` for successful pickup and no-show recovery; retained cancellation, claims, FIFO rules, and expiration. |
| `ReHomeController.java` | Connected menu option 9 to the pickup/no-show model operation and status display. |
| `ConsoleView.java` | Added option 9, pickup-result input, updated status messages, and consistent input retries. |
| `ItemSnapshotTest.java` | Added tests for pickup status and snapshot behavior. |
| `ReHomeControllerTest.java` | Added tests for pickup/no-show menu handling and invalid-input recovery. |
| `ReHomeModelTest.java` | Added tests for successful pickup, no-show queue advancement, and invalid pickup operations. |

`LinkedQueue.java`, `LinkedQueueTest.java`, `ReHomeApp.java`, and `ModelDemo.java` did not require D5 changes. The D4 linked-queue cancellation feature remains part of the final application.

## Deliverable 4 Reflection (Retained for Context)

### How did our design absorb the change?

Our Deliverable 3 Next Steps identified **Cancel Waitlist Request** as our planned feature.

We implemented cancellation by extending the existing linked queue and model logic instead of creating a separate waitlist system.

The new `remove(T entry)` method in `LinkedQueue` traverses the singly linked queue and removes the matching node. It handles removal from the front, middle, tail, and single-node queue while preserving FIFO order.

The model's `cancelWaitlist(int itemId, String studentName, long nowMillis)` method validates the request, finds the matching student, updates the queue, and adjusts the offer deadline when necessary.

If the front student cancels, the next student receives a new full offer window. If a middle or tail student cancels, the front student's existing deadline remains unchanged.

### Actual Changes Compared With Our D3 Prediction

| **Class**               | **D3 Prediction**                  | **Actual D4 Change**                                                |
| ----------------------- | ---------------------------------- | ------------------------------------------------------------------- |
| `LinkedQueue.java`      | Add `remove(T entry)`              | Added removal supporting head, middle, tail, and single-node cases  |
| `ReHomeModel.java`      | Add `cancelWaitlist()`             | Added cancellation validation, queue updates, and deadline handling |
| `ReHomeController.java` | Add `onCancel()` and menu handling | Added cancellation handling and updated waitlist display behavior   |
| `ConsoleView.java`      | Add cancellation menu option       | Added option 8 and a method for displaying the updated waitlist     |
| `Item.java`             | No changes                         | No changes required                                                 |
| `ItemSnapshot.java`     | No changes                         | No changes required                                                 |
| `ReHomeApp.java`        | No changes                         | No changes required                                                 |
| `ModelDemo.java`        | No changes                         | No changes required                                                 |

Our prediction correctly identified the four classes that needed modification.

One additional detail was the need to display the complete waitlist after cancellation. We added `showWaitlist()` in the view and updated `onShowNext()` in the controller to retrieve a fresh snapshot and display the remaining students.

The four application classes predicted to remain unchanged did not require modification for this feature.

### Did the Change Cross the Model/View Boundary?

The change affected the model, controller, and view, but each layer retained its original responsibility.

- **Model:** Validates cancellation requests, changes the linked queue, and updates deadlines.
- **Controller:** Receives cancellation input, calls the model, and retrieves updated information.
- **View:** Displays the cancellation option, receives input, and prints the updated waitlist.

The view does not store its own copy of the application's item or waitlist state.

Instead, the controller requests a fresh `ItemSnapshot` from the model whenever the waitlist needs to be displayed.

The view never receives or modifies the linked queue's head, tail, or nodes.

Therefore, the change crossed the layers through their existing public interfaces without requiring the view to understand the queue's implementation.

### What Changed From Our D3 Plan?

The main change feature remained the same: waitlist cancellation.

We followed the planned `remove(T entry)` and `cancelWaitlist()` method signatures.

However, the implementation required additional handling for:

- Case-insensitive student-name matching.
- Canceling a request after an offer has already expired.
- Preserving the current deadline when a non-front student cancels.
- Starting a new deadline when the front student cancels.
- Displaying the updated FIFO order after cancellation.
- Testing multiple cancellation positions and invalid requests.

We also added an interleaved enqueue/dequeue test to demonstrate that the linked queue maintains FIFO order through repeated modifications.

These changes strengthened the feature without requiring a redesign of the existing application.

### What Would Make the Next Change Cheaper?

One future improvement would be to centralize item-state transitions into a smaller set of model operations.

Currently, claiming, passing, cancellation, and expiration each interact with the item's availability, queue, or deadline.

If we later added pickup confirmation or no-show recovery, introducing a clearer item-status representation and reusable transition methods would reduce duplicated state-management logic.

This would make it easier to add new item states without repeatedly changing unrelated code.

We would keep these rules in the model rather than moving them into the controller or view.

In D5, we added a `pickupConfirmed` state and a `recordPickup()` model method. The business rules are still in the model; consolidating all item-state transitions further remains a possible future refactor.

### What Was Still Missing at the End of D4?

By the end of D4, the core listing, search, waitlist, pass, claim, timer, and cancellation features were implemented.

At that stage, the remaining work included:

- Completing and verifying same-field input retries for all invalid text entries.
- Running the entire JUnit 5 suite in Eclipse and correcting any failures.
- Checking additional sequences of invalid menu inputs.
- Performing more integration testing of the background timer.
- Improving the console's presentation and user messages.
- Reviewing final Javadocs and documentation for consistency.

The console still does not continuously redraw a live countdown while a student types. Background expiration occurs, and the updated waitlist appears when the console next displays the item.

At the end of D4, waitlist cancellation was implemented, while pickup confirmation, wish-list matching, and pickup scheduling were not. The D5 build adds pickup confirmation and no-show recovery; wish-list matching and pickup scheduling remain outside the final scope.

## Final Build Status and Next Steps

### Completed in Deliverable 5

- The listing, search, join, show-next, pass, and claim features remain implemented.
- Waitlist cancellation from D4 remains implemented.
- Pickup confirmation and no-show recovery are implemented as the D5 stretch goal.
- The automatic five-minute offer timer and custom singly linked FIFO queues remain in use.
- The console supports repeated invalid numeric and text input without ending the session.
- The final JUnit 5 suite was run in Eclipse and showed **65/65 tests passing**.

### Remaining Submission Checks

1. Run a full manual console demonstration and verify menu option 9 behaves as expected.
2. Take a screenshot showing the green **65/65** JUnit result.
3. Review the final demo slides and any other deliverables required by the assignment.
4. Confirm final team attribution, including who made or reviewed the D5 changes.
5. Export the Eclipse project to a ZIP and verify it includes the source files, test files, and this README.

### Stretch Goals: Implemented vs. Not Implemented

**Implemented in the final build:** pickup confirmation and no-show recovery. The D4 cancellation feature and the five-minute timer are also retained.

**Not implemented:** wish-list matching and pickup scheduling. A live, continuously redrawn console countdown is also outside the current interface.

### Three-Minute Final Demonstration Plan

| Time | Demonstration |
| --- | --- |
| 0:00–0:20 | Launch ReHome and explain the item-listing and FIFO waitlist idea. |
| 0:20–0:45 | Add a desk lamp; join Liam, Luc, and Tayshaun to its waitlist. |
| 0:45–1:10 | Cancel Luc's middle request and show that Liam and Tayshaun stay in order. |
| 1:10–1:30 | Enter an invalid cancellation and show that the program recovers. |
| 1:30–1:50 | Let Liam claim the lamp; show that it is no longer available. |
| 1:50–2:15 | Select option 9 and record Liam as a no-show; show that Tayshaun becomes first. |
| 2:15–2:35 | Let Tayshaun claim the lamp, then use option 9 to confirm pickup. |
| 2:35–3:00 | Show the lamp is unavailable and display the green 65/65 JUnit result. |

**Total planned duration: 3 minutes.** This plan covers the main workflow, the D4 cancellation change, the D5 pickup/no-show stretch goal, bad-input handling, and testing evidence. The timing is a target for rehearsal rather than a measured runtime.

### Team Responsibilities for Final Review

The following responsibilities were planned during D4. Confirm the final division of work before submitting:

| Team member | Planned area |
| --- | --- |
| Sajjad | Model integration, timer and deadline tests, model tests, documentation |
| Liam | Linked-queue verification, removal edge cases, FIFO tests |
| Luc | Controller integration, controller tests, application workflow |
| Tayshaun | Console input recovery, menu usability, invalid-input testing |

## Attribution

The contribution table below is carried forward from the D4 README. It describes the work recorded at that stage; the team should verify and update attribution for D5 work before final submission.

| **Class or Test File**                   | **Contributions**                                                                                                                                                                         |
| ---------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `LinkedQueue.java`                       | **Liam:** Linked FIFO operations, node removal, and head/tail handling. **Sajjad:** FIFO behavior and integration with the ReHome model.                                                  |
| Node (nested in `LinkedQueue.java`) | **Liam:** Node and link design, head/tail updates, and removal edge cases. **Sajjad:** Last-node removal and queue behavior review.                                                       |
| `Item.java`                              | **Sajjad:** Item fields, waitlist ownership, claim state, and deadline design.                                                                                                            |
| `ItemSnapshot.java`                      | **Sajjad:** Snapshot methods, getters, and defensive-copy design.                                                                                                                         |
| `ReHomeModel.java`                       | **Sajjad:** Model methods, cancellation logic, validation, offer expiration, and timer-related model behavior. **Tayshaun:** Bad-input and edge-case review.                              |
| `ConsoleView.java`                       | **Tayshaun:** Console menu, input handling, error messages, and cancellation display updates.                                                                                             |
| `ReHomeController.java`                  | **Luc:** Controller actions, cancellation menu handling, and model/view communication. **Sajjad:** Automatic timer integration, deadline coordination, and model/controller interactions. |
| `ReHomeApp.java`                         | **Luc:** Application startup and controller/view/model integration.                                                                                                                       |
| `ModelDemo.java`                         | **Sajjad:** Standalone model demonstration and fixed-time test scenarios. **Luc:** Integration-flow review.                                                                               |
| `LinkedQueueTest.java`                   | **Liam:** Queue tests, cancellation cases, and head/tail verification. **Sajjad:** FIFO and interleaved-operation test planning.                                                          |
| `ReHomeModelTest.java`                   | **Sajjad:** Model tests, cancellation validation, deadline behavior, and stale-offer cases. **Tayshaun:** Invalid-input test cases and review.                                            |
| `ItemSnapshotTest.java`                  | **Sajjad:** Snapshot getter tests and defensive-copy testing.                                                                                                                             |
| `ReHomeControllerTest.java`              | **Luc:** Controller interaction tests and cancellation behavior. **Tayshaun:** Input-recovery cases. **Sajjad:** Timer and integration test planning.                                     |

### GenAI Note

We used ChatGPT throughout the development of ReHome to help brainstorm ideas, organize our scope and specification, and clarify how different parts of the application should work together.

For the first prototype, we used it to help draft and revise some of our Java methods, Javadocs, and JUnit 5 tests. We also used it to better understand how the model, controller, and view should be separated.

We used ChatGPT more heavily when working on the automatic five-minute timer because we were unfamiliar with some of the Java concepts involved, especially `Timer`, `TimerTask`, deadlines in milliseconds, and synchronized methods. It helped us work through the timer implementation and how it would interact with the existing waitlist logic.

For Deliverable 4, we used ChatGPT to help draft and revise the methods for waitlist cancellation, including `remove(T entry)` and `cancelWaitlist()`. It also helped us expand our existing JUnit 5 tests to cover removal from different positions, invalid inputs, timer behavior, and FIFO order after multiple operations.

We also used it to help organize and revise the README, including our reflection, next steps, attribution, and demonstration plan. We used the suggestions while developing and improving the methods and features we had planned for ReHome.

For Deliverable 5, we used ChatGPT to help draft and revise complete Java class updates for the pickup/no-show feature, including the model, controller, view, item state, and snapshots. It also helped us expand JUnit 5 tests, write Javadocs, and revise this README to reflect the final application. We copied the revised code into Eclipse and ran the test suite there; Eclipse showed 65 out of 65 tests passing with a green bar.
