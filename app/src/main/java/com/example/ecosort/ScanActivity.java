package com.example.ecosort;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.button.MaterialButton;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScanActivity extends AppCompatActivity implements OnMapReadyCallback {
    private static final int CAMERA_PERMISSION_CODE = 100;
    private static final int CAMERA_REQUEST_CODE = 101;
    private static final int LOCATION_PERMISSION_CODE = 102;
    private MaterialButton scanButton;
    private MaterialButton findNearestButton;
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private Polyline currentRoute;
    private RequestQueue requestQueue;
    
    // Default location coordinates for Thiagarajar College of Engineering
    private static final double DEFAULT_LATITUDE = 9.88269;
    private static final double DEFAULT_LONGITUDE = 78.08237;

    // List of dustbin locations
    private final List<LatLng> dustbinLocations = new ArrayList<>();
    private List<Marker> dustbinMarkers = new ArrayList<>();
    
    // Map to store QR codes and corresponding dustbin indices
    private Map<String, Integer> qrToDustbinMap = new HashMap<>();
    private Map<String, String> dustbinLinksMap;

    private BottomNavigationView bottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);

        // Initialize bottom navigation
        bottomNavigationView = findViewById(R.id.bottomNavigation);
        bottomNavigationView.setSelectedItemId(R.id.navigation_scan);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_home) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
                return true;
            } else if (itemId == R.id.navigation_scan) {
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
                startActivity(new Intent(this, ProfileActivity.class));
                finish();
                return true;
            }
            return false;
        });

        // Initialize location client and request queue
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        requestQueue = Volley.newRequestQueue(getApplicationContext());

        // Initialize dustbin locations and QR code mappings
        initializeDustbinLocations();
        initializeMaps();

        scanButton = findViewById(R.id.scanButton);
        scanButton.setOnClickListener(v -> startQRCodeScanner());

        findNearestButton = findViewById(R.id.findNearestButton);
        findNearestButton.setOnClickListener(v -> findNearestDustbin());

        // Initialize map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapView);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNavigationView.setSelectedItemId(R.id.navigation_scan);
    }

    private void initializeMaps() {
        qrToDustbinMap = new HashMap<>();
        dustbinLinksMap = new HashMap<>();

        // Map QR code links directly to dustbin indices
        qrToDustbinMap.put("https://qr-codes.io/cVz4Q1", 0);  // dustbin_1
        qrToDustbinMap.put("https://qr-codes.io/F2Yzj6", 1);  // dustbin_2
        qrToDustbinMap.put("https://qr-codes.io/HooDKV", 2);  // dustbin_3
        qrToDustbinMap.put("https://qr-codes.io/EBmTWQ", 3);  // dustbin_4
        qrToDustbinMap.put("https://qr-codes.io/n1ugSc", 4);  // dustbin_5
        qrToDustbinMap.put("https://qr-codes.io/0xDUwT", 5);  // dustbin_6
        qrToDustbinMap.put("https://qr-codes.io/hGrgm5", 6);  // dustbin_7
        qrToDustbinMap.put("https://qr-codes.io/PODtUA", 7);  // dustbin_8
        qrToDustbinMap.put("https://qr-codes.io/Kt3AVa", 8);
        qrToDustbinMap.put("https://qr-codes.io/ZIC3rW", 9);
        qrToDustbinMap.put("https://qr-codes.io/bggZgm", 10);  // dustbin_11
        qrToDustbinMap.put("https://qr-codes.io/u5lWcv", 11);  // dustbin_12
        qrToDustbinMap.put("https://qr-codes.io/67P9l8", 12);  // dustbin_13
        qrToDustbinMap.put("https://qr-codes.io/pnBlEf", 13);  // dustbin_14
        qrToDustbinMap.put("https://qr-codes.io/z6W6i0", 14);  // dustbin_15
        qrToDustbinMap.put("https://qr-codes.io/uzZqAX", 15);  // dustbin_16
        qrToDustbinMap.put("https://qr-codes.io/Er9j8Q", 16);  // dustbin_17
        qrToDustbinMap.put("https://qr-codes.io/I2H0PL", 17);  // dustbin_18
        qrToDustbinMap.put("https://qr-codes.io/EmmMww", 18);  // dustbin_19
        qrToDustbinMap.put("https://qr-codes.io/vfAEly", 19);
        qrToDustbinMap.put("https://qr-codes.io/fScP0l", 20);  // dustbin_21
        qrToDustbinMap.put("https://qr-codes.io/LrbS8k", 21);  // dustbin_22
        qrToDustbinMap.put("https://qr-codes.io/Yr8hHU", 22);  // dustbin_23
        qrToDustbinMap.put("https://qr-codes.io/9QHE0I", 23);  // dustbin_24
        qrToDustbinMap.put("https://qr-codes.io/Bgexnf", 24);  // dustbin_25
        qrToDustbinMap.put("https://qr-codes.io/uoKNYD", 25);  // dustbin_26
        qrToDustbinMap.put("https://qr-codes.io/08tV5W", 26);  // dustbin_27
        qrToDustbinMap.put("https://qr-codes.io/o9jzuD", 27);  // dustbin_28
        qrToDustbinMap.put("https://qr-codes.io/DVT1Mm", 28);  // dustbin_29
        qrToDustbinMap.put("https://qr-codes.io/ZN4D4I", 29);
    }

    private void startQRCodeScanner() {
        if (checkCameraPermission()) {
            IntentIntegrator integrator = new IntentIntegrator(this);
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
            integrator.setPrompt("Align QR Code within the frame");
            integrator.setCameraId(0);  // Use back camera
            integrator.setBeepEnabled(true);
            integrator.setBarcodeImageEnabled(true);
            integrator.setOrientationLocked(true);  // Lock to portrait orientation
            integrator.setCaptureActivity(CaptureActivityPortrait.class);  // Use custom capture activity
            integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
            integrator.initiateScan();
        } else {
            requestCameraPermission();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        // First try to parse QR code result
        IntentResult qrResult = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (qrResult != null) {
            if (qrResult.getContents() == null) {
                Toast.makeText(this, "QR code scanning cancelled", Toast.LENGTH_SHORT).show();
            } else {
                handleQRCodeResult(qrResult.getContents());
            }
        } else if (requestCode == CAMERA_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            // Handle the captured image
            Toast.makeText(this, "Image captured successfully!", Toast.LENGTH_SHORT).show();
            // Here you can process the image or navigate to another screen
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    private void handleQRCodeResult(String qrContent) {
        Log.d("QR_SCAN", "Scanned content: " + qrContent);
        
        Integer dustbinIndex = qrToDustbinMap.get(qrContent);
        
        if (dustbinIndex != null && dustbinIndex < dustbinMarkers.size()) {
            Marker dustbinMarker = dustbinMarkers.get(dustbinIndex);
            
            if (checkLocationPermission()) {
                fusedLocationClient.getLastLocation()
                        .addOnSuccessListener(this, location -> {
                            if (location != null) {
                                LatLng userLocation = new LatLng(location.getLatitude(), location.getLongitude());

                                // Calculate distance
                                float[] results = new float[1];
                                Location.distanceBetween(userLocation.latitude, userLocation.longitude,
                                        dustbinMarker.getPosition().latitude,
                                        dustbinMarker.getPosition().longitude, results);
                                int distance = Math.round(results[0]);

                                // Check if user is within 1 foot (approximately 0.3048 meters)
                                if (distance <= 0.3048) {
                                    // Generate random reward points between 10 and 100
                                    int rewardPoints = generateRandomReward();
                                    saveRewardPoints(rewardPoints);
                                    
                                    // Show reward notification
                                    Toast.makeText(this, 
                                            "Congratulations! You earned " + rewardPoints + " points!",
                                            Toast.LENGTH_LONG).show();
                                            
                                    // Navigate to rewards activity
                                    navigateToRewardsActivity();
                                }

                                // Draw route line
                                drawDirectRoute(userLocation, dustbinMarker.getPosition());

                                // Reset all markers to default icon
                                for (Marker marker : dustbinMarkers) {
                                    marker.setIcon(getBitmapDescriptor());
                                }

                                // Highlight scanned dustbin
                                dustbinMarker.setIcon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN));

                                // Show success message with distance
                                Toast.makeText(this, 
                                        "Successfully scanned QR code for " + dustbinMarker.getTitle() + 
                                        "\nDistance: " + distance + " meters",
                                        Toast.LENGTH_LONG).show();

                                // Zoom in to the dustbin location
                                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                                        dustbinMarker.getPosition(), 20.0f));
                            }
                        });
            }
        } else {
            Toast.makeText(this, "Invalid QR code link: " + qrContent, 
                    Toast.LENGTH_LONG).show();
            Log.e("QR_SCAN", "Invalid QR code content: " + qrContent);
        }
    }

    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.CAMERA},
                CAMERA_PERMISSION_CODE);
    }

    private void findNearestDustbin() {
        if (!checkLocationPermission()) {
            requestLocationPermission();
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        LatLng userLocation = new LatLng(location.getLatitude(), location.getLongitude());
                        Marker nearestMarker = findNearestMarker(userLocation);
                        if (nearestMarker != null) {
                            // Calculate distance to nearest dustbin
                            float[] results = new float[1];
                            Location.distanceBetween(userLocation.latitude, userLocation.longitude,
                                    nearestMarker.getPosition().latitude,
                                    nearestMarker.getPosition().longitude, results);
                            int distance = Math.round(results[0]);

                            // Draw direct route line
                            drawDirectRoute(userLocation, nearestMarker.getPosition());

                            // Show distance in toast
                            Toast.makeText(this, "Nearest dustbin is " + distance + " meters away",
                                    Toast.LENGTH_LONG).show();

                            // Highlight the nearest dustbin
                            for (Marker marker : dustbinMarkers) {
                                if (marker.equals(nearestMarker)) {
                                    marker.setIcon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN));
                                } else {
                                    marker.setIcon(getBitmapDescriptor());
                                }
                            }

                            // Adjust map to show both points
                            showBothLocations(userLocation, nearestMarker.getPosition());
                        }
                    } else {
                        Toast.makeText(this, "Unable to get current location",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(this, e -> Toast.makeText(this,
                        "Error getting location: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
    }

    private void drawDirectRoute(LatLng start, LatLng end) {
        // Remove previous route if it exists
        if (currentRoute != null) {
            currentRoute.remove();
        }

        // Create new polyline options
        PolylineOptions options = new PolylineOptions()
                .add(start, end)
                .width(15)  // Thick line
                .color(Color.BLUE)  // Blue color
                .geodesic(true);    // Draw line following the earth's curve

        // Add the polyline to the map
        currentRoute = mMap.addPolyline(options);
    }

    private void showBothLocations(LatLng userLocation, LatLng dustbinLocation) {
        // Build bounds that include both points
        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        builder.include(userLocation);
        builder.include(dustbinLocation);
        LatLngBounds bounds = builder.build();

        // Move camera to show both points with padding
        int padding = 200; // Padding in pixels
        mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding));
    }

    private void getRoute(LatLng origin, LatLng destination) {
        // Build the URL for the Directions API request
        String url = "https://maps.googleapis.com/maps/api/directions/json?" +
                "origin=" + origin.latitude + "," + origin.longitude +
                "&destination=" + destination.latitude + "," + destination.longitude +
                "&mode=walking" +
                "&key=" + getString(R.string.google_maps_key);

        Log.d("Route URL", url); // Add logging to debug URL

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        Log.d("Route Response", response.toString()); // Add logging for response
                        // Parse the route
                        JSONArray routes = response.getJSONArray("routes");
                        if (routes.length() > 0) {
                            JSONObject route = routes.getJSONObject(0);
                            JSONObject overviewPolyline = route.getJSONObject("overview_polyline");
                            String encodedPath = overviewPolyline.getString("points");
                            
                            // Decode the path and draw it on the map
                            List<LatLng> path = decodePolyline(encodedPath);
                            Log.d("Route Points", "Number of points: " + path.size()); // Add logging for path points
                            drawRoute(path);

                            // Get route duration and distance
                            JSONArray legs = route.getJSONArray("legs");
                            if (legs.length() > 0) {
                                JSONObject leg = legs.getJSONObject(0);
                                String duration = leg.getJSONObject("duration").getString("text");
                                String distance = leg.getJSONObject("distance").getString("text");
                                Toast.makeText(this, "Walking time: " + duration + "\nDistance: " + distance,
                                        Toast.LENGTH_LONG).show();
                            }

                            // Adjust map camera to show the entire route
                            showRouteOnMap(path);
                        } else {
                            Toast.makeText(this, "No route found", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Log.e("Route Error", "Error parsing route: " + e.getMessage(), e);
                        Toast.makeText(this, "Error getting route: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Log.e("Route Error", "Network Error: " + error.getMessage(), error);
                    Toast.makeText(this, "Network error: " + error.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });

        // Add retry policy to handle slow network
        request.setRetryPolicy(new DefaultRetryPolicy(
                30000, // 30 seconds timeout
                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));

        requestQueue.add(request);
    }

    private List<LatLng> decodePolyline(String encoded) {
        List<LatLng> poly = new ArrayList<>();
        int index = 0, len = encoded.length();
        int lat = 0, lng = 0;

        while (index < len) {
            int b, shift = 0, result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlat = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lat += dlat;

            shift = 0;
            result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20);
            int dlng = ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            lng += dlng;

            LatLng p = new LatLng((double) lat / 1E5, (double) lng / 1E5);
            poly.add(p);
        }
        return poly;
    }

    private void drawRoute(List<LatLng> path) {
        if (mMap == null) {
            Log.e("Route Error", "Map is null");
            return;
        }

        runOnUiThread(() -> {
            try {
                // Remove previous route if it exists
                if (currentRoute != null) {
                    currentRoute.remove();
                }

                // Draw new route with more visible options
                PolylineOptions options = new PolylineOptions()
                        .addAll(path)
                        .width(15)  // Increased width
                        .color(Color.BLUE)
                        .geodesic(true)
                        .zIndex(1000);  // Ensure line appears above other map elements

                currentRoute = mMap.addPolyline(options);
                
                // Log success
                Log.d("Route Drawing", "Route drawn successfully with " + path.size() + " points");
            } catch (Exception e) {
                Log.e("Route Error", "Error drawing route: " + e.getMessage(), e);
            }
        });
    }

    private void showRouteOnMap(List<LatLng> path) {
        if (mMap == null || path.isEmpty()) {
            Log.e("Route Error", "Map is null or path is empty");
            return;
        }

        runOnUiThread(() -> {
            try {
                LatLngBounds.Builder builder = new LatLngBounds.Builder();
                for (LatLng point : path) {
                    builder.include(point);
                }
                LatLngBounds bounds = builder.build();

                // Add padding to the bounds
                int padding = 200; // Increased padding for better view
                mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding));
                
                // Log success
                Log.d("Route Camera", "Camera updated to show route");
            } catch (Exception e) {
                Log.e("Route Error", "Error showing route on map: " + e.getMessage(), e);
            }
        });
    }

    private Marker findNearestMarker(LatLng userLocation) {
        Marker nearestMarker = null;
        double minDistance = Double.MAX_VALUE;

        for (Marker marker : dustbinMarkers) {
            double distance = calculateDistance(userLocation, marker.getPosition());
            if (distance < minDistance) {
                minDistance = distance;
                nearestMarker = marker;
            }
        }

        return nearestMarker;
    }

    private double calculateDistance(LatLng point1, LatLng point2) {
        float[] results = new float[1];
        Location.distanceBetween(point1.latitude, point1.longitude,
                point2.latitude, point2.longitude, results);
        return results[0];
    }

    private BitmapDescriptor getBitmapDescriptor() {
        Drawable vectorDrawable = ContextCompat.getDrawable(this, R.drawable.dustbin_marker);
        if (vectorDrawable == null) {
            return BitmapDescriptorFactory.defaultMarker();
        }
        vectorDrawable.setBounds(0, 0, vectorDrawable.getIntrinsicWidth(), vectorDrawable.getIntrinsicHeight());
        Bitmap bitmap = Bitmap.createBitmap(vectorDrawable.getIntrinsicWidth(),
                vectorDrawable.getIntrinsicHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        vectorDrawable.draw(canvas);
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    private void initializeDustbinLocations() {
        // Add all dustbin locations
        dustbinLocations.add(new LatLng(9.885600, 78.079803));
        dustbinLocations.add(new LatLng(9.885197, 78.080797));
        dustbinLocations.add(new LatLng(9.884042, 78.080803));
        dustbinLocations.add(new LatLng(9.883557, 78.080095));
        dustbinLocations.add(new LatLng(9.883191, 78.080355));
        dustbinLocations.add(new LatLng(9.882850, 78.080651));
        dustbinLocations.add(new LatLng(9.883113, 78.081264));
        dustbinLocations.add(new LatLng(9.883188, 78.081981));
        dustbinLocations.add(new LatLng(9.882747, 78.081709));
        dustbinLocations.add(new LatLng(9.882572, 78.081449));
        dustbinLocations.add(new LatLng(9.883052, 78.082427));
        dustbinLocations.add(new LatLng(9.883107, 78.082937));
        dustbinLocations.add(new LatLng(9.883122, 78.083342));
        dustbinLocations.add(new LatLng(9.882894, 78.083232));
        dustbinLocations.add(new LatLng(9.882991, 78.083536));
        dustbinLocations.add(new LatLng(9.882577, 78.083383));
        dustbinLocations.add(new LatLng(9.882623, 78.082988));
        dustbinLocations.add(new LatLng(9.882115, 78.083300));
        dustbinLocations.add(new LatLng(9.882001, 78.082885));
        dustbinLocations.add(new LatLng(9.881858, 78.082941));
        dustbinLocations.add(new LatLng(9.881832, 78.082532));
        dustbinLocations.add(new LatLng(9.882167, 78.081771));
        dustbinLocations.add(new LatLng(9.882092, 78.081325));
        dustbinLocations.add(new LatLng(9.882374, 78.083727));
        dustbinLocations.add(new LatLng(9.882003, 78.083463));
        dustbinLocations.add(new LatLng(9.881600, 78.083448));
        dustbinLocations.add(new LatLng(9.881230, 78.083578));
        dustbinLocations.add(new LatLng(9.880817, 78.083432));
        dustbinLocations.add(new LatLng(9.880462, 78.083024));
        dustbinLocations.add(new LatLng(9.879886, 78.083248));
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        
        // Set map type to satellite
        mMap.setMapType(GoogleMap.MAP_TYPE_SATELLITE);
        
        // Set default location
        LatLng defaultLocation = new LatLng(DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultLocation, 18));
        
        // Add marker for Thiagarajar College
        mMap.addMarker(new MarkerOptions()
                .position(defaultLocation)
                .title("Thiagarajar College of Engineering"));

        // Get the custom dustbin icon
        BitmapDescriptor dustbinIcon = getBitmapDescriptor();

        // Add markers for all dustbin locations with numbered names
        for (int i = 0; i < dustbinLocations.size(); i++) {
            Marker marker = mMap.addMarker(new MarkerOptions()
                    .position(dustbinLocations.get(i))
                    .title("Dustbin " + (i + 1))
                    .snippet("Location " + (i + 1))
                    .icon(dustbinIcon));
            if (marker != null) {
                dustbinMarkers.add(marker);
            }
        }

        // Set marker click listener
        mMap.setOnMarkerClickListener(marker -> {
            // Check if this is a dustbin marker
            if (dustbinMarkers.contains(marker)) {
                // Get user's current location and draw route
                if (checkLocationPermission()) {
                    fusedLocationClient.getLastLocation()
                            .addOnSuccessListener(this, location -> {
                                if (location != null) {
                                    LatLng userLocation = new LatLng(location.getLatitude(), location.getLongitude());
                                    
                                    // Calculate distance
                                    float[] results = new float[1];
                                    Location.distanceBetween(userLocation.latitude, userLocation.longitude,
                                            marker.getPosition().latitude,
                                            marker.getPosition().longitude, results);
                                    int distance = Math.round(results[0]);

                                    // Draw route line
                                    drawDirectRoute(userLocation, marker.getPosition());

                                    // Show distance in toast
                                    Toast.makeText(ScanActivity.this, 
                                            "Distance to " + marker.getTitle() + ": " + distance + " meters",
                                            Toast.LENGTH_LONG).show();

                                    // Reset all markers to default icon
                                    for (Marker m : dustbinMarkers) {
                                        m.setIcon(getBitmapDescriptor());
                                    }

                                    // Highlight selected dustbin
                                    marker.setIcon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN));

                                    // Adjust map to show both points
                                    showBothLocations(userLocation, marker.getPosition());
                                } else {
                                    Toast.makeText(ScanActivity.this, "Unable to get current location",
                                            Toast.LENGTH_SHORT).show();
                                }
                            })
                            .addOnFailureListener(this, e -> Toast.makeText(ScanActivity.this,
                                    "Error getting location: " + e.getMessage(),
                                    Toast.LENGTH_SHORT).show());
                } else {
                    requestLocationPermission();
                }
                return true; // Consume the event
            }
            return false; // Let default handling occur for non-dustbin markers
        });

        // Enable location button if permission is granted
        if (checkLocationPermission()) {
            mMap.setMyLocationEnabled(true);
        } else {
            requestLocationPermission();
        }
    }

    private boolean checkLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                LOCATION_PERMISSION_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                         @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Camera permission is required to scan items",
                        Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (mMap != null) {
                    if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        // TODO: Consider calling
                        //    ActivityCompat#requestPermissions
                        // here to request the missing permissions, and then overriding
                        //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                        //                                          int[] grantResults)
                        // to handle the case where the user grants the permission. See the documentation
                        // for ActivityCompat#requestPermissions for more details.
                        return;
                    }
                    mMap.setMyLocationEnabled(true);
                }
            } else {
                Toast.makeText(this, "Location permission is required to show your current location",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_CODE);
        } else {
            openCamera();
        }
    }

    private void openCamera() {
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        startActivityForResult(cameraIntent, CAMERA_REQUEST_CODE);
    }

    private int generateRandomReward() {
        // Generate a random reward between 10 and 100 points
        return (int) (Math.random() * (100 - 10 + 1)) + 10;
    }

    private void saveRewardPoints(int newPoints) {
        SharedPreferences sharedPreferences = getSharedPreferences("Rewards", MODE_PRIVATE);
        int currentPoints = sharedPreferences.getInt("points", 0);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt("points", currentPoints + newPoints); // Add new points to existing points
        editor.apply();
    }

    private void navigateToRewardsActivity() {
        Intent intent = new Intent(this, RewardsActivity.class);
        startActivity(intent);
    }
}