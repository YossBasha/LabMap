package com.example.labmap;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private int currentLayout = R.layout.activity_sign_in;
    private int profileReturnLayout = R.layout.activity_schedule;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showScreen(R.layout.activity_sign_in);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentLayout == R.layout.activity_sign_in) {
                    finish();
                } else if (currentLayout == R.layout.activity_directory
                        || currentLayout == R.layout.activity_current_requests) {
                    showScreen(R.layout.activity_schedule);
                } else if (currentLayout == R.layout.activity_lab_details) {
                    showScreen(R.layout.activity_directory);
                } else if (currentLayout == R.layout.activity_profile) {
                    showScreen(profileReturnLayout);
                } else {
                    showScreen(R.layout.activity_sign_in);
                }
            }
        });
    }

    private void showScreen(int layout) {
        currentLayout = layout;
        setContentView(layout);
        wireProfileButton();

        if (layout == R.layout.activity_sign_in) {
            click(R.id.signInButton, () -> showScreen(R.layout.activity_schedule));
        } else if (layout == R.layout.activity_schedule) {
            click(R.id.campusDirectoryButton, () -> showScreen(R.layout.activity_directory));
            click(R.id.currentRequestsButton, () -> showScreen(R.layout.activity_current_requests));
        } else if (layout == R.layout.activity_directory) {
            click(R.id.backButton, () -> showScreen(R.layout.activity_schedule));
            click(R.id.labACard, () -> showScreen(R.layout.activity_lab_details));
            click(R.id.currentRequestsButton, () -> showScreen(R.layout.activity_current_requests));
        } else if (layout == R.layout.activity_lab_details) {
            click(R.id.backButton, () -> showScreen(R.layout.activity_directory));
            click(R.id.requestReservationButton, this::showRequestSentDialog);
        } else if (layout == R.layout.activity_current_requests) {
            click(R.id.backToDirectoryButton, () -> showScreen(R.layout.activity_directory));
            click(R.id.cancelRequestButton, () ->
                    Toast.makeText(this, "Request cancelled", Toast.LENGTH_SHORT).show());
        } else if (layout == R.layout.activity_profile) {
            click(R.id.backButton, () -> showScreen(profileReturnLayout));
            click(R.id.signOutButton, () -> showScreen(R.layout.activity_sign_in));
            configureReminderSpinner();
        }
    }

    private void wireProfileButton() {
        View profile = findViewById(R.id.profileButton);
        if (profile != null && currentLayout != R.layout.activity_profile) {
            profile.setOnClickListener(view -> {
                profileReturnLayout = currentLayout;
                showScreen(R.layout.activity_profile);
            });
        }
    }

    private void click(int id, Runnable action) {
        View view = findViewById(id);
        if (view != null) {
            view.setOnClickListener(ignored -> action.run());
        }
    }

    private void configureReminderSpinner() {
        Spinner spinner = findViewById(R.id.reminderSpinner);
        if (spinner == null) return;

        String[] options = {"15 mins before", "30 mins before", "1 hour before"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, options);
        spinner.setAdapter(adapter);
        spinner.setSelection(1);
    }

    private void showRequestSentDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_request_sent);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }
        Button done = dialog.findViewById(R.id.doneButton);
        done.setOnClickListener(view -> dialog.dismiss());
        dialog.show();
    }
}
