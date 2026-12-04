package com.example.labmap;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@SuppressLint("SetTextI18n")
public class MainActivity extends AppCompatActivity {
    private static class ReservationRequest {
        final String id;
        final String instructorEmail;
        final String roomName;
        final String roomSubtitle;
        final String day;
        final String slotTime;
        final String label;

        ReservationRequest(String id, String instructorEmail, String roomName, String roomSubtitle,
                           String day, String slotTime, String label) {
            this.id = id;
            this.instructorEmail = instructorEmail;
            this.roomName = roomName;
            this.roomSubtitle = roomSubtitle;
            this.day = day;
            this.slotTime = slotTime;
            this.label = label;
        }
    }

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

    private String selectedRoomName = "Lab A";
    private String selectedRoomSubtitle = "30 Workstations • General CS";
    private String selectedDay = "Monday";
    private int selectedDayIndex = 1;
    private int selectedSlotIndex = 2;
    private String selectedSlotTime = "1:00 PM – 3:00 PM";

    private final List<ReservationRequest> activeRequests = new ArrayList<>();
    private int requestCounter = 1;

    private int currentFloorIndex = 1;
    private GestureDetector directoryGestureDetector;
    private boolean isSwipingDirectory = false;
    private float touchDownX = 0f;
    private float touchDownY = 0f;

    private final TimetableRepository repo = new TimetableRepository();
    private final DebugClockOverlay debugClock = new DebugClockOverlay();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showScreen(R.layout.activity_sign_in, false);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentLayout == R.layout.activity_sign_in) {
                    finish();
                } else if (currentLayout == R.layout.activity_directory
                        || currentLayout == R.layout.activity_current_requests) {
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
        }
    }

    private void upsertRequest(String roomName, String roomSubtitle, String day, String slotTime, String label) {
        InstructorAccount acc = repo.getCurrentInstructor();
        String email = (acc != null) ? acc.email.toLowerCase(Locale.ROOT) : "default@labmap.edu";
        String normDay = day != null ? day.trim() : "";
        String normSlot = slotTime != null ? slotTime.trim() : "";

        boolean replaced = false;
        for (int i = 0; i < activeRequests.size(); i++) {
            ReservationRequest existing = activeRequests.get(i);
            if (existing.instructorEmail.equalsIgnoreCase(email)
                    && existing.day.equalsIgnoreCase(normDay)
                    && existing.slotTime.equalsIgnoreCase(normSlot)) {
                activeRequests.set(i, new ReservationRequest(
                        existing.id, email, roomName, roomSubtitle, normDay, normSlot, label
                ));
                replaced = true;
                break;
            }
        }

        if (!replaced) {
            String newId = String.format(Locale.US, "REQ-%03d", requestCounter++);
            activeRequests.add(new ReservationRequest(
                    newId, email, roomName, roomSubtitle, normDay, normSlot, label
            ));
            Toast.makeText(this, "Added request (" + normDay + " • " + normSlot + ")", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Replaced request for " + normDay + " • " + normSlot, Toast.LENGTH_SHORT).show();
        }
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
        }

        debugClock.attach(this, this::onClockChanged);
    }

    private void setupSignInScreen() {
        EditText emailField = findEmailEditText();
        InstructorAccount current = repo.getCurrentInstructor();
        if (emailField != null && current != null && emailField.getText().toString().trim().isEmpty()) {
            emailField.setText(current.email);
        }

        click(R.id.signInButton, () -> {
            EditText input = findEmailEditText();
            String typed = (input != null) ? input.getText().toString().trim() : "";
            InstructorAccount resolved = repo.resolveAccount(typed);
            if (resolved == null) {
                if (input != null) {
                    input.setError("Account not found");
                }
                Toast.makeText(this, "Invalid email or account", Toast.LENGTH_SHORT).show();
                return;
            }
            repo.setCurrentInstructor(resolved);
            Toast.makeText(this, "Signed in as " + resolved.name, Toast.LENGTH_SHORT).show();
            showScreen(R.layout.activity_schedule, false);
        });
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
        if (c.contains("بحوث عمليات") || c.toLowerCase(Locale.ROOT).contains("operations")) return "OR";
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
        click(R.id.campusDirectoryButton, () -> showScreen(R.layout.activity_directory, false));
        click(R.id.currentRequestsButton, () -> showScreen(R.layout.activity_current_requests, false));

        String[] periodHeaders = getResources().getStringArray(R.array.schedule_period_headers);
        int[] headerIds = {R.id.periodHeader0, R.id.periodHeader1, R.id.periodHeader2, R.id.periodHeader3};
        for (int h = 0; h < headerIds.length && h < periodHeaders.length; h++) {
            TextView headerView = findViewById(headerIds[h]);
            if (headerView != null) {
                headerView.setText(periodHeaders[h]);
            }
        }

        int[][] matrixIds = {
                {R.id.sunSlot0, R.id.sunSlot1, R.id.sunSlot2, R.id.sunSlot3},
                {R.id.monSlot0, R.id.monSlot1, R.id.monSlot2, R.id.monSlot3},
                {R.id.tueSlot0, R.id.tueSlot1, R.id.tueSlot2, R.id.tueSlot3},
                {R.id.wedSlot0, R.id.wedSlot1, R.id.wedSlot2, R.id.wedSlot3},
                {R.id.thuSlot0, R.id.thuSlot1, R.id.thuSlot2, R.id.thuSlot3}
        };

        for (int[] row : matrixIds) {
            for (int id : row) {
                View v = findViewById(id);
                if (v != null) {
                    v.setBackgroundResource(0);
                    v.setOnClickListener(null);
                    if (v instanceof TextView) {
                        ((TextView) v).setText("—");
                    }
                }
            }
        }

        float primaryPx = getResources().getDimension(R.dimen.schedule_cell_text_size);
        float subPx = getResources().getDimension(R.dimen.schedule_cell_sub_text_size);

        List<ScheduledClassItem> classes = repo.getCurrentInstructorClasses();
        Map<String, List<ScheduledClassItem>> cellBuckets = new HashMap<>();

        for (ScheduledClassItem item : classes) {
            if (item.day < 0 || item.day >= matrixIds.length) continue;
            int clampedSlot = Math.max(0, Math.min(item.slot, matrixIds[item.day].length - 1));
            int targetId = matrixIds[item.day][clampedSlot];
            cellBuckets.computeIfAbsent(targetId + "", k -> new ArrayList<>()).add(item);
        }

        int[][] orderedSlots = {
                {R.id.sunSlot0, R.id.sunSlot1, R.id.sunSlot2, R.id.sunSlot3},
                {R.id.monSlot0, R.id.monSlot1, R.id.monSlot2, R.id.monSlot3},
                {R.id.tueSlot0, R.id.tueSlot1, R.id.tueSlot2, R.id.tueSlot3},
                {R.id.wedSlot0, R.id.wedSlot1, R.id.wedSlot2, R.id.wedSlot3},
                {R.id.thuSlot0, R.id.thuSlot1, R.id.thuSlot2, R.id.thuSlot3}
        };

        for (int d = 0; d < orderedSlots.length; d++) {
            for (int s = 0; s < orderedSlots[d].length; s++) {
                int targetId = orderedSlots[d][s];
                List<ScheduledClassItem> bucket = cellBuckets.get(targetId + "");
                if (bucket == null || bucket.isEmpty()) continue;

                View cell = findViewById(targetId);
                if (cell == null) continue;

                ScheduledClassItem primaryItem = bucket.get(0);
                String code = getCourseCode(primaryItem.course);
                CourseTheme theme = getCourseTheme(primaryItem.course);
                int textColor = ContextCompat.getColor(this, theme.textColorRes);

                cell.setBackgroundResource(theme.slotDrawableRes);

                int extraCount = bucket.size() - 1;
                String labelText = getCourseCode(primaryItem.course)
                        + " • " + primaryItem.room
                        + "\n" + primaryItem.sessionType + " (" + primaryItem.track + ")"
                        + (extraCount > 0 ? "\n+" + extraCount + " more" : "");

                if (cell instanceof TextView) {
                    TextView tv = (TextView) cell;
                    tv.setTextColor(Color.WHITE);
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, primaryPx);
                    tv.setMaxLines(4);
                    tv.setEllipsize(TextUtils.TruncateAt.END);
                    tv.setText(labelText);
                } else if (cell instanceof ViewGroup) {
                    List<TextView> cellTexts = new ArrayList<>();
                    collectTextViews((ViewGroup) cell, cellTexts);
                    if (!cellTexts.isEmpty()) {
                        TextView primary = cellTexts.get(0);
                        primary.setTextColor(textColor);
                        primary.setTypeface(null, Typeface.BOLD);
                        primary.setTextSize(TypedValue.COMPLEX_UNIT_PX, primaryPx);
                        primary.setMaxLines(1);
                        primary.setEllipsize(TextUtils.TruncateAt.END);
                        primary.setText(code + " • " + primaryItem.room + " (" + primaryItem.track + ")");
                    }
                    if (cellTexts.size() > 1) {
                        TextView secondary = cellTexts.get(1);
                        secondary.setTextColor(Color.WHITE);
                        secondary.setTextSize(TypedValue.COMPLEX_UNIT_PX, subPx);
                        secondary.setMaxLines(1);
                        secondary.setEllipsize(TextUtils.TruncateAt.END);
                        secondary.setText(extraCount > 0
                                ? primaryItem.sessionType + " (+" + extraCount + ")"
                                : primaryItem.sessionType + " (" + primaryItem.track + ")");
                    }
                }

                final String blockTitle = extraCount > 0
                        ? code + " • " + primaryItem.room + " (" + primaryItem.track + ") [+" + extraCount + " in slot]"
                        : code + " (" + primaryItem.course + ") • " + primaryItem.sessionType + " (" + primaryItem.track + ")";
                click(targetId, () -> showManageClassDialog(
                        primaryItem.room,
                        primaryItem.getDayName(),
                        primaryItem.getSlotTime(),
                        blockTitle
                ));
            }
        }

        InstructorAccount current = repo.getCurrentInstructor();
        List<String> courseList = new ArrayList<>();
        if (current != null) {
            courseList.addAll(current.courses);
        }

        int[] courseCardIds = {R.id.courseCaCard, R.id.courseOrCard};
        for (int i = 0; i < courseCardIds.length; i++) {
            View card = findViewById(courseCardIds[i]);
            if (card == null) continue;

            if (i < courseList.size()) {
                final String courseName = courseList.get(i);
                final String code = getCourseCode(courseName);
                CourseTheme theme = getCourseTheme(courseName);
                int textColor = ContextCompat.getColor(this, theme.textColorRes);
                card.setVisibility(View.VISIBLE);

                String targetRoom = "Lab A";
                String targetSubtitle = "30 Workstations • General CS";
                Set<String> seenEntries = new LinkedHashSet<>();
                int sectionCount = 0;

                for (ScheduledClassItem item : classes) {
                    if (item.course.equals(courseName)) {
                        if (sectionCount == 0) {
                            targetRoom = item.room;
                            targetSubtitle = item.room + " • " + item.getDayName() + " • " + item.getSlotTime();
                        }
                        seenEntries.add(item.room + " (" + item.sessionType + " • " + item.track + ")");
                        sectionCount++;
                    }
                }

                String summaryStr = seenEntries.isEmpty()
                        ? "Active Faculty Course"
                        : String.join(" • ", seenEntries);

                if (card instanceof ViewGroup) {
                    List<TextView> cardTexts = new ArrayList<>();
                    collectTextViews((ViewGroup) card, cardTexts);
                    if (cardTexts.size() >= 3) {
                        TextView badge = cardTexts.get(0);
                        badge.setText(code);
                        badge.setTextColor(textColor);
                        badge.setBackgroundResource(theme.badgeDrawableRes);

                        TextView title = cardTexts.get(1);
                        title.setText(courseName + " (" + code + ")");

                        TextView sub = cardTexts.get(2);
                        sub.setText(summaryStr);
                    } else if (cardTexts.size() == 2) {
                        cardTexts.get(0).setText(courseName + " (" + code + ")");
                        cardTexts.get(1).setText(summaryStr);
                    } else if (!cardTexts.isEmpty()) {
                        cardTexts.get(0).setText(courseName + " (" + code + ")");
                    }
                }

                final String finalRoom = targetRoom;
                final String finalSub = targetSubtitle;
                click(courseCardIds[i], () -> openRoomDetails(finalRoom, finalSub));
            } else {
                card.setVisibility(View.GONE);
            }
        }

        ViewGroup mainContainer = findViewById(R.id.scheduleMainContainer);
        if (mainContainer != null) {
            animateListItems(mainContainer);
        }
    }

    private void setupProfileScreen() {
        click(R.id.backButton, () -> showScreen(profileReturnLayout, true));
        click(R.id.signOutButton, () -> {
            InstructorAccount current = repo.getCurrentInstructor();
            if (current != null) {
                Toast.makeText(this, "Signed out of " + current.name, Toast.LENGTH_SHORT).show();
            }
            pendingMove = null;
            showScreen(R.layout.activity_sign_in, true);
        });
        configureReminderSpinner();

        ViewGroup root = findViewById(android.R.id.content);
        InstructorAccount current = repo.getCurrentInstructor();
        if (root != null && current != null) {
            List<TextView> texts = new ArrayList<>();
            collectTextViews(root, texts);
            for (TextView tv : texts) {
                CharSequence cur = tv.getText();
                if (cur == null) continue;
                String s = cur.toString();
                if (s.contains("@")) {
                    tv.setText(current.email);
                } else if (s.contains("•") || s.contains("Architecture") || s.contains("Courses")) {
                    tv.setText(current.getCoursesSummary());
                }
            }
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
        click(R.id.currentRequestsButton, () -> showScreen(R.layout.activity_current_requests, false));

        click(R.id.chipGround, () -> selectFloor(0, Integer.compare(0, currentFloorIndex)));
        click(R.id.chipFloor1, () -> selectFloor(1, Integer.compare(1, currentFloorIndex)));
        click(R.id.chipFloor2, () -> selectFloor(2, Integer.compare(2, currentFloorIndex)));
        click(R.id.chipFloor3, () -> selectFloor(3, Integer.compare(3, currentFloorIndex)));
        click(R.id.chipFloor4, () -> selectFloor(4, Integer.compare(4, currentFloorIndex)));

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
    }

    private void refreshDirectoryRoomStatuses() {
        int[] cardIds = {
                R.id.hall1Card, R.id.hall2Card, R.id.hall3Card, R.id.auditorium1Card,
                R.id.labACard, R.id.lab1Card, R.id.lab2Card,
                R.id.auditorium2Card, R.id.labBCard, R.id.lab3Card, R.id.lab4Card,
                R.id.auditorium3Card, R.id.labCCard, R.id.lab5Card, R.id.lab6Card,
                R.id.labDCard, R.id.lab7Card, R.id.lab8Card
        };

        for (int cardId : cardIds) {
            View card = findViewById(cardId);
            if (!(card instanceof ViewGroup)) continue;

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

            String liveStatus = repo.getLiveRoomDirectoryStatus(roomName, debugClock);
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
        TextView subtitle = findViewById(R.id.roomSubtitle);
        if (subtitle != null) {
            subtitle.setText(selectedRoomSubtitle);
        }

        click(R.id.backButton, () -> showScreen(R.layout.activity_directory, true));

        click(R.id.chipSunday, () -> selectDay("Sunday", 0));
        click(R.id.chipMonday, () -> selectDay("Monday", 1));
        click(R.id.chipTuesday, () -> selectDay("Tuesday", 2));
        click(R.id.chipWednesday, () -> selectDay("Wednesday", 3));
        click(R.id.chipThursday, () -> selectDay("Thursday", 4));

        updateSlotDisplay(selectedDayIndex);

        Button reqBtn = findViewById(R.id.requestReservationButton);
        if (reqBtn != null && pendingMove != null && reqBtn.isEnabled()) {
            reqBtn.setText("MOVE HERE (" + selectedRoomName + " • " + selectedSlotTime + ")");
        }

        click(R.id.requestReservationButton, () -> {
            if (pendingMove != null) {
                PendingMoveRequest pm = pendingMove;
                pendingMove = null;
                String sub = "Move " + pm.classTitle + " from " + pm.fromRoom + " (" + pm.fromDay + ", " + pm.fromSlotTime
                        + ") to " + selectedRoomName + " (" + selectedDay + ", " + selectedSlotTime + ")";
                upsertRequest(
                        selectedRoomName,
                        sub,
                        selectedDay,
                        selectedSlotTime,
                        "Move: " + pm.classTitle + " → " + selectedRoomName + " • " + selectedDay + " " + selectedSlotTime
                );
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

        TextView scheduleTitle = findViewById(R.id.dayScheduleTitle);
        if (scheduleTitle != null) {
            scheduleTitle.setText(dayName + "’s schedule");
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

        int[] frameIds = {R.id.slot1Frame, R.id.slot2Frame, R.id.slot3Frame, R.id.slot4Frame};
        int[] badgeIds = {R.id.slot1Badge, R.id.slot2Badge, R.id.slot3Badge, R.id.slot4Badge};
        int[] subIds = {R.id.slot1Sub, R.id.slot2Sub, R.id.slot3Sub, R.id.slot4Sub};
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
                    badge.setText("Edit");
                    badge.setBackgroundResource(R.drawable.bg_badge_violet);
                    badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_violet));
                    frame.setBackgroundResource(R.drawable.bg_slot);

                    if (sub != null) {
                        sub.setText(slotInfo.desc + " (Your Class)");
                        sub.setTextColor(ContextCompat.getColor(this, R.color.labmap_violet));
                    }

                    click(frameIds[i], () -> showManageClassDialog(selectedRoomName, selectedDay, timeStr, slotInfo.desc));
                } else if (slotInfo.status == TimetableRepository.STATUS_UNAVAILABLE) {
                    badge.setText("Unavailable");
                    badge.setBackgroundResource(R.drawable.bg_badge_orange);
                    badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
                    frame.setBackgroundResource(R.drawable.bg_slot);

                    if (sub != null) {
                        sub.setText(slotInfo.desc);
                        sub.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
                    }

                    click(frameIds[i], () -> Toast.makeText(this, "Labs are unavailable outside operating hours", Toast.LENGTH_SHORT).show());
                } else if (slotInfo.status == TimetableRepository.STATUS_OCCUPIED) {
                    badge.setText("Occupied");
                    badge.setBackgroundResource(R.drawable.bg_badge_orange);
                    badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_orange));
                    frame.setBackgroundResource(R.drawable.bg_slot);

                    if (sub != null) {
                        sub.setText(slotInfo.desc);
                        sub.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_soft));
                    }

                    click(frameIds[i], () -> Toast.makeText(this, "This time slot is occupied", Toast.LENGTH_SHORT).show());
                } else {
                    badge.setText("Available");
                    badge.setBackgroundResource(R.drawable.bg_badge_green);
                    badge.setTextColor(ContextCompat.getColor(this, R.color.labmap_lime));

                    if (sub != null) {
                        sub.setText("Available for reservation");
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

        View activeContainer = findViewById(R.id.requestCardContainer);
        View emptyContainer = findViewById(R.id.emptyRequestContainer);
        TextView countText = findViewById(R.id.requestCountText);

        InstructorAccount acc = repo.getCurrentInstructor();
        String currentEmail = (acc != null) ? acc.email : "";
        List<ReservationRequest> mine = new ArrayList<>();
        for (ReservationRequest req : activeRequests) {
            if (currentEmail.isEmpty() || req.instructorEmail.equalsIgnoreCase(currentEmail)) {
                mine.add(req);
            }
        }

        if (!mine.isEmpty()) {
            if (activeContainer != null) activeContainer.setVisibility(View.VISIBLE);
            if (emptyContainer != null) emptyContainer.setVisibility(View.GONE);
            if (countText != null) countText.setText(String.format(Locale.US, "%02d", mine.size()));

            ReservationRequest primary = mine.get(0);
            TextView roomTitle = findViewById(R.id.requestRoomTitle);
            if (roomTitle != null) roomTitle.setText(primary.roomName + " (" + primary.id + ")");

            TextView roomSub = findViewById(R.id.requestRoomSubtitle);
            if (roomSub != null) roomSub.setText(primary.roomSubtitle);

            TextView timeText = findViewById(R.id.requestTimeText);
            if (timeText != null) timeText.setText(primary.day + " • " + primary.slotTime);

            click(R.id.cancelRequestButton, () -> {
                if (!mine.isEmpty()) {
                    activeRequests.remove(mine.get(0));
                    Toast.makeText(this, "Request cancelled", Toast.LENGTH_SHORT).show();
                }
                setupCurrentRequestsScreen();
            });

            if (activeContainer instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) activeContainer.getParent();
                if (parent != null) {
                    View extraList = parent.findViewWithTag("extra_requests_list");
                    if (extraList != null) parent.removeView(extraList);

                    if (mine.size() > 1) {
                        float density = getResources().getDisplayMetrics().density;
                        LinearLayout extra = new LinearLayout(this);
                        extra.setTag("extra_requests_list");
                        extra.setOrientation(LinearLayout.VERTICAL);

                        for (int i = 1; i < mine.size(); i++) {
                            final ReservationRequest r = mine.get(i);
                            LinearLayout row = new LinearLayout(this);
                            row.setOrientation(LinearLayout.VERTICAL);
                            row.setBackgroundResource(R.drawable.bg_card);
                            int p = Math.round(14 * density);
                            row.setPadding(p, p, p, p);

                            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                            );
                            lp.setMargins(0, Math.round(10 * density), 0, 0);
                            row.setLayoutParams(lp);

                            TextView t1 = new TextView(this);
                            t1.setText(r.roomName + " • " + r.label + " (" + r.id + ")");
                            t1.setTextColor(Color.WHITE);
                            t1.setTextSize(14f);
                            t1.setTypeface(null, Typeface.BOLD);

                            TextView t2 = new TextView(this);
                            t2.setText(r.day + " • " + r.slotTime + " (Tap to cancel)");
                            t2.setTextColor(ContextCompat.getColor(this, R.color.labmap_text_muted));
                            t2.setTextSize(12f);

                            row.addView(t1);
                            row.addView(t2);
                            row.setOnClickListener(v -> {
                                Iterator<ReservationRequest> it = activeRequests.iterator();
                                while (it.hasNext()) {
                                    if (it.next().id.equals(r.id)) {
                                        it.remove();
                                        break;
                                    }
                                }
                                Toast.makeText(this, "Removed " + r.id, Toast.LENGTH_SHORT).show();
                                setupCurrentRequestsScreen();
                            });

                            extra.addView(row);
                        }

                        int idx = parent.indexOfChild(activeContainer);
                        parent.addView(extra, idx + 1);
                    }
                }
            }
        } else {
            if (activeContainer != null) activeContainer.setVisibility(View.GONE);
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
            done.setOnClickListener(view -> {
                dialog.dismiss();
                showScreen(R.layout.activity_current_requests, false);
            });
        }
        dialog.show();
    }
}