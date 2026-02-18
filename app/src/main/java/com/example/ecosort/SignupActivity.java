package com.example.ecosort;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

public class SignupActivity extends AppCompatActivity {
    private EditText emailEditText, passwordEditText, confirmPasswordEditText;
    private EditText usernameEditText, registerNumberEditText, departmentEditText;
    private EditText yearEditText, sectionEditText;
    private Button signupButton;
    private TextView loginLink;
    private FirebaseAuth auth;
    private DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Initialize Firebase Auth
        auth = FirebaseAuth.getInstance();
        databaseReference = FirebaseDatabase.getInstance().getReference();

        // Initialize views
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);
        usernameEditText = findViewById(R.id.usernameEditText);
        registerNumberEditText = findViewById(R.id.registerNumberEditText);
        departmentEditText = findViewById(R.id.departmentEditText);
        yearEditText = findViewById(R.id.yearEditText);
        sectionEditText = findViewById(R.id.sectionEditText);
        signupButton = findViewById(R.id.signupButton);
        loginLink = findViewById(R.id.loginLink);

        // Signup button click listener
        signupButton.setOnClickListener(v -> {
            String email = emailEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();
            String confirmPassword = confirmPasswordEditText.getText().toString().trim();
            String username = usernameEditText.getText().toString().trim();
            String registerNumber = registerNumberEditText.getText().toString().trim();
            String department = departmentEditText.getText().toString().trim();
            String year = yearEditText.getText().toString().trim();
            String section = sectionEditText.getText().toString().trim();

            // Validate inputs
            if (TextUtils.isEmpty(email)) {
                emailEditText.setError("Email is required");
                return;
            }

            if (TextUtils.isEmpty(password)) {
                passwordEditText.setError("Password is required");
                return;
            }

            if (password.length() < 6) {
                passwordEditText.setError("Password must be at least 6 characters");
                return;
            }

            if (!password.equals(confirmPassword)) {
                confirmPasswordEditText.setError("Passwords do not match");
                return;
            }

            if (TextUtils.isEmpty(username)) {
                usernameEditText.setError("Username is required");
                return;
            }

            if (TextUtils.isEmpty(registerNumber)) {
                registerNumberEditText.setError("Register Number is required");
                return;
            }

            if (TextUtils.isEmpty(department)) {
                departmentEditText.setError("Department is required");
                return;
            }

            if (TextUtils.isEmpty(year)) {
                yearEditText.setError("Year is required");
                return;
            }

            if (TextUtils.isEmpty(section)) {
                sectionEditText.setError("Section is required");
                return;
            }

            // Show loading state
            signupButton.setEnabled(false);
            signupButton.setText("Creating Account...");

            // Check if email already exists
            databaseReference.child("users").orderByChild("email").equalTo(email)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot dataSnapshot) {
                        if (dataSnapshot.exists()) {
                            // Email already exists
                            signupButton.setEnabled(true);
                            signupButton.setText("Sign Up");
                            Toast.makeText(SignupActivity.this,
                                "Email already registered. Please login.",
                                Toast.LENGTH_LONG).show();
                            return;
                        }

                        // Create new user
                        auth.createUserWithEmailAndPassword(email, password)
                            .addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    // Create user object
                                    User user = new User();
                                    user.setUserId(auth.getCurrentUser().getUid());
                                    user.setEmail(email);
                                    user.setUsername(username);
                                    user.setRegisterNumber(registerNumber);
                                    user.setDepartment(department);
                                    user.setYear(year);
                                    user.setSection(section);
                                    user.setPoints(0);
                                    user.setPreviousRank(0);

                                    // Save user to database
                                    databaseReference.child("users").child(user.getUserId())
                                        .setValue(user)
                                        .addOnSuccessListener(aVoid -> {
                                            Toast.makeText(SignupActivity.this,
                                                "Account created successfully!",
                                                Toast.LENGTH_SHORT).show();
                                            startActivity(new Intent(SignupActivity.this, MainActivity.class));
                                            finish();
                                        })
                                        .addOnFailureListener(e -> {
                                            signupButton.setEnabled(true);
                                            signupButton.setText("Sign Up");
                                            Toast.makeText(SignupActivity.this,
                                                "Failed to save user data: " + e.getMessage(),
                                                Toast.LENGTH_SHORT).show();
                                        });
                                } else {
                                    signupButton.setEnabled(true);
                                    signupButton.setText("Sign Up");
                                    Toast.makeText(SignupActivity.this,
                                        "Registration failed: " + task.getException().getMessage(),
                                        Toast.LENGTH_SHORT).show();
                                }
                            });
                    }

                    @Override
                    public void onCancelled(DatabaseError databaseError) {
                        signupButton.setEnabled(true);
                        signupButton.setText("Sign Up");
                        Toast.makeText(SignupActivity.this,
                            "Error checking email: " + databaseError.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    }
                });
        });

        // Login link click listener
        loginLink.setOnClickListener(v -> {
            startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            finish();
        });
    }
} 