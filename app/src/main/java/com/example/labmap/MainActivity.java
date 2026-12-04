package com.example.labmap;

import android.app.Dialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.labmap.model.InstructorInfo;
import com.example.labmap.model.ReservationRequest;
import com.example.labmap.model.Room;
import com.example.labmap.model.ScheduleUpdate;
import com.example.labmap.model.Subject;
import com.example.labmap.model.TimeSlot;
import com.example.labmap.repository.LabRepository;
import com.example.labmap.repository.StudentRepository;
import com.example.labmap.utils.UserManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    private int currentLayout = R.layout.activity_sign_in;
    private int profileReturnLayout = R.layout.activity_schedule;

    private String selectedSignInRole = UserManager.ROLE_STUDENT;
    private int selectedSignInYear = 2;

    private int selectedFloorIndex = 1;
    private Room selectedRoom;
    private String selectedDay = "Monday";
    private TimeSlot selectedSlot;

    private boolean filterAvailableOnly = false;
    private String searchQuery = "";

    private int selectedSubjectYear = 2;
    private String subjectSearchQuery = "";

    private int adminSelectedTab = 0; // 0 = Pending, 1 = All History, 2 = Room Status

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        selectedRoom = LabRepository.getInstance().getRoomById("lab_a");

        if (UserManager.isLoggedIn(this)) {
            showScreen(R.layout.activity_schedule);
        } else {
            showScreen(R.layout.activity_sign_in);
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentLayout == R.layout.activity_sign_in) {
                    finish();
                } else if (currentLayout == R.layout.activity_directory
                        || currentLayout == R.layout.activity_current_requests
                        || currentLayout == R.layout.activity_subject_directory
                        || currentLayout == R.layout.activity_admin_dashboard) {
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
            setupSignInScreen();
        } else if (layout == R.layout.activity_schedule) {
            setupScheduleScreen();
        } else if (layout == R.layout.activity_directory) {
            setupDirectoryScreen();
        } else if (layout == R.layout.activity_lab_details) {
            setupLabDetailsScreen();
        } else if (layout == R.layout.activity_current_requests) {
            setupCurrentRequestsScreen();
        } else if (layout == R.layout.activity_profile) {
            setupProfileScreen();
        } else if (layout == R.layout.activity_subject_directory) {
            setupSubjectDirectoryScreen();
        } else if (layout == R.layout.activity_admin_dashboard) {
            setupAdminDashboardScreen();
        }
    }

    // SIGN IN SCREEN
    private void setupSignInScreen() {
        EditText emailInput = findViewById(R.id.emailInput);
        EditText passwordInput = findViewById(R.id.passwordInput);
        View yearSelector = findViewById(R.id.yearSelectorLayout);

        TextView chipRoleStudent = findViewById(R.id.chipRoleStudent);
        TextView chipRoleInstructor = findViewById(R.id.chipRoleInstructor);
        TextView chipRoleAdmin = findViewById(R.id.chipRoleAdmin);

        if (chipRoleStudent != null && chipRoleInstructor != null && chipRoleAdmin != null) {
            chipRoleStudent.setOnClickListener(v -> {
                selectedSignInRole = UserManager.ROLE_STUDENT;
                chipRoleStudent.setBackgroundResource(R.drawable.bg_chip_selected);
                chipRoleStudent.setTextColor(getResources().getColor(R.color.labmap_lime_ink, getTheme()));
                chipRoleInstructor.setBackgroundResource(R.drawable.bg_chip);
                chipRoleInstructor.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                chipRoleAdmin.setBackgroundResource(R.drawable.bg_chip);
                chipRoleAdmin.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                if (yearSelector != null) yearSelector.setVisibility(View.VISIBLE);
                if (emailInput != null) emailInput.setText("alex.morgan@fci.kfs.edu.eg");
            });

            chipRoleInstructor.setOnClickListener(v -> {
                selectedSignInRole = UserManager.ROLE_INSTRUCTOR;
                chipRoleInstructor.setBackgroundResource(R.drawable.bg_chip_selected);
                chipRoleInstructor.setTextColor(getResources().getColor(R.color.labmap_lime_ink, getTheme()));
                chipRoleStudent.setBackgroundResource(R.drawable.bg_chip);
                chipRoleStudent.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                chipRoleAdmin.setBackgroundResource(R.drawable.bg_chip);
                chipRoleAdmin.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                if (yearSelector != null) yearSelector.setVisibility(View.GONE);
                if (emailInput != null) emailInput.setText("instructor.acc_example@fci.kfs.edu.eg");
            });

            chipRoleAdmin.setOnClickListener(v -> {
                selectedSignInRole = UserManager.ROLE_ADMIN;
                chipRoleAdmin.setBackgroundResource(R.drawable.bg_chip_selected);
                chipRoleAdmin.setTextColor(getResources().getColor(R.color.labmap_lime_ink, getTheme()));
                chipRoleStudent.setBackgroundResource(R.drawable.bg_chip);
                chipRoleStudent.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                chipRoleInstructor.setBackgroundResource(R.drawable.bg_chip);
                chipRoleInstructor.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                if (yearSelector != null) yearSelector.setVisibility(View.GONE);
                if (emailInput != null) emailInput.setText("admin@fci.kfs.edu.eg");
            });
        }

        // Year level selector chips for students
        click(R.id.chipSignInYear1, () -> selectSignInYear(1));
        click(R.id.chipSignInYear2, () -> selectSignInYear(2));
        click(R.id.chipSignInYear3, () -> selectSignInYear(3));
        click(R.id.chipSignInYear4, () -> selectSignInYear(4));

        if (emailInput != null) {
            emailInput.setText(UserManager.getUserEmail(this));
        }

        click(R.id.signInButton, () -> {
            String email = emailInput != null ? emailInput.getText().toString().trim() : "";
            String pass = passwordInput != null ? passwordInput.getText().toString().trim() : "";

            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Please enter your email and password", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!email.contains("@")) {
                Toast.makeText(this, "Please enter a valid university email address", Toast.LENGTH_SHORT).show();
                return;
            }

            if (UserManager.ROLE_STUDENT.equals(selectedSignInRole)) {
                String studentId = "202401" + selectedSignInYear + "89";
                UserManager.loginStudent(this, email, selectedSignInYear, studentId);
            } else if (UserManager.ROLE_ADMIN.equals(selectedSignInRole)) {
                UserManager.loginAdmin(this, email);
            } else {
                UserManager.loginInstructor(this, email);
            }

            Toast.makeText(this, "Sign in successful", Toast.LENGTH_SHORT).show();
            showScreen(R.layout.activity_schedule);
        });

        click(R.id.forgotPasswordButton, () ->
                Toast.makeText(this, "Password reset instructions sent to your email", Toast.LENGTH_SHORT).show());

        Runnable biometricAction = () -> {
            Toast.makeText(this, "Biometric authentication successful", Toast.LENGTH_SHORT).show();
            if (UserManager.ROLE_STUDENT.equals(selectedSignInRole)) {
                UserManager.loginStudent(this, "alex.morgan@fci.kfs.edu.eg", selectedSignInYear, "202401" + selectedSignInYear + "89");
            } else if (UserManager.ROLE_ADMIN.equals(selectedSignInRole)) {
                UserManager.loginAdmin(this, "admin@fci.kfs.edu.eg");
            } else {
                UserManager.loginInstructor(this, "instructor.acc_example@fci.kfs.edu.eg");
            }
            showScreen(R.layout.activity_schedule);
        };

        click(R.id.fingerprintButton, biometricAction);
        click(R.id.faceLoginButton, biometricAction);
    }

    private void selectSignInYear(int year) {
        selectedSignInYear = year;
        int[] chipIds = {R.id.chipSignInYear1, R.id.chipSignInYear2, R.id.chipSignInYear3, R.id.chipSignInYear4};
        for (int i = 0; i < 4; i++) {
            TextView chip = findViewById(chipIds[i]);
            if (chip != null) {
                if ((i + 1) == year) {
                    chip.setBackgroundResource(R.drawable.bg_chip_selected);
                    chip.setTextColor(getResources().getColor(R.color.labmap_lime_ink, getTheme()));
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip);
                    chip.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                }
            }
        }
        EditText emailInput = findViewById(R.id.emailInput);
        if (emailInput != null && UserManager.ROLE_STUDENT.equals(selectedSignInRole)) {
            emailInput.setText("student.y" + year + "@fci.kfs.edu.eg");
        }
    }

    // SCHEDULE SCREEN
    private void setupScheduleScreen() {
        boolean isStudent = UserManager.isStudent(this);
        boolean isAdmin = UserManager.isAdmin(this);
        int yearLevel = UserManager.getStudentYearLevel(this);

        TextView title = findViewById(R.id.scheduleTitleText);
        TextView subtitle = findViewById(R.id.scheduleSubtitleText);
        TextView section = findViewById(R.id.scheduleSectionText);

        if (isAdmin) {
            if (title != null) title.setText("My schedule");
            if (subtitle != null) subtitle.setText("Department Head • Review requests & manage lab schedules.");
            if (section != null) section.setText("WEEKLY VIEW · DEPARTMENT OVERVIEW");
        } else if (isStudent) {
            if (title != null) title.setText("My schedule");
            if (subtitle != null) subtitle.setText("Your Year " + yearLevel + " Computer Science schedule at a glance.");
            if (section != null) section.setText("WEEKLY VIEW · YEAR " + yearLevel + " SCHEDULE");
        } else {
            if (title != null) title.setText("My schedule");
            if (subtitle != null) subtitle.setText("Your teaching week at a glance.");
            if (section != null) section.setText("WEEKLY VIEW · INSTRUCTOR SCHEDULE");
        }

        // Reschedule Alert Notification Card
        View alertCard = findViewById(R.id.rescheduleAlertCard);
        TextView alertText = findViewById(R.id.rescheduleAlertText);
        TextView alertTime = findViewById(R.id.rescheduleAlertTime);

        if (isStudent && alertCard != null && alertText != null && alertTime != null) {
            List<ScheduleUpdate> updates = StudentRepository.getInstance().getScheduleUpdatesForYear(yearLevel);
            if (!updates.isEmpty()) {
                ScheduleUpdate update = updates.get(0);
                alertText.setText(update.getMessage());
                alertTime.setText(update.getTimestamp());
                alertCard.setVisibility(View.VISIBLE);
                alertCard.setOnClickListener(v ->
                        Toast.makeText(this, "Schedule update for " + update.getSubjectName(), Toast.LENGTH_SHORT).show());
            } else {
                alertCard.setVisibility(View.GONE);
            }
        } else if (alertCard != null) {
            alertCard.setVisibility(View.GONE);
        }

        // Populate Timetable Cells
        renderTimetableGrid(isStudent, yearLevel);

        // Populate Enrolled Courses list
        renderEnrolledCourses(isStudent, yearLevel);

        // Buttons
        click(R.id.subjectInstructorsButton, () -> {
            selectedSubjectYear = isStudent ? yearLevel : 2;
            showScreen(R.layout.activity_subject_directory);
        });

        click(R.id.campusDirectoryButton, () -> showScreen(R.layout.activity_directory));

        Button currentRequestsButton = findViewById(R.id.currentRequestsButton);
        if (currentRequestsButton != null) {
            if (!isStudent && !isAdmin) {
                currentRequestsButton.setVisibility(View.VISIBLE);
                int activeCount = LabRepository.getInstance().getActiveRequestCount();
                if (activeCount > 0) {
                    currentRequestsButton.setText(String.format(Locale.US, "Current requests (%d)", activeCount));
                } else {
                    currentRequestsButton.setText("Current requests");
                }
                currentRequestsButton.setOnClickListener(v -> showScreen(R.layout.activity_current_requests));
            } else {
                currentRequestsButton.setVisibility(View.GONE);
            }
        }

        Button adminDashboardButton = findViewById(R.id.adminDashboardButton);
        if (adminDashboardButton != null) {
            if (isAdmin) {
                adminDashboardButton.setVisibility(View.VISIBLE);
                adminDashboardButton.setOnClickListener(v -> showScreen(R.layout.activity_admin_dashboard));
            } else {
                adminDashboardButton.setVisibility(View.GONE);
            }
        }
    }

    private void renderTimetableGrid(boolean isStudent, int yearLevel) {
        int[] cellIds = {
                R.id.cell_sun_1, R.id.cell_sun_2, R.id.cell_sun_3, R.id.cell_sun_4, R.id.cell_sun_5,
                R.id.cell_mon_1, R.id.cell_mon_2, R.id.cell_mon_3, R.id.cell_mon_4, R.id.cell_mon_5,
                R.id.cell_tue_1, R.id.cell_tue_2, R.id.cell_tue_3, R.id.cell_tue_4, R.id.cell_tue_5,
                R.id.cell_wed_1, R.id.cell_wed_2, R.id.cell_wed_3, R.id.cell_wed_4, R.id.cell_wed_5
        };

        String[] values;
        if (isStudent) {
            if (yearLevel == 1) {
                values = new String[]{
                        "PF\nLab A\nSec1", "—", "—", "DL\nHall 1\nAll", "PF\nLab 1\nSec2",
                        "—", "PF\nAud 1\nAll", "—", "—", "—",
                        "DL\nLab 2\nSec1", "—", "—", "—", "—",
                        "—", "—", "DL\nLab A\nSec2", "—", "—"
                };
            } else if (yearLevel == 3) {
                values = new String[]{
                        "OS\nLab 5\nSec1", "—", "—", "OS\nAud 3\nAll", "—",
                        "—", "DB\nHall 2\nAll", "—", "DB\nLab C\nSec1", "—",
                        "OS\nLab 5\nSec2", "—", "—", "—", "—",
                        "—", "CN\nAud 2\nAll", "—", "CN\nLab B\nSec1", "CN\nLab 2\nSec2"
                };
            } else if (yearLevel == 4) {
                values = new String[]{
                        "SEC\nAud 1\nAll", "—", "—", "—", "—",
                        "—", "AI\nAud 3\nAll", "—", "—", "—",
                        "AI\nLab B\nSec1", "—", "—", "—", "—",
                        "—", "—", "SEC\nLab 5\nSec1", "—", "—"
                };
            } else {
                values = new String[]{
                        "CA\nLab 4\nSec1", "—", "—", "CA\nLab D\nSec3", "CA\nLab 3\nSec2",
                        "—", "OR\nHall 3\nAll", "—", "DS\nLab B\nSec1", "—",
                        "CA\nHall 1\nSec2", "—", "DS\nAud 2\nAll", "—", "—",
                        "—", "—", "—", "—", "—"
                };
            }
        } else {
            values = new String[]{
                    "CA\nLab 4\nSec1 IT", "—", "—", "CA\nLab D\nSec3 CS", "CA\nLab 3\nSec3 IT",
                    "—", "OR\nHall 3\nAll IT", "—", "—", "—",
                    "CA\nHall 1\nSec2 IT", "—", "—", "—", "—",
                    "—", "—", "—", "—", "—"
            };
        }

        for (int i = 0; i < cellIds.length; i++) {
            TextView cell = findViewById(cellIds[i]);
            if (cell != null) {
                cell.setText(values[i]);
                if (values[i].contains("CA") || values[i].contains("PF") || values[i].contains("CN")) {
                    cell.setBackgroundResource(R.drawable.bg_badge_green);
                    cell.setTextColor(getResources().getColor(R.color.labmap_lime, getTheme()));
                } else if (values[i].contains("OR") || values[i].contains("DL") || values[i].contains("OS")) {
                    cell.setBackgroundResource(R.drawable.bg_badge_violet);
                    cell.setTextColor(getResources().getColor(R.color.labmap_violet, getTheme()));
                } else if (values[i].contains("DS") || values[i].contains("AI") || values[i].contains("SEC")) {
                    cell.setBackgroundResource(R.drawable.bg_badge_orange);
                    cell.setTextColor(getResources().getColor(R.color.labmap_orange, getTheme()));
                } else {
                    cell.setBackgroundResource(android.R.color.transparent);
                    cell.setTextColor(getResources().getColor(R.color.labmap_text_soft, getTheme()));
                }
            }
        }
    }

    private void renderEnrolledCourses(boolean isStudent, int yearLevel) {
        LinearLayout container = findViewById(R.id.coursesContainer);
        if (container == null) return;
        container.removeAllViews();

        List<Subject> subjects = StudentRepository.getInstance().getSubjectsForYear(isStudent ? yearLevel : 2);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (Subject subject : subjects) {
            View row = inflater.inflate(android.R.layout.simple_list_item_2, container, false);
            TextView text1 = row.findViewById(android.R.id.text1);
            TextView text2 = row.findViewById(android.R.id.text2);

            if (text1 != null) {
                text1.setText(subject.getCode() + " • " + subject.getName());
                text1.setTextColor(getResources().getColor(R.color.labmap_text, getTheme()));
                text1.setTypeface(null, Typeface.BOLD);
                text1.setTextSize(14);
            }
            if (text2 != null) {
                text2.setText("Lecture: " + subject.getLectureHall() + " | Instructors: " + subject.getInstructors().size());
                text2.setTextColor(getResources().getColor(R.color.labmap_text_soft, getTheme()));
                text2.setTextSize(12);
            }
            container.addView(row);
        }
    }

    // ADMIN DASHBOARD SCREEN
    private void setupAdminDashboardScreen() {
        click(R.id.adminBackToScheduleButton, () -> showScreen(R.layout.activity_schedule));

        TextView statPending = findViewById(R.id.statPendingText);
        TextView statConflicts = findViewById(R.id.statConflictsText);
        TextView statAvailable = findViewById(R.id.statAvailableRoomsText);

        if (statPending != null) {
            statPending.setText(String.format(Locale.US, "%02d", LabRepository.getInstance().getPendingCount()));
        }
        if (statConflicts != null) {
            statConflicts.setText(String.format(Locale.US, "%02d", LabRepository.getInstance().getConflictsCount()));
        }
        if (statAvailable != null) {
            statAvailable.setText(LabRepository.getInstance().getAvailableRoomsCount() + "/18");
        }

        // Admin Tab Chips
        click(R.id.chipTabPending, () -> selectAdminTab(0));
        click(R.id.chipTabAll, () -> selectAdminTab(1));
        click(R.id.chipTabManageSchedule, () -> selectAdminTab(2));

        selectAdminTab(adminSelectedTab);
    }

    private void selectAdminTab(int tabIndex) {
        adminSelectedTab = tabIndex;
        int[] chipIds = {R.id.chipTabPending, R.id.chipTabAll, R.id.chipTabManageSchedule};

        for (int i = 0; i < 3; i++) {
            TextView chip = findViewById(chipIds[i]);
            if (chip != null) {
                if (i == tabIndex) {
                    chip.setBackgroundResource(R.drawable.bg_chip_selected);
                    chip.setTextColor(getResources().getColor(R.color.labmap_lime_ink, getTheme()));
                    chip.setTypeface(null, Typeface.BOLD);
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip);
                    chip.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                    chip.setTypeface(null, Typeface.NORMAL);
                }
            }
        }

        LinearLayout requestsContainer = findViewById(R.id.adminRequestsContainer);
        View emptyState = findViewById(R.id.emptyAdminRequestsCard);
        LinearLayout manageSchedules = findViewById(R.id.manageSchedulesLayout);

        if (tabIndex == 2) {
            if (requestsContainer != null) requestsContainer.setVisibility(View.GONE);
            if (emptyState != null) emptyState.setVisibility(View.GONE);
            if (manageSchedules != null) {
                manageSchedules.setVisibility(View.VISIBLE);
                renderAdminRoomStatusList();
            }
        } else {
            if (manageSchedules != null) manageSchedules.setVisibility(View.GONE);
            renderAdminRequestsList(tabIndex == 0);
        }
    }

    private void renderAdminRequestsList(boolean pendingOnly) {
        LinearLayout container = findViewById(R.id.adminRequestsContainer);
        View emptyState = findViewById(R.id.emptyAdminRequestsCard);
        if (container == null) return;

        container.removeAllViews();
        List<ReservationRequest> allRequests = LabRepository.getInstance().getReservationRequests();
        List<ReservationRequest> filterList = new ArrayList<>();

        for (ReservationRequest req : allRequests) {
            if (!pendingOnly || "Pending".equalsIgnoreCase(req.getStatus())) {
                filterList.add(req);
            }
        }

        if (filterList.isEmpty()) {
            if (emptyState != null) emptyState.setVisibility(View.VISIBLE);
            container.setVisibility(View.GONE);
            return;
        }

        if (emptyState != null) emptyState.setVisibility(View.GONE);
        container.setVisibility(View.VISIBLE);

        LayoutInflater inflater = LayoutInflater.from(this);
        for (ReservationRequest req : filterList) {
            View card = inflater.inflate(R.layout.item_admin_request_card, container, false);

            TextView roomTitle = card.findViewById(R.id.adminRequestRoomTitle);
            TextView roomSubtitle = card.findViewById(R.id.adminRequestRoomSubtitle);
            TextView conflictBadge = card.findViewById(R.id.adminConflictBadge);
            TextView statusBadge = card.findViewById(R.id.adminStatusBadge);
            TextView instructorText = card.findViewById(R.id.adminInstructorText);
            TextView timeText = card.findViewById(R.id.adminTimeText);
            TextView noteText = card.findViewById(R.id.adminNoteText);
            LinearLayout actionButtons = card.findViewById(R.id.adminActionButtonsLayout);

            Button approveBtn = card.findViewById(R.id.adminApproveButton);
            Button suggestBtn = card.findViewById(R.id.adminSuggestButton);
            Button rejectBtn = card.findViewById(R.id.adminRejectButton);

            if (roomTitle != null) roomTitle.setText(req.getRoomName());
            if (roomSubtitle != null) roomSubtitle.setText(req.getSubtitle());
            if (instructorText != null) instructorText.setText(req.getInstructorName() + " (" + req.getInstructorEmail() + ")");
            if (timeText != null) timeText.setText(req.getDay() + " • " + req.getTimeSlot());
            if (noteText != null) noteText.setText(req.getNote());

            if (conflictBadge != null) {
                conflictBadge.setVisibility(req.hasConflict() ? View.VISIBLE : View.GONE);
            }

            if (statusBadge != null) {
                statusBadge.setText(req.getStatus());
                if ("Approved".equalsIgnoreCase(req.getStatus())) {
                    statusBadge.setBackgroundResource(R.drawable.bg_badge_green);
                    statusBadge.setTextColor(getResources().getColor(R.color.labmap_lime, getTheme()));
                } else if ("Rejected".equalsIgnoreCase(req.getStatus())) {
                    statusBadge.setBackgroundResource(R.drawable.bg_badge_orange);
                    statusBadge.setTextColor(getResources().getColor(R.color.labmap_danger, getTheme()));
                } else {
                    statusBadge.setBackgroundResource(R.drawable.bg_badge_orange);
                    statusBadge.setTextColor(getResources().getColor(R.color.labmap_orange, getTheme()));
                }
            }

            if ("Pending".equalsIgnoreCase(req.getStatus())) {
                if (actionButtons != null) actionButtons.setVisibility(View.VISIBLE);

                if (approveBtn != null) {
                    approveBtn.setOnClickListener(v -> {
                        LabRepository.getInstance().approveReservationRequest(req.getId());
                        Toast.makeText(this, "Approved request for " + req.getInstructorName(), Toast.LENGTH_SHORT).show();
                        setupAdminDashboardScreen();
                    });
                }

                if (rejectBtn != null) {
                    rejectBtn.setOnClickListener(v -> {
                        LabRepository.getInstance().rejectReservationRequest(req.getId(), "Declined by Department Admin due to scheduling conflict");
                        Toast.makeText(this, "Declined request", Toast.LENGTH_SHORT).show();
                        setupAdminDashboardScreen();
                    });
                }

                if (suggestBtn != null) {
                    suggestBtn.setOnClickListener(v -> showSuggestAlternativeDialog(req));
                }
            } else {
                if (actionButtons != null) actionButtons.setVisibility(View.GONE);
            }

            container.addView(card);
        }
    }

    private void showSuggestAlternativeDialog(ReservationRequest req) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_suggest_alternative);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }

        Spinner roomSpinner = dialog.findViewById(R.id.alternativeRoomSpinner);
        EditText noteInput = dialog.findViewById(R.id.adminNoteInput);
        Button cancelBtn = dialog.findViewById(R.id.cancelDialogButton);
        Button sendBtn = dialog.findViewById(R.id.sendSuggestionButton);

        List<Room> allRooms = LabRepository.getInstance().getAllRooms();
        List<String> roomNames = new ArrayList<>();
        List<String> roomIds = new ArrayList<>();

        for (Room room : allRooms) {
            if (!room.getId().equalsIgnoreCase(req.getRoomId()) && room.isAvailable()) {
                roomNames.add(room.getName() + " (" + room.getSubtitle() + ")");
                roomIds.add(room.getId());
            }
        }

        if (roomNames.isEmpty()) {
            roomNames.add("Lab B (Floor 2 • AI & Data Science)");
            roomIds.add("lab_b");
        }

        if (roomSpinner != null) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, roomNames);
            roomSpinner.setAdapter(adapter);
        }

        if (cancelBtn != null) {
            cancelBtn.setOnClickListener(v -> dialog.dismiss());
        }

        if (sendBtn != null) {
            sendBtn.setOnClickListener(v -> {
                int selectedIdx = roomSpinner != null ? roomSpinner.getSelectedItemPosition() : 0;
                String selectedAltId = (selectedIdx >= 0 && selectedIdx < roomIds.size()) ? roomIds.get(selectedIdx) : "lab_b";
                String note = noteInput != null ? noteInput.getText().toString().trim() : "";

                LabRepository.getInstance().suggestAlternativeRoom(req.getId(), selectedAltId, note);
                Toast.makeText(this, "Alternative lab suggestion sent to " + req.getInstructorName(), Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                setupAdminDashboardScreen();
            });
        }

        dialog.show();
    }

    private void renderAdminRoomStatusList() {
        LinearLayout container = findViewById(R.id.adminRoomsStatusContainer);
        if (container == null) return;
        container.removeAllViews();

        List<Room> rooms = LabRepository.getInstance().getAllRooms();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (Room room : rooms) {
            View row = inflater.inflate(android.R.layout.simple_list_item_2, container, false);
            TextView t1 = row.findViewById(android.R.id.text1);
            TextView t2 = row.findViewById(android.R.id.text2);

            if (t1 != null) {
                t1.setText(room.getName() + " • Floor " + room.getFloor());
                t1.setTextColor(getResources().getColor(R.color.labmap_text, getTheme()));
                t1.setTypeface(null, Typeface.BOLD);
            }
            if (t2 != null) {
                t2.setText(room.getSubtitle() + " | Status: " + room.getStatusText());
                t2.setTextColor(getResources().getColor(room.isAvailable() ? R.color.labmap_lime : R.color.labmap_orange, getTheme()));
            }

            row.setOnClickListener(v -> {
                boolean newAvailable = !room.isAvailable();
                room.setAvailable(newAvailable);
                Toast.makeText(this, room.getName() + " marked as " + (newAvailable ? "Available" : "In Use / Maintenance"), Toast.LENGTH_SHORT).show();
                renderAdminRoomStatusList();
            });

            container.addView(row);
        }
    }

    // SUBJECT & INSTRUCTORS DIRECTORY SCREEN
    private void setupSubjectDirectoryScreen() {
        click(R.id.backButton, () -> showScreen(R.layout.activity_schedule));

        selectedSubjectYear = UserManager.getStudentYearLevel(this);

        click(R.id.chipYear1, () -> selectSubjectYear(1));
        click(R.id.chipYear2, () -> selectSubjectYear(2));
        click(R.id.chipYear3, () -> selectSubjectYear(3));
        click(R.id.chipYear4, () -> selectSubjectYear(4));

        EditText searchInput = findViewById(R.id.searchSubjectEditText);
        if (searchInput != null) {
            searchInput.setText(subjectSearchQuery);
            searchInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    subjectSearchQuery = s.toString();
                    renderSubjectsList();
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        selectSubjectYear(selectedSubjectYear);
    }

    private void selectSubjectYear(int year) {
        selectedSubjectYear = year;
        int[] chipIds = {R.id.chipYear1, R.id.chipYear2, R.id.chipYear3, R.id.chipYear4};

        for (int i = 0; i < 4; i++) {
            TextView chip = findViewById(chipIds[i]);
            if (chip != null) {
                if ((i + 1) == year) {
                    chip.setBackgroundResource(R.drawable.bg_chip_selected);
                    chip.setTextColor(getResources().getColor(R.color.labmap_lime_ink, getTheme()));
                    chip.setTypeface(null, Typeface.BOLD);
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip);
                    chip.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                    chip.setTypeface(null, Typeface.NORMAL);
                }
            }
        }

        renderSubjectsList();
    }

    private void renderSubjectsList() {
        LinearLayout container = findViewById(R.id.subjectsContainer);
        if (container == null) return;
        container.removeAllViews();

        List<Subject> subjects = StudentRepository.getInstance().searchSubjects(selectedSubjectYear, subjectSearchQuery);
        LayoutInflater inflater = LayoutInflater.from(this);

        if (subjects.isEmpty()) {
            TextView emptyView = new TextView(this);
            emptyView.setText("No subjects found for Year " + selectedSubjectYear);
            emptyView.setTextColor(getResources().getColor(R.color.labmap_text_soft, getTheme()));
            emptyView.setPadding(0, 32, 0, 0);
            container.addView(emptyView);
            return;
        }

        for (Subject subject : subjects) {
            View card = inflater.inflate(R.layout.item_subject_card, container, false);

            TextView badge = card.findViewById(R.id.subjectBadge);
            TextView codeText = card.findViewById(R.id.subjectCodeText);
            TextView nameText = card.findViewById(R.id.subjectNameText);
            TextView descText = card.findViewById(R.id.subjectDescriptionText);
            LinearLayout instructorsContainer = card.findViewById(R.id.instructorsContainer);

            if (badge != null) badge.setText(subject.getBadgeText());
            if (codeText != null) codeText.setText(subject.getCode() + " • Year " + subject.getYearLevel() + " • " + subject.getLectureHall());
            if (nameText != null) nameText.setText(subject.getName());
            if (descText != null) descText.setText(subject.getDescription());

            if (instructorsContainer != null) {
                instructorsContainer.removeAllViews();
                for (InstructorInfo info : subject.getInstructors()) {
                    View instRow = inflater.inflate(android.R.layout.simple_list_item_2, instructorsContainer, false);
                    TextView t1 = instRow.findViewById(android.R.id.text1);
                    TextView t2 = instRow.findViewById(android.R.id.text2);

                    if (t1 != null) {
                        t1.setText(info.getName() + " (" + info.getSections() + ")");
                        t1.setTextColor(getResources().getColor(R.color.labmap_lime, getTheme()));
                        t1.setTypeface(null, Typeface.BOLD);
                        t1.setTextSize(13);
                    }
                    if (t2 != null) {
                        t2.setText("Assigned Room: " + info.getAssignedLab() + " | Email: " + info.getEmail() + " | Office Hours: " + info.getOfficeHours());
                        t2.setTextColor(getResources().getColor(R.color.labmap_text_soft, getTheme()));
                        t2.setTextSize(11);
                    }
                    instructorsContainer.addView(instRow);
                }
            }

            container.addView(card);
        }
    }

    // DIRECTORY SCREEN
    private void setupDirectoryScreen() {
        click(R.id.backButton, () -> showScreen(R.layout.activity_schedule));

        click(R.id.chipGround, () -> selectFloor(0));
        click(R.id.chipFloor1, () -> selectFloor(1));
        click(R.id.chipFloor2, () -> selectFloor(2));
        click(R.id.chipFloor3, () -> selectFloor(3));
        click(R.id.chipFloor4, () -> selectFloor(4));

        EditText searchInput = findViewById(R.id.searchEditText);
        if (searchInput != null) {
            searchInput.setText(searchQuery);
            searchInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    searchQuery = s.toString();
                    applyDirectoryFilters();
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        TextView filterAvailableChip = findViewById(R.id.chipFilterAvailable);
        if (filterAvailableChip != null) {
            updateFilterChipUI(filterAvailableChip);
            filterAvailableChip.setOnClickListener(v -> {
                filterAvailableOnly = !filterAvailableOnly;
                updateFilterChipUI(filterAvailableChip);
                applyDirectoryFilters();
            });
        }

        selectFloor(selectedFloorIndex);
        wireRoomCardClicks();
    }

    private void updateFilterChipUI(TextView filterChip) {
        if (filterAvailableOnly) {
            filterChip.setBackgroundResource(R.drawable.bg_chip_selected);
            filterChip.setTextColor(getResources().getColor(R.color.labmap_lime_ink, getTheme()));
            filterChip.setTypeface(null, Typeface.BOLD);
        } else {
            filterChip.setBackgroundResource(R.drawable.bg_chip);
            filterChip.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
            filterChip.setTypeface(null, Typeface.NORMAL);
        }
    }

    private void selectFloor(int floorIndex) {
        selectedFloorIndex = floorIndex;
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
        applyDirectoryFilters();
    }

    private void applyDirectoryFilters() {
        Map<Integer, String> cardToRoomId = getCardToRoomIdMap();
        for (Map.Entry<Integer, String> entry : cardToRoomId.entrySet()) {
            View card = findViewById(entry.getKey());
            if (card != null) {
                Room room = LabRepository.getInstance().getRoomById(entry.getValue());
                if (room == null) continue;

                boolean matchesFloor = (room.getFloor() == selectedFloorIndex);
                boolean matchesAvailability = !filterAvailableOnly || room.isAvailable();
                boolean matchesQuery = searchQuery.isEmpty()
                        || room.getName().toLowerCase().contains(searchQuery.toLowerCase())
                        || room.getSubtitle().toLowerCase().contains(searchQuery.toLowerCase());

                if (matchesFloor && matchesAvailability && matchesQuery) {
                    card.setVisibility(View.VISIBLE);
                } else {
                    card.setVisibility(View.GONE);
                }
            }
        }
    }

    private Map<Integer, String> getCardToRoomIdMap() {
        Map<Integer, String> map = new HashMap<>();
        map.put(R.id.hall1Card, "hall_1");
        map.put(R.id.hall2Card, "hall_2");
        map.put(R.id.hall3Card, "hall_3");
        map.put(R.id.auditorium1Card, "auditorium_1");
        map.put(R.id.labACard, "lab_a");
        map.put(R.id.lab1Card, "lab_1");
        map.put(R.id.lab2Card, "lab_2");
        map.put(R.id.auditorium2Card, "auditorium_2");
        map.put(R.id.labBCard, "lab_b");
        map.put(R.id.lab3Card, "lab_3");
        map.put(R.id.lab4Card, "lab_4");
        map.put(R.id.auditorium3Card, "auditorium_3");
        map.put(R.id.labCCard, "lab_c");
        map.put(R.id.lab5Card, "lab_5");
        map.put(R.id.lab6Card, "lab_6");
        map.put(R.id.labDCard, "lab_d");
        map.put(R.id.lab7Card, "lab_7");
        map.put(R.id.lab8Card, "lab_8");
        return map;
    }

    private void wireRoomCardClicks() {
        Map<Integer, String> cardToRoomId = getCardToRoomIdMap();
        for (Map.Entry<Integer, String> entry : cardToRoomId.entrySet()) {
            View card = findViewById(entry.getKey());
            if (card != null) {
                String roomId = entry.getValue();
                card.setOnClickListener(v -> {
                    selectedRoom = LabRepository.getInstance().getRoomById(roomId);
                    selectedDay = "Monday";
                    selectedSlot = null;
                    showScreen(R.layout.activity_lab_details);
                });
            }
        }
    }

    // LAB DETAILS SCREEN
    private void setupLabDetailsScreen() {
        click(R.id.backButton, () -> showScreen(R.layout.activity_directory));

        if (selectedRoom == null) {
            selectedRoom = LabRepository.getInstance().getRoomById("lab_a");
        }

        TextView backBtn = findViewById(R.id.backButton);
        if (backBtn != null) {
            backBtn.setText("← " + selectedRoom.getName());
        }

        TextView subtitle = findViewById(R.id.labSubtitleText);
        if (subtitle != null) {
            subtitle.setText(selectedRoom.getSubtitle());
        }

        click(R.id.chipSunday, () -> selectDay("Sunday"));
        click(R.id.chipMonday, () -> selectDay("Monday"));
        click(R.id.chipTuesday, () -> selectDay("Tuesday"));
        click(R.id.chipWednesday, () -> selectDay("Wednesday"));
        click(R.id.chipThursday, () -> selectDay("Thursday"));

        selectDay(selectedDay);

        click(R.id.requestReservationButton, () -> {
            if (selectedSlot == null) {
                Toast.makeText(this, "Please select an available time slot first", Toast.LENGTH_SHORT).show();
                return;
            }

            String name = UserManager.getUserName(this);
            String email = UserManager.getUserEmail(this);

            LabRepository.getInstance().addReservationRequestWithInstructor(
                    selectedRoom.getId(),
                    selectedDay,
                    selectedSlot.getTimeRange(),
                    name,
                    email
            );

            showRequestSentDialog();
            selectedSlot = null;
            renderLabDetailsSlots();
        });
    }

    private void selectDay(String day) {
        selectedDay = day;
        selectedSlot = null;

        String[] days = {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday"};
        int[] chipIds = {R.id.chipSunday, R.id.chipMonday, R.id.chipTuesday, R.id.chipWednesday, R.id.chipThursday};

        for (int i = 0; i < days.length; i++) {
            TextView chip = findViewById(chipIds[i]);
            if (chip != null) {
                if (days[i].equalsIgnoreCase(day)) {
                    chip.setBackgroundResource(R.drawable.bg_chip_selected);
                    chip.setTextColor(getResources().getColor(R.color.labmap_lime_ink, getTheme()));
                    chip.setTypeface(null, Typeface.BOLD);
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip);
                    chip.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
                    chip.setTypeface(null, Typeface.NORMAL);
                }
            }
        }

        TextView title = findViewById(R.id.dayScheduleTitleText);
        if (title != null) {
            title.setText(day + "’s schedule");
        }

        renderLabDetailsSlots();
    }

    private void renderLabDetailsSlots() {
        if (selectedRoom == null) return;
        List<TimeSlot> slots = selectedRoom.getSlotsForDay(selectedDay);
        if (slots == null || slots.size() < 4) return;

        int[] frameIds = {R.id.slot1, R.id.slot2, R.id.slot3, R.id.slot4};
        int[] textIds = {R.id.slot1Text, R.id.slot2Text, R.id.slot3Text, R.id.slot4Text};
        int[] badgeIds = {R.id.slot1Badge, R.id.slot2Badge, R.id.slot3Badge, R.id.slot4Badge};

        for (int i = 0; i < 4; i++) {
            FrameLayout slotFrame = findViewById(frameIds[i]);
            TextView timeText = findViewById(textIds[i]);
            TextView badgeText = findViewById(badgeIds[i]);

            if (slotFrame == null || timeText == null || badgeText == null) continue;

            TimeSlot slot = slots.get(i);
            timeText.setText(slot.getTimeRange());

            if (slot.isOccupied()) {
                slotFrame.setBackgroundResource(R.drawable.bg_slot);
                badgeText.setText("Occupied");
                badgeText.setBackgroundResource(R.drawable.bg_badge_orange);
                badgeText.setTextColor(getResources().getColor(R.color.labmap_orange, getTheme()));
                slotFrame.setOnClickListener(v ->
                        Toast.makeText(this, "This time slot is already occupied", Toast.LENGTH_SHORT).show());
            } else {
                if (selectedSlot == slot) {
                    slotFrame.setBackgroundResource(R.drawable.bg_slot_selected);
                } else {
                    slotFrame.setBackgroundResource(R.drawable.bg_slot_available);
                }
                badgeText.setText("Available");
                badgeText.setBackgroundResource(R.drawable.bg_badge_green);
                badgeText.setTextColor(getResources().getColor(R.color.labmap_lime, getTheme()));
                slotFrame.setOnClickListener(v -> {
                    selectedSlot = slot;
                    renderLabDetailsSlots();
                });
            }
        }
    }

    // CURRENT REQUESTS SCREEN
    private void setupCurrentRequestsScreen() {
        click(R.id.backToDirectoryButton, () -> showScreen(R.layout.activity_directory));

        TextView countText = findViewById(R.id.requestsCountTextView);
        LinearLayout requestsContainer = findViewById(R.id.requestsContainer);
        View emptyState = findViewById(R.id.emptyStateCard);

        List<ReservationRequest> requests = LabRepository.getInstance().getReservationRequests();

        if (countText != null) {
            countText.setText(String.format(Locale.US, "%02d", requests.size()));
        }

        if (requests.isEmpty()) {
            if (emptyState != null) emptyState.setVisibility(View.VISIBLE);
            if (requestsContainer != null) requestsContainer.setVisibility(View.GONE);
        } else {
            if (emptyState != null) emptyState.setVisibility(View.GONE);
            if (requestsContainer != null) {
                requestsContainer.setVisibility(View.VISIBLE);
                requestsContainer.removeAllViews();

                LayoutInflater inflater = LayoutInflater.from(this);
                for (ReservationRequest request : requests) {
                    View cardView = inflater.inflate(R.layout.item_request_card, requestsContainer, false);

                    TextView title = cardView.findViewById(R.id.requestRoomTitle);
                    TextView subtitle = cardView.findViewById(R.id.requestRoomSubtitle);
                    TextView badge = cardView.findViewById(R.id.requestStatusBadge);
                    TextView time = cardView.findViewById(R.id.requestTimeText);
                    TextView note = cardView.findViewById(R.id.requestNoteText);
                    Button cancelBtn = cardView.findViewById(R.id.cancelRequestButton);

                    if (title != null) title.setText(request.getRoomName());
                    if (subtitle != null) subtitle.setText(request.getSubtitle());
                    if (badge != null) {
                        badge.setText(request.getStatus());
                        if ("Approved".equalsIgnoreCase(request.getStatus())) {
                            badge.setBackgroundResource(R.drawable.bg_badge_green);
                            badge.setTextColor(getResources().getColor(R.color.labmap_lime, getTheme()));
                        } else if ("Rejected".equalsIgnoreCase(request.getStatus())) {
                            badge.setBackgroundResource(R.drawable.bg_badge_orange);
                            badge.setTextColor(getResources().getColor(R.color.labmap_danger, getTheme()));
                        } else {
                            badge.setBackgroundResource(R.drawable.bg_badge_orange);
                            badge.setTextColor(getResources().getColor(R.color.labmap_orange, getTheme()));
                        }
                    }
                    if (time != null) {
                        time.setText(request.getDay() + " • " + request.getTimeSlot());
                    }
                    if (note != null) note.setText(request.getNote());

                    if (cancelBtn != null) {
                        cancelBtn.setOnClickListener(v -> {
                            LabRepository.getInstance().cancelReservationRequest(request.getId());
                            Toast.makeText(this, "Reservation request cancelled", Toast.LENGTH_SHORT).show();
                            setupCurrentRequestsScreen();
                        });
                    }

                    requestsContainer.addView(cardView);
                }
            }
        }
    }

    // PROFILE SCREEN
    private void setupProfileScreen() {
        click(R.id.backButton, () -> showScreen(profileReturnLayout));

        click(R.id.signOutButton, () -> {
            UserManager.logout(this);
            Toast.makeText(this, "Signed out successfully", Toast.LENGTH_SHORT).show();
            showScreen(R.layout.activity_sign_in);
        });

        boolean isStudent = UserManager.isStudent(this);
        boolean isAdmin = UserManager.isAdmin(this);
        int yearLevel = UserManager.getStudentYearLevel(this);

        TextView accountSectionText = findViewById(R.id.accountTypeSectionText);
        TextView nameText = findViewById(R.id.instructorNameText);
        TextView emailText = findViewById(R.id.instructorEmailText);
        TextView badgeText = findViewById(R.id.accountBadgeText);

        if (accountSectionText != null) {
            if (isAdmin) {
                accountSectionText.setText("ADMINISTRATOR ACCOUNT");
            } else if (isStudent) {
                accountSectionText.setText("STUDENT ACCOUNT");
            } else {
                accountSectionText.setText("INSTRUCTOR ACCOUNT");
            }
        }
        if (nameText != null) nameText.setText(UserManager.getUserName(this));
        if (emailText != null) emailText.setText(UserManager.getUserEmail(this));
        if (badgeText != null) {
            if (isAdmin) {
                badgeText.setText("Department Head • Full Admin");
            } else if (isStudent) {
                badgeText.setText("Year " + yearLevel + " CS • ID: " + UserManager.getStudentId(this));
            } else {
                badgeText.setText("Verified Instructor");
            }
        }

        // Render Enrolled Courses in Profile
        LinearLayout profileCoursesContainer = findViewById(R.id.profileCoursesContainer);
        if (profileCoursesContainer != null) {
            profileCoursesContainer.removeAllViews();
            List<Subject> subjects = StudentRepository.getInstance().getSubjectsForYear(isStudent ? yearLevel : 2);
            LayoutInflater inflater = LayoutInflater.from(this);
            for (Subject subject : subjects) {
                View row = inflater.inflate(android.R.layout.simple_list_item_2, profileCoursesContainer, false);
                TextView t1 = row.findViewById(android.R.id.text1);
                TextView t2 = row.findViewById(android.R.id.text2);
                if (t1 != null) {
                    t1.setText(subject.getCode() + " • " + subject.getName());
                    t1.setTextColor(getResources().getColor(R.color.labmap_text, getTheme()));
                    t1.setTypeface(null, Typeface.BOLD);
                }
                if (t2 != null) {
                    t2.setText("Lecture: " + subject.getLectureHall() + " | " + subject.getInstructors().size() + " Instructor(s)");
                    t2.setTextColor(getResources().getColor(R.color.labmap_text_soft, getTheme()));
                }
                profileCoursesContainer.addView(row);
            }
        }

        View notifContainer = findViewById(R.id.notificationContainer);
        TextView notifBadge = findViewById(R.id.notificationToggleBadge);
        TextView notifStatus = findViewById(R.id.notificationStatusText);

        updateNotificationUI(notifBadge, notifStatus);

        View.OnClickListener toggleNotif = v -> {
            boolean current = UserManager.isNotificationEnabled(this);
            UserManager.setNotificationEnabled(this, !current);
            updateNotificationUI(notifBadge, notifStatus);
        };

        if (notifContainer != null) notifContainer.setOnClickListener(toggleNotif);
        if (notifBadge != null) notifBadge.setOnClickListener(toggleNotif);

        configureReminderSpinner();
    }

    private void updateNotificationUI(TextView badge, TextView status) {
        if (badge == null || status == null) return;
        boolean enabled = UserManager.isNotificationEnabled(this);
        if (enabled) {
            badge.setText("On");
            badge.setBackgroundResource(R.drawable.bg_badge_green);
            badge.setTextColor(getResources().getColor(R.color.labmap_lime, getTheme()));
            status.setText("Schedule notifications enabled");
        } else {
            badge.setText("Off");
            badge.setBackgroundResource(R.drawable.bg_chip);
            badge.setTextColor(getResources().getColor(R.color.labmap_text_muted, getTheme()));
            status.setText("Schedule notifications disabled");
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

        String savedLeadTime = UserManager.getReminderLeadTime(this);
        for (int i = 0; i < options.length; i++) {
            if (options[i].equalsIgnoreCase(savedLeadTime)) {
                spinner.setSelection(i);
                break;
            }
        }

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                UserManager.setReminderLeadTime(MainActivity.this, options[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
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
