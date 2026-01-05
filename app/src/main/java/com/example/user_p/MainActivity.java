package com.example.user_p;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import androidx.core.content.ContextCompat;
import android.view.Menu;
import android.view.MenuItem;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerViewUsers;
    private MaterialToolbar toolbar;
    private UserAdapter userAdapter;
    private List<User> userList;
    private List<User> filteredUserList;
    private ConnectivityBanner connectivityBanner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Setup toolbar with back navigation
        toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(false);
                getSupportActionBar().setTitle("");
            }
            // Ensure back icon is visible regardless of theme
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back_24);
            toolbar.setTitle("Users");
            int onBg = ContextCompat.getColor(this, R.color.on_background);
            try {
                toolbar.setNavigationIconTint(onBg);
            } catch (NoSuchMethodError ignored) { }
            toolbar.setTitleTextColor(onBg);
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        recyclerViewUsers = findViewById(R.id.recyclerViewUsers);
        recyclerViewUsers.setLayoutManager(new LinearLayoutManager(this));

        userList = new ArrayList<>();
        filteredUserList = new ArrayList<>();
        userAdapter = new UserAdapter(this, filteredUserList);
        recyclerViewUsers.setAdapter(userAdapter);

        // Connectivity banner
        connectivityBanner = new ConnectivityBanner(this);

        loadUsersFromFirebase();
    }

    private void loadUsersFromFirebase() {
        FirebaseDatabaseHelper.getInstance().getAllUsers(new FirebaseDatabaseHelper.UsersCallback() {
            @Override
            public void onUsersLoaded(List<User> users) {
                runOnUiThread(() -> {
                    userList.clear();
                    filteredUserList.clear();
                    userList.addAll(users);
                    filteredUserList.addAll(users);
                    userAdapter.notifyDataSetChanged();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Error loading users: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (connectivityBanner != null) connectivityBanner.attach();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        
        // Set up the search view
        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint("Search users...");
        
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterUsers(newText);
                return true;
            }
        });
        
        return true;
    }
    
    private void filterUsers(String query) {
        filteredUserList.clear();
        if (query.isEmpty()) {
            filteredUserList.addAll(userList);
        } else {
            String searchText = query.toLowerCase().trim();
            for (User user : userList) {
                if (user.getName().toLowerCase().contains(searchText) ||
                    user.getEmail().toLowerCase().contains(searchText)) {
                    filteredUserList.add(user);
                }
            }
        }
        userAdapter.notifyDataSetChanged();
    }

    @Override
    protected void onStop() {
        if (connectivityBanner != null) connectivityBanner.detach();
        super.onStop();
    }
}

