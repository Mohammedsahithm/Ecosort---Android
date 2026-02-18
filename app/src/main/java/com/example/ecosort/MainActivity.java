package com.example.ecosort;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView bottomNavigationView;
    private FloatingActionButton fab;
    private FirebaseDatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase Database Helper
        databaseHelper = FirebaseDatabaseHelper.getInstance();

        // Initialize views
        bottomNavigationView = findViewById(R.id.bottomNavigation);
        fab = findViewById(R.id.fab);

        // Set up bottom navigation
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_home) {
                return true;
            } else if (itemId == R.id.navigation_scan) {
                startActivity(new Intent(MainActivity.this, ScanActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.navigation_rewards) {
                startActivity(new Intent(MainActivity.this, RewardsActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.navigation_leaderboard) {
                startActivity(new Intent(MainActivity.this, LeaderboardActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.navigation_profile) {
                startActivity(new Intent(MainActivity.this, ProfileActivity.class));
                finish();
                return true;
            }
            return false;
        });

        // Set up FAB click listener
        fab.setOnClickListener(v -> {
            // Handle FAB click
            Toast.makeText(MainActivity.this, "Quick Action", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reset the selected item when returning to MainActivity
        bottomNavigationView.setSelectedItemId(R.id.navigation_home);
    }

    private void loadLeaderboard() {
        databaseHelper.getLeaderboard(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                // Handle leaderboard data
                StringBuilder leaderboardText = new StringBuilder("Top Users:\n");
                for (DataSnapshot userSnapshot : dataSnapshot.getChildren()) {
                    String username = userSnapshot.child("username").getValue(String.class);
                    Integer points = userSnapshot.child("points").getValue(Integer.class);
                    if (username != null && points != null) {
                        leaderboardText.append(username).append(": ").append(points).append(" points\n");
                    }
                }
                Toast.makeText(MainActivity.this, leaderboardText.toString(), Toast.LENGTH_LONG).show();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Toast.makeText(MainActivity.this, "Failed to load leaderboard: " + databaseError.getMessage(), 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
}