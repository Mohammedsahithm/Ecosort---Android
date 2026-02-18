package com.example.ecosort;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.Query;
import com.google.android.gms.tasks.Task;

public class FirebaseDatabaseHelper {
    private static FirebaseDatabaseHelper instance;
    private final DatabaseReference databaseReference;

    private FirebaseDatabaseHelper() {
        databaseReference = FirebaseDatabase.getInstance().getReference();
    }

    public static FirebaseDatabaseHelper getInstance() {
        if (instance == null) {
            instance = new FirebaseDatabaseHelper();
        }
        return instance;
    }

    public Task<Void> saveUserData(String userId, Object data) {
        return databaseReference.child("users").child(userId).setValue(data);
    }

    public void getUserData(String userId, ValueEventListener listener) {
        databaseReference.child("users").child(userId).addValueEventListener(listener);
    }

    public void saveScanResult(String userId, Object scanData) {
        String scanId = databaseReference.child("scans").push().getKey();
        databaseReference.child("scans").child(scanId).setValue(scanData);
        databaseReference.child("users").child(userId).child("scans").child(scanId).setValue(true);
    }

    public void getScanHistory(String userId, ValueEventListener listener) {
        databaseReference.child("users").child(userId).child("scans").addValueEventListener(listener);
    }

    public void updateUserPoints(String userId, int points) {
        databaseReference.child("users").child(userId).child("points").setValue(points);
    }

    public void getLeaderboard(ValueEventListener listener) {
        Query query = databaseReference.child("users")
                .orderByChild("points")
                .limitToLast(100);  // Increased limit to show more users
        query.addValueEventListener(listener);
    }

    public void getAllUsers(ValueEventListener listener) {
        databaseReference.child("users").addValueEventListener(listener);
    }
} 