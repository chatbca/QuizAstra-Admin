package com.example.user_p;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class QuestionManagementActivity extends AppCompatActivity {
    private ConnectivityBanner connectivityBanner;

    private MaterialToolbar toolbar;
    private RecyclerView recyclerView;
    private FloatingActionButton fabAdd;
    private QuestionListAdapter adapter;
    private final List<Question> questions = new ArrayList<>();
    private @Nullable String selectedCategory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_question_management);

        toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(false);
                getSupportActionBar().setTitle("");
            }
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back_24);
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        recyclerView = findViewById(R.id.recyclerViewQuestions);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new QuestionListAdapter(questions, item -> openEditor(item));
        recyclerView.setAdapter(adapter);

        fabAdd = findViewById(R.id.fabAddQuestion);
        fabAdd.setOnClickListener(v -> openEditor(null));

        // Category filter from intent
        selectedCategory = getIntent().getStringExtra("CATEGORY_NAME");
        if (toolbar != null) {
            toolbar.setTitle(selectedCategory != null && !selectedCategory.isEmpty() ? "Questions: " + selectedCategory : "Questions");
        }

        // Load questions from Firebase
        loadQuestionsFromFirebase();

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

    private void loadQuestionsFromFirebase() {
        if (selectedCategory != null && !selectedCategory.isEmpty()) {
            // Load questions by category
            FirebaseDatabaseHelper.getInstance().getQuestionsByCategory(selectedCategory, new FirebaseDatabaseHelper.QuestionsCallback() {
                @Override
                public void onQuestionsLoaded(List<Question> loadedQuestions) {
                    runOnUiThread(() -> {
                        questions.clear();
                        questions.addAll(loadedQuestions);
                        adapter.notifyDataSetChanged();
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        Toast.makeText(QuestionManagementActivity.this, "Error loading questions: " + error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } else {
            // Load all questions
            FirebaseDatabaseHelper.getInstance().getAllQuestions(new FirebaseDatabaseHelper.QuestionsCallback() {
                @Override
                public void onQuestionsLoaded(List<Question> loadedQuestions) {
                    runOnUiThread(() -> {
                        questions.clear();
                        questions.addAll(loadedQuestions);
                        adapter.notifyDataSetChanged();
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        Toast.makeText(QuestionManagementActivity.this, "Error loading questions: " + error, Toast.LENGTH_SHORT).show();
                    });
                }
            });
        }
    }

    private void openEditor(@Nullable Question q) {
        Intent intent = new Intent(this, QuestionEditorActivity.class);
        if (q != null) {
            intent.putExtra("QUESTION_ID", q.getId());
            intent.putExtra("QUESTION_TEXT", q.getQuestionText());
            intent.putExtra("OPTION_A", q.getOptionA());
            intent.putExtra("OPTION_B", q.getOptionB());
            intent.putExtra("OPTION_C", q.getOptionC());
            intent.putExtra("OPTION_D", q.getOptionD());
            intent.putExtra("CORRECT", q.getCorrectAnswer());
            intent.putExtra("CATEGORY", q.getCategory());
        } else if (selectedCategory != null) {
            intent.putExtra("CATEGORY", selectedCategory);
        }
        startActivity(intent);
    }

    // Adapter and ViewHolder for questions list
    private static class QuestionListAdapter extends RecyclerView.Adapter<QuestionViewHolder> {
        interface OnItemClick { void onClick(Question q); }
        private final List<Question> data;
        private final OnItemClick onItemClick;
        QuestionListAdapter(List<Question> data, OnItemClick onItemClick) {
            this.data = data; this.onItemClick = onItemClick;
        }
        @Override public QuestionViewHolder onCreateViewHolder(android.view.ViewGroup parent, int viewType) {
            android.view.View v = android.view.LayoutInflater.from(parent.getContext()).inflate(R.layout.item_question, parent, false);
            return new QuestionViewHolder(v);
        }
        @Override public void onBindViewHolder(QuestionViewHolder holder, int position) {
            Question q = data.get(position);
            holder.bind(q, onItemClick);
        }
        @Override public int getItemCount() { return data.size(); }
    }

    private static class QuestionViewHolder extends RecyclerView.ViewHolder {
        private final android.widget.TextView tvTitle;
        private final android.widget.TextView tvSubtitle;
        QuestionViewHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
        }
        void bind(Question q, QuestionListAdapter.OnItemClick onItemClick) {
            tvTitle.setText(q.getQuestionText());
            tvSubtitle.setText("Category: " + q.getCategory());
            itemView.setOnClickListener(v -> onItemClick.onClick(q));
        }
    }
}
