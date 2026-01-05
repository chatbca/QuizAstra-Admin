package com.example.user_p;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

public class CategoryManagementActivity extends AppCompatActivity implements AddCategoryBottomSheet.OnCategoryAddedListener {

    private ConnectivityBanner connectivityBanner;

    private FloatingActionButton btnAddCategory;
    private MaterialToolbar toolbar;
    private ListView listViewCategories;
    private List<Category> categories;
    private CategoryAdapter categoryAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_management);

        initToolbar();

        initViews();
        setupData();
        setupClickListeners();

        // Connectivity banner
        connectivityBanner = new ConnectivityBanner(this);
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

    private void initToolbar() {
        toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(false);
                getSupportActionBar().setTitle("");
            }
            // Ensure back icon is visible regardless of theme
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back_24);
            toolbar.setTitle("Categories");
            toolbar.setNavigationOnClickListener(v -> goBackToDashboard());
        }
    }

    private void initViews() {
        btnAddCategory = findViewById(R.id.btnAddCategory);
        listViewCategories = findViewById(R.id.listViewCategories);

        if (btnAddCategory == null || listViewCategories == null) {
            throw new RuntimeException("Missing required views in layout!");
        }
    }

    private void setupData() {
        categories = new ArrayList<>();
        categoryAdapter = new CategoryAdapter(this, categories);
        listViewCategories.setAdapter(categoryAdapter);
        
        loadCategoriesFromFirebase();
    }

    private void setupClickListeners() {
        btnAddCategory.setOnClickListener(v -> addCategory());
        listViewCategories.setOnItemClickListener((parent, view, position, id) -> {
            Category selected = categories.get(position);
            Intent intent = new Intent(CategoryManagementActivity.this, QuestionManagementActivity.class);
            intent.putExtra("CATEGORY_NAME", selected.getName());
            startActivity(intent);
        });
        
        // Long press: delete category with warning
        listViewCategories.setOnItemLongClickListener((parent, view, position, id) -> {
            Category selected = categories.get(position);
            showDeleteCategoryDialog(selected);
            return true;
        });
    }
    
    private void refreshCategories() {
        loadCategoriesFromFirebase();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        // Toolbar navigation is handled via setNavigationOnClickListener
        return super.onOptionsItemSelected(item);
    }

    private void goBackToDashboard() {
        Intent intent = new Intent(CategoryManagementActivity.this, AdminDashboardActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
        finish();
    }

    private void addCategory() {
        AddCategoryBottomSheet sheet = new AddCategoryBottomSheet();
        sheet.show(getSupportFragmentManager(), "add_category");
    }

    private void showDeleteCategoryDialog(@NonNull Category category) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Delete Category")
                .setMessage("This will permanently delete the category '" + category.getName() + "' and all questions under it. This action cannot be undone. Proceed?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    FirebaseDatabaseHelper.getInstance().deleteCategoryAndQuestions(
                            category.getId(),
                            category.getName(),
                            new FirebaseDatabaseHelper.DatabaseCallback() {
                                @Override
                                public void onSuccess(String message) {
                                    runOnUiThread(() -> {
                                        Toast.makeText(CategoryManagementActivity.this, message, Toast.LENGTH_SHORT).show();
                                        loadCategoriesFromFirebase();
                                    });
                                }

                                @Override
                                public void onError(String error) {
                                    runOnUiThread(() -> Toast.makeText(CategoryManagementActivity.this, "Delete failed: " + error, Toast.LENGTH_LONG).show());
                                }
                            }
                    );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddCategoryDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("Add New Category");

        final EditText inputName = new EditText(this);
        inputName.setHint("Category Name");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding, padding, padding);
        layout.addView(inputName);
        builder.setView(layout);

        builder.setPositiveButton("Add", (dialog, which) -> {
            String name = inputName.getText().toString().trim();

            if (name.isEmpty()) {
                Toast.makeText(CategoryManagementActivity.this, "Please enter category name", Toast.LENGTH_SHORT).show();
                return;
            }

            Category newCategory = new Category(
                    String.valueOf(categories.size() + 1),
                    name,
                    0
            );

            categories.add(newCategory);
            categoryAdapter.notifyDataSetChanged();

            Toast.makeText(CategoryManagementActivity.this, "Category added successfully!", Toast.LENGTH_SHORT).show();
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void loadCategoriesFromFirebase() {
        FirebaseDatabaseHelper.getInstance().getAllCategories(new FirebaseDatabaseHelper.CategoriesCallback() {
            @Override
            public void onCategoriesLoaded(List<Category> loadedCategories) {
                runOnUiThread(() -> {
                    categories.clear();
                    categories.addAll(loadedCategories);
                    categoryAdapter.notifyDataSetChanged();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(CategoryManagementActivity.this, "Error loading categories: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override
    public void onCategoryAdded(@NonNull String name) {
        Category newCategory = new Category(null, name, "Category description", "#FF5722");
        
        FirebaseDatabaseHelper.getInstance().addCategory(newCategory, new FirebaseDatabaseHelper.DatabaseCallback() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    Toast.makeText(CategoryManagementActivity.this, message, Toast.LENGTH_SHORT).show();
                    loadCategoriesFromFirebase(); // Reload to get updated list
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(CategoryManagementActivity.this, "Error adding category: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Refresh categories when returning to this activity
        refreshCategories();
    }
}
