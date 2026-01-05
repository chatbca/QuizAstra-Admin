package com.example.user_p;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import android.widget.TextView;
import android.text.TextUtils;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import com.example.user_p.FirebaseDatabaseHelper;
import com.bumptech.glide.Glide;
import com.example.user_p.ConnectivityBanner;

public class LeaderboardActivity extends AppCompatActivity {
    private ConnectivityBanner connectivityBanner;

    private android.widget.ImageButton btnBack;
    private ListView listViewLeaderboard;
    private List<User> leaderboardUsers;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);

        // Enable back button in action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Leaderboard");
        }

        // Initialize views
        initViews();
        // Connectivity banner
        connectivityBanner = new ConnectivityBanner(this);

        // Set up data
        setupData();

        // Set up click listeners
        setupClickListeners();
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
btnBack = findViewById(R.id.btnBack);
        listViewLeaderboard = findViewById(R.id.listViewLeaderboard);
    }

    

    private void setupData() {
        leaderboardUsers = new ArrayList<>();
        loadLeaderboardData();
    }
    
    private void loadLeaderboardData() {
        FirebaseDatabaseHelper.getInstance().getAllUsers(new FirebaseDatabaseHelper.UsersCallback() {
            @Override
            public void onUsersLoaded(List<User> users) {
                // After users are loaded, fetch all stats in a single call for performance
                FirebaseDatabaseHelper.getInstance().getAllUserStats(new FirebaseDatabaseHelper.AllStatsCallback() {
                    @Override
                    public void onLoaded(Map<String, FirebaseDatabaseHelper.SimpleUserStats> statsByUserId) {
                        runOnUiThread(() -> {
                            leaderboardUsers.clear();
                            leaderboardUsers.addAll(users);
                            
                            // Sort primarily by points from stats (desc), then by total quizzes
                            Collections.sort(leaderboardUsers, (u1, u2) -> {
                                FirebaseDatabaseHelper.SimpleUserStats s1 = statsByUserId != null ? statsByUserId.get(u1.getId()) : null;
                                FirebaseDatabaseHelper.SimpleUserStats s2 = statsByUserId != null ? statsByUserId.get(u2.getId()) : null;
                                int p1 = s1 != null ? s1.bestScore : 0;
                                int p2 = s2 != null ? s2.bestScore : 0;
                                if (p2 != p1) return Integer.compare(p2, p1);
                                int q1 = s1 != null ? s1.totalQuizzes : (u1.getQuizzes() != null ? u1.getQuizzes().size() : 0);
                                int q2 = s2 != null ? s2.totalQuizzes : (u2.getQuizzes() != null ? u2.getQuizzes().size() : 0);
                                return Integer.compare(q2, q1);
                            });

                            // Use custom adapter with avatars
                            LeaderboardAdapter adapter = new LeaderboardAdapter(LeaderboardActivity.this, leaderboardUsers, statsByUserId);
                            listViewLeaderboard.setAdapter(adapter);

                            // Update podium UI based on sorted users
                            updatePodiumUIWithStats(statsByUserId);
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> Toast.makeText(LeaderboardActivity.this, "Error loading stats: " + error, Toast.LENGTH_SHORT).show());
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(LeaderboardActivity.this, "Error loading leaderboard: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    
    private void showTop3Users() {
        if (leaderboardUsers.size() >= 3) {
            StringBuilder top3Text = new StringBuilder(" TOP 3 USERS \n\n");
            for (int i = 0; i < 3; i++) {
                User user = leaderboardUsers.get(i);
                String medal = "";
                switch (i) {
                    case 0: medal = ""; break;
                    case 1: medal = ""; break;
                    case 2: medal = ""; break;
                }
                
                if (user.getQuizzes() != null && !user.getQuizzes().isEmpty()) {
                    double avgScore = calculateAverageScore(user);
                    top3Text.append(medal).append(" ").append(user.getName())
                            .append(" - ").append(String.format("%.1f", avgScore)).append("% avg\n");
                } else {
                    top3Text.append(medal).append(" ").append(user.getName())
                            .append(" - No quizzes taken\n");
                }
            }
            
            // You can add a TextView to display this top 3 section
            System.out.println(top3Text.toString());
            
            // Update the podium UI elements
            updatePodiumUI();
        }
    }
    
    private void updatePodiumUIWithStats(java.util.Map<String, FirebaseDatabaseHelper.SimpleUserStats> statsByUserId) {
        // Reuse existing UI references inside updatePodiumUI(), but set scores from stats map
        updatePodiumUI();
        TextView tvFirstScore = findViewById(R.id.tvFirstScore);
        TextView tvSecondScore = findViewById(R.id.tvSecondScore);
        TextView tvThirdScore = findViewById(R.id.tvThirdScore);
        if (leaderboardUsers.size() >= 1) {
            FirebaseDatabaseHelper.SimpleUserStats s = statsByUserId != null ? statsByUserId.get(leaderboardUsers.get(0).getId()) : null;
            if (s != null && tvFirstScore != null) tvFirstScore.setText("Score: " + s.bestScore);
        }
        if (leaderboardUsers.size() >= 2) {
            FirebaseDatabaseHelper.SimpleUserStats s = statsByUserId != null ? statsByUserId.get(leaderboardUsers.get(1).getId()) : null;
            if (s != null && tvSecondScore != null) tvSecondScore.setText("Score: " + s.bestScore);
        }
        if (leaderboardUsers.size() >= 3) {
            FirebaseDatabaseHelper.SimpleUserStats s = statsByUserId != null ? statsByUserId.get(leaderboardUsers.get(2).getId()) : null;
            if (s != null && tvThirdScore != null) tvThirdScore.setText("Score: " + s.bestScore);
        }
    }

    private void loadAvatar(android.widget.ImageView view, User user) {
        // Base64 first
        String b64 = user.getPhotoBase64();
        if (!android.text.TextUtils.isEmpty(b64)) {
            try {
                byte[] bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) { view.setImageBitmap(bmp); return; }
            } catch (Exception ignored) {}
        }
        // Uri
        if (!android.text.TextUtils.isEmpty(user.getPhotoUri())) {
            com.bumptech.glide.Glide.with(this)
                    .load(user.getPhotoUri())
                    .placeholder(R.drawable.default_avatar)
                    .error(R.drawable.default_avatar)
                    .into(view);
            return;
        }
        // Image URL
        if (!android.text.TextUtils.isEmpty(user.getImageUrl())) {
            com.bumptech.glide.Glide.with(this)
                    .load(user.getImageUrl())
                    .placeholder(R.drawable.default_avatar)
                    .error(R.drawable.default_avatar)
                    .into(view);
            return;
        }
        // Fallback resource
        int res = user.getAvatarResId() != 0 ? user.getAvatarResId() : R.drawable.default_avatar;
        view.setImageResource(res);
    }
    
    private void updatePodiumUI() {
        // Find the podium views in the layout
        TextView tvFirstPlace = findViewById(R.id.tvFirstPlace);
        TextView tvSecondPlace = findViewById(R.id.tvSecondPlace);
        TextView tvThirdPlace = findViewById(R.id.tvThirdPlace);
        
        TextView tvFirstScore = findViewById(R.id.tvFirstScore);
        TextView tvSecondScore = findViewById(R.id.tvSecondScore);
        TextView tvThirdScore = findViewById(R.id.tvThirdScore);
        android.widget.ImageView imgFirst = findViewById(R.id.imgFirst);
        android.widget.ImageView imgSecond = findViewById(R.id.imgSecond);
        android.widget.ImageView imgThird = findViewById(R.id.imgThird);
        
        // Update 1st Place
        if (tvFirstPlace != null && leaderboardUsers.size() >= 1) {
            User firstUser = leaderboardUsers.get(0);
            tvFirstPlace.setText(firstUser.getName());
            if (imgFirst != null) loadAvatar(imgFirst, firstUser);
            if (tvFirstScore != null) {
                if (firstUser.getQuizzes() != null && !firstUser.getQuizzes().isEmpty()) {
                    double avgScore = calculateAverageScore(firstUser);
                    tvFirstScore.setText(String.format("Score: %.1f%%", avgScore));
                } else {
                    tvFirstScore.setText("No quizzes taken");
                }
            }
        }
        
        // Update 2nd Place
        if (tvSecondPlace != null && leaderboardUsers.size() >= 2) {
            User secondUser = leaderboardUsers.get(1);
            tvSecondPlace.setText(secondUser.getName());
            if (imgSecond != null) loadAvatar(imgSecond, secondUser);
            if (tvSecondScore != null) {
                if (secondUser.getQuizzes() != null && !secondUser.getQuizzes().isEmpty()) {
                    double avgScore = calculateAverageScore(secondUser);
                    tvSecondScore.setText(String.format("Score: %.1f%%", avgScore));
                } else {
                    tvSecondScore.setText("No quizzes taken");
                }
            }
        }
        
        // Update 3rd Place
        if (tvThirdPlace != null && leaderboardUsers.size() >= 3) {
            User thirdUser = leaderboardUsers.get(2);
            tvThirdPlace.setText(thirdUser.getName());
            if (imgThird != null) loadAvatar(imgThird, thirdUser);
            if (tvThirdScore != null) {
                if (thirdUser.getQuizzes() != null && !thirdUser.getQuizzes().isEmpty()) {
                    double avgScore = calculateAverageScore(thirdUser);
                    tvThirdScore.setText(String.format("Score: %.1f%%", avgScore));
                } else {
                    tvThirdScore.setText("No quizzes taken");
                }
            }
        }
        
        // Also log to console for debugging
        if (leaderboardUsers.size() >= 3) {
            System.out.println(" TOP 3 USERS (Podium Updated) ");
            for (int i = 0; i < 3; i++) {
                User user = leaderboardUsers.get(i);
                String medal = "";
                switch (i) {
                    case 0: medal = ""; break;
                    case 1: medal = ""; break;
                    case 2: medal = ""; break;
                }
                
                if (user.getQuizzes() != null && !user.getQuizzes().isEmpty()) {
                    double avgScore = calculateAverageScore(user);
                    System.out.println(medal + " " + user.getName() + " - " + String.format("%.1f", avgScore) + "% avg");
                } else {
                    System.out.println(medal + " " + user.getName() + " - No quizzes taken");
                }
            }
        }
    }
    
    private double calculateAverageScore(User user) {
        if (user.getQuizzes() == null || user.getQuizzes().isEmpty()) {
            return 0.0;
        }
        
        int totalScore = 0;
        int totalMaxScore = 0;
        
        for (Quiz quiz : user.getQuizzes()) {
            totalScore += quiz.getScore();
            totalMaxScore += quiz.getMaxScore();
        }
        
        if (totalMaxScore > 0) {
            return (double) totalScore / totalMaxScore * 100;
        }
        return 0.0;
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goBackToDashboard();
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            goBackToDashboard();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void goBackToDashboard() {
        Intent intent = new Intent(LeaderboardActivity.this, AdminDashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        finish();
    }

}
