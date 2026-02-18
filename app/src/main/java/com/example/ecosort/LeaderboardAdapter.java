package com.example.ecosort;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import de.hdodenhof.circleimageview.CircleImageView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LeaderboardAdapter extends RecyclerView.Adapter<LeaderboardAdapter.ViewHolder> {
    private List<User> users;

    public LeaderboardAdapter() {
        this.users = new ArrayList<>();
    }

    public void setUsers(List<User> users) {
        this.users = new ArrayList<>(users);
        // Sort users by points in descending order
        Collections.sort(this.users, (u1, u2) -> Integer.compare(u2.getPoints(), u1.getPoints()));
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_leaderboard, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User user = users.get(position);
        
        // Set rank
        holder.rankView.setText(String.valueOf(position + 4));

        // Set name and points
        holder.nameView.setText(user.getUsername());
        holder.scoreView.setText(String.valueOf(user.getPoints()) + " points");

        // Load profile image
        if (user.getPhotoUrl() != null && !user.getPhotoUrl().isEmpty()) {
            try {
                // Try to parse the photoUrl as a resource name
                if (user.getPhotoUrl().startsWith("android.resource://") || 
                    user.getPhotoUrl().startsWith("drawable/")) {
                    // It's a resource ID
                    int resourceId = holder.profileImage.getContext().getResources()
                        .getIdentifier(
                            user.getPhotoUrl().replace("drawable/", ""),
                            "drawable",
                            holder.profileImage.getContext().getPackageName()
                        );
                    if (resourceId != 0) {
                        holder.profileImage.setImageResource(resourceId);
                    } else {
                        holder.profileImage.setImageResource(R.drawable.default_avatar);
                    }
                } else {
                    // It's a URL
                    Glide.with(holder.profileImage.getContext())
                        .load(user.getPhotoUrl())
                        .placeholder(R.drawable.default_avatar)
                        .error(R.drawable.default_avatar)
                        .into(holder.profileImage);
                }
            } catch (Exception e) {
                holder.profileImage.setImageResource(R.drawable.default_avatar);
            }
        } else {
            holder.profileImage.setImageResource(R.drawable.default_avatar);
        }

        // Show crown for top 3
        if (position < 3) {
            holder.crownIcon.setVisibility(View.VISIBLE);
        } else {
            holder.crownIcon.setVisibility(View.GONE);
        }

        // Set background colors for top 3
        if (position == 0) {
            holder.rankView.setBackgroundResource(R.drawable.circle_background_gold);
        } else if (position == 1) {
            holder.rankView.setBackgroundResource(R.drawable.circle_background_silver);
        } else if (position == 2) {
            holder.rankView.setBackgroundResource(R.drawable.circle_background_bronze);
        } else {
            holder.rankView.setBackgroundResource(R.drawable.circle_background);
        }
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView rankView;
        TextView nameView;
        TextView scoreView;
        CircleImageView profileImage;
        ImageView crownIcon;

        ViewHolder(View itemView) {
            super(itemView);
            rankView = itemView.findViewById(R.id.playerRank);
            nameView = itemView.findViewById(R.id.playerName);
            scoreView = itemView.findViewById(R.id.playerScore);
            profileImage = itemView.findViewById(R.id.profileImage);
            crownIcon = itemView.findViewById(R.id.crownIcon);
        }
    }
} 