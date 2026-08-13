package com.example.findmyglasses_v2;

import android.util.Log;
import androidx.annotation.NonNull;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

public class FirebaseHelper {
    private ValueEventListener valueEventListener;

    public void listenForDeviceChanges(DatabaseReference myRef) {
        valueEventListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                try {
                    DeviceModel device = snapshot.getValue(DeviceModel.class);
                    if (device != null) {
                        Log.d("FirebaseHelper", "DeviceModel: " + device.getDeviceId() + ", " + device.getStatus() + ", " + device.getTimestamp());
                        // Process the device data
                    } else {
                        Log.d("FirebaseHelper", "DeviceModel is null");
                    }
                } catch (Exception e) {
                    Log.e("FirebaseHelper", "Failed to convert snapshot to DeviceModel", e);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("FirebaseHelper", "Error: " + error.getMessage());
            }
        };
        myRef.addValueEventListener(valueEventListener);
    }

    public void stopListeningForDeviceChanges(DatabaseReference myRef) {
        if (valueEventListener != null) {
            myRef.removeEventListener(valueEventListener);
        }
    }
}

