package com.example.ecosort;

import android.os.Bundle;
import android.content.pm.ActivityInfo;
import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

public class CaptureActivityPortrait extends CaptureActivity {
    private DecoratedBarcodeView barcodeView;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }

    @Override
    protected DecoratedBarcodeView initializeContent() {
        setContentView(R.layout.activity_capture_portrait);
        barcodeView = findViewById(R.id.zxing_barcode_scanner);
        barcodeView.setStatusText(""); // Clear default status text
        return barcodeView;
    }

    @Override
    protected void onResume() {
        super.onResume();
        barcodeView.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        barcodeView.pause();
    }
} 