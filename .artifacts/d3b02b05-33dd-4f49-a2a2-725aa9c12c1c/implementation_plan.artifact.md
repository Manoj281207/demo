# Campus Library - Final Implementation & Refinement

Complete the transition from the library-tracker2.html prototype to a fully functional Android app. This plan adds missing features like ISBN lookup, overdue alerts, and on-loan summaries while refining the UI to perfectly match the HTML design.

## User Review Required

> [!IMPORTANT]
> I will add a mock ISBN lookup feature that simulates the OpenLibrary API call. In a production app, you would use a networking library like Retrofit or Ktor.
> I will also add a "Books on Loan" summary dialog.

## Proposed Changes

### Core Logic & ViewModel

#### [MODIFY] [LibraryViewModel.kt](file:///C:/Users/acer/AndroidStudioProjects/MyApplication7/app/src/main/java/com/example/myapplication/LibraryViewModel.kt)
- Add a `searchByIsbn` function (simulated) to fetch book details from "OpenLibrary".
- Add a state for "overdue alerts" that can be dismissed by the user.

### UI Components

#### [MODIFY] [Dialogs.kt](file:///C:/Users/acer/AndroidStudioProjects/MyApplication7/app/src/main/java/com/example/myapplication/ui/components/Dialogs.kt)
- **AddBookDialog**: Add a "Looking up ISBN..." status and auto-fill title/author if found.
- **BorrowBookDialog**: Implement the 7/14/21 days preset buttons as seen in the HTML.
- **NEW: OnLoanDialog**: Add a dialog to show all books currently checked out, grouped by overdue status.

#### [MODIFY] [BookListScreen.kt](file:///C:/Users/acer/AndroidStudioProjects/MyApplication7/app/src/main/java/com/example/myapplication/ui/screens/BookListScreen.kt)
- **Overdue Alert Banner**: Implement the `alert-banner` from HTML at the top of the list.
- **Badge Notifications**: Wire up the "Notifications" icon to show the number of books on loan and open the `OnLoanDialog`.
- **Styling**: Refine colors and spacing to match `#EDE8DB` background and `#FBFAF3` card colors.

### Theming & Typography

#### [MODIFY] [Type.kt](file:///C:/Users/acer/AndroidStudioProjects/MyApplication7/app/src/main/java/com/example/myapplication/ui/theme/Type.kt)
- Define a Serif font family (using system serif if not bundling custom fonts) for titles.

#### [MODIFY] [Color.kt](file:///C:/Users/acer/AndroidStudioProjects/MyApplication7/app/src/main/java/com/example/myapplication/ui/theme/Color.kt)
- Ensure all HTML colors are represented (Forest, Cream, Orange, etc.).

## Verification Plan

### Automated Tests
- N/A for this UI-focused refinement phase.

### Manual Verification
1. **ISBN Lookup**: Open "Add Book", type a known ISBN (e.g., `9780262046305`), and verify the title/author auto-fill.
2. **Overdue Alert**: Verify that the orange warning banner appears when a book is past its due date.
3. **On Loan Dialog**: Click the 🔔 icon and verify the list of borrowed books is displayed.
4. **Borrowing presets**: Open "Check out" and tap "7 days", verify the due date is calculated correctly in the ViewModel.
