package com.example.user_p;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.text.TextUtils;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.bumptech.glide.Glide;

import java.util.List;

import com.example.user_p.FirebaseDatabaseHelper;

public class UserDetailsActivity extends AppCompatActivity {

    private ImageView imgDetailUserAvatar;
    private TextView tvDetailUserName, tvDetailUserEmail, tvDetailUserPhone;
    // Removed per request: individual quiz attempted section
    private ProgressBar progressAverage;
    private MaterialToolbar toolbar;
    private TextView tvTotalQuizzes, tvAverageScore;
    private MaterialButton btnDeleteUser;
    private ConnectivityBanner connectivityBanner;

    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_details);

        // Initialize views
        initViews();

        // Setup toolbar with visible back icon
        toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(false);
                getSupportActionBar().setTitle("");
            }
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back_24);
            toolbar.setTitle("User Details");
            int onBg = ContextCompat.getColor(this, R.color.on_background);
            try {
                toolbar.setNavigationIconTint(onBg);
            } catch (NoSuchMethodError ignored) { }
            toolbar.setTitleTextColor(onBg);
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        // Connectivity banner
        connectivityBanner = new ConnectivityBanner(this);


        // Get user data from intent
        String userId = getIntent().getStringExtra("USER_ID");
        String userName = getIntent().getStringExtra("USER_NAME");
        String userEmail = getIntent().getStringExtra("USER_EMAIL");
        String userPhone = getIntent().getStringExtra("USER_PHONE");
        int userAvatar = getIntent().getIntExtra("USER_AVATAR", R.drawable.default_avatar);

        // Set preliminary data
        if (!TextUtils.isEmpty(userName)) tvDetailUserName.setText(userName);
        if (!TextUtils.isEmpty(userEmail)) tvDetailUserEmail.setText(userEmail);
        if (!TextUtils.isEmpty(userPhone)) tvDetailUserPhone.setText("Phone: " + userPhone);
        imgDetailUserAvatar.setImageResource(userAvatar);

        // Prefer loading by USER_ID for accuracy
        if (!TextUtils.isEmpty(userId)) {
            FirebaseDatabaseHelper.getInstance().getUserById(userId, new FirebaseDatabaseHelper.UserCallback() {
                @Override public void onUserLoaded(User user) {
                    runOnUiThread(() -> {
                        currentUser = user;
                        // Overwrite with authoritative data
                        tvDetailUserName.setText(user.getName());
                        tvDetailUserEmail.setText(user.getEmail());
                        tvDetailUserPhone.setText("Phone: " + user.getPhone());
                        displayAvatar(user);
                        // Load stats from stats/{userId}
                        loadUserStats(user.getId());
                    });
                }
                @Override public void onError(String error) {
                    // Fallback to name-based loading
                    loadUserDataFromFirebase(userName);
                }
            });
        } else {
            // Fallback to name-based
            loadUserDataFromFirebase(userName);
        }

        // Buttons
        btnDeleteUser.setOnClickListener(v -> confirmDelete());

        // Back handled by toolbar navigation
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
        imgDetailUserAvatar = findViewById(R.id.imgDetailUserAvatar);
        tvDetailUserName = findViewById(R.id.tvDetailUserName);
        tvDetailUserEmail = findViewById(R.id.tvDetailUserEmail);
        tvDetailUserPhone = findViewById(R.id.tvDetailUserPhone);

        // Average progress bar (new)
        progressAverage = findViewById(R.id.progressAverage);

        // Stats views
        tvTotalQuizzes = findViewById(R.id.tvTotalQuizzes);
        tvAverageScore = findViewById(R.id.tvAverageScore);

        // Actions
        btnDeleteUser = findViewById(R.id.btnDeleteUser);

        // toolbar is part of layout; back via toolbar
    }

    private void loadUserStats(String userId) {
        if (TextUtils.isEmpty(userId)) return;
        FirebaseDatabaseHelper.getInstance().getUserStats(userId, new FirebaseDatabaseHelper.SimpleUserStatsCallback() {
            @Override public void onLoaded(FirebaseDatabaseHelper.SimpleUserStats stats) {
                runOnUiThread(() -> {
                    tvTotalQuizzes.setText(String.valueOf(stats.totalQuizzes));
                    // We don't track average in user app schema; show total points in Average field as a placeholder
                    tvAverageScore.setText(String.valueOf(stats.bestScore));
                    // Badges removed
                });
            }
            @Override public void onError(String error) {
                runOnUiThread(() -> {
                    tvTotalQuizzes.setText("0");
                    tvAverageScore.setText("-");
                });
            }
        });
    }

    private void displayAvatar(User user) {
        // 1) Base64 image from user app
        if (!TextUtils.isEmpty(user.getPhotoBase64())) {
            try {
                byte[] bytes = Base64.decode(user.getPhotoBase64(), Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) {
                    imgDetailUserAvatar.setImageBitmap(bmp);
                    return;
                }
            } catch (Exception ignored) { }
        }
        // 2) Explicit photoUri
        if (!TextUtils.isEmpty(user.getPhotoUri())) {
            Glide.with(this)
                    .load(user.getPhotoUri())
                    .placeholder(R.drawable.default_avatar)
                    .error(R.drawable.default_avatar)
                    .into(imgDetailUserAvatar);
            return;
        }
        // 3) Optional remote imageUrl
        if (!TextUtils.isEmpty(user.getImageUrl())) {
            Glide.with(this)
                    .load(user.getImageUrl())
                    .placeholder(R.drawable.default_avatar)
                    .error(R.drawable.default_avatar)
                    .into(imgDetailUserAvatar);
            return;
        }
        // 4) Fallback to resource
        imgDetailUserAvatar.setImageResource(user.getAvatarResId() != 0 ? user.getAvatarResId() : R.drawable.default_avatar);
    }

    private void loadUserDataFromFirebase(String userName) {
        FirebaseDatabaseHelper.getInstance().getAllUsers(new FirebaseDatabaseHelper.UsersCallback() {
            @Override
            public void onUsersLoaded(List<User> users) {
                runOnUiThread(() -> {
                    User targetUser = null;
                    for (User user : users) {
                        if (user.getName().equals(userName)) {
                            targetUser = user;
                            break;
                        }
                    }
                    
                    if (targetUser != null) {
                        currentUser = targetUser;
                        displayUserData(targetUser);
                    } else {
                        // No user found: leave defaults
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    // Leave defaults on error
                });
            }
        });
    }

    private void displayUserData(User user) {
        // Deprecated: quiz attempted section removed
        // Display performance statistics based on available data (kept helper)
        displayPerformanceStats(user);
    }
    
    // Badges UI and loading removed
    
    private void displayPerformanceStats(User user) {
        if (user.getQuizzes() != null && !user.getQuizzes().isEmpty()) {
            int totalQuizzes = user.getQuizzes().size();
            int totalScore = 0;
            int totalMaxScore = 0;

            // compute best category by average percent
            java.util.Map<String, int[]> byCat = new java.util.HashMap<>(); // name -> [scoreSum, maxSum]

            for (Quiz quiz : user.getQuizzes()) {
                totalScore += quiz.getScore();
                totalMaxScore += quiz.getMaxScore();

                String cat = quiz.getCategory() != null ? quiz.getCategory() : "General";
                int[] agg = byCat.get(cat);
                if (agg == null) {
                    agg = new int[]{0, 0};
                    byCat.put(cat, agg);
                }
                agg[0] += quiz.getScore();
                agg[1] += quiz.getMaxScore();
                byCat.put(cat, agg);
            }

            double avg = totalMaxScore > 0 ? (totalScore * 100.0) / totalMaxScore : 0.0;
            tvTotalQuizzes.setText(String.valueOf(totalQuizzes));
            tvAverageScore.setText(String.format("%.1f%%", avg));
            if (progressAverage != null) {
                progressAverage.setMax(100);
                progressAverage.setProgress((int) Math.round(avg));
            }

            // Best category functionality removed
        } else {
            tvTotalQuizzes.setText("0");
            tvAverageScore.setText("0%");
            if (progressAverage != null) {
                progressAverage.setProgress(0);
            }
        }
    }

    // Removed: default quiz data handling

    // Removed: edit user functionality per request

    private void confirmDelete() {
        if (currentUser == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Delete User")
                .setMessage("Are you sure you want to delete " + currentUser.getName() + "?")
                .setPositiveButton("Delete", (d, which) -> {
                    FirebaseDatabaseHelper.getInstance().deleteUser(currentUser.getId(), new FirebaseDatabaseHelper.DatabaseCallback() {
                        @Override public void onSuccess(String message) { runOnUiThread(() -> { finish(); }); }
                        @Override public void onError(String error) { /* show toast optionally */ }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // dp() helper removed with badges UI
}
