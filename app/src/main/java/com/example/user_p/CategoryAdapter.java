package com.example.user_p;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.List;

public class CategoryAdapter extends ArrayAdapter<Category> {

    private Context context;
    private List<Category> categories;

    public CategoryAdapter(Context context, List<Category> categories) {
        super(context, 0, categories);
        this.context = context;
        this.categories = categories;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_category, parent, false);
        }

        Category category = getItem(position);

        ImageView ivFolder = convertView.findViewById(R.id.ivFolder);
        TextView tvCategoryName = convertView.findViewById(R.id.tvCategoryName);
        TextView tvQuestionCount = convertView.findViewById(R.id.tvQuestionCount);

        if (category != null) {
            tvCategoryName.setText(category.getName());
            tvQuestionCount.setText(category.getQuestionCount() + " questions");
            
            // Set folder icon (using a simple drawable)
            ivFolder.setImageResource(R.drawable.ic_category);
        }

        return convertView;
    }
}
