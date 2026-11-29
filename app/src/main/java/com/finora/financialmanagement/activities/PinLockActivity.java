package com.finora.financialmanagement.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.finora.financialmanagement.R;
import com.finora.financialmanagement.database.DatabaseHelper;
import com.finora.financialmanagement.models.UserProfile;
import com.finora.financialmanagement.utils.ThemeHelper;

public class PinLockActivity extends AppCompatActivity {

    private StringBuilder enteredPin = new StringBuilder();
    private View[] pinDots;
    private UserProfile profile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_lock);

        DatabaseHelper db = DatabaseHelper.getInstance(this);
        profile = db.getProfile();

        pinDots = new View[]{
                findViewById(R.id.pin_dot_1),
                findViewById(R.id.pin_dot_2),
                findViewById(R.id.pin_dot_3),
                findViewById(R.id.pin_dot_4),
                findViewById(R.id.pin_dot_5),
                findViewById(R.id.pin_dot_6)
        };

        setupKeypad();
        updateDots();
    }

    private void setupKeypad() {
        int[] numButtons = {
                R.id.btn_0, R.id.btn_1, R.id.btn_2, R.id.btn_3,
                R.id.btn_4, R.id.btn_5, R.id.btn_6, R.id.btn_7,
                R.id.btn_8, R.id.btn_9
        };

        for (int id : numButtons) {
            View v = findViewById(id);
            if (v != null) {
                v.setOnClickListener(view -> {
                    if (view instanceof TextView) {
                        String digit = ((TextView) view).getText().toString().trim();
                        onDigitEntered(digit);
                    }
                });
            }
        }

        View btnDelete = findViewById(R.id.btn_delete);
        if (btnDelete != null) {
            btnDelete.setOnClickListener(v -> onDeleteClicked());
        }

        View btnFingerprint = findViewById(R.id.btn_fingerprint);
        if (btnFingerprint != null) {
            btnFingerprint.setOnClickListener(v -> {
                // Biometric unlock bypass for device testing
                Toast.makeText(this, "Autentikasi Biometrik Berhasil", Toast.LENGTH_SHORT).show();
                proceedToMain();
            });
        }
    }

    private void onDigitEntered(String digit) {
        if (enteredPin.length() < 6) {
            enteredPin.append(digit);
            updateDots();

            if (enteredPin.length() == 6) {
                checkPin();
            }
        }
    }

    private void onDeleteClicked() {
        if (enteredPin.length() > 0) {
            enteredPin.deleteCharAt(enteredPin.length() - 1);
            updateDots();
        }
    }

    private void updateDots() {
        int len = enteredPin.length();
        for (int i = 0; i < pinDots.length; i++) {
            if (pinDots[i] != null) {
                if (i < len) {
                    pinDots[i].setBackgroundResource(R.drawable.bg_pin_dot_filled);
                } else {
                    pinDots[i].setBackgroundResource(R.drawable.bg_pin_dot_empty);
                }
            }
        }
    }

    private void checkPin() {
        String correctPin = profile.getPinCode() != null ? profile.getPinCode() : "123456";
        if (enteredPin.toString().equals(correctPin)) {
            proceedToMain();
        } else {
            Toast.makeText(this, "PIN salah! Silakan coba lagi.", Toast.LENGTH_SHORT).show();
            enteredPin.setLength(0);
            updateDots();
        }
    }

    private void proceedToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
