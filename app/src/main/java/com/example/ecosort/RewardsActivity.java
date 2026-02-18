package com.example.ecosort;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class RewardsActivity extends AppCompatActivity {
    private TextView pointsTextView;
    private TextView totalPointsTextView;
    private ImageView rewardsIcon;
    private BottomNavigationView bottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rewards);

        // Initialize views
        pointsTextView = findViewById(R.id.pointsTextView);
        totalPointsTextView = findViewById(R.id.totalPointsTextView);
        rewardsIcon = findViewById(R.id.rewardsIcon);
        bottomNavigationView = findViewById(R.id.bottomNavigation);

        // Set up bottom navigation
        bottomNavigationView.setSelectedItemId(R.id.navigation_rewards);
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
                return true;
            } else if (itemId == R.id.navigation_leaderboard) {
                startActivity(new Intent(this, LeaderboardActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.navigation_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
                return true;
            }
            return false;
        });

        // Load and display current points
        updatePointsDisplay();

        // Add animation to the rewards icon
        Animation pulseAnimation = AnimationUtils.loadAnimation(this, R.anim.pulse_animation);
        rewardsIcon.startAnimation(pulseAnimation);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePointsDisplay();
        bottomNavigationView.setSelectedItemId(R.id.navigation_rewards);
    }

    private void updatePointsDisplay() {
        int points = getRewardsPoints();
        totalPointsTextView.setText("Total Points: " + points);
        pointsTextView.setText(String.valueOf(points));
    }

    private int getRewardsPoints() {
        SharedPreferences sharedPreferences = getSharedPreferences("Rewards", MODE_PRIVATE);
        return sharedPreferences.getInt("points", 0); // Default to 0 if no points saved
    }
} 