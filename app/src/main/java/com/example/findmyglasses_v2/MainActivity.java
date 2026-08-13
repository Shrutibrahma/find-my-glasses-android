package com.example.findmyglasses_v2;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;

import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;

import android.view.View;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private Button btnFindDevice;
    private Button btnDeviceFound;
    private TextToSpeech tts;
    private DatabaseReference myRef;
    private MediaPlayer mediaPlayer;
    private String email;
    private SpeechRecognizer speechRecognizer;
    private Intent speechRecognizerIntent;
    private boolean isSpeechRecognizerBusy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        // Initialize the DatabaseReference
        Intent intent = getIntent();
        email = intent.getStringExtra("email");
        if (email == null) {
            SharedPreferences sharedPreferences = getSharedPreferences("com.example.findmyglasses_v2.preferences", MODE_PRIVATE);
            email = sharedPreferences.getString("email_key", null);
        }
        if (email == null) {
            // Redirect to MailActivity if email is not available
            Intent mailIntent = new Intent(MainActivity.this, MailActivity.class);
            startActivity(mailIntent);
            finish();
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }

        // Save the email to SharedPreferences for later use
        SharedPreferences sharedPreferences = getSharedPreferences("com.example.findmyglasses_v2.preferences", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("email_key", email);
        editor.apply();

        // Initialize the DatabaseReference with email
        myRef = FirebaseDatabase.getInstance().getReference("devices").child(email.replace(".", "_"));

        // Initialize the buttons
        btnFindDevice = findViewById(R.id.btn_find_device);
        btnDeviceFound = findViewById(R.id.btn_device_found);

        Intent serviceIntent = new Intent(this, PhoneStatusService.class);
        serviceIntent.putExtra("email", email);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        // Initialize TextToSpeech
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
            } else {
                Log.e("MainActivity", "TTS initialization failed");
            }
        });
        // Set up the click listener for "Find My Device" button
        btnFindDevice.setOnClickListener(v -> {
            updateDeviceStatus("lost");
            speak("Searching for device");
        });

// Set up the click listener for "Device Found" button
        btnDeviceFound.setOnClickListener(v -> {
            updateDeviceStatus("found");
            speak("Device found");
        });

        // Initialize Speech Recognizer
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechRecognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speechRecognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                Log.d("MainActivity", "Ready for speech");
            }

            @Override
            public void onBeginningOfSpeech() {
                Log.d("MainActivity", "Speech started");
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
                Log.d("MainActivity", "Speech ended");
                speechRecognizer.startListening(speechRecognizerIntent); // Restart listening
            }

            @Override
            public void onError(int error) {
                Log.d("MainActivity", "Error: " + error);
                speechRecognizer.startListening(speechRecognizerIntent); // Restart listening on error
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null) {
                    for (String result : matches) {
                        if (result.equalsIgnoreCase("find my glasses")) {
                            btnFindDevice.performClick();
                        } else if (result.equalsIgnoreCase("found my glasses")) {
                            btnDeviceFound.performClick();
                        }
                    }
                }
                speechRecognizer.startListening(speechRecognizerIntent); // Restart listening on results
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
            }

            @Override
            public void onEvent(int eventType, Bundle params) {
            }
        });

        // Start listening for speech
        speechRecognizer.startListening(speechRecognizerIntent);

        // Set up the click listener for "Find My Device" button
        btnFindDevice.setOnClickListener(v -> {
            updateDeviceStatus("lost");
            speak("Finding device");
        });

        // Set up the click listener for "Device Found" button
        btnDeviceFound.setOnClickListener(v -> {
            updateDeviceStatus("found");
            speak("Device found");
        });

        // Add a value event listener
        myRef.child("status").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String phoneStatus = snapshot.getValue(String.class);
                Log.d("MainActivity", "Phone status changed: " + phoneStatus);
                if ("lost".equals(phoneStatus)) {
                    startBeeping();
                } else if ("found".equals(phoneStatus)) {
                    stopBeeping();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.d("MainActivity", "Error: " + error.getMessage());
            }
        });
    }

    private void startBeeping() {
        if (mediaPlayer != null && !mediaPlayer.isPlaying()) {
            mediaPlayer.start();
        }
    }

    private void stopBeeping() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            mediaPlayer.seekTo(0);
        }
    }

    public void updateDeviceStatus(String status) {
        myRef.child("status").setValue(status)
                .addOnSuccessListener(aVoid -> Log.d("MainActivity", "Device status updated to " + status))
                .addOnFailureListener(e -> Log.d("MainActivity", "Failed to save device status: " + e.getMessage()));
    }

    private void speak(String text) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (speechRecognizer != null) {
            speechRecognizer.stopListening();
            speechRecognizer.cancel();
            speechRecognizer.destroy();
        }
        super.onDestroy();
    }



    public void onError(int error) {
        if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
            isSpeechRecognizerBusy = true;
        } else {
            isSpeechRecognizerBusy = false;
            // Restart listening on other errors
            startListening();
        }
    }

    private void startListening() {
        if (!isSpeechRecognizerBusy && speechRecognizer != null) {
            speechRecognizer.startListening(speechRecognizerIntent);
        }
    }
}