package com.example.user_p;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class QuestionEditorActivity extends AppCompatActivity {

    private ConnectivityBanner connectivityBanner;

    private MaterialToolbar toolbar;
    private TextInputEditText etQuestionText, etOptionA, etOptionB, etOptionC, etOptionD;
    private RadioButton rbA, rbB, rbC, rbD;
    private Spinner spinnerCategory;
    private MaterialButton btnSave, btnDelete;
    private List<Category> categories = new ArrayList<>();
    private String selectedCategory;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_question_editor);

        toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(false);
                getSupportActionBar().setTitle("");
            }
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back_24);
            toolbar.setTitle("Edit Question");
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        etQuestionText = findViewById(R.id.etQuestionText);
        etOptionA = findViewById(R.id.etOptionA);
        etOptionB = findViewById(R.id.etOptionB);
        etOptionC = findViewById(R.id.etOptionC);
        etOptionD = findViewById(R.id.etOptionD);

        rbA = findViewById(R.id.rbA);
        rbB = findViewById(R.id.rbB);
        rbC = findViewById(R.id.rbC);
        rbD = findViewById(R.id.rbD);

        spinnerCategory = findViewById(R.id.spinnerCategory);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);

        // Load categories from Firebase
        loadCategoriesFromFirebase();

        // Prefill from intent if provided
        String questionId = getIntent().getStringExtra("QUESTION_ID");
        String questionText = getIntent().getStringExtra("QUESTION_TEXT");
        String optionA = getIntent().getStringExtra("OPTION_A");
        String optionB = getIntent().getStringExtra("OPTION_B");
        String optionC = getIntent().getStringExtra("OPTION_C");
        String optionD = getIntent().getStringExtra("OPTION_D");
        String correct = getIntent().getStringExtra("CORRECT");
        String category = getIntent().getStringExtra("CATEGORY");

        if (!TextUtils.isEmpty(questionText)) etQuestionText.setText(questionText);
        if (!TextUtils.isEmpty(optionA)) etOptionA.setText(optionA);
        if (!TextUtils.isEmpty(optionB)) etOptionB.setText(optionB);
        if (!TextUtils.isEmpty(optionC)) etOptionC.setText(optionC);
        if (!TextUtils.isEmpty(optionD)) etOptionD.setText(optionD);

        if (!TextUtils.isEmpty(correct)) {
            switch (correct) {
                case "A": rbA.setChecked(true); break;
                case "B": rbB.setChecked(true); break;
                case "C": rbC.setChecked(true); break;
                case "D": rbD.setChecked(true); break;
            }
        }
        if (!TextUtils.isEmpty(category)) {
            // Category will be set after loading from Firebase
            selectedCategory = category;
        }

        // Change title if adding
        if (TextUtils.isEmpty(questionId)) {
            toolbar.setTitle("Add Question");
        }

        btnSave.setOnClickListener(v -> saveQuestion());
        btnDelete.setOnClickListener(v -> deleteQuestion(questionId));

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

    private void saveQuestion() {
        String qText = textOf(etQuestionText);
        String a = textOf(etOptionA);
        String b = textOf(etOptionB);
        String c = textOf(etOptionC);
        String d = textOf(etOptionD);
        String correct = rbA.isChecked() ? "A" : rbB.isChecked() ? "B" : rbC.isChecked() ? "C" : rbD.isChecked() ? "D" : "";
        String category = (String) spinnerCategory.getSelectedItem();

        if (qText.isEmpty() || a.isEmpty() || b.isEmpty() || c.isEmpty() || d.isEmpty() || correct.isEmpty() || TextUtils.isEmpty(category)) {
            Toast.makeText(this, "Please complete all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String questionId = getIntent().getStringExtra("QUESTION_ID");
        Question question = new Question(questionId, qText, a, b, c, d, correct, category, "Easy");

        if (TextUtils.isEmpty(questionId)) {
            // Adding new question
            FirebaseDatabaseHelper.getInstance().addQuestion(question, new FirebaseDatabaseHelper.DatabaseCallback() {
                @Override
                public void onSuccess(String message) {
                    runOnUiThread(() -> {
                        Toast.makeText(QuestionEditorActivity.this, message, Toast.LENGTH_SHORT).show();
                        finish();
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        Toast.makeText(QuestionEditorActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } else {
            // Updating existing question
            FirebaseDatabaseHelper.getInstance().updateQuestion(question, new FirebaseDatabaseHelper.DatabaseCallback() {
                @Override
                public void onSuccess(String message) {
                    runOnUiThread(() -> {
                        Toast.makeText(QuestionEditorActivity.this, message, Toast.LENGTH_SHORT).show();
                        finish();
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        Toast.makeText(QuestionEditorActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        }
    }

    private void deleteQuestion(@Nullable String id) {
        if (id == null) {
            Toast.makeText(this, "Nothing to delete", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseDatabaseHelper.getInstance().deleteQuestion(id, new FirebaseDatabaseHelper.DatabaseCallback() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    Toast.makeText(QuestionEditorActivity.this, message, Toast.LENGTH_SHORT).show();
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(QuestionEditorActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void loadCategoriesFromFirebase() {
        FirebaseDatabaseHelper.getInstance().getAllCategories(new FirebaseDatabaseHelper.CategoriesCallback() {
            @Override
            public void onCategoriesLoaded(List<Category> loadedCategories) {
                runOnUiThread(() -> {
                    categories.clear();
                    categories.addAll(loadedCategories);
                    
                    // Create adapter with category names
                    List<String> categoryNames = new ArrayList<>();
                    for (Category category : categories) {
                        categoryNames.add(category.getName());
                    }
                    
                    ArrayAdapter<String> adapter = new ArrayAdapter<>(QuestionEditorActivity.this, 
                            android.R.layout.simple_spinner_dropdown_item, categoryNames);
                    spinnerCategory.setAdapter(adapter);
                    
                    // Set selected category if provided
                    if (selectedCategory != null) {
                        for (int i = 0; i < categoryNames.size(); i++) {
                            if (categoryNames.get(i).equalsIgnoreCase(selectedCategory)) {
                                spinnerCategory.setSelection(i);
                                break;
                            }
                        }
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(QuestionEditorActivity.this, "Error loading categories: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private String textOf(TextInputEditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }
}
