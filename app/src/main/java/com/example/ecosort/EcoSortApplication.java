package com.example.ecosort;

import android.app.Application;
import com.google.firebase.FirebaseApp;

public class EcoSortApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        FirebaseApp.initializeApp(this);
    }
} 