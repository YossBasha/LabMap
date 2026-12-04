package com.example.labmap;

import android.app.Dialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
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
            setupDirectoryScreen();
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

    private void setupDirectoryScreen() {
        click(R.id.backButton, () -> showScreen(R.layout.activity_schedule));
        click(R.id.currentRequestsButton, () -> showScreen(R.layout.activity_current_requests));

        click(R.id.chipGround, () -> selectFloor(0));
        click(R.id.chipFloor1, () -> selectFloor(1));
        click(R.id.chipFloor2, () -> selectFloor(2));
        click(R.id.chipFloor3, () -> selectFloor(3));
        click(R.id.chipFloor4, () -> selectFloor(4));

        int[] cardIds = {
                R.id.hall1Card, R.id.hall2Card, R.id.hall3Card, R.id.auditorium1Card,
                R.id.labACard, R.id.lab1Card, R.id.lab2Card,
                R.id.auditorium2Card, R.id.labBCard, R.id.lab3Card, R.id.lab4Card,
                R.id.auditorium3Card, R.id.labCCard, R.id.lab5Card, R.id.lab6Card,
                R.id.labDCard, R.id.lab7Card, R.id.lab8Card
        };
        for (int id : cardIds) {
            click(id, () -> showScreen(R.layout.activity_lab_details));
        }
    }

    private void selectFloor(int floorIndex) {
        int[] chipIds = {R.id.chipGround, R.id.chipFloor1, R.id.chipFloor2, R.id.chipFloor3, R.id.chipFloor4};
        int[] layoutIds = {R.id.groundFloorLayout, R.id.floor1Layout, R.id.floor2Layout, R.id.floor3Layout, R.id.floor4Layout};

        for (int i = 0; i < 5; i++) {
            TextView chip = findViewById(chipIds[i]);
            View layout = findViewById(layoutIds[i]);

            if (chip != null) {
                if (i == floorIndex) {
                    chip.setBackgroundResource(R.drawable.bg_chip_selected);
                    chip.setTextColor(getResources().getColor(R.color.labmap_lime_ink, getTheme()));
                    chip.setTypeface(null, Typeface.BOLD);
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip);
                    chip.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                    chip.setTypeface(null, Typeface.NORMAL);
                }
            }

            if (layout != null) {
                layout.setVisibility(i == floorIndex ? View.VISIBLE : View.GONE);
            }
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
        if (done != null) {
            done.setOnClickListener(view -> dialog.dismiss());
        }
        dialog.show();
    }
}
