package com.example.ecosort;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;
import java.util.UUID;

public class ProfileSetupActivity extends AppCompatActivity {
    private static final int PICK_IMAGE_REQUEST = 1;
    private ImageView profileImageView;
    private EditText usernameEditText;
    private Button saveButton;
    private Uri selectedImageUri;
    private FirebaseAuth auth;
    private DatabaseReference databaseReference;
    private StorageReference storageReference;

    private final ActivityResultLauncher<String> imagePickerLauncher =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                selectedImageUri = uri;
                profileImageView.setImageURI(uri);
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_setup);

        // Initialize Firebase
        auth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance().getReference();
        storageReference = FirebaseStorage.getInstance().getReference();

        // Initialize views
        profileImageView = findViewById(R.id.profileImageView);
        usernameEditText = findViewById(R.id.usernameEditText);
        saveButton = findViewById(R.id.saveButton);

        // Set profile image click listener
        profileImageView.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));

        // Set save button click listener
        saveButton.setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        String username = usernameEditText.getText().toString().trim();

        if (TextUtils.isEmpty(username)) {
            usernameEditText.setError("Username is required");
            return;
        }

        // Show loading state
        saveButton.setEnabled(false);
        saveButton.setText("Saving...");

        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create user object
        User userObj = new User();
        userObj.setUserId(user.getUid());
        userObj.setEmail(user.getEmail());
        userObj.setUsername(username);
        userObj.setPoints(0);

        if (selectedImageUri != null) {
            // Upload profile image
            String imageFileName = "profile_" + UUID.randomUUID().toString() + ".jpg";
            StorageReference imageRef = storageReference.child("profile_images/" + imageFileName);

            UploadTask uploadTask = imageRef.putFile(selectedImageUri);
            uploadTask.addOnSuccessListener(taskSnapshot -> {
                // Get download URL
                imageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                    userObj.setProfilePhotoUrl(uri.toString());
                    saveUserToDatabase(userObj);
                });
            }).addOnFailureListener(e -> {
                saveButton.setEnabled(true);
                saveButton.setText("Save Profile");
                Toast.makeText(this, "Failed to upload image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        } else {
            // Save user without profile image
            saveUserToDatabase(userObj);
        }
    }

    private void saveUserToDatabase(User user) {
        databaseReference.child("users").child(user.getUserId())
            .setValue(user)
            .addOnSuccessListener(aVoid -> {
                Toast.makeText(this, "Profile created successfully!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, MainActivity.class));
                finish();
            })
            .addOnFailureListener(e -> {
                saveButton.setEnabled(true);
                saveButton.setText("Save Profile");
                Toast.makeText(this, "Failed to save profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
    }
} 