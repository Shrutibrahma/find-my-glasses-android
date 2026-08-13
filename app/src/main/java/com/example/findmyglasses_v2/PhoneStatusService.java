package com.example.findmyglasses_v2;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class PhoneStatusService extends Service {
    private static final String CHANNEL_ID = "PhoneStatusServiceChannel";
    private DatabaseReference myRef;
    private MediaPlayer mediaPlayer;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("PhoneStatusService", "Service onCreate called");

        // Initialize the DatabaseReference
        String email = getSharedPreferences("com.example.findmyglasses_v2.preferences", MODE_PRIVATE)
                .getString("email_key", null);
        if (email != null) {
            myRef = FirebaseDatabase.getInstance().getReference("devices").child(email.replace(".", "_"));
        } else {
            stopSelf();
            return;
        }

        // Initialize MediaPlayer
        mediaPlayer = MediaPlayer.create(this, R.raw.beep); // Ensure R.raw.beep exists
        mediaPlayer.setLooping(true);

        // Listen for changes in phone status
        myRef.child("phone_status").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String phoneStatus = snapshot.getValue(String.class);
                Log.d("PhoneStatusService", "Phone status changed: " + phoneStatus);
                handlePhoneStatusChange(phoneStatus);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.d("PhoneStatusService", "Error: " + error.getMessage());
            }
        });

        createNotificationChannel();
        startForeground(1, createNotification());
    }
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        Intent restartServiceIntent = new Intent(getApplicationContext(), this.getClass());
        restartServiceIntent.setPackage(getPackageName());

        int flags = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ? PendingIntent.FLAG_IMMUTABLE : PendingIntent.FLAG_ONE_SHOT;
        PendingIntent restartServicePendingIntent = PendingIntent.getService(getApplicationContext(), 1, restartServiceIntent, flags);

        AlarmManager alarmService = (AlarmManager) getApplicationContext().getSystemService(Context.ALARM_SERVICE);
        alarmService.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 1000, restartServicePendingIntent);

        super.onTaskRemoved(rootIntent);
    }

    private void handlePhoneStatusChange(String status) {
        if ("lost".equals(status)) {
            playSound();
        } else if ("found".equals(status)) {
            stopSound();
        }
    }

    private void playSound() {
        if (!mediaPlayer.isPlaying()) {
            mediaPlayer.start();
            Log.d("PhoneStatusService", "Playing sound");
        }
    }

    private void stopSound() {
        if (mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            mediaPlayer.seekTo(0); // Rewind to the beginning
            Log.d("PhoneStatusService", "Stopping sound");
        }
    }

    private Notification createNotification() {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Find My Glasses")
                .setContentText("Monitoring phone status")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Phone Status Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
        }
        Log.d("PhoneStatusService", "Service onDestroy called");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
