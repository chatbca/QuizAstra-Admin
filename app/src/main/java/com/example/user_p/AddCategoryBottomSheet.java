package com.example.user_p;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class AddCategoryBottomSheet extends BottomSheetDialogFragment {

    public interface OnCategoryAddedListener {
        void onCategoryAdded(@NonNull String name);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_add_category, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TextInputEditText etName = view.findViewById(R.id.etCategoryName);
        MaterialButton btnSave = view.findViewById(R.id.btnSave);

        btnSave.setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            if (TextUtils.isEmpty(name)) {
                Toast.makeText(requireContext(), "Please enter category name", Toast.LENGTH_SHORT).show();
                return;
            }
            if (getParentFragment() instanceof OnCategoryAddedListener) {
                ((OnCategoryAddedListener) getParentFragment()).onCategoryAdded(name);
            } else if (getActivity() instanceof OnCategoryAddedListener) {
                ((OnCategoryAddedListener) getActivity()).onCategoryAdded(name);
            }
            dismiss();
        });
    }
}
