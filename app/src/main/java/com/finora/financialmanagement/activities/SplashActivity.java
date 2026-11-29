package com.finora.financialmanagement.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.database.DatabaseHelper;
import com.finora.financialmanagement.models.UserProfile;
import com.finora.financialmanagement.utils.ThemeHelper;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            UserProfile profile = db.getProfile();

            Intent intent;
            if (profile.isPinEnabled() && profile.getPinCode() != null && !profile.getPinCode().isEmpty()) {
                intent = new Intent(SplashActivity.this, PinLockActivity.class);
            } else {
                intent = new Intent(SplashActivity.this, MainActivity.class);
            }
            startActivity(intent);
            finish();
        }, 1200);
    }
}
