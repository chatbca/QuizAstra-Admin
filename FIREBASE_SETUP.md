# Firebase Realtime Database Setup

This document explains how Firebase Realtime Database has been integrated into your Android quiz app's admin side.

## Database Structure

The Firebase Realtime Database is organized with the following structure:

```
quizastra-330f6-default-rtdb.asia-southeast1.firebasedatabase.app/
├── questions/
│   ├── [questionId]/
│   │   ├── id: "string"
│   │   ├── questionText: "string"
│   │   ├── optionA: "string"
│   │   ├── optionB: "string"
│   │   ├── optionC: "string"
│   │   ├── optionD: "string"
│   │   ├── correctAnswer: "string"
│   │   ├── category: "string"
│   │   └── difficulty: "string"
├── categories/
│   ├── [categoryId]/
│   │   ├── id: "string"
│   │   ├── name: "string"
│   │   ├── description: "string"
│   │   └── color: "string"
├── users/
│   ├── [userId]/
│   │   ├── id: "string"
│   │   ├── name: "string"
│   │   ├── email: "string"
│   │   ├── phone: "string"
│   │   ├── avatarResId: "number"
│   │   ├── quizzes: "array"
│   │   └── badges: "array"
├── badges/
│   ├── [badgeId]/
│   │   ├── id: "string"
│   │   ├── name: "string"
│   │   ├── description: "string"
│   │   ├── icon: "string"
│   │   └── criteria: "string"
└── statistics/
    ├── totalUsers: "number"
    ├── totalQuestions: "number"
    ├── totalCategories: "number"
    └── totalQuizzesTaken: "number"
```

## Database Rules

The current database rules allow read and write access to all users:

```json
{
  "rules": {
    ".read": true,
    ".write": true
  }
}
```

**Note**: For production, you should implement proper authentication and security rules.

## Implementation Details

### 1. FirebaseDatabaseHelper Class

A singleton helper class (`FirebaseDatabaseHelper.java`) manages all Firebase operations:

- **CRUD Operations**: Add, update, delete, and retrieve data
- **Real-time Listeners**: Automatic data synchronization
- **Callback Interfaces**: Handle success and error responses
- **Database Paths**: Organized data structure

### 2. Model Classes Updated

All model classes have been updated to be Firebase-compatible:

- Added default constructors (required for Firebase serialization)
- Added missing getters and setters
- Updated field names for consistency

### 3. Admin Activities Integration

The following admin activities now use Firebase:

- **AdminDashboardActivity**: Displays real-time statistics
- **QuestionManagementActivity**: Lists questions from Firebase
- **QuestionEditorActivity**: Adds/edits questions in Firebase

### 4. Sample Data Initialization

A `FirebaseInitializer` class provides sample data:

- Sample categories (Mathematics, Science, Geography, History)
- Sample questions for each category
- Initial statistics

## Usage Instructions

### 1. Initialize Sample Data

1. Open the admin dashboard
2. Click "Initialize Sample Data" button
3. Wait for confirmation messages

### 2. Manage Questions

1. Navigate to "Manage Questions"
2. Questions are loaded from Firebase in real-time
3. Use the floating action button to add new questions
4. Click on existing questions to edit them

### 3. View Statistics

The dashboard automatically displays:
- Total users
- Total questions
- Total categories
- Total quizzes taken

## Firebase Configuration

### 1. google-services.json

The `google-services.json` file is already configured with:
- Project ID: `quizastra-330f6`
- Database URL: `https://quizastra-330f6-default-rtdb.asia-southeast1.firebasedatabase.app/`

### 2. Dependencies

The following dependencies are already added to `app/build.gradle`:

```gradle
implementation 'com.google.firebase:firebase-database:19.2.1'
```

### 3. Plugin

The Google Services plugin is configured in the project-level `build.gradle`:

```gradle
classpath 'com.google.gms:google-services:4.3.3'
```

## Security Considerations

1. **Authentication**: Implement Firebase Authentication for secure access
2. **Database Rules**: Update rules to restrict access based on user roles
3. **Data Validation**: Add server-side validation rules
4. **Backup**: Set up regular database backups

## Troubleshooting

### Common Issues

1. **Connection Errors**: Check internet connectivity and Firebase project status
2. **Permission Denied**: Verify database rules allow read/write access
3. **Data Not Loading**: Check Firebase console for any error messages

### Debug Mode

Enable Firebase debug logging by adding to your Application class:

```java
FirebaseDatabase.getInstance().setLogLevel(Logger.Level.DEBUG);
```

## Next Steps

1. Implement Firebase Authentication
2. Add user management features
3. Implement category management
4. Add badge system integration
5. Set up proper security rules
6. Add data validation and error handling
