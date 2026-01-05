package com.example.user_p;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.Map;

public class AdminDashboardActivity extends AppCompatActivity {
    private ConnectivityBanner connectivityBanner;

    private TextView tvTotalUsers, tvTotalQuestions, tvCategories, tvQuizzesTaken;
    private Button btnManageQuestions, btnManageCategories, btnManageUsers, btnViewLeaderboard, btnClearUsersData, btnLogout;
    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        // Initialize views
        initViews();

        // Connectivity banner
        connectivityBanner = new ConnectivityBanner(this);

        // Set up click listeners
        setupClickListeners();

        // Set up bottom navigation
        setupBottomNavigation();

        // Initialize admin user and load dashboard data
        initializeAdminUser();
        loadDashboardData();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (connectivityBanner != null) connectivityBanner.attach();
    }

    @Override
    protected void onStop() {
        if (connectivityBanner != null) connectivityBanner.detach();
        super.onStop();
    }

    private void initViews() {
        tvTotalUsers = findViewById(R.id.tvTotalUsers);
        tvTotalQuestions = findViewById(R.id.tvTotalQuestions);
        tvCategories = findViewById(R.id.tvCategories);
        tvQuizzesTaken = findViewById(R.id.tvQuizzesTaken);

        btnManageQuestions = findViewById(R.id.btnManageQuestions);
        btnManageCategories = findViewById(R.id.btnManageCategories);
        btnManageUsers = findViewById(R.id.btnManageUsers);
        btnViewLeaderboard = findViewById(R.id.btnViewLeaderboard);
        btnClearUsersData = findViewById(R.id.btnClearUsersData);
        btnLogout = findViewById(R.id.btnLogout);

        bottomNavigationView = findViewById(R.id.bottomNavigation);

        // Toolbar and menu
        toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_logout) {
                    performLogout();
                    return true;
                }
                return false;
            });
        }
    }

    private void setupClickListeners() {
        btnManageQuestions.setOnClickListener(v ->
                startActivity(new Intent(AdminDashboardActivity.this, QuestionManagementActivity.class))
        );

        btnManageCategories.setOnClickListener(v ->
                startActivity(new Intent(AdminDashboardActivity.this, CategoryManagementActivity.class))
        );

        btnManageUsers.setOnClickListener(v ->
                startActivity(new Intent(AdminDashboardActivity.this, MainActivity.class))
        );

        // Badge management removed

        btnViewLeaderboard.setOnClickListener(v ->
                startActivity(new Intent(AdminDashboardActivity.this, LeaderboardActivity.class))
        );

        // Clear all users + user data
        btnClearUsersData.setOnClickListener(v -> {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(AdminDashboardActivity.this)
                    .setTitle("Clear users & data?")
                    .setMessage("This will delete ALL users and their related data (stats). This action cannot be undone.")
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    .setPositiveButton("Delete", (dialog, which) -> {
                        FirebaseDatabaseHelper.getInstance().clearAllUsersAndData(new FirebaseDatabaseHelper.DatabaseCallback() {
                            @Override
                            public void onSuccess(String message) {
                                runOnUiThread(() -> {
                                    Toast.makeText(AdminDashboardActivity.this, "Users & data cleared", Toast.LENGTH_SHORT).show();
                                    // Recreate admin user so admin can continue managing
                                    initializeAdminUser();
                                    loadDashboardData();
                                });
                            }

                            @Override
                            public void onError(String error) {
                                runOnUiThread(() -> Toast.makeText(AdminDashboardActivity.this, "Failed: " + error, Toast.LENGTH_LONG).show());
                            }
                        });
                    })
                    .show();
        });
    }

    private void setupBottomNavigation() {
        // Set the dashboard as selected by default
        bottomNavigationView.setSelectedItemId(R.id.nav_dashboard);

        bottomNavigationView.setOnNavigationItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_dashboard) {
                return true; // Already on dashboard
            } else if (itemId == R.id.nav_questions) {
                startActivity(new Intent(AdminDashboardActivity.this, QuestionManagementActivity.class));
                return true;
            } else if (itemId == R.id.nav_categories) {
                startActivity(new Intent(AdminDashboardActivity.this, CategoryManagementActivity.class));
                return true;
            } else if (itemId == R.id.nav_users) {
                startActivity(new Intent(AdminDashboardActivity.this, MainActivity.class));
                return true;
            }

            return false;
        });
    }

    private void initializeAdminUser() {
        FirebaseDatabaseHelper.getInstance().initializeAdminUser(new FirebaseDatabaseHelper.DatabaseCallback() {
            @Override
            public void onSuccess(String message) {
                // Admin user initialized successfully
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(AdminDashboardActivity.this, "Error initializing admin: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    // Removed: clearDatabase() method and related UI

    private void loadDashboardData() {
        // Load real-time statistics from Firebase
        FirebaseDatabaseHelper.getInstance().getDashboardStats(new FirebaseDatabaseHelper.StatsCallback() {
            @Override
            public void onStatsLoaded(Map<String, Object> stats) {
                runOnUiThread(() -> {
                    if (stats != null) {
                        Object totalUsers = stats.containsKey("totalUsers") ? stats.get("totalUsers") : "0";
                        Object totalQuestions = stats.containsKey("totalQuestions") ? stats.get("totalQuestions") : "0";
                        Object totalCategories = stats.containsKey("totalCategories") ? stats.get("totalCategories") : "0";
                        Object totalQuizzesTaken = stats.containsKey("totalQuizzesTaken") ? stats.get("totalQuizzesTaken") : "0";

                        tvTotalUsers.setText(String.valueOf(totalUsers));
                        tvTotalQuestions.setText(String.valueOf(totalQuestions));
                        tvCategories.setText(String.valueOf(totalCategories));
                        tvQuizzesTaken.setText(String.valueOf(totalQuizzesTaken));
                    } else {
                        // Set default values if no stats available
                        tvTotalUsers.setText("0");
                        tvTotalQuestions.setText("0");
                        tvCategories.setText("0");
                        tvQuizzesTaken.setText("0");
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(AdminDashboardActivity.this, "Error loading stats: " + error, Toast.LENGTH_SHORT).show();
                    // Set default values on error
                    tvTotalUsers.setText("0");
                    tvTotalQuestions.setText("0");
                    tvCategories.setText("0");
                    tvQuizzesTaken.setText("0");
                });
            }
        });
    }

    private void performLogout() {
        Intent intent = new Intent(AdminDashboardActivity.this, AdminLoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        // Optionally finish() not needed due to flags, but safe to call
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Check if we need to refresh after returning from UserDetailsActivity
        boolean refresh = getIntent().getBooleanExtra("REFRESH_USERS", false);
        if (refresh) {
            loadDashboardData(); // Reload updated data
            getIntent().removeExtra("REFRESH_USERS"); // Avoid reloading every time
        }
    }
}
