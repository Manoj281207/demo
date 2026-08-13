# Fix: Restrict Student Actions to Joined Groups

The goal is to prevent students from borrowing or adding books unless they have successfully joined a library group. Leaders will retain full access regardless.

## User Review Required

> [!NOTE]
> If a student is not in a group, the app will now display a message in the Book List screen advising them to "Join a group to start borrowing books."

## Proposed Changes

### [BookListScreen.kt](file:///C:/Users/acer/AndroidStudioProjects/MyApplication7/app/src/main/java/com/example/myapplication/ui/screens/BookListScreen.kt)

#### [MODIFY] [BookListScreen.kt](file:///C:/Users/acer/AndroidStudioProjects/MyApplication7/app/src/main/java/com/example/myapplication/ui/screens/BookListScreen.kt)
- **Floating Action Button**: Wrap the FAB in a conditional check: `if (userRole == UserRole.LEADER || currentGroup != null)`.
- **Book Card Actions**: In `BookCard`, only show the "Check out" button if `userRole == UserRole.LEADER || currentGroup != null`.
- **Empty State UI**: If `userRole == UserRole.STUDENT` and `currentGroup == null`, update the empty state message to "You haven't joined a group yet. Go to the Groups section to join one."

## Verification Plan

### Manual Verification
1.  **Student (Not in Group)**:
    - Select "Student Mode" and complete registration.
    - Verify that the floating "+" button is **not** visible.
    - Verify that "Check out" buttons on books are **not** visible.
    - Verify the empty state message mentions joining a group.
2.  **Student (In Group)**:
    - Join a group.
    - Verify that the floating "+" button and "Check out" buttons **are** visible.
3.  **Leader**:
    - Verify that all actions are available regardless of group status (or based on existing leader logic).
