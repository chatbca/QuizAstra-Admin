package com.example.user_p;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Map;

public class LeaderboardAdapter extends BaseAdapter {
    private final Context context;
    private final List<User> users;
    private final Map<String, FirebaseDatabaseHelper.SimpleUserStats> statsByUserId;

    public LeaderboardAdapter(Context context, List<User> users, Map<String, FirebaseDatabaseHelper.SimpleUserStats> statsByUserId) {
        this.context = context;
        this.users = users;
        this.statsByUserId = statsByUserId;
    }

    @Override
    public int getCount() { return users.size(); }

    @Override
    public Object getItem(int position) { return users.get(position); }

    @Override
    public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder h;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_leaderboard, parent, false);
            h = new ViewHolder();
            h.tvRank = convertView.findViewById(R.id.tvRank);
            h.imgAvatar = convertView.findViewById(R.id.imgAvatar);
            h.tvName = convertView.findViewById(R.id.tvName);
            h.tvSub = convertView.findViewById(R.id.tvSub);
            h.tvPoints = convertView.findViewById(R.id.tvPoints);
            convertView.setTag(h);
        } else {
            h = (ViewHolder) convertView.getTag();
        }

        User user = users.get(position);
        h.tvRank.setText("#" + (position + 1));
        h.tvName.setText(user.getName());

        FirebaseDatabaseHelper.SimpleUserStats stats = statsByUserId != null ? statsByUserId.get(user.getId()) : null;
        int quizzes = stats != null ? stats.totalQuizzes : (user.getQuizzes() != null ? user.getQuizzes().size() : 0);
        int points = stats != null ? stats.bestScore : 0; // using bestScore as total points in schema
        h.tvSub.setText(quizzes + " quizzes • " + points + " pts");
        h.tvPoints.setText(String.valueOf(points));

        loadAvatar(h.imgAvatar, user);

        return convertView;
    }

    private void loadAvatar(ImageView view, User user) {
        String b64 = user.getPhotoBase64();
        if (!TextUtils.isEmpty(b64)) {
            try {
                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                if (bmp != null) { view.setImageBitmap(bmp); return; }
            } catch (Exception ignored) {}
        }
        if (!TextUtils.isEmpty(user.getPhotoUri())) {
            Glide.with(context).load(user.getPhotoUri())
                    .placeholder(R.drawable.default_avatar)
                    .error(R.drawable.default_avatar)
                    .into(view);
            return;
        }
        if (!TextUtils.isEmpty(user.getImageUrl())) {
            Glide.with(context).load(user.getImageUrl())
                    .placeholder(R.drawable.default_avatar)
                    .error(R.drawable.default_avatar)
                    .into(view);
            return;
        }
        int res = user.getAvatarResId() != 0 ? user.getAvatarResId() : R.drawable.default_avatar;
        view.setImageResource(res);
    }

    static class ViewHolder {
        TextView tvRank, tvName, tvSub, tvPoints;
        ImageView imgAvatar;
    }
}
