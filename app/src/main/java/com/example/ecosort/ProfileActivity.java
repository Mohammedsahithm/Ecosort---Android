package com.example.ecosort;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import android.app.AlertDialog;
import android.widget.ImageView;
import android.widget.Button;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import android.widget.TextView;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileActivity extends AppCompatActivity {
    private CircleImageView profileImage;
    private ImageButton editProfilePicture;
    private TextInputEditText usernameEditText;
    private TextInputEditText emailEditText;
    private TextInputEditText registerNumberEditText;
    private TextInputEditText departmentEditText;
    private TextInputEditText yearEditText;
    private TextInputEditText sectionEditText;
    private TextView pointsTextView;
    private MaterialButton saveProfileButton;
    private MaterialButton editButton;
    private BottomNavigationView bottomNavigationView;
    private Button logoutButton;
    
    private FirebaseAuth auth;
    private FirebaseUser currentUser;
    private FirebaseDatabaseHelper dbHelper;
    private StorageReference storageRef;
    
    private ActivityResultLauncher<Intent> imagePickerLauncher;
    private boolean isEditMode = false;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        
        // Initialize Firebase components
        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();
        dbHelper = FirebaseDatabaseHelper.getInstance();
        storageRef = FirebaseStorage.getInstance().getReference();
        
        if (currentUser == null) {
            // User not logged in, redirect to login
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        
        setupViews();
        setupImagePicker();
        setupBottomNavigation();
        loadUserData();
    }
    
    private void setupViews() {
        profileImage = findViewById(R.id.profileImage);
        editProfilePicture = findViewById(R.id.editProfilePicture);
        usernameEditText = findViewById(R.id.usernameEditText);
        emailEditText = findViewById(R.id.emailEditText);
        registerNumberEditText = findViewById(R.id.registerNumberEditText);
        departmentEditText = findViewById(R.id.departmentEditText);
        yearEditText = findViewById(R.id.yearEditText);
        sectionEditText = findViewById(R.id.sectionEditText);
        pointsTextView = findViewById(R.id.pointsTextView);
        saveProfileButton = findViewById(R.id.saveProfileButton);
        editButton = findViewById(R.id.editButton);
        bottomNavigationView = findViewById(R.id.bottomNavigation);
        logoutButton = findViewById(R.id.logoutButton);
        
        editProfilePicture.setOnClickListener(v -> showProfileIconsDialog());
        saveProfileButton.setOnClickListener(v -> saveChanges());
        editButton.setOnClickListener(v -> toggleEditMode());
        
        // Setup logout button
        logoutButton.setOnClickListener(v -> showLogoutConfirmation());
    }
    
    private void toggleEditMode() {
        isEditMode = !isEditMode;
        
        // Toggle edit mode for all fields
        usernameEditText.setEnabled(isEditMode);
        registerNumberEditText.setEnabled(isEditMode);
        departmentEditText.setEnabled(isEditMode);
        yearEditText.setEnabled(isEditMode);
        sectionEditText.setEnabled(isEditMode);
        
        // Toggle visibility of edit-related views
        editProfilePicture.setVisibility(isEditMode ? View.VISIBLE : View.GONE);
        saveProfileButton.setVisibility(isEditMode ? View.VISIBLE : View.GONE);
        
        // Update edit button text
        editButton.setText(isEditMode ? "Cancel" : "Edit");
        
        // If canceling edit mode, reload the original data
        if (!isEditMode) {
            loadUserData();
        }
    }
    
    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    if (imageUri != null) {
                        // Show temporary preview
                        Glide.with(ProfileActivity.this)
                            .load(imageUri)
                            .centerCrop()
                            .into(profileImage);
                        uploadProfileImage(imageUri);
                    }
                }
            }
        );
    }
    
    private void setupBottomNavigation() {
        bottomNavigationView.setSelectedItemId(R.id.navigation_profile);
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
                startActivity(new Intent(this, LeaderboardActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.navigation_profile) {
                return true;
            }
            return false;
        });
    }
    
    private void loadUserData() {
        if (currentUser != null) {
            dbHelper.getUserData(currentUser.getUid(), new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        usernameEditText.setText(user.getUsername());
                        emailEditText.setText(user.getEmail());
                        registerNumberEditText.setText(user.getRegisterNumber());
                        departmentEditText.setText(user.getDepartment());
                        yearEditText.setText(user.getYear());
                        sectionEditText.setText(user.getSection());
                        pointsTextView.setText("Total Points: " + user.getPoints());
                        
                        // Load profile icon
                        String photoUrl = user.getPhotoUrl();
                        if (photoUrl != null && !photoUrl.isEmpty()) {
                            if (photoUrl.startsWith("drawable/")) {
                                try {
                                    int resourceId = getResources().getIdentifier(
                                        photoUrl.replace("drawable/", ""),
                                        "drawable",
                                        getPackageName()
                                    );
                                    if (resourceId != 0) {
                                        profileImage.setImageResource(resourceId);
                                    } else {
                                        profileImage.setImageResource(R.drawable.default_avatar);
                                    }
                                } catch (Exception e) {
                                    profileImage.setImageResource(R.drawable.default_avatar);
                                }
                            } else {
                                Glide.with(ProfileActivity.this)
                                    .load(photoUrl)
                                    .placeholder(R.drawable.default_avatar)
                                    .error(R.drawable.default_avatar)
                                    .into(profileImage);
                            }
                        } else {
                            profileImage.setImageResource(R.drawable.default_avatar);
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Toast.makeText(ProfileActivity.this,
                        "Failed to load user data: " + error.getMessage(),
                        Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
    
    private void showProfileIconsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_profile_icons, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();
        dialog.show();

        // Set click listeners for each icon
        int[] iconIds = {
            R.id.icon1, R.id.icon2, R.id.icon3, R.id.icon4, R.id.icon5,
            R.id.icon6, R.id.icon7, R.id.icon8, R.id.icon9
        };

        for (int iconId : iconIds) {
            ImageView iconView = dialogView.findViewById(iconId);
            iconView.setOnClickListener(v -> {
                // Get the selected icon resource ID
                int selectedIconResId = getIconResourceId(iconId);
                if (selectedIconResId != 0) {
                    // Update the profile image
                    profileImage.setImageResource(selectedIconResId);
                    // Save the icon selection
                    saveProfileIcon(selectedIconResId);
                }
                dialog.dismiss();
            });
        }
    }

    private int getIconResourceId(int viewId) {
        if (viewId == R.id.icon1) return R.drawable.black_lives_matter_11750363;
        if (viewId == R.id.icon2) return R.drawable.black_man_11750350;
        if (viewId == R.id.icon3) return R.drawable.man_4825015;
        if (viewId == R.id.icon4) return R.drawable.man_4825038;
        if (viewId == R.id.icon5) return R.drawable.podcast_7548687;
        if (viewId == R.id.icon6) return R.drawable.black_woman_11750353;
        if (viewId == R.id.icon7) return R.drawable.jewish_9097039;
        if (viewId == R.id.icon8) return R.drawable.swimming_10418410;
        if (viewId == R.id.icon9) return R.drawable.woman_4825112;
        return 0;
    }

    private void saveProfileIcon(int iconResId) {
        // Convert the resource ID to a drawable name
        String iconResourceName = "drawable/" + getResources().getResourceEntryName(iconResId);
        
        // Update the database with the selected icon
        dbHelper.getUserData(currentUser.getUid(), new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                User user = snapshot.getValue(User.class);
                if (user != null) {
                    user.setPhotoUrl(iconResourceName);
                    dbHelper.saveUserData(currentUser.getUid(), user)
                        .addOnSuccessListener(unused -> {
                            // Update the profile image view
                            profileImage.setImageResource(iconResId);
                            Toast.makeText(ProfileActivity.this,
                                "Profile icon updated successfully",
                                Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> {
                            Toast.makeText(ProfileActivity.this,
                                "Failed to update profile icon: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                        });
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ProfileActivity.this,
                    "Failed to update profile icon: " + error.getMessage(),
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void uploadProfileImage(Uri imageUri) {
        if (imageUri != null) {
            // Show loading indicator
            Toast.makeText(this, "Uploading image...", Toast.LENGTH_SHORT).show();
            
            // Create a reference to the profile image with a simpler path
            StorageReference profileRef = storageRef.child("profile_images")
                .child(currentUser.getUid() + ".jpg");
            
            try {
                // Upload the file
                profileRef.putFile(imageUri)
                    .addOnProgressListener(taskSnapshot -> {
                        // Show upload progress
                        double progress = (100.0 * taskSnapshot.getBytesTransferred()) / taskSnapshot.getTotalByteCount();
                        Toast.makeText(this, "Upload progress: " + (int) progress + "%", Toast.LENGTH_SHORT).show();
                    })
                    .addOnSuccessListener(taskSnapshot -> {
                        // Get the download URL
                        profileRef.getDownloadUrl()
                            .addOnSuccessListener(downloadUri -> {
                                // First update Firebase Auth profile
                                UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                    .setPhotoUri(downloadUri)
                                    .build();
                                
                                currentUser.updateProfile(profileUpdates)
                                    .addOnSuccessListener(unused -> {
                                        // Then update the database
                                        dbHelper.getUserData(currentUser.getUid(), new ValueEventListener() {
                                            @Override
                                            public void onDataChange(@NonNull DataSnapshot snapshot) {
                                                User user = snapshot.getValue(User.class);
                                                if (user != null) {
                                                    user.setPhotoUrl(downloadUri.toString());
                                                    dbHelper.saveUserData(currentUser.getUid(), user)
                                                        .addOnSuccessListener(unused2 -> {
                                                            // Finally update the UI
                                                            Glide.with(ProfileActivity.this)
                                                                .load(downloadUri)
                                                                .centerCrop()
                                                                .placeholder(R.drawable.default_profile)
                                                                .into(profileImage);
                                                            
                                                            Toast.makeText(ProfileActivity.this,
                                                                "Profile picture updated successfully",
                                                                Toast.LENGTH_SHORT).show();
                                                        })
                                                        .addOnFailureListener(e -> {
                                                            Toast.makeText(ProfileActivity.this,
                                                                "Failed to save to database: " + e.getMessage(),
                                                                Toast.LENGTH_SHORT).show();
                                                            loadUserData();
                                                        });
                                                }
                                            }
                                            
                                            @Override
                                            public void onCancelled(@NonNull DatabaseError error) {
                                                Toast.makeText(ProfileActivity.this,
                                                    "Failed to update profile picture in database: " + error.getMessage(),
                                                    Toast.LENGTH_SHORT).show();
                                                loadUserData();
                                            }
                                        });
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(ProfileActivity.this,
                                            "Failed to update profile: " + e.getMessage(),
                                            Toast.LENGTH_SHORT).show();
                                        loadUserData();
                                    });
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(ProfileActivity.this,
                                    "Failed to get download URL: " + e.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                                loadUserData();
                            });
                    })
                    .addOnFailureListener(e -> {
                        String errorMessage = e.getMessage();
                        if (errorMessage != null && errorMessage.contains("object doesn't exist")) {
                            Toast.makeText(this,
                                "Storage location not found. Please check Firebase Storage rules.",
                                Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this,
                                "Failed to upload image: " + errorMessage,
                                Toast.LENGTH_SHORT).show();
                        }
                        loadUserData();
                    });
            } catch (Exception e) {
                Toast.makeText(this,
                    "Error uploading image: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
                loadUserData();
            }
        }
    }
    
    private void saveChanges() {
        String newUsername = usernameEditText.getText().toString().trim();
        String newRegNumber = registerNumberEditText.getText().toString().trim();
        String newDepartment = departmentEditText.getText().toString().trim();
        String newYear = yearEditText.getText().toString().trim();
        String newSection = sectionEditText.getText().toString().trim();
        
        if (newUsername.isEmpty()) {
            usernameEditText.setError("Username cannot be empty");
            return;
        }
        
        if (newRegNumber.isEmpty()) {
            registerNumberEditText.setError("Register number cannot be empty");
            return;
        }
        
        // Update Firebase Auth profile
        UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
            .setDisplayName(newUsername)
            .build();
            
        currentUser.updateProfile(profileUpdates)
            .addOnSuccessListener(unused -> {
                // Update database
                dbHelper.getUserData(currentUser.getUid(), new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        User user = snapshot.getValue(User.class);
                        if (user != null) {
                            user.setUsername(newUsername);
                            user.setRegisterNumber(newRegNumber);
                            user.setDepartment(newDepartment);
                            user.setYear(newYear);
                            user.setSection(newSection);
                            
                            dbHelper.saveUserData(currentUser.getUid(), user);
                            Toast.makeText(ProfileActivity.this, 
                                "Profile updated successfully", 
                                Toast.LENGTH_SHORT).show();
                            
                            // Exit edit mode
                            toggleEditMode();
                        }
                    }
                    
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(ProfileActivity.this, 
                            "Failed to update profile: " + error.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                    }
                });
            })
            .addOnFailureListener(e -> Toast.makeText(this, 
                "Failed to update profile: " + e.getMessage(), 
                Toast.LENGTH_SHORT).show());
    }

    private void showLogoutConfirmation() {
        new AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes", (dialog, which) -> logout())
            .setNegativeButton("No", null)
            .show();
    }

    private void logout() {
        // Sign out from Firebase
        auth.signOut();
        
        // Clear any saved user data or preferences if needed
        // For example, you might want to clear SharedPreferences
        
        // Navigate to login screen and clear activity stack
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
} 