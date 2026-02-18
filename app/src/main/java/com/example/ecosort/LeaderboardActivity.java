package com.example.ecosort;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;
import com.bumptech.glide.Glide;

public class LeaderboardActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private LeaderboardAdapter adapter;
    private List<User> users;
    private TextView currentUserRank;
    private TextView currentUserPoints;
    private FirebaseAuth auth;
    private FirebaseDatabaseHelper dbHelper;
    private BottomNavigationView bottomNavigationView;

    // Top 3 views
    private CircleImageView firstPlaceImage;
    private TextView firstPlaceName;
    private TextView firstPlacePoints;
    private CircleImageView secondPlaceImage;
    private TextView secondPlaceName;
    private TextView secondPlacePoints;
    private CircleImageView thirdPlaceImage;
    private TextView thirdPlaceName;
    private TextView thirdPlacePoints;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_leaderboard);

            // Initialize Firebase
            auth = FirebaseAuth.getInstance();
            dbHelper = FirebaseDatabaseHelper.getInstance();
            users = new ArrayList<>();

            // Initialize views
            setupViews();
            setupBottomNavigation();
            loadLeaderboardData();
        } catch (Exception e) {
            Toast.makeText(this, "Error initializing leaderboard: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void setupViews() {
        recyclerView = findViewById(R.id.leaderboardRecyclerView);
        bottomNavigationView = findViewById(R.id.bottomNavigation);

        // Initialize top 3 views
        firstPlaceImage = findViewById(R.id.firstPlaceImage);
        firstPlaceName = findViewById(R.id.firstPlaceName);
        firstPlacePoints = findViewById(R.id.firstPlacePoints);

        secondPlaceImage = findViewById(R.id.secondPlaceImage);
        secondPlaceName = findViewById(R.id.secondPlaceName);
        secondPlacePoints = findViewById(R.id.secondPlacePoints);

        thirdPlaceImage = findViewById(R.id.thirdPlaceImage);
        thirdPlaceName = findViewById(R.id.thirdPlaceName);
        thirdPlacePoints = findViewById(R.id.thirdPlacePoints);

        adapter = new LeaderboardAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setSelectedItemId(R.id.navigation_leaderboard);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_home) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.navigation_scan) {
                startActivity(new Intent(this, ScanActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.navigation_rewards) {
                startActivity(new Intent(this, RewardsActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.navigation_leaderboard) {
                return true;
            } else if (itemId == R.id.navigation_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNavigationView.setSelectedItemId(R.id.navigation_leaderboard);
    }

    private void loadLeaderboardData() {
        dbHelper.getAllUsers(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<User> users = new ArrayList<>();
                for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                    User user = userSnapshot.getValue(User.class);
                    if (user != null) {
                        users.add(user);
                    }
                }

                // Sort users by points in descending order
                Collections.sort(users, (u1, u2) -> Integer.compare(u2.getPoints(), u1.getPoints()));

                // Update top 3 display
                updateTopThree(users);

                // Remove top 3 from the list for RecyclerView
                List<User> remainingUsers = new ArrayList<>();
                for (int i = 3; i < users.size(); i++) {
                    remainingUsers.add(users.get(i));
                }
                adapter.setUsers(remainingUsers);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(LeaderboardActivity.this,
                    "Failed to load leaderboard: " + error.getMessage(),
                    Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateTopThree(List<User> users) {
        if (users.size() > 0) {
            // First Place
            User firstPlace = users.get(0);
            firstPlaceName.setText(firstPlace.getUsername());
            firstPlacePoints.setText(String.valueOf(firstPlace.getPoints()));
            loadProfileImage(firstPlace.getPhotoUrl(), firstPlaceImage);

            // Second Place
            if (users.size() > 1) {
                User secondPlace = users.get(1);
                secondPlaceName.setText(secondPlace.getUsername());
                secondPlacePoints.setText(String.valueOf(secondPlace.getPoints()));
                loadProfileImage(secondPlace.getPhotoUrl(), secondPlaceImage);
            }

            // Third Place
            if (users.size() > 2) {
                User thirdPlace = users.get(2);
                thirdPlaceName.setText(thirdPlace.getUsername());
                thirdPlacePoints.setText(String.valueOf(thirdPlace.getPoints()));
                loadProfileImage(thirdPlace.getPhotoUrl(), thirdPlaceImage);
            }
        }
    }

    private void loadProfileImage(String photoUrl, CircleImageView imageView) {
        if (photoUrl != null && !photoUrl.isEmpty()) {
            if (photoUrl.startsWith("drawable/")) {
                try {
                    int resourceId = getResources().getIdentifier(
                        photoUrl.replace("drawable/", ""),
                        "drawable",
                        getPackageName()
                    );
                    if (resourceId != 0) {
                        imageView.setImageResource(resourceId);
                    } else {
                        imageView.setImageResource(R.drawable.default_avatar);
                    }
                } catch (Exception e) {
                    imageView.setImageResource(R.drawable.default_avatar);
                }
            } else {
                Glide.with(this)
                    .load(photoUrl)
                    .placeholder(R.drawable.default_avatar)
                    .error(R.drawable.default_avatar)
                    .into(imageView);
            }
        } else {
            imageView.setImageResource(R.drawable.default_avatar);
        }
    }
} 