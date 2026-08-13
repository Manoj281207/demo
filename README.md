# eLibrary Android App - Bug Fixes & Enhancements Log

This document tracks the major technical improvements and bug fixes applied to the eLibrary project.

## Recent Updates (August 12, 2026)

### 1. Photo Upload & Firebase Reliability
- **Explicit Storage Configuration**: Fixed the "Configuration not found" system error by explicitly initializing Firebase Storage with the project's bucket URI (`gs://campus-library-5332f.firebasestorage.app`).
- **Atomic Save Logic**: Re-engineered the `addBook` workflow to be sequential. The app now verifies a successful photo upload to Firebase Storage before attempting to save book metadata to Firestore. This prevents "invisible photo" bugs.
- **Enhanced Error Reporting**: Added granular error handling to the upload process. The UI now displays the exact cause of failure (e.g., "Permission Denied", "Network Timeout") instead of a generic message.

### 2. Home Screen & UI Visibility
- **Larger Book Previews**: Increased thumbnail sizes from 60dp to 85dp for better visual identification of book captures.
- **Direct Barcode Visibility**: Added the book's barcode/ID directly to the home screen card as a badge, removing the need to tap into details for inventory checks.
- **Student Identification**: Integrated borrower information (Name & Registration Number) into the main `BookCard` UI.
- **Quick Camera Access**: Added a dedicated camera button to the `TopAppBar` on the home screen for faster book capturing.

### 3. Navigation & Lifecycle Fixes
- **Splash Screen Optimization**: Fixed the splash screen re-triggering issue. The 2.5-second animation now only plays on a "cold start." When returning from the camera or system-initiated activity recreation, the app skips the splash screen.
- **State Preservation**: Improved use of `rememberSaveable` to ensure the "Add Book" dialog and its captured data survive orientation changes and activity restarts.

## Setup Requirements (Firebase)
To ensure the photo upload works correctly, verify the following in the [Firebase Console](https://console.firebase.google.com/):
1. **Storage Enabled**: The Storage service must be initialized in the console.
2. **Rules Configured**: Ensure the bucket rules allow read/write access.
3. **App ID Matching**: The `google-services.json` must match the `applicationId` (`com.example.myapplication`).
