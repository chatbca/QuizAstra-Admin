package com.example.user_p;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.TextUtils;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import com.bumptech.glide.Glide;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    private Context context;
    private List<User> userList;

    public UserAdapter(Context context, List<User> userList) {
        this.context = context;
        this.userList = userList;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.user_item, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = userList.get(position);
        holder.name.setText(user.getName());
        holder.email.setText(user.getEmail());
        loadAvatar(holder.avatar, user);

        // Set extra info
        if (user.getQuizzes() != null && !user.getQuizzes().isEmpty()) {
            holder.extraInfo.setText(user.getQuizzes().size() + " quizzes taken");
        } else {
            holder.extraInfo.setText("");
        }

        // View Details button
        holder.btnViewDetails.setOnClickListener(v -> {
            Intent intent = new Intent(context, UserDetailsActivity.class);
            intent.putExtra("USER_ID", user.getId());
            intent.putExtra("USER_NAME", user.getName());
            intent.putExtra("USER_EMAIL", user.getEmail());
            intent.putExtra("USER_PHONE", user.getPhone());
            intent.putExtra("USER_AVATAR", user.getAvatarResId());
            context.startActivity(intent);
        });

        // Delete button removed as per request
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    // Delete functionality removed as per request

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView name, email, extraInfo;
        ImageView avatar;
        Button btnViewDetails;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.userName);
            email = itemView.findViewById(R.id.userEmail);
            extraInfo = itemView.findViewById(R.id.userExtraInfo);
            avatar = itemView.findViewById(R.id.userAvatar);
            btnViewDetails = itemView.findViewById(R.id.btnViewDetails);
        }
    }

    private void loadAvatar(ImageView view, User user) {
        // Base64 first
        String b64 = user.getPhotoBase64();
        if (!TextUtils.isEmpty(b64)) {
            try {
                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) {
                    view.setImageBitmap(bmp);
                    return;
                }
            } catch (Exception ignored) {}
        }
        // Uri
        if (!TextUtils.isEmpty(user.getPhotoUri())) {
            Glide.with(context)
                    .load(user.getPhotoUri())
                    .placeholder(R.drawable.default_avatar)
                    .error(R.drawable.default_avatar)
                    .into(view);
            return;
        }
        // Image URL
        if (!TextUtils.isEmpty(user.getImageUrl())) {
            Glide.with(context)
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
}
