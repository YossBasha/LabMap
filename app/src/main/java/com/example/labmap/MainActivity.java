package com.example.labmap;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.GestureDetector;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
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
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.labmap.TimetableRepository.InstructorAccount;
import com.example.labmap.TimetableRepository.ScheduledClassItem;
import com.example.labmap.TimetableRepository.SlotEntry;
import com.example.labmap.data.AccountDatabaseHelper;
import com.example.labmap.model.InstructorInfo;
import com.example.labmap.model.ReservationRequest;
import com.example.labmap.model.Room;
import com.example.labmap.model.ScheduleUpdate;
import com.example.labmap.model.Subject;
import com.example.labmap.model.UserAccount;
import com.example.labmap.repository.LabRepository;
import com.example.labmap.repository.StudentRepository;
import com.example.labmap.utils.UserManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@SuppressLint("SetTextI18n")
public class MainActivity extends AppCompatActivity {
    private static class CourseTheme {
        final int slotDrawableRes;
        final int badgeDrawableRes;
        final int textColorRes;

        CourseTheme(int slotDrawableRes, int badgeDrawableRes, int textColorRes) {
            this.slotDrawableRes = slotDrawableRes;
            this.badgeDrawableRes = badgeDrawableRes;
            this.textColorRes = textColorRes;
        }
    }

    private static class PendingMoveRequest {
        final String fromRoom;
        final String fromDay;
        final String fromSlotTime;
        final String classTitle;

        PendingMoveRequest(String fromRoom, String fromDay, String fromSlotTime, String classTitle) {
            this.fromRoom = fromRoom;
            this.fromDay = fromDay;
            this.fromSlotTime = fromSlotTime;
            this.classTitle = classTitle;
        }
    }

    private PendingMoveRequest pendingMove;
    private int currentLayout = R.layout.activity_sign_in;
    private int profileReturnLayout = R.layout.activity_schedule;

    // Directory, room & move state
    private String selectedRoomName = "Lab A";
    private String selectedRoomSubtitle = "30 Workstations • General CS";
    private String selectedDay = "Monday";
    private int selectedDayIndex = 1;
    private int selectedSlotIndex = 2;
    private String selectedSlotTime = "1:00 PM – 3:00 PM";

    private boolean filterAvailableOnly = false;
    private String searchQuery = "";

    private int selectedSubjectYear = 2;
    private String subjectSearchQuery = "";
    private int adminSelectedTab = 0;

    private int currentFloorIndex = 1;
    private GestureDetector directoryGestureDetector;
    private boolean isSwipingDirectory = false;
    private float touchDownX = 0f;
    private float touchDownY = 0f;

    private final TimetableRepository repo = TimetableRepository.getInstance();

    private static final Map<String, Integer> GRID_CELL_IDS = createGridCellIdMap();

    private static Map<String, Integer> createGridCellIdMap() {
        Map<String, Integer> map = new HashMap<>();
        map.put("cell_sun_1", R.id.cell_sun_1);
        map.put("cell_sun_2", R.id.cell_sun_2);
        map.put("cell_sun_3", R.id.cell_sun_3);
        map.put("cell_sun_4", R.id.cell_sun_4);

        map.put("cell_mon_1", R.id.cell_mon_1);
        map.put("cell_mon_2", R.id.cell_mon_2);
        map.put("cell_mon_3", R.id.cell_mon_3);
        map.put("cell_mon_4", R.id.cell_mon_4);

        map.put("cell_tue_1", R.id.cell_tue_1);
        map.put("cell_tue_2", R.id.cell_tue_2);
        map.put("cell_tue_3", R.id.cell_tue_3);
        map.put("cell_tue_4", R.id.cell_tue_4);

        map.put("cell_wed_1", R.id.cell_wed_1);
        map.put("cell_wed_2", R.id.cell_wed_2);
        map.put("cell_wed_3", R.id.cell_wed_3);
        map.put("cell_wed_4", R.id.cell_wed_4);

        map.put("cell_thu_1", R.id.cell_thu_1);
        map.put("cell_thu_2", R.id.cell_thu_2);
        map.put("cell_thu_3", R.id.cell_thu_3);
        map.put("cell_thu_4", R.id.cell_thu_4);
        return map;
    }

    private final DebugClockOverlay debugClock = new DebugClockOverlay();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (UserManager.isLoggedIn(this)) {
            String savedEmail = UserManager.getUserEmail(this);
            if (!TextUtils.isEmpty(savedEmail)) {
                UserAccount dbAcc = AccountDatabaseHelper.getInstance(this).getAccountByEmail(savedEmail);
                if (dbAcc != null && !"student".equalsIgnoreCase(dbAcc.getRole())) {
                    InstructorAccount acc = repo.resolveAccount(dbAcc.getEmail());
                    if (acc != null) {
                        repo.setCurrentInstructor(acc);
                    }
                } else if (!UserManager.isStudent(this)) {
                    InstructorAccount acc = repo.resolveAccount(savedEmail);
                    if (acc != null) {
                        repo.setCurrentInstructor(acc);
                    }
                }
            }
            showScreen(R.layout.activity_schedule, false);
        } else {
            showScreen(R.layout.activity_sign_in, false);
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
                    showScreen(R.layout.activity_schedule, true);
                } else if (currentLayout == R.layout.activity_lab_details) {
                    showScreen(R.layout.activity_directory, true);
                } else if (currentLayout == R.layout.activity_profile) {
                    showScreen(profileReturnLayout, true);
                } else {
                    pendingMove = null;
                    showScreen(R.layout.activity_sign_in, true);
                }
            }
        });
    }

    private void onClockChanged() {
        if (currentLayout == R.layout.activity_lab_details) {
            updateSlotDisplay(selectedDayIndex);
        } else if (currentLayout == R.layout.activity_directory) {
            refreshDirectoryRoomStatuses();
            applyDirectoryFilters();
        } else if (currentLayout == R.layout.activity_admin_dashboard) {
            setupAdminDashboardScreen();
        }
    }

    private void upsertRequest(String roomName, String roomSubtitle, String day, String slotTime, String label) {
        InstructorAccount acc = repo.getCurrentInstructor();
        String email = (acc != null) ? acc.email.toLowerCase(Locale.ROOT) : UserManager.getUserEmail(this).toLowerCase(Locale.ROOT);
        String instructorName = (acc != null) ? acc.name : UserManager.getUserName(this);
        String normDay = day != null ? day.trim() : "";
        String normSlot = slotTime != null ? slotTime.trim() : "";
        String roomId = roomName.toLowerCase(Locale.ROOT).replace(" ", "_");

        boolean hadExisting = false;
        for (ReservationRequest existing : LabRepository.getInstance().getRequestsForInstructor(email)) {
            if ("Pending".equalsIgnoreCase(existing.getStatus())
                    && existing.getDay().equalsIgnoreCase(normDay)
                    && existing.getTimeSlot().equalsIgnoreCase(normSlot)) {
                hadExisting = true;
                break;
            }
        }

        ReservationRequest createdRequest = LabRepository.getInstance().addReservationRequestWithInstructor(
                roomId,
                normDay,
                normSlot,
                instructorName,
                email
        );

        if (createdRequest != null) {
            if (pendingMove != null) {
                createdRequest.setRescheduleDetails(
                        pendingMove.fromRoom,
                        pendingMove.fromDay,
                        pendingMove.fromSlotTime,
                        pendingMove.classTitle
                );
                createdRequest.setNote(roomSubtitle);
                pendingMove = null;
            } else if (label != null && label.startsWith("Cancel: ")) {
                createdRequest.setCancellationDetails(
                        roomName,
                        normDay,
                        normSlot,
                        label.substring("Cancel: ".length()).trim()
                );
                createdRequest.setNote(roomSubtitle);
            } else if (label != null && !label.isEmpty()) {
                createdRequest.setNote(label);
            }
        }

        Toast.makeText(
                this,
                (hadExisting ? "Updated request for " : "Added request (") + normDay + " • " + normSlot + (hadExisting ? "" : ")"),
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (currentLayout == R.layout.activity_directory && directoryGestureDetector != null) {
            int action = ev.getActionMasked();

            if (action == MotionEvent.ACTION_DOWN) {
                isSwipingDirectory = false;
                touchDownX = ev.getX();
                touchDownY = ev.getY();
            } else if (action == MotionEvent.ACTION_MOVE) {
                float dx = Math.abs(ev.getX() - touchDownX);
                float dy = Math.abs(ev.getY() - touchDownY);
                if (dx > 30f && dx > dy) {
                    isSwipingDirectory = true;
                }
            }

            boolean handled = directoryGestureDetector.onTouchEvent(ev);

            if (isSwipingDirectory && action == MotionEvent.ACTION_UP) {
                MotionEvent cancel = MotionEvent.obtain(ev);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
                return true;
            }

            if (handled) {
                return true;
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    private void showScreen(int layout, boolean isBack) {
        currentLayout = layout;
        setContentView(layout);

        View root = findViewById(android.R.id.content);
        if (root != null) {
            float startX = isBack ? -80f : 80f;
            root.setAlpha(0f);
            root.setTranslationX(startX);
            root.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(200)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }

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

        debugClock.attach(this, this::onClockChanged);
    }

    private void setupSignInScreen() {
        EditText emailField = findEmailEditText();
        EditText passwordInput = findViewById(R.id.passwordInput);

        if (emailField != null && emailField.getText().toString().trim().isEmpty()) {
            String prefEmail = UserManager.getUserEmail(this);
            emailField.setText(!TextUtils.isEmpty(prefEmail) ? prefEmail : "student.y2@fci.kfs.edu.eg");
        }
        if (passwordInput != null && passwordInput.getText().toString().trim().isEmpty()) {
            passwordInput.setText("password123");
        }

        click(R.id.signInButton, () -> {
            EditText input = findEmailEditText();
            String typed = (input != null) ? input.getText().toString().trim() : "";
            String pass = passwordInput != null ? passwordInput.getText().toString().trim() : "";

            if (typed.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Please enter your email and password", Toast.LENGTH_SHORT).show();
                return;
            }

            UserAccount dbUser = AccountDatabaseHelper.getInstance(this).authenticate(typed, pass);
            if (dbUser != null) {
                String role = dbUser.getRole().toLowerCase(Locale.ROOT);
                if ("student".equals(role)) {
                    UserManager.loginStudent(this, dbUser.getEmail(), dbUser.getFullName(), dbUser.getYearLevel(), dbUser.getStudentId());
                } else if ("admin".equals(role)) {
                    UserManager.loginAdmin(this, dbUser.getEmail(), dbUser.getFullName());
                    InstructorAccount adminAcc = repo.resolveAccount(dbUser.getEmail());
                    if (adminAcc != null) repo.setCurrentInstructor(adminAcc);
                } else {
                    UserManager.loginInstructor(this, dbUser.getEmail(), dbUser.getFullName());
                    InstructorAccount instAcc = repo.resolveAccount(dbUser.getEmail());
                    if (instAcc != null) repo.setCurrentInstructor(instAcc);
                }
                Toast.makeText(this, "Signed in as " + dbUser.getFullName(), Toast.LENGTH_SHORT).show();
                showScreen(R.layout.activity_schedule, false);
                return;
            }

            String lower = typed.toLowerCase(Locale.ROOT);
            if (lower.startsWith("admin") || lower.contains("admin")) {
                String email = typed.contains("@") ? typed : "admin@fci.kfs.edu.eg";
                UserManager.loginAdmin(this, email, "Dept. Head Admin");
                InstructorAccount adminAcc = repo.resolveAccount("admin@fci.kfs.edu.eg");
                if (adminAcc != null) repo.setCurrentInstructor(adminAcc);
                Toast.makeText(this, "Signed in as Admin", Toast.LENGTH_SHORT).show();
                showScreen(R.layout.activity_schedule, false);
                return;
            }

            if (lower.contains("student")) {
                int year = 2;
                if (lower.contains("y1") || lower.contains("year1") || lower.contains("1")) year = 1;
                else if (lower.contains("y3") || lower.contains("year3") || lower.contains("3")) year = 3;
                else if (lower.contains("y4") || lower.contains("year4") || lower.contains("4")) year = 4;
                String email = typed.contains("@") ? typed : (typed + "@fci.kfs.edu.eg");
                UserManager.loginStudent(this, email, year, "202401" + year + "89");
                Toast.makeText(this, "Signed in as Student (Year " + year + ")", Toast.LENGTH_SHORT).show();
                showScreen(R.layout.activity_schedule, false);
                return;
            }

            InstructorAccount resolved = repo.resolveAccount(typed);
            if (resolved != null) {
                repo.setCurrentInstructor(resolved);
                UserManager.loginInstructor(this, resolved.email, resolved.name);
                Toast.makeText(this, "Signed in as " + resolved.name, Toast.LENGTH_SHORT).show();
                showScreen(R.layout.activity_schedule, false);
                return;
            }

            if (!typed.contains("@")) {
                Toast.makeText(this, "Please enter a valid university email or ID", Toast.LENGTH_SHORT).show();
                return;
            }

            UserManager.loginInstructor(this, typed);
            Toast.makeText(this, "Sign in successful", Toast.LENGTH_SHORT).show();
            showScreen(R.layout.activity_schedule, false);
        });

        click(R.id.forgotPasswordButton, () ->
                Toast.makeText(this, "Password reset instructions sent to your email", Toast.LENGTH_SHORT).show());

        Runnable biometricAction = () -> {
            Toast.makeText(this, "Biometric authentication successful", Toast.LENGTH_SHORT).show();
            UserAccount defaultAcc = AccountDatabaseHelper.getInstance(this).getAccountByEmail("student.y2@fci.kfs.edu.eg");
            if (defaultAcc != null) {
                UserManager.loginStudent(this, defaultAcc.getEmail(), defaultAcc.getFullName(), defaultAcc.getYearLevel(), defaultAcc.getStudentId());
            } else {
                UserManager.loginStudent(this, "student.y2@fci.kfs.edu.eg", 2, "202401202");
            }
            showScreen(R.layout.activity_schedule, false);
        };

        click(R.id.fingerprintButton, biometricAction);
        click(R.id.faceLoginButton, biometricAction);
    }

    private EditText findEmailEditText() {
        ViewGroup root = findViewById(android.R.id.content);
        if (root == null) return null;
        return findFirstEditText(root);
    }

    private EditText findFirstEditText(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof EditText) {
                return (EditText) child;
            } else if (child instanceof ViewGroup) {
                EditText found = findFirstEditText((ViewGroup) child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private String getCourseCode(String courseName) {
        if (courseName == null) return "CLS";
        String c = courseName.trim();
        if (c.contains("هندسة البرمجيات") || c.toLowerCase(Locale.ROOT).contains("software")) return "SE";
        if (c.contains("معماريات الحاسب") || c.toLowerCase(Locale.ROOT).contains("architecture")) return "CA";
        if (c.contains("بحوث عمليات") || c.toLowerCase(Locale.ROOT).contains("operations") || c.toLowerCase(Locale.ROOT).contains("operational")) return "OR";
        if (c.contains("شبكات الحاسب") || c.toLowerCase(Locale.ROOT).contains("network")) return "NET";
        if (c.contains("خوارزميات") || c.toLowerCase(Locale.ROOT).contains("algorithm")) return "ALG";
        if (c.contains("تحليل عددي") || c.toLowerCase(Locale.ROOT).contains("numerical")) return "NUM";
        if (c.contains("الوسائط المتعددة") || c.toLowerCase(Locale.ROOT).contains("multimedia")) return "MM";
        if (c.contains("الهواتف الذكية") || c.toLowerCase(Locale.ROOT).contains("mobile")) return "MOB";
        if (c.contains("الحيوية") || c.toLowerCase(Locale.ROOT).contains("bio")) return "BIO";
        if (c.contains("المرئي") || c.toLowerCase(Locale.ROOT).contains("visual")) return "VIS";
        if (c.contains("دعم القرار") || c.toLowerCase(Locale.ROOT).contains("decision")) return "DSS";
        if (c.contains("تحليل وتصميم النظم") || c.toLowerCase(Locale.ROOT).contains("analysis")) return "SAD";
        if (c.contains("الرسم بالحاسب") || c.toLowerCase(Locale.ROOT).contains("graphics")) return "CG";
        if (c.contains("تخطيط موارد") || c.toLowerCase(Locale.ROOT).contains("erp")) return "ERP";
        if (c.toLowerCase(Locale.ROOT).contains("programming")) return "PF";
        if (c.toLowerCase(Locale.ROOT).contains("digital logic")) return "DL";
        if (c.toLowerCase(Locale.ROOT).contains("data structures")) return "DS";
        if (c.toLowerCase(Locale.ROOT).contains("artificial intelligence")) return "AI";
        if (c.toLowerCase(Locale.ROOT).contains("cybersecurity")) return "SEC";

        String[] words = c.split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                initials.append(w.charAt(0));
                if (initials.length() == 3) break;
            }
        }
        return initials.length() > 0 ? initials.toString().toUpperCase(Locale.ROOT) : "CLS";
    }

    private CourseTheme getCourseTheme(String courseName) {
        CourseTheme[] themes = {
                new CourseTheme(R.drawable.bg_course_slot_green, R.drawable.bg_course_badge_green, R.color.course_green_text),
                new CourseTheme(R.drawable.bg_course_slot_purple, R.drawable.bg_course_badge_purple, R.color.course_purple_text),
                new CourseTheme(R.drawable.bg_course_slot_teal, R.drawable.bg_course_badge_teal, R.color.course_teal_text),
                new CourseTheme(R.drawable.bg_course_slot_amber, R.drawable.bg_course_badge_amber, R.color.course_amber_text)
        };
        if (courseName == null) return themes[0];
        int idx = Math.abs(courseName.trim().hashCode()) % themes.length;
        return themes[idx];
    }

    private void setupScheduleScreen() {
        boolean isStudent = UserManager.isStudent(this);
        boolean isAdmin = UserManager.isAdmin(this);
        int yearLevel = UserManager.getStudentYearLevel(this);

        TextView title = findViewById(R.id.scheduleTitleText);
        TextView subtitle = findViewById(R.id.scheduleSubtitleText);
        TextView section = findViewById(R.id.scheduleSectionText);
        TextView coursesSection = findViewById(R.id.coursesSectionText);

        if (isAdmin) {
            if (title != null) title.setText("My schedule");
            if (subtitle != null) subtitle.setText("Department Head • Review requests & manage lab schedules.");
            if (section != null) section.setText("WEEKLY VIEW · DEPARTMENT OVERVIEW");
            if (coursesSection != null) coursesSection.setText("ACTIVE FACULTY COURSES");
        } else if (isStudent) {
            UserAccount dbStudent = AccountDatabaseHelper.getInstance(this).getAccountByEmail(UserManager.getUserEmail(this));
            String secLabel = (dbStudent != null && !dbStudent.getFormattedSection().isEmpty())
                    ? dbStudent.getFormattedSection() : "Computer Science";
            if (title != null) title.setText("My schedule");
            if (subtitle != null) subtitle.setText("Your Year " + yearLevel + " (" + secLabel + ") schedule at a glance.");
            if (section != null) section.setText("WEEKLY VIEW · YEAR " + yearLevel + " • " + secLabel.toUpperCase(Locale.ROOT));
            if (coursesSection != null) coursesSection.setText("YOUR ENROLLED COURSES");
        } else {
            if (title != null) title.setText("My schedule");
            if (subtitle != null) subtitle.setText("Your teaching week at a glance.");
            if (section != null) section.setText("WEEKLY VIEW · TEACHING SCHEDULE");
            if (coursesSection != null) coursesSection.setText("YOUR ASSIGNED COURSES");
        }

        View alertCard = findViewById(R.id.rescheduleAlertCard);
        TextView alertText = findViewById(R.id.rescheduleAlertText);
        TextView alertTime = findViewById(R.id.rescheduleAlertTime);
        if (isStudent && UserManager.isNotificationEnabled(this) && alertCard != null && alertText != null && alertTime != null) {
            UserAccount stuAcc = AccountDatabaseHelper.getInstance(this).getAccountByEmail(UserManager.getUserEmail(this));
            String dept = stuAcc != null ? stuAcc.getDepartment() : "";
            String sec = stuAcc != null ? stuAcc.getSection() : "";
            List<ScheduleUpdate> updates = StudentRepository.getInstance().getScheduleUpdatesForStudent(yearLevel, dept, sec);
            if (!updates.isEmpty()) {
                ScheduleUpdate update = updates.get(0);
                String extra = updates.size() > 1 ? " (+" + (updates.size() - 1) + " more)" : "";
                alertText.setText(update.getMessage() + extra);
                alertTime.setText(update.getRelativeTimestamp() + " • Tap to dismiss");
                alertCard.setVisibility(View.VISIBLE);
                alertCard.setOnClickListener(v -> {
                    StudentRepository.getInstance().markScheduleUpdateRead(update.getId());
                    Toast.makeText(this, "Dismissed update for " + update.getSubjectName(), Toast.LENGTH_SHORT).show();
                    setupScheduleScreen();
                });
            } else {
                alertCard.setVisibility(View.GONE);
            }
        } else if (alertCard != null) {
            alertCard.setVisibility(View.GONE);
        }

        click(R.id.campusDirectoryButton, () -> showScreen(R.layout.activity_directory, false));
        click(R.id.subjectInstructorsButton, () -> {
            selectedSubjectYear = isStudent ? yearLevel : 2;
            showScreen(R.layout.activity_subject_directory, false);
        });

        Button currentRequestsButton = findViewById(R.id.currentRequestsButton);
        if (currentRequestsButton != null) {
            if (!isStudent && !isAdmin) {
                currentRequestsButton.setVisibility(View.VISIBLE);
                currentRequestsButton.setOnClickListener(v -> showScreen(R.layout.activity_current_requests, false));
            } else {
                currentRequestsButton.setVisibility(View.GONE);
            }
        }

        Button adminDashboardButton = findViewById(R.id.adminDashboardButton);
        if (adminDashboardButton != null) {
            adminDashboardButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
            adminDashboardButton.setOnClickListener(v -> showScreen(R.layout.activity_admin_dashboard, false));
        }

        View hScroll = findViewById(R.id.timetableHorizontalScroll);
        if (hScroll != null) {
            hScroll.setNestedScrollingEnabled(true);
        }

        String[][] gridCellNames = {
                {"cell_sun_1", "cell_sun_2", "cell_sun_3", "cell_sun_4"},
                {"cell_mon_1", "cell_mon_2", "cell_mon_3", "cell_mon_4"},
                {"cell_tue_1", "cell_tue_2", "cell_tue_3", "cell_tue_4"},
                {"cell_wed_1", "cell_wed_2", "cell_wed_3", "cell_wed_4"},
                {"cell_thu_1", "cell_thu_2", "cell_thu_3", "cell_thu_4"}
        };

        int defaultCellTextColor = ContextCompat.getColor(this, R.color.labmap_text_soft);
        for (String[] rowNames : gridCellNames) {
            for (String cellName : rowNames) {
                Integer resIdObj = GRID_CELL_IDS.get(cellName);
                int resId = resIdObj != null ? resIdObj : 0;
                if (resId != 0) {
                    View v = findViewById(resId);
                    if (v != null) {
                        v.setBackgroundResource(0);
                        v.setOnClickListener(null);
                        if (v instanceof TextView) {
                            TextView tv = (TextView) v;
                            tv.setTextColor(defaultCellTextColor);
                            tv.setText("—");
                        }
                    }
                }
            }
        }

        List<ScheduledClassItem> classes;
        if (isStudent) {
            UserAccount dbStudent = AccountDatabaseHelper.getInstance(this).getAccountByEmail(UserManager.getUserEmail(this));
            if (dbStudent != null) {
                classes = repo.getStudentClassesForYear(yearLevel, dbStudent.getDepartment(), dbStudent.getSection());
            } else {
                classes = repo.getStudentClassesForYear(yearLevel);
            }
        } else if (isAdmin) {
            classes = repo.getAllScheduledClasses();
        } else {
            classes = repo.getCurrentInstructorClasses();
        }
        Map<String, List<ScheduledClassItem>> cellBuckets = new HashMap<>();

        for (ScheduledClassItem item : classes) {
            if (item.day < 0 || item.day >= gridCellNames.length) continue;
            int clampedCol = Math.max(0, Math.min(item.slot, gridCellNames[item.day].length - 1));
            String cellName = gridCellNames[item.day][clampedCol];
            cellBuckets.computeIfAbsent(cellName, k -> new ArrayList<>()).add(item);
        }

        for (int d = 0; d < gridCellNames.length; d++) {
            for (int c = 0; c < gridCellNames[d].length; c++) {
                String cellName = gridCellNames[d][c];
                List<ScheduledClassItem> bucket = cellBuckets.get(cellName);
                if (bucket == null || bucket.isEmpty()) continue;

                Integer resIdObj = GRID_CELL_IDS.get(cellName);
                int resId = resIdObj != null ? resIdObj : 0;
                if (resId == 0) continue;
                View cell = findViewById(resId);
                if (!(cell instanceof TextView)) continue;

                ScheduledClassItem primaryItem = bucket.get(0);
                String code = getCourseCode(primaryItem.course);
                CourseTheme theme = getCourseTheme(primaryItem.course);
                cell.setBackgroundResource(theme.slotDrawableRes);

                int extraCount = bucket.size() - 1;
                String labelText = code
                        + "\n" + primaryItem.room
                        + "\n" + primaryItem.sessionType + " (" + primaryItem.track + ")"
                        + (extraCount > 0 ? "\n+" + extraCount : "");

                TextView tv = (TextView) cell;
                tv.setTextColor(Color.WHITE);
                tv.setMaxLines(4);
                tv.setEllipsize(TextUtils.TruncateAt.END);
                tv.setText(labelText);

                final String blockTitle = extraCount > 0
                        ? code + " • " + primaryItem.room + " (" + primaryItem.track + ") [+" + extraCount + " in slot]"
                        : code + " (" + primaryItem.course + ") • " + primaryItem.sessionType + " (" + primaryItem.track + ")";
                if (isStudent) {
                    click(resId, () -> Toast.makeText(
                            this,
                            primaryItem.course + " • " + primaryItem.room + " (" + primaryItem.instructorName + ")",
                            Toast.LENGTH_SHORT
                    ).show());
                } else {
                    click(resId, () -> showManageClassDialog(
                            primaryItem.room,
                            primaryItem.getDayName(),
                            primaryItem.getSlotTime(),
                            blockTitle
                    ));
                }
            }
        }

        LinearLayout coursesContainer = findViewById(R.id.coursesContainer);
        InstructorAccount current = repo.getCurrentInstructor();
        if (coursesContainer != null) {
            coursesContainer.removeAllViews();
            Set<String> uniqueCourses = new LinkedHashSet<>();
            if (isStudent || isAdmin) {
                for (ScheduledClassItem item : classes) {
                    uniqueCourses.add(item.course);
                }
            } else if (current != null) {
                uniqueCourses.addAll(current.courses);
            }
            List<String> courseList = new ArrayList<>(uniqueCourses);
            float density = getResources().getDisplayMetrics().density;
            for (String courseName : courseList) {
                final String code = getCourseCode(courseName);
                CourseTheme theme = getCourseTheme(courseName);
                int textColor = ContextCompat.getColor(this, theme.textColorRes);

                String targetRoom = "Lab A";
                String targetSubtitle = "30 Workstations • General CS";
                Set<String> seenEntries = new LinkedHashSet<>();

                for (ScheduledClassItem item : classes) {
                    if (item.course.equals(courseName)) {
                        targetRoom = item.room;
                        targetSubtitle = item.room + " • " + item.getDayName() + " • " + item.getSlotTime();
                        seenEntries.add(item.room + " (" + item.sessionType + " • " + item.track + ")");
                    }
                }

                String summaryStr = seenEntries.isEmpty()
                        ? "Active Faculty Course"
                        : String.join(" • ", seenEntries);

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setBackgroundResource(R.drawable.bg_card);
                int pad = Math.round(16 * density);
                row.setPadding(pad, pad, pad, pad);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, 0, Math.round(10 * density));
                row.setLayoutParams(lp);

                TextView badge = new TextView(this);
                badge.setText(code);
                badge.setTextColor(textColor);
                badge.setBackgroundResource(theme.badgeDrawableRes);
                badge.setPadding(Math.round(8 * density), Math.round(3 * density), Math.round(8 * density), Math.round(3 * density));
                badge.setTypeface(null, Typeface.BOLD);
                badge.setTextSize(11f);

                TextView titleView = new TextView(this);
                titleView.setText(courseName + " (" + code + ")");
                titleView.setTextColor(Color.WHITE);
                titleView.setTypeface(null, Typeface.BOLD);
                titleView.setTextSize(15f);
                titleView.setPadding(0, Math.round(6 * density), 0, 0);

                TextView subView = new TextView(this);
                subView.setText(summaryStr);
                subView.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                subView.setTextSize(12f);
                subView.setPadding(0, Math.round(4 * density), 0, 0);

                row.addView(badge);
                row.addView(titleView);
                row.addView(subView);

                final String finalRoom = targetRoom;
                final String finalSub = targetSubtitle;
                row.setOnClickListener(v -> openRoomDetails(finalRoom, finalSub));
                coursesContainer.addView(row);
            }
        }
    }

    private void setupAdminDashboardScreen() {
        click(R.id.adminBackToScheduleButton, () -> showScreen(R.layout.activity_schedule, true));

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
            statAvailable.setText(LabRepository.getInstance().getAvailableRoomsCount(debugClock) + "/18");
        }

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
                    chip.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime_ink));
                    chip.setTypeface(null, Typeface.BOLD);
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip);
                    chip.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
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
            if (conflictBadge != null) conflictBadge.setVisibility(req.hasConflict() ? View.VISIBLE : View.GONE);

            if (statusBadge != null) {
                statusBadge.setText(req.getStatus());
                if ("Approved".equalsIgnoreCase(req.getStatus())) {
                    statusBadge.setBackgroundResource(R.drawable.bg_badge_green);
                    statusBadge.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime));
                } else if ("Rejected".equalsIgnoreCase(req.getStatus())) {
                    statusBadge.setBackgroundResource(R.drawable.bg_badge_orange);
                    statusBadge.setTextColor(ContextCompat.getColor(this, R.color.labmap_danger));
                } else {
                    statusBadge.setBackgroundResource(R.drawable.bg_badge_orange);
                    statusBadge.setTextColor(ContextCompat.getColor(this, R.color.labmap_orange));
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
            } else if (actionButtons != null) {
                actionButtons.setVisibility(View.GONE);
            }

            container.addView(card);
        }
    }

    private void showSuggestAlternativeDialog(ReservationRequest req) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_suggest_alternative);
        Window window = dialog.getWindow();
        if (window != null) window.setBackgroundDrawableResource(android.R.color.transparent);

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
            roomSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, roomNames));
        }
        if (cancelBtn != null) cancelBtn.setOnClickListener(v -> dialog.dismiss());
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

            String liveStatus = room.isAvailable()
                    ? repo.getLiveRoomDirectoryStatus(room.getName(), debugClock)
                    : "Maintenance / Locked";

            if (t1 != null) {
                t1.setText(room.getName() + " • Floor " + room.getFloor());
                t1.setTextColor(ContextCompat.getColor(this, R.color.labmap_text));
                t1.setTypeface(null, Typeface.BOLD);
            }
            if (t2 != null) {
                t2.setText(room.getSubtitle() + " | Status: " + liveStatus);
                t2.setTextColor(ContextCompat.getColor(this, "Available".equalsIgnoreCase(liveStatus) ? R.color.labmap_lime : R.color.labmap_orange));
            }
            row.setOnClickListener(v -> {
                boolean newAvailable = !room.isAvailable();
                room.setAvailable(newAvailable);
                Toast.makeText(this, room.getName() + " marked as " + (newAvailable ? "Open" : "Maintenance / Locked"), Toast.LENGTH_SHORT).show();
                setupAdminDashboardScreen();
            });
            container.addView(row);
        }
    }

    private void setupSubjectDirectoryScreen() {
        click(R.id.backButton, () -> showScreen(R.layout.activity_schedule, true));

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
                    chip.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime_ink));
                    chip.setTypeface(null, Typeface.BOLD);
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip);
                    chip.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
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
            emptyView.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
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
                        t1.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime));
                        t1.setTypeface(null, Typeface.BOLD);
                        t1.setTextSize(13);
                    }
                    if (t2 != null) {
                        t2.setText("Assigned Room: " + info.getAssignedLab() + " | Email: " + info.getEmail() + " | Office Hours: " + info.getOfficeHours());
                        t2.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                        t2.setTextSize(11);
                    }
                    instructorsContainer.addView(instRow);
                }
            }
            container.addView(card);
        }
    }

    private void setupProfileScreen() {
        click(R.id.backButton, () -> showScreen(profileReturnLayout, true));
        click(R.id.signOutButton, () -> {
            InstructorAccount current = repo.getCurrentInstructor();
            if (current != null) {
                Toast.makeText(this, "Signed out of " + current.name, Toast.LENGTH_SHORT).show();
            }
            repo.setCurrentInstructor(null);
            UserManager.logout(this);
            pendingMove = null;
            showScreen(R.layout.activity_sign_in, true);
        });
        configureReminderSpinner();

        boolean isStudent = UserManager.isStudent(this);
        boolean isAdmin = UserManager.isAdmin(this);
        int yearLevel = UserManager.getStudentYearLevel(this);

        TextView accountSectionText = findViewById(R.id.accountTypeSectionText);
        TextView nameText = findViewById(R.id.instructorNameText);
        TextView emailText = findViewById(R.id.instructorEmailText);
        TextView badgeText = findViewById(R.id.accountBadgeText);
        TextView coursesHeaderText = findViewById(R.id.profileCoursesSectionText);

        InstructorAccount current = repo.getCurrentInstructor();
        UserAccount dbProfileAcc = AccountDatabaseHelper.getInstance(this).getAccountByEmail(UserManager.getUserEmail(this));

        if (accountSectionText != null) {
            accountSectionText.setText(isAdmin ? "ADMINISTRATOR ACCOUNT" : (isStudent ? "STUDENT ACCOUNT" : "INSTRUCTOR ACCOUNT"));
        }
        if (nameText != null) {
            if (!isStudent && current != null) {
                nameText.setText(current.name);
            } else {
                nameText.setText(dbProfileAcc != null ? dbProfileAcc.getFullName() : UserManager.getUserName(this));
            }
        }
        if (emailText != null) {
            if (!isStudent && current != null) {
                emailText.setText(current.email);
            } else {
                emailText.setText(UserManager.getUserEmail(this));
            }
        }
        if (badgeText != null) {
            if (isAdmin) {
                badgeText.setText("Department Head • Full Admin");
            } else if (isStudent) {
                String deptSec = (dbProfileAcc != null && !dbProfileAcc.getFormattedSection().isEmpty())
                        ? dbProfileAcc.getFormattedSection() : "CS";
                String sid = (dbProfileAcc != null && !dbProfileAcc.getStudentId().isEmpty())
                        ? dbProfileAcc.getStudentId() : UserManager.getStudentId(this);
                badgeText.setText("Year " + yearLevel + " • " + deptSec + " • ID: " + sid);
            } else {
                badgeText.setText(current != null ? "Verified " + current.role : "Verified Instructor");
            }
        }
        if (coursesHeaderText != null) {
            coursesHeaderText.setText(isAdmin ? "MANAGED DEPARTMENTS" : (isStudent ? "ENROLLED SUBJECTS" : "ASSIGNED COURSES"));
        }

        LinearLayout profileCoursesContainer = findViewById(R.id.profileCoursesContainer);
        if (profileCoursesContainer != null) {
            profileCoursesContainer.removeAllViews();
            LayoutInflater inflater = LayoutInflater.from(this);

            if (isStudent) {
                String dept = dbProfileAcc != null ? dbProfileAcc.getDepartment() : "";
                String sec = dbProfileAcc != null ? dbProfileAcc.getSection() : "";
                List<Subject> subjects = StudentRepository.getInstance().getSubjectsForStudent(yearLevel, dept, sec);
                for (Subject subject : subjects) {
                    View row = inflater.inflate(android.R.layout.simple_list_item_2, profileCoursesContainer, false);
                    TextView t1 = row.findViewById(android.R.id.text1);
                    TextView t2 = row.findViewById(android.R.id.text2);
                    if (t1 != null) {
                        t1.setText(subject.getCode() + " • " + subject.getName());
                        t1.setTextColor(ContextCompat.getColor(this, R.color.labmap_text));
                        t1.setTypeface(null, Typeface.BOLD);
                    }
                    if (t2 != null) {
                        t2.setText("Lecture: " + subject.getLectureHall() + " | " + subject.getInstructors().size() + " Instructor(s)");
                        t2.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                    }
                    profileCoursesContainer.addView(row);
                }
            } else if (isAdmin) {
                View row = inflater.inflate(android.R.layout.simple_list_item_2, profileCoursesContainer, false);
                TextView t1 = row.findViewById(android.R.id.text1);
                TextView t2 = row.findViewById(android.R.id.text2);
                if (t1 != null) {
                    t1.setText("Faculty of Computers & Information");
                    t1.setTextColor(ContextCompat.getColor(this, R.color.labmap_text));
                    t1.setTypeface(null, Typeface.BOLD);
                }
                if (t2 != null) {
                    t2.setText("Tracks: CS • IT • IS • Bioinformatics (18 Rooms)");
                    t2.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                }
                profileCoursesContainer.addView(row);
            } else {
                List<ScheduledClassItem> instClasses = repo.getCurrentInstructorClasses();
                Set<String> seenCourses = new LinkedHashSet<>();
                for (ScheduledClassItem item : instClasses) {
                    if (!seenCourses.add(item.course)) continue;
                    View row = inflater.inflate(android.R.layout.simple_list_item_2, profileCoursesContainer, false);
                    TextView t1 = row.findViewById(android.R.id.text1);
                    TextView t2 = row.findViewById(android.R.id.text2);
                    if (t1 != null) {
                        t1.setText(getCourseCode(item.course) + " • " + item.course);
                        t1.setTextColor(ContextCompat.getColor(this, R.color.labmap_text));
                        t1.setTypeface(null, Typeface.BOLD);
                    }
                    if (t2 != null) {
                        t2.setText("Room: " + item.room + " | " + item.getDayName() + " • " + item.getSlotTime());
                        t2.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                    }
                    profileCoursesContainer.addView(row);
                }
                if (seenCourses.isEmpty()) {
                    TextView empty = new TextView(this);
                    empty.setText("No scheduled courses assigned.");
                    empty.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                    profileCoursesContainer.addView(empty);
                }
            }
        }

        View notifContainer = findViewById(R.id.notificationContainer);
        TextView notifBadge = findViewById(R.id.notificationToggleBadge);
        TextView notifStatus = findViewById(R.id.notificationStatusText);
        updateNotificationUI(notifBadge, notifStatus);

        View.OnClickListener toggleNotif = v -> {
            boolean enabled = UserManager.isNotificationEnabled(this);
            UserManager.setNotificationEnabled(this, !enabled);
            updateNotificationUI(notifBadge, notifStatus);
        };
        if (notifContainer != null) notifContainer.setOnClickListener(toggleNotif);
        if (notifBadge != null) notifBadge.setOnClickListener(toggleNotif);
    }

    private void updateNotificationUI(TextView badge, TextView status) {
        if (badge == null || status == null) return;
        boolean enabled = UserManager.isNotificationEnabled(this);
        if (enabled) {
            badge.setText("On");
            badge.setBackgroundResource(R.drawable.bg_badge_green);
            badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime));
            status.setText("Schedule notifications enabled");
        } else {
            badge.setText("Off");
            badge.setBackgroundResource(R.drawable.bg_chip);
            badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
            status.setText("Schedule notifications disabled");
        }
    }

    private void collectTextViews(ViewGroup group, List<TextView> out) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof TextView) {
                out.add((TextView) child);
            } else if (child instanceof ViewGroup) {
                collectTextViews((ViewGroup) child, out);
            }
        }
    }

    private void openRoomDetails(String roomName, String roomSubtitle) {
        this.selectedRoomName = roomName;
        this.selectedRoomSubtitle = repo.getDynamicRoomSubtitle(roomName, roomSubtitle, debugClock);
        showScreen(R.layout.activity_lab_details, false);
    }

    private void setupDirectoryScreen() {
        if (pendingMove != null) {
            Toast.makeText(
                    this,
                    "Moving " + pendingMove.classTitle + " (" + pendingMove.fromDay + " • " + pendingMove.fromSlotTime + ") — select a room",
                    Toast.LENGTH_LONG
            ).show();
        }

        directoryGestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            private static final int SWIPE_THRESHOLD = 70;
            private static final int SWIPE_VELOCITY_THRESHOLD = 70;

            @Override
            public boolean onFling(MotionEvent e1, @NonNull MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null) return false;
                float diffX = e2.getX() - e1.getX();
                float diffY = e2.getY() - e1.getY();

                if (Math.abs(diffX) > Math.abs(diffY)
                        && Math.abs(diffX) > SWIPE_THRESHOLD
                        && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                    if (diffX < 0) {
                        if (currentFloorIndex < 4) {
                            selectFloor(currentFloorIndex + 1, 1);
                            return true;
                        }
                    } else {
                        if (currentFloorIndex > 0) {
                            selectFloor(currentFloorIndex - 1, -1);
                            return true;
                        }
                    }
                }
                return false;
            }
        });

        click(R.id.backButton, () -> showScreen(R.layout.activity_schedule, true));
        View stickyBar = findViewById(R.id.stickyCurrentRequestsBar);
        if (stickyBar != null) {
            stickyBar.setVisibility((UserManager.isStudent(this) || UserManager.isAdmin(this)) ? View.GONE : View.VISIBLE);
        }
        click(R.id.currentRequestsButton, () -> showScreen(R.layout.activity_current_requests, false));

        click(R.id.chipGround, () -> selectFloor(0, Integer.compare(0, currentFloorIndex)));
        click(R.id.chipFloor1, () -> selectFloor(1, Integer.compare(1, currentFloorIndex)));
        click(R.id.chipFloor2, () -> selectFloor(2, Integer.compare(2, currentFloorIndex)));
        click(R.id.chipFloor3, () -> selectFloor(3, Integer.compare(3, currentFloorIndex)));
        click(R.id.chipFloor4, () -> selectFloor(4, Integer.compare(4, currentFloorIndex)));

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

        click(R.id.hall1Card, () -> openRoomDetails("Hall 1", "120 Seats • General Lectures"));
        click(R.id.hall2Card, () -> openRoomDetails("Hall 2", "100 Seats • General Lectures"));
        click(R.id.hall3Card, () -> openRoomDetails("Hall 3", "150 Seats • Large Lectures"));
        click(R.id.auditorium1Card, () -> openRoomDetails("Auditorium 1", "300 Seats • Main Events"));

        click(R.id.labACard, () -> openRoomDetails("Lab A", "30 Workstations • General CS"));
        click(R.id.lab1Card, () -> openRoomDetails("Lab 1", "25 Workstations • General Lab"));
        click(R.id.lab2Card, () -> openRoomDetails("Lab 2", "30 Workstations • Linux & Networking"));

        click(R.id.auditorium2Card, () -> openRoomDetails("Auditorium 2", "200 Seats • Multimedia"));
        click(R.id.labBCard, () -> openRoomDetails("Lab B", "30 Workstations • AI & Data Science"));
        click(R.id.lab3Card, () -> openRoomDetails("Lab 3", "28 Workstations • General Lab"));
        click(R.id.lab4Card, () -> openRoomDetails("Lab 4", "30 Workstations • Software Eng."));

        click(R.id.auditorium3Card, () -> openRoomDetails("Auditorium 3", "250 Seats • Large Lectures"));
        click(R.id.labCCard, () -> openRoomDetails("Lab C", "32 Workstations • High Performance"));
        click(R.id.lab5Card, () -> openRoomDetails("Lab 5", "30 Workstations • Cybersecurity"));
        click(R.id.lab6Card, () -> openRoomDetails("Lab 6", "25 Workstations • General Lab"));

        click(R.id.labDCard, () -> openRoomDetails("Lab D", "30 Workstations • Embedded Systems"));
        click(R.id.lab7Card, () -> openRoomDetails("Lab 7", "28 Workstations • Robotics & IoT"));
        click(R.id.lab8Card, () -> openRoomDetails("Lab 8", "25 Workstations • General Lab"));

        selectFloor(currentFloorIndex, 0);
        refreshDirectoryRoomStatuses();
        applyDirectoryFilters();
    }

    private void updateFilterChipUI(TextView filterChip) {
        if (filterAvailableOnly) {
            filterChip.setBackgroundResource(R.drawable.bg_chip_selected);
            filterChip.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime_ink));
            filterChip.setTypeface(null, Typeface.BOLD);
        } else {
            filterChip.setBackgroundResource(R.drawable.bg_chip);
            filterChip.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
            filterChip.setTypeface(null, Typeface.NORMAL);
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

    private void applyDirectoryFilters() {
        String trimmedQuery = searchQuery.trim().toLowerCase(Locale.ROOT);
        boolean isSearching = !trimmedQuery.isEmpty();
        boolean isFiltering = isSearching || filterAvailableOnly;
        int[] layoutIds = {
                R.id.groundFloorLayout, R.id.floor1Layout, R.id.floor2Layout,
                R.id.floor3Layout, R.id.floor4Layout
        };

        float density = getResources().getDisplayMetrics().density;
        int floorTopMargin = Math.round(24 * density);
        int betweenFloorsMargin = Math.round(16 * density);
        boolean seenVisibleFloor = false;

        for (int i = 0; i < layoutIds.length; i++) {
            ViewGroup layout = findViewById(layoutIds[i]);
            if (layout == null) continue;

            layout.animate().cancel();
            layout.setTranslationX(0f);
            layout.setTranslationY(0f);
            layout.setAlpha(1f);

            boolean showLayout = isFiltering || (i == currentFloorIndex);
            layout.setVisibility(showLayout ? View.VISIBLE : View.GONE);

            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) layout.getLayoutParams();
            if (lp != null) {
                if (!showLayout) {
                    lp.topMargin = floorTopMargin;
                } else if (!seenVisibleFloor) {
                    lp.topMargin = floorTopMargin;
                    seenVisibleFloor = true;
                } else {
                    lp.topMargin = betweenFloorsMargin;
                }
                layout.setLayoutParams(lp);
            }
        }

        Map<Integer, String> cardToRoomId = getCardToRoomIdMap();
        for (Map.Entry<Integer, String> entry : cardToRoomId.entrySet()) {
            View card = findViewById(entry.getKey());
            if (card == null) continue;
            Room room = LabRepository.getInstance().getRoomById(entry.getValue());
            if (room == null) continue;

            card.animate().cancel();
            card.setTranslationX(0f);
            card.setTranslationY(0f);
            card.setAlpha(1f);

            String liveStatus = room.isAvailable()
                    ? repo.getLiveRoomDirectoryStatus(room.getName(), debugClock)
                    : "Unavailable";
            boolean isLiveAvailable = "Available".equalsIgnoreCase(liveStatus);

            boolean matchesFloor = isFiltering || (room.getFloor() == currentFloorIndex);
            boolean matchesAvailability = !filterAvailableOnly || isLiveAvailable;
            boolean matchesQuery = !isSearching
                    || room.getName().toLowerCase(Locale.ROOT).contains(trimmedQuery)
                    || room.getSubtitle().toLowerCase(Locale.ROOT).contains(trimmedQuery);

            card.setVisibility((matchesFloor && matchesAvailability && matchesQuery) ? View.VISIBLE : View.GONE);
        }

        for (int layoutId : layoutIds) {
            ViewGroup layout = findViewById(layoutId);
            if (layout == null || layout.getVisibility() != View.VISIBLE) continue;

            int count = layout.getChildCount();
            for (int idx = 0; idx < count; idx++) {
                View child = layout.getChildAt(idx);
                if (!(child instanceof android.widget.Space)) continue;

                child.animate().cancel();
                child.setTranslationX(0f);
                child.setTranslationY(0f);
                child.setAlpha(1f);

                boolean hasVisibleBefore = false;
                for (int b = idx - 1; b >= 0; b--) {
                    View prev = layout.getChildAt(b);
                    if (!(prev instanceof android.widget.Space)) {
                        hasVisibleBefore = (prev.getVisibility() == View.VISIBLE);
                        break;
                    }
                }

                boolean hasVisibleAfter = false;
                for (int a = idx + 1; a < count; a++) {
                    View next = layout.getChildAt(a);
                    if (!(next instanceof android.widget.Space)) {
                        hasVisibleAfter = (next.getVisibility() == View.VISIBLE);
                        break;
                    }
                }

                child.setVisibility((hasVisibleBefore && hasVisibleAfter) ? View.VISIBLE : View.GONE);
            }
        }
    }

    private void refreshDirectoryRoomStatuses() {
        Map<Integer, String> cardToRoomId = getCardToRoomIdMap();

        for (Map.Entry<Integer, String> entry : cardToRoomId.entrySet()) {
            View card = findViewById(entry.getKey());
            if (!(card instanceof ViewGroup)) continue;
            Room roomModel = LabRepository.getInstance().getRoomById(entry.getValue());

            List<TextView> texts = new ArrayList<>();
            collectTextViews((ViewGroup) card, texts);

            String roomName = null;
            TextView statusView = null;

            for (TextView tv : texts) {
                String txt = tv.getText() != null ? tv.getText().toString().trim() : "";
                if (txt.startsWith("Lab ") || txt.startsWith("Hall ") || txt.startsWith("Auditorium ")) {
                    roomName = txt;
                } else if (txt.equalsIgnoreCase("In use")
                        || txt.equalsIgnoreCase("Available")
                        || txt.equalsIgnoreCase("Unavailable")
                        || txt.equalsIgnoreCase("Occupied")) {
                    statusView = tv;
                }
            }

            if (roomName == null || statusView == null) continue;

            String liveStatus = (roomModel != null && !roomModel.isAvailable())
                    ? "Unavailable"
                    : repo.getLiveRoomDirectoryStatus(roomName, debugClock);
            statusView.setText(liveStatus);

            if ("Available".equals(liveStatus)) {
                card.setBackgroundResource(R.drawable.bg_card_available);
                statusView.setBackgroundResource(R.drawable.bg_badge_green);
                statusView.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime));
            } else if ("In use".equals(liveStatus)) {
                card.setBackgroundResource(R.drawable.bg_card_in_use);
                statusView.setBackgroundResource(R.drawable.bg_badge_orange);
                statusView.setTextColor(ContextCompat.getColor(this, R.color.labmap_danger_border));
            } else {
                card.setBackgroundResource(R.drawable.bg_card);
                statusView.setBackgroundResource(R.drawable.bg_badge_orange);
                statusView.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
            }

            for (TextView tv : texts) {
                if (tv == statusView) continue;
                String txt = tv.getText() != null ? tv.getText().toString().trim() : "";
                if (txt.contains("Free at")
                        || txt.contains("Free until")
                        || txt.contains("Unavailable")
                        || txt.contains("Available")
                        || txt.contains("Workstations")
                        || txt.contains("Seats")) {
                    tv.setSingleLine(true);
                    tv.setMaxLines(1);
                    tv.setEllipsize(TextUtils.TruncateAt.END);
                    tv.setText(repo.getDynamicRoomSubtitle(roomName, txt, debugClock));
                }
            }
        }
    }

    private void setupLabDetailsScreen() {
        TextView backButton = findViewById(R.id.backButton);
        if (backButton != null) {
            backButton.setText("← " + selectedRoomName);
        }
        TextView labSubtitleAlt = findViewById(R.id.labSubtitleText);
        if (labSubtitleAlt != null) {
            labSubtitleAlt.setText(selectedRoomSubtitle);
        }

        click(R.id.backButton, () -> showScreen(R.layout.activity_directory, true));

        click(R.id.chipSunday, () -> selectDay("Sunday", 0));
        click(R.id.chipMonday, () -> selectDay("Monday", 1));
        click(R.id.chipTuesday, () -> selectDay("Tuesday", 2));
        click(R.id.chipWednesday, () -> selectDay("Wednesday", 3));
        click(R.id.chipThursday, () -> selectDay("Thursday", 4));

        selectDay(selectedDay, selectedDayIndex);

        Button reqBtn = findViewById(R.id.requestReservationButton);
        if (reqBtn != null && (UserManager.isStudent(this) || UserManager.isAdmin(this))) {
            reqBtn.setVisibility(View.GONE);
        } else if (reqBtn != null) {
            reqBtn.setVisibility(View.VISIBLE);
            if (pendingMove != null && reqBtn.isEnabled()) {
                reqBtn.setText("MOVE HERE (" + selectedRoomName + " • " + selectedSlotTime + ")");
            }
        }

        click(R.id.requestReservationButton, () -> {
            if (pendingMove != null) {
                PendingMoveRequest pm = pendingMove;
                String sub = "Move " + pm.classTitle + " from " + pm.fromRoom + " (" + pm.fromDay + ", " + pm.fromSlotTime
                        + ") to " + selectedRoomName + " (" + selectedDay + ", " + selectedSlotTime + ")";
                upsertRequest(
                        selectedRoomName,
                        sub,
                        selectedDay,
                        selectedSlotTime,
                        "Move: " + pm.classTitle + " → " + selectedRoomName + " • " + selectedDay + " " + selectedSlotTime
                );
                pendingMove = null;
                showRequestSentDialog();
            } else {
                upsertRequest(
                        selectedRoomName,
                        selectedRoomSubtitle,
                        selectedDay,
                        selectedSlotTime,
                        "Lab Reservation • " + selectedRoomName
                );
                showRequestSentDialog();
            }
        });
    }

    private void selectDay(String dayName, int dayIndex) {
        this.selectedDay = dayName;
        this.selectedDayIndex = dayIndex;

        TextView scheduleTitleAlt = findViewById(R.id.dayScheduleTitleText);
        if (scheduleTitleAlt != null) {
            scheduleTitleAlt.setText(dayName + "’s schedule");
        }

        int[] dayChipIds = {
                R.id.chipSunday, R.id.chipMonday, R.id.chipTuesday, R.id.chipWednesday, R.id.chipThursday
        };

        for (int i = 0; i < dayChipIds.length; i++) {
            TextView chip = findViewById(dayChipIds[i]);
            if (chip != null) {
                if (i == dayIndex) {
                    chip.setBackgroundResource(R.drawable.bg_chip_selected);
                    chip.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime_ink));
                    chip.setTypeface(null, Typeface.BOLD);
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip);
                    chip.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
                    chip.setTypeface(null, Typeface.NORMAL);
                }
            }
        }

        updateSlotDisplay(dayIndex);

        ViewGroup slots = findViewById(R.id.slotsContainer);
        if (slots != null) {
            animateListItems(slots);
        }
    }

    private void updateSlotDisplay(int dayIndex) {
        SlotEntry[][] roomSchedule = repo.getDetailedRoomSchedule(selectedRoomName, debugClock);
        SlotEntry[] daySlots = roomSchedule[dayIndex];

        int[] frameIds = {R.id.slot1, R.id.slot2, R.id.slot3, R.id.slot4};
        int[] badgeIds = {R.id.slot1Badge, R.id.slot2Badge, R.id.slot3Badge, R.id.slot4Badge};
        int[] subIds = {R.id.slot1Text, R.id.slot2Text, R.id.slot3Text, R.id.slot4Text};
        String[] slotTimes = getResources().getStringArray(R.array.schedule_slot_times);

        int firstAvailable = -1;
        for (int k = 0; k < 4; k++) {
            if (daySlots[k].status == TimetableRepository.STATUS_AVAILABLE && firstAvailable == -1) {
                firstAvailable = k;
            }
        }

        Button requestBtn = findViewById(R.id.requestReservationButton);
        if (firstAvailable == -1) {
            if (requestBtn != null) {
                requestBtn.setEnabled(false);
                requestBtn.setText(repo.getActiveMinutesOfDay(debugClock) >= TimetableRepository.END_OF_DAY_MINUTES
                        ? "UNAVAILABLE AFTER 5:00 PM"
                        : "NO SLOTS AVAILABLE");
            }
        } else {
            if (daySlots[selectedSlotIndex].status != TimetableRepository.STATUS_AVAILABLE) {
                selectedSlotIndex = firstAvailable;
            }
            selectedSlotTime = slotTimes[selectedSlotIndex];
            if (requestBtn != null) {
                requestBtn.setEnabled(true);
                requestBtn.setText(pendingMove != null
                        ? "MOVE TO " + selectedRoomName + " (" + selectedSlotTime + ")"
                        : "REQUEST " + selectedSlotTime);
            }
        }

        for (int i = 0; i < 4; i++) {
            FrameLayout frame = findViewById(frameIds[i]);
            TextView badge = findViewById(badgeIds[i]);
            TextView sub = findViewById(subIds[i]);
            final int slotIdx = i;
            final SlotEntry slotInfo = daySlots[i];
            final String timeStr = slotTimes[i];

            if (frame != null && badge != null) {
                if (slotInfo.status == TimetableRepository.STATUS_INSTRUCTOR) {
                    boolean isStudentViewer = UserManager.isStudent(this);
                    if (isStudentViewer) {
                        badge.setText("Occupied");
                        badge.setBackgroundResource(R.drawable.bg_badge_orange);
                        badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_orange));
                        frame.setBackgroundResource(R.drawable.bg_slot);

                        if (sub != null) {
                            sub.setText(timeStr + " • " + slotInfo.desc);
                            sub.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                        }

                        click(frameIds[i], () -> Toast.makeText(
                                this,
                                slotInfo.desc + " • " + selectedRoomName,
                                Toast.LENGTH_SHORT
                        ).show());
                    } else {
                        badge.setText("Edit");
                        badge.setBackgroundResource(R.drawable.bg_badge_violet);
                        badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_violet));
                        frame.setBackgroundResource(R.drawable.bg_slot);

                        if (sub != null) {
                            sub.setText(timeStr + " • " + slotInfo.desc + " (Your Class)");
                            sub.setTextColor(ContextCompat.getColor(this, R.color.labmap_violet));
                        }

                        click(frameIds[i], () -> showManageClassDialog(selectedRoomName, selectedDay, timeStr, slotInfo.desc));
                    }
                } else if (slotInfo.status == TimetableRepository.STATUS_UNAVAILABLE) {
                    badge.setText("Unavailable");
                    badge.setBackgroundResource(R.drawable.bg_badge_orange);
                    badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
                    frame.setBackgroundResource(R.drawable.bg_slot);

                    if (sub != null) {
                        sub.setText(timeStr + " • " + slotInfo.desc);
                        sub.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
                    }

                    click(frameIds[i], () -> Toast.makeText(this, "Labs are unavailable outside operating hours", Toast.LENGTH_SHORT).show());
                } else if (slotInfo.status == TimetableRepository.STATUS_OCCUPIED) {
                    badge.setText("Occupied");
                    badge.setBackgroundResource(R.drawable.bg_badge_orange);
                    badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_orange));
                    frame.setBackgroundResource(R.drawable.bg_slot);

                    if (sub != null) {
                        sub.setText(timeStr + " • " + slotInfo.desc);
                        sub.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                    }

                    click(frameIds[i], () -> Toast.makeText(this, "This time slot is occupied", Toast.LENGTH_SHORT).show());
                } else {
                    badge.setText("Available");
                    badge.setBackgroundResource(R.drawable.bg_badge_green);
                    badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime));

                    if (sub != null) {
                        sub.setText(timeStr + " • Available for reservation");
                        sub.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                    }

                    if (i == selectedSlotIndex) {
                        frame.setBackgroundResource(R.drawable.bg_slot_selected);
                    } else {
                        frame.setBackgroundResource(R.drawable.bg_slot_available);
                    }

                    click(frameIds[i], () -> {
                        selectedSlotIndex = slotIdx;
                        selectedSlotTime = slotTimes[slotIdx];
                        updateSlotDisplay(dayIndex);
                    });
                }
            }
        }
    }

    private void showManageClassDialog(String room, String day, String slotTime, String classTitle) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_manage_class);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView titleView = dialog.findViewById(R.id.dialogClassTitle);
        if (titleView != null) {
            titleView.setText(classTitle);
        }

        TextView subView = dialog.findViewById(R.id.dialogClassSubtitle);
        if (subView != null) {
            subView.setText(room + " • " + day + ", " + slotTime);
        }

        Button moveBtn = dialog.findViewById(R.id.moveClassButton);
        if (moveBtn != null) {
            moveBtn.setOnClickListener(v -> {
                dialog.dismiss();
                pendingMove = new PendingMoveRequest(room, day, slotTime, classTitle);
                Toast.makeText(this, "Pick a room & slot in Campus Directory", Toast.LENGTH_SHORT).show();
                showScreen(R.layout.activity_directory, false);
            });
        }

        Button cancelBtn = dialog.findViewById(R.id.cancelClassButton);
        if (cancelBtn != null) {
            cancelBtn.setOnClickListener(v -> {
                dialog.dismiss();
                upsertRequest(room, "Cancellation Request: " + classTitle, day, slotTime, "Cancel: " + classTitle);
                showScreen(R.layout.activity_current_requests, false);
            });
        }

        Button closeBtn = dialog.findViewById(R.id.closeDialogButton);
        if (closeBtn != null) {
            closeBtn.setOnClickListener(v -> dialog.dismiss());
        }

        dialog.show();
    }

    private void setupCurrentRequestsScreen() {
        click(R.id.backToDirectoryButton, () -> showScreen(R.layout.activity_directory, true));

        LinearLayout container = findViewById(R.id.requestsContainer);
        View emptyContainer = findViewById(R.id.emptyStateCard);
        TextView countText = findViewById(R.id.requestsCountTextView);

        InstructorAccount acc = repo.getCurrentInstructor();
        String activeEmail = (acc != null) ? acc.email : UserManager.getUserEmail(this);
        List<ReservationRequest> myRequests = LabRepository.getInstance().getRequestsForInstructor(activeEmail);

        if (container != null) {
            container.removeAllViews();
        }

        if (!myRequests.isEmpty()) {
            if (container != null) container.setVisibility(View.VISIBLE);
            if (emptyContainer != null) emptyContainer.setVisibility(View.GONE);
            if (countText != null) countText.setText(String.format(Locale.US, "%02d", myRequests.size()));

            if (container != null) {
                LayoutInflater inflater = LayoutInflater.from(this);
                for (final ReservationRequest r : myRequests) {
                    View card = inflater.inflate(R.layout.item_request_card, container, false);
                    TextView roomTitle = card.findViewById(R.id.requestRoomTitle);
                    TextView roomSub = card.findViewById(R.id.requestRoomSubtitle);
                    TextView statusBadge = card.findViewById(R.id.requestStatusBadge);
                    TextView timeText = card.findViewById(R.id.requestTimeText);
                    TextView noteText = card.findViewById(R.id.requestNoteText);
                    Button cancelBtn = card.findViewById(R.id.cancelRequestButton);

                    if (roomTitle != null) roomTitle.setText(r.getRoomName());
                    if (roomSub != null) roomSub.setText(r.getSubtitle());
                    if (timeText != null) timeText.setText(r.getDay() + " • " + r.getTimeSlot());
                    if (noteText != null) noteText.setText(r.getNote());
                    if (statusBadge != null) {
                        statusBadge.setText(r.getStatus());
                        if ("Approved".equalsIgnoreCase(r.getStatus())) {
                            statusBadge.setBackgroundResource(R.drawable.bg_badge_green);
                            statusBadge.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime));
                        } else if ("Rejected".equalsIgnoreCase(r.getStatus())) {
                            statusBadge.setBackgroundResource(R.drawable.bg_badge_orange);
                            statusBadge.setTextColor(ContextCompat.getColor(this, R.color.labmap_danger));
                        } else {
                            statusBadge.setBackgroundResource(R.drawable.bg_badge_orange);
                            statusBadge.setTextColor(ContextCompat.getColor(this, R.color.labmap_orange));
                        }
                    }
                    if (cancelBtn != null) {
                        boolean isPending = "Pending".equalsIgnoreCase(r.getStatus());
                        cancelBtn.setVisibility(isPending ? View.VISIBLE : View.GONE);
                        cancelBtn.setEnabled(isPending);
                        cancelBtn.setOnClickListener(v -> {
                            if (!"Pending".equalsIgnoreCase(r.getStatus())) {
                                return;
                            }
                            LabRepository.getInstance().cancelReservationRequest(r.getId());
                            Toast.makeText(this, "Cancelled request #" + r.getId(), Toast.LENGTH_SHORT).show();
                            setupCurrentRequestsScreen();
                        });
                    }
                    container.addView(card);
                }
            }
        } else {
            if (container != null) container.setVisibility(View.GONE);
            if (emptyContainer != null) emptyContainer.setVisibility(View.VISIBLE);
            if (countText != null) countText.setText("00");
        }
    }

    private void selectFloor(int floorIndex, int direction) {
        this.currentFloorIndex = floorIndex;
        int[] chipIds = {R.id.chipGround, R.id.chipFloor1, R.id.chipFloor2, R.id.chipFloor3, R.id.chipFloor4};
        int[] layoutIds = {R.id.groundFloorLayout, R.id.floor1Layout, R.id.floor2Layout, R.id.floor3Layout, R.id.floor4Layout};

        for (int i = 0; i < 5; i++) {
            TextView chip = findViewById(chipIds[i]);
            ViewGroup layout = findViewById(layoutIds[i]);

            if (chip != null) {
                if (i == floorIndex) {
                    chip.setBackgroundResource(R.drawable.bg_chip_selected);
                    chip.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime_ink));
                    chip.setTypeface(null, Typeface.BOLD);
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip);
                    chip.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
                    chip.setTypeface(null, Typeface.NORMAL);
                }
            }

            if (layout != null) {
                if (i == floorIndex) {
                    layout.setVisibility(View.VISIBLE);
                    animateFloorSlide(layout, direction);
                } else {
                    layout.setVisibility(View.GONE);
                }
            }
        }
        refreshDirectoryRoomStatuses();
        applyDirectoryFilters();
    }

    private void animateFloorSlide(ViewGroup layout, int direction) {
        if (layout == null) return;

        if (direction != 0) {
            float startX = (direction > 0) ? 280f : -280f;
            layout.setAlpha(0f);
            layout.setTranslationX(startX);
            layout.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(220)
                    .setInterpolator(new DecelerateInterpolator(1.5f))
                    .start();
        } else {
            animateListItems(layout);
        }
    }

    private void animateListItems(ViewGroup container) {
        if (container == null) return;
        int childCount = container.getChildCount();
        long delay = 0;

        for (int i = 0; i < childCount; i++) {
            View child = container.getChildAt(i);
            if (child == null || child.getVisibility() != View.VISIBLE) continue;

            child.setAlpha(0f);
            child.setTranslationY(36f);
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(delay)
                    .setDuration(180)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();

            delay += 40;
        }
    }

    private void wireProfileButton() {
        View profile = findViewById(R.id.profileButton);
        if (profile != null && currentLayout != R.layout.activity_profile) {
            click(R.id.profileButton, () -> {
                profileReturnLayout = currentLayout;
                showScreen(R.layout.activity_profile, false);
            });
        }
    }

    private void click(int id, Runnable action) {
        View view = findViewById(id);
        if (view != null) {
            view.setOnClickListener(v -> {
                if (currentLayout == R.layout.activity_directory && isSwipingDirectory) {
                    return;
                }
                v.animate()
                        .scaleX(0.95f)
                        .scaleY(0.95f)
                        .setDuration(60)
                        .withEndAction(() -> v.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(60)
                                .withEndAction(action)
                                .start())
                        .start();
            });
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
        int pos = 1;
        int idx = 0;
        for (String opt : options) {
            if (opt.equalsIgnoreCase(savedLeadTime)) {
                pos = idx;
                break;
            }
            idx++;
        }
        spinner.setSelection(pos);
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
            done.setOnClickListener(view -> {
                dialog.dismiss();
                showScreen(R.layout.activity_current_requests, false);
            });
        }
        dialog.show();
    }
}
