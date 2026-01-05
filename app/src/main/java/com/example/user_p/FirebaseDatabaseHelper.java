package com.example.user_p;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseDatabaseHelper {
    
    private static FirebaseDatabaseHelper instance;
    private DatabaseReference databaseReference;
    
    // Database paths
    private static final String QUESTIONS_PATH = "questions";
    private static final String CATEGORIES_PATH = "categories";
    private static final String USERS_PATH = "users";
    private static final String STATS_PATH = "statistics";
    // Per-user stats path used by the user app
    private static final String USER_STATS_PATH = "stats";
    
    private FirebaseDatabaseHelper() {
        databaseReference = FirebaseDatabase.getInstance("https://quizastra-330f6-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference();
    }

    // Badges removed

    /**
     * Delete a single category by its ID.
     */
    public void deleteCategory(String categoryId, DatabaseCallback callback) {
        if (categoryId == null || categoryId.isEmpty()) {
            callback.onError("Missing category id");
            return;
        }
        databaseReference.child(CATEGORIES_PATH).child(categoryId).removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess("Category deleted successfully"))
                .addOnFailureListener(e -> callback.onError("Failed to delete category: " + e.getMessage()));
    }

    /**
     * Delete all questions that belong to a category by category name.
     */
    public void deleteQuestionsByCategory(String categoryName, DatabaseCallback callback) {
        if (categoryName == null || categoryName.isEmpty()) {
            callback.onError("Missing category name");
            return;
        }
        databaseReference.child(QUESTIONS_PATH).orderByChild("category").equalTo(categoryName)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        Map<String, Object> updates = new HashMap<>();
                        for (DataSnapshot qSnap : dataSnapshot.getChildren()) {
                            updates.put(qSnap.getRef().getPath().toString().replaceFirst("/", ""), null);
                        }
                        if (updates.isEmpty()) {
                            callback.onSuccess("No questions to delete");
                            return;
                        }
                        databaseReference.getRoot().updateChildren(updates)
                                .addOnSuccessListener(aVoid -> callback.onSuccess("Questions deleted"))
                                .addOnFailureListener(e -> callback.onError("Failed deleting questions: " + e.getMessage()));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        callback.onError("Failed to query questions: " + databaseError.getMessage());
                    }
                });
    }

    /**
     * Convenience method: delete questions in a category then delete the category itself.
     */
    public void deleteCategoryAndQuestions(String categoryId, String categoryName, DatabaseCallback callback) {
        deleteQuestionsByCategory(categoryName, new DatabaseCallback() {
            @Override
            public void onSuccess(String message) {
                deleteCategory(categoryId, new DatabaseCallback() {
                    @Override
                    public void onSuccess(String message2) {
                        callback.onSuccess("Category and related questions deleted successfully");
                    }

                    @Override
                    public void onError(String error) {
                        callback.onError(error);
                    }
                });
            }

            @Override
            public void onError(String error) {
                // Even if no questions deleted, attempt to delete category if query said no questions
                if ("No questions to delete".equals(error)) {
                    deleteCategory(categoryId, callback);
                } else {
                    callback.onError(error);
                }
            }
        });
    }

    public static FirebaseDatabaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseDatabaseHelper();
        }
        return instance;
    }
    
    // Question Operations
    public void addQuestion(Question question, DatabaseCallback callback) {
        String questionId = databaseReference.child(QUESTIONS_PATH).push().getKey();
        question.setId(questionId);
        
        Map<String, Object> questionMap = new HashMap<>();
        questionMap.put("id", question.getId());
        questionMap.put("questionText", question.getQuestionText());
        questionMap.put("optionA", question.getOptionA());
        questionMap.put("optionB", question.getOptionB());
        questionMap.put("optionC", question.getOptionC());
        questionMap.put("optionD", question.getOptionD());
        questionMap.put("correctAnswer", question.getCorrectAnswer());
        questionMap.put("category", question.getCategory());
        questionMap.put("difficulty", question.getDifficulty());
        
        databaseReference.child(QUESTIONS_PATH).child(questionId).setValue(questionMap)
                .addOnSuccessListener(aVoid -> {
                    // Update category question count after adding question
                    updateCategoryQuestionCount(question.getCategory());
                    callback.onSuccess("Question added successfully");
                })
                .addOnFailureListener(e -> callback.onError("Failed to add question: " + e.getMessage()));
    }
    
    public void updateQuestion(Question question, DatabaseCallback callback) {
        Map<String, Object> questionMap = new HashMap<>();
        questionMap.put("questionText", question.getQuestionText());
        questionMap.put("optionA", question.getOptionA());
        questionMap.put("optionB", question.getOptionB());
        questionMap.put("optionC", question.getOptionC());
        questionMap.put("optionD", question.getOptionD());
        questionMap.put("correctAnswer", question.getCorrectAnswer());
        questionMap.put("category", question.getCategory());
        questionMap.put("difficulty", question.getDifficulty());
        
        databaseReference.child(QUESTIONS_PATH).child(question.getId()).updateChildren(questionMap)
                .addOnSuccessListener(aVoid -> callback.onSuccess("Question updated successfully"))
                .addOnFailureListener(e -> callback.onError("Failed to update question: " + e.getMessage()));
    }
    
    public void deleteQuestion(String questionId, DatabaseCallback callback) {
        // First get the question to know its category before deleting
        databaseReference.child(QUESTIONS_PATH).child(questionId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    Question question = dataSnapshot.getValue(Question.class);
                    String category = question != null ? question.getCategory() : null;
                    
                    // Delete the question
                    databaseReference.child(QUESTIONS_PATH).child(questionId).removeValue()
                            .addOnSuccessListener(aVoid -> {
                                // Update category question count after deleting question
                                if (category != null) {
                                    updateCategoryQuestionCount(category);
                                }
                                callback.onSuccess("Question deleted successfully");
                            })
                            .addOnFailureListener(e -> callback.onError("Failed to delete question: " + e.getMessage()));
                } else {
                    callback.onError("Question not found");
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                callback.onError("Failed to load question: " + databaseError.getMessage());
            }
        });
    }

    public interface UserCallback {
        void onUserLoaded(User user);
        void onError(String error);
    }

    public void getUserById(String userId, UserCallback callback) {
        if (userId == null || userId.isEmpty()) {
            callback.onError("Missing user id");
            return;
        }
        databaseReference.child(USERS_PATH).child(userId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!snapshot.exists()) {
                            callback.onError("User not found");
                            return;
                        }
                        User user = snapshot.getValue(User.class);
                        if (user == null) {
                            callback.onError("Invalid user data");
                            return;
                        }
                        String id = snapshot.child("id").getValue(String.class);
                        if (id == null) id = snapshot.getKey();
                        user.setId(id);
                        String pb64 = snapshot.child("photoBase64").getValue(String.class);
                        String pUri = snapshot.child("photoUri").getValue(String.class);
                        if (pb64 != null) user.setPhotoBase64(pb64);
                        if (pUri != null) user.setPhotoUri(pUri);
                        callback.onUserLoaded(user);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError("Failed to load user: " + error.getMessage());
                    }
                });
    }

    public static class SimpleUserStats {
        public int totalQuizzes;
        public int bestScore;
        public int currentStreak;
        public SimpleUserStats(int t, int b, int s) { totalQuizzes = t; bestScore = b; currentStreak = s; }
    }

    public interface SimpleUserStatsCallback {
        void onLoaded(SimpleUserStats stats);
        void onError(String error);
    }

    public void getUserStats(String userId, SimpleUserStatsCallback callback) {
        if (userId == null || userId.isEmpty()) {
            callback.onError("Missing user id");
            return;
        }
        databaseReference.child(USER_STATS_PATH).child(userId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        int total = safeInt(snapshot.child("totalQuizzes").getValue());
                        int best = safeInt(snapshot.child("bestScore").getValue());
                        int streak = safeInt(snapshot.child("currentStreak").getValue());
                        callback.onLoaded(new SimpleUserStats(total, best, streak));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError("Failed to load stats: " + error.getMessage());
                    }
                });
    }

    // Bulk stats fetch for performance-sensitive screens like leaderboard
    public interface AllStatsCallback {
        void onLoaded(java.util.Map<String, SimpleUserStats> statsByUserId);
        void onError(String error);
    }

    public void getAllUserStats(AllStatsCallback callback) {
        databaseReference.child(USER_STATS_PATH)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        java.util.Map<String, SimpleUserStats> map = new java.util.HashMap<>();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            String uid = child.getKey();
                            int total = safeInt(child.child("totalQuizzes").getValue());
                            int best = safeInt(child.child("bestScore").getValue());
                            int streak = safeInt(child.child("currentStreak").getValue());
                            map.put(uid, new SimpleUserStats(total, best, streak));
                        }
                        callback.onLoaded(map);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError("Failed to load all stats: " + error.getMessage());
                    }
                });
    }
    
    public void getAllQuestions(QuestionsCallback callback) {
        databaseReference.child(QUESTIONS_PATH).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<Question> questions = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Question question = snapshot.getValue(Question.class);
                    if (question != null) {
                        questions.add(question);
                    }
                }
                callback.onQuestionsLoaded(questions);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                callback.onError("Failed to load questions: " + databaseError.getMessage());
            }
        });
    }
    
    public void getQuestionsByCategory(String category, QuestionsCallback callback) {
        databaseReference.child(QUESTIONS_PATH).orderByChild("category").equalTo(category)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        List<Question> questions = new ArrayList<>();
                        for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                            Question question = snapshot.getValue(Question.class);
                            if (question != null) {
                                questions.add(question);
                            }
                        }
                        callback.onQuestionsLoaded(questions);
                    }
                    
                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        callback.onError("Failed to load questions: " + databaseError.getMessage());
                    }
                });
    }
    
    // Category Operations
    public void addCategory(Category category, DatabaseCallback callback) {
        String categoryId = databaseReference.child(CATEGORIES_PATH).push().getKey();
        category.setId(categoryId);
        
        Map<String, Object> categoryMap = new HashMap<>();
        categoryMap.put("id", category.getId());
        categoryMap.put("name", category.getName());
        categoryMap.put("description", category.getDescription());
        categoryMap.put("color", category.getColor());
        
        databaseReference.child(CATEGORIES_PATH).child(categoryId).setValue(categoryMap)
                .addOnSuccessListener(aVoid -> callback.onSuccess("Category added successfully"))
                .addOnFailureListener(e -> callback.onError("Failed to add category: " + e.getMessage()));
    }
    
    public void getAllCategories(CategoriesCallback callback) {
        databaseReference.child(CATEGORIES_PATH).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<Category> categories = new ArrayList<>();
                final int totalCategories = (int) dataSnapshot.getChildrenCount();
                final int[] processedCategories = {0};
                
                if (totalCategories == 0) {
                    callback.onCategoriesLoaded(categories);
                    return;
                }
                
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    Category category = snapshot.getValue(Category.class);
                    if (category != null) {
                        // Get question count for this category
                        getQuestionCountForCategory(category.getName(), count -> {
                            category.setQuestionCount(count);
                            processedCategories[0]++;
                            
                            // Only call callback when all categories are processed
                            if (processedCategories[0] == totalCategories) {
                                callback.onCategoriesLoaded(categories);
                            }
                        });
                        categories.add(category);
                    }
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                callback.onError("Failed to load categories: " + databaseError.getMessage());
            }
        });
    }
    
    private void getQuestionCountForCategory(String categoryName, QuestionCountCallback callback) {
        databaseReference.child(QUESTIONS_PATH).orderByChild("category").equalTo(categoryName)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        callback.onCountReceived((int) dataSnapshot.getChildrenCount());
                    }
                    
                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        callback.onCountReceived(0);
                    }
                });
    }
    
    private void updateCategoryQuestionCount(String categoryName) {
        if (categoryName == null || categoryName.isEmpty()) return;
        
        // Find the category and update its question count
        databaseReference.child(CATEGORIES_PATH).orderByChild("name").equalTo(categoryName)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                                // Get current question count
                                getQuestionCountForCategory(categoryName, count -> {
                                    // Update the category's question count
                                    snapshot.getRef().child("questionCount").setValue(count);
                                });
                                break; // Only update the first match
                            }
                        }
                    }
                    
                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        // Handle error silently for now
                    }
                });
    }
    
    // User Operations
    public void getAllUsers(UsersCallback callback) {
        databaseReference.child(USERS_PATH).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<User> users = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        // Ensure ID is set even if not deserialized
                        String id = snapshot.child("id").getValue(String.class);
                        if (id == null) id = snapshot.getKey();
                        user.setId(id);
                        // Map optional photo fields from user app schema
                        String pb64 = snapshot.child("photoBase64").getValue(String.class);
                        String pUri = snapshot.child("photoUri").getValue(String.class);
                        if (pb64 != null) user.setPhotoBase64(pb64);
                        if (pUri != null) user.setPhotoUri(pUri);
                        users.add(user);
                    }
                }
                callback.onUsersLoaded(users);
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                callback.onError("Failed to load users: " + databaseError.getMessage());
            }
        });
    }
    
    public void updateUser(User user, DatabaseCallback callback) {
        if (user == null || user.getId() == null) {
            callback.onError("Invalid user");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", user.getName());
        updates.put("email", user.getEmail());
        updates.put("phone", user.getPhone());
        updates.put("avatarResId", user.getAvatarResId());
        databaseReference.child(USERS_PATH).child(user.getId()).updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess("User updated successfully"))
                .addOnFailureListener(e -> callback.onError("Failed to update user: " + e.getMessage()));
    }
    
    public void deleteUser(String userId, DatabaseCallback callback) {
        databaseReference.child(USERS_PATH).child(userId).removeValue()
                .addOnSuccessListener(aVoid -> callback.onSuccess("User deleted successfully"))
                .addOnFailureListener(e -> callback.onError("Failed to delete user: " + e.getMessage()));
    }
    
    // Badge operations removed
    
    // Statistics Operations
    public void getDashboardStats(StatsCallback callback) {
        // Get real-time counts from all collections
        final Map<String, Object> stats = new HashMap<>();
        final int[] completedRequests = {0};
        final int totalRequests = 4; // users, questions, categories, quizzes
        
        // Count users
        databaseReference.child(USERS_PATH).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                stats.put("totalUsers", dataSnapshot.getChildrenCount());
                completedRequests[0]++;
                if (completedRequests[0] == totalRequests) {
                    callback.onStatsLoaded(stats);
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                stats.put("totalUsers", 0L);
                completedRequests[0]++;
                if (completedRequests[0] == totalRequests) {
                    callback.onStatsLoaded(stats);
                }
            }
        });
        
        // Count questions
        databaseReference.child(QUESTIONS_PATH).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                stats.put("totalQuestions", dataSnapshot.getChildrenCount());
                completedRequests[0]++;
                if (completedRequests[0] == totalRequests) {
                    callback.onStatsLoaded(stats);
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                stats.put("totalQuestions", 0L);
                completedRequests[0]++;
                if (completedRequests[0] == totalRequests) {
                    callback.onStatsLoaded(stats);
                }
            }
        });
        
        // Count categories
        databaseReference.child(CATEGORIES_PATH).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                stats.put("totalCategories", dataSnapshot.getChildrenCount());
                completedRequests[0]++;
                if (completedRequests[0] == totalRequests) {
                    callback.onStatsLoaded(stats);
                }
            }
            
            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                stats.put("totalCategories", 0L);
                completedRequests[0]++;
                if (completedRequests[0] == totalRequests) {
                    callback.onStatsLoaded(stats);
                }
            }
        });
        
        // Count total quizzes attempted using per-user stats: stats/{userId}/totalQuizzes
        databaseReference.child(USER_STATS_PATH).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                long totalQuizzes = 0L;
                for (DataSnapshot userStats : dataSnapshot.getChildren()) {
                    Object val = userStats.child("totalQuizzes").getValue();
                    long q = 0L;
                    if (val instanceof Long) {
                        q = (Long) val;
                    } else if (val instanceof Integer) {
                        q = ((Integer) val).longValue();
                    } else if (val instanceof String) {
                        try { q = Long.parseLong((String) val); } catch (Exception ignored) { }
                    }
                    totalQuizzes += q;
                }
                stats.put("totalQuizzesTaken", totalQuizzes);
                completedRequests[0]++;
                if (completedRequests[0] == totalRequests) {
                    callback.onStatsLoaded(stats);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                stats.put("totalQuizzesTaken", 0L);
                completedRequests[0]++;
                if (completedRequests[0] == totalRequests) {
                    callback.onStatsLoaded(stats);
                }
            }
        });
    }
    
    public void updateStats(String statKey, Object value, DatabaseCallback callback) {
        databaseReference.child(STATS_PATH).child(statKey).setValue(value)
                .addOnSuccessListener(aVoid -> callback.onSuccess("Statistics updated successfully"))
                .addOnFailureListener(e -> callback.onError("Failed to update statistics: " + e.getMessage()));
    }
    
    /**
     * Clears all users and their related per-user data (e.g., stats) from the database.
     * This does NOT affect questions, categories, or global statistics.
     */
    public void clearAllUsersAndData(DatabaseCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        // Remove entire users collection and per-user stats collection
        updates.put(USERS_PATH, null);
        updates.put(USER_STATS_PATH, null);

        databaseReference.getRoot().updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess("All users and user data cleared"))
                .addOnFailureListener(e -> callback.onError("Failed to clear users/data: " + e.getMessage()));
    }
    
    // Initialize admin user
    public void initializeAdminUser(DatabaseCallback callback) {
        // Check if admin user already exists
        databaseReference.child(USERS_PATH).orderByChild("email").equalTo("admin@quizastra.com")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            callback.onSuccess("Admin user already exists");
                        } else {
                            // Create admin user
                            String adminId = databaseReference.child(USERS_PATH).push().getKey();
                            User adminUser = new User("Admin User", "admin@quizastra.com", "(555) 000-0000", R.drawable.default_avatar);
                            adminUser.setId(adminId);
                            
                            Map<String, Object> adminMap = new HashMap<>();
                            adminMap.put("id", adminUser.getId());
                            adminMap.put("name", adminUser.getName());
                            adminMap.put("email", adminUser.getEmail());
                            adminMap.put("phone", adminUser.getPhone());
                            adminMap.put("avatarResId", adminUser.getAvatarResId());
                            adminMap.put("quizzes", new ArrayList<>());
                            
                            databaseReference.child(USERS_PATH).child(adminId).setValue(adminMap)
                                    .addOnSuccessListener(aVoid -> callback.onSuccess("Admin user created successfully"))
                                    .addOnFailureListener(e -> callback.onError("Failed to create admin user: " + e.getMessage()));
                        }
                    }
                    
                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        callback.onError("Failed to check admin user: " + databaseError.getMessage());
                    }
                });
    }
    
    // Clear all data and start fresh
    public void clearAllData(DatabaseCallback callback) {
        databaseReference.removeValue()
                .addOnSuccessListener(aVoid -> {
                    // After clearing, create admin user
                    initializeAdminUser(new DatabaseCallback() {
                        @Override
                        public void onSuccess(String message) {
                            callback.onSuccess("Database cleared and admin user created successfully");
                        }

                        @Override
                        public void onError(String error) {
                            callback.onError("Database cleared but failed to create admin: " + error);
                        }
                    });
                })
                .addOnFailureListener(e -> callback.onError("Failed to clear database: " + e.getMessage()));
    }
    
    // Callback interfaces
    public interface DatabaseCallback {
        void onSuccess(String message);
        void onError(String error);
    }
    
    public interface QuestionsCallback {
        void onQuestionsLoaded(List<Question> questions);
        void onError(String error);
    }
    
    public interface CategoriesCallback {
        void onCategoriesLoaded(List<Category> categories);
        void onError(String error);
    }
    
    public interface UsersCallback {
        void onUsersLoaded(List<User> users);
        void onError(String error);
    }
    
    // Badges callback removed
    
    public interface StatsCallback {
        void onStatsLoaded(Map<String, Object> stats);
        void onError(String error);
    }
    
    public interface QuestionCountCallback {
        void onCountReceived(int count);
    }

    // Utils
    private static int safeInt(Object obj) {
        if (obj == null) return 0;
        try {
            if (obj instanceof Number) return ((Number) obj).intValue();
            String s = String.valueOf(obj).trim();
            if (s.isEmpty()) return 0;
            return Integer.parseInt(s);
        } catch (Exception e) {
            return 0;
        }
    }
}
