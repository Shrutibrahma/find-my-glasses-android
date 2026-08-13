package com.example.findmyglasses_v2;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MailActivity extends AppCompatActivity {

    private static final String PREFERENCES_FILE = "com.example.findmyglasses_v2.preferences";
    private static final String EMAIL_KEY = "email_key";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences sharedPreferences = getSharedPreferences(PREFERENCES_FILE, MODE_PRIVATE);
        String savedEmail = sharedPreferences.getString(EMAIL_KEY, null);
        if (savedEmail != null) {
            // If email is already saved, redirect to MainActivity
            redirectToMainActivity(savedEmail);
            return;
        }

        setContentView(R.layout.activity_mail);

        EditText editTextEmail = findViewById(R.id.editTextEmail);
        Button buttonSave = findViewById(R.id.buttonSave);

        buttonSave.setOnClickListener(v -> {
            String email = editTextEmail.getText().toString();
            if (email != null && isValidEmail(email)) {
                checkEmailExists(email);
            } else {
                editTextEmail.setError("Invalid email address");
                Toast.makeText(MailActivity.this, "Please enter a valid email", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveEmail(String email) {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFERENCES_FILE, MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString(EMAIL_KEY, email);
        editor.apply();
    }

    private void saveEmailToFirebase(String email) {
        DatabaseReference myRef = FirebaseDatabase.getInstance().getReference("devices").child(email.replace(".", "_"));
        DeviceModel device = new DeviceModel();
        device.setDeviceId("device123");
        device.setStatus("found");
        device.setPhone_status("found");
        device.setTimestamp(System.currentTimeMillis());
        myRef.setValue(device);
    }

    private void redirectToMainActivity(String email) {
        Intent intent = new Intent(MailActivity.this, MainActivity.class);
        intent.putExtra("email", email);
        startActivity(intent);
        finish();
    }

    public boolean isValidEmail(String email) {
        String emailRegex = "^[A-Za-z0-9+_.-]+@(.+)$";
        Pattern pattern = Pattern.compile(emailRegex);
        Matcher matcher = pattern.matcher(email);
        return matcher.matches();
    }

    private void checkEmailExists(String email) {
        DatabaseReference myRef = FirebaseDatabase.getInstance().getReference("devices").child(email.replace(".", "_"));
        myRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    // Email exists, proceed without error
                    saveEmail(email);
                    Toast.makeText(MailActivity.this, "Connecting to existing email", Toast.LENGTH_SHORT).show();
                } else {
                    saveEmail(email);
                    saveEmailToFirebase(email);
                    Toast.makeText(MailActivity.this, "Email saved", Toast.LENGTH_SHORT).show();
                }
                redirectToMainActivity(email);
            }

            @Override
            public void onCancelled(DatabaseError databaseError) {
                Toast.makeText(MailActivity.this, "Error checking email", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
