package com.example.labmap.repository;

import com.example.labmap.DebugClockOverlay;
import com.example.labmap.TimetableRepository;
import com.example.labmap.model.ReservationRequest;
import com.example.labmap.model.Room;
import com.example.labmap.model.TimeSlot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class LabRepository {
    private static LabRepository instance;

    private final Map<String, Room> roomMap = new LinkedHashMap<>();
    private final List<ReservationRequest> reservationRequests = new ArrayList<>();
    private final AtomicInteger requestIdCounter = new AtomicInteger(1);

    private LabRepository() {
        initRooms();
    }

    public static synchronized LabRepository getInstance() {
        if (instance == null) {
            instance = new LabRepository();
        }
        return instance;
    }

    public Room getRoomById(String id) {
        return roomMap.get(id);
    }

    public List<Room> getAllRooms() {
        return new ArrayList<>(roomMap.values());
    }

    public List<ReservationRequest> getReservationRequests() {
        checkAndMarkConflicts();
        return new ArrayList<>(reservationRequests);
    }

    public List<ReservationRequest> getRequestsForInstructor(String email) {
        checkAndMarkConflicts();
        List<ReservationRequest> result = new ArrayList<>();
        if (email == null) return result;
        for (ReservationRequest req : reservationRequests) {
            if (email.equalsIgnoreCase(req.getInstructorEmail())) {
                result.add(req);
            }
        }
        return result;
    }

    public ReservationRequest addReservationRequestWithInstructor(String roomId, String day, String timeSlotText, String instructorName, String instructorEmail) {
        Room room = getRoomById(roomId);
        String roomName = room != null ? room.getName() : "Lab A";
        String subtitle = room != null ? "Floor " + room.getFloor() + " • " + room.getSubtitle() : "Floor 1 • General CS";

        // Replace existing pending request from the same instructor for the exact same day & slot
        for (int i = 0; i < reservationRequests.size(); i++) {
            ReservationRequest existing = reservationRequests.get(i);
            if ("Pending".equalsIgnoreCase(existing.getStatus())
                    && existing.getInstructorEmail().equalsIgnoreCase(instructorEmail)
                    && existing.getDay().equalsIgnoreCase(day)
                    && existing.getTimeSlot().equalsIgnoreCase(timeSlotText)) {
                ReservationRequest replacement = new ReservationRequest(
                        existing.getId(),
                        roomId,
                        roomName,
                        subtitle,
                        day,
                        timeSlotText,
                        "Pending",
                        "Awaiting admin review",
                        instructorName,
                        instructorEmail
                );
                reservationRequests.set(i, replacement);
                checkAndMarkConflicts();
                return replacement;
            }
        }

        String id = String.format(Locale.US, "%02d", requestIdCounter.getAndIncrement());
        ReservationRequest request = new ReservationRequest(
                id,
                roomId,
                roomName,
                subtitle,
                day,
                timeSlotText,
                "Pending",
                "Awaiting admin review",
                instructorName,
                instructorEmail
        );
        reservationRequests.add(0, request);
        checkAndMarkConflicts();
        return request;
    }

    private int inferTargetYearLevel(TimetableRepository.TimetableSeed seed, int fallbackYear) {
        if (fallbackYear > 0) return fallbackYear;
        if (seed != null && seed.track != null) {
            String t = seed.track.trim().toUpperCase(Locale.ROOT);
            if (t.startsWith("Y1")) return 1;
            if (t.startsWith("Y2")) return 2;
            if (t.startsWith("Y4")) return 4;
            if ("CS".equals(t) || "IT".equals(t) || "IS".equals(t) || "BIO".equals(t)) return 3;
        }
        return 0; // Broadcast to all years if unknown
    }

    public void approveReservationRequest(String requestId) {
        for (ReservationRequest req : reservationRequests) {
            if (req.getId().equalsIgnoreCase(requestId)) {
                req.setStatus("Approved");
                req.setNote("Approved by Department Admin");

                Room room = getRoomById(req.getRoomId());
                if (room != null) {
                    List<TimeSlot> slots = room.getSlotsForDay(req.getDay());
                    if (slots != null) {
                        for (TimeSlot slot : slots) {
                            if (slot.getTimeRange().equalsIgnoreCase(req.getTimeSlot())) {
                                slot.setOccupied(true);
                                break;
                            }
                        }
                    }
                }

                if (req.isRescheduleRequest()) {
                    TimetableRepository.TimetableSeed moved =
                            TimetableRepository.getInstance().rescheduleClass(
                                    req.getFromRoomName(),
                                    req.getFromDay(),
                                    req.getFromTimeSlot(),
                                    req.getClassTitle(),
                                    req.getRoomName(),
                                    req.getDay(),
                                    req.getTimeSlot(),
                                    req.getInstructorName(),
                                    req.getInstructorEmail()
                            );
                    String subj = moved != null ? moved.course : (req.getClassTitle() != null ? req.getClassTitle() : "Class");
                    String dept = (moved != null && !moved.track.startsWith("Y")) ? moved.track : "";
                    String sec = moved != null ? moved.sessionType : "";
                    int targetYear = inferTargetYearLevel(moved, req.getTargetYearLevel());
                    String msg = subj + (sec.isEmpty() ? "" : " (" + sec + (dept.isEmpty() ? "" : " " + dept) + ")")
                            + " moved from " + req.getFromRoomName() + " (" + req.getFromDay() + " • " + req.getFromTimeSlot() + ")"
                            + " to " + req.getRoomName() + " (" + req.getDay() + " • " + req.getTimeSlot() + ").";
                    StudentRepository.getInstance().addScheduleUpdate(subj, msg, targetYear, dept, sec);
                } else if (req.isCancellationRequest()) {
                    TimetableRepository.TimetableSeed cancelled =
                            TimetableRepository.getInstance().cancelClass(
                                    req.getFromRoomName(),
                                    req.getFromDay(),
                                    req.getFromTimeSlot(),
                                    req.getClassTitle()
                            );
                    String subj = cancelled != null ? cancelled.course : (req.getClassTitle() != null ? req.getClassTitle() : "Class");
                    String dept = (cancelled != null && !cancelled.track.startsWith("Y")) ? cancelled.track : "";
                    String sec = cancelled != null ? cancelled.sessionType : "";
                    int targetYear = inferTargetYearLevel(cancelled, req.getTargetYearLevel());
                    String msg = subj + (sec.isEmpty() ? "" : " (" + sec + (dept.isEmpty() ? "" : " " + dept) + ")")
                            + " session in " + req.getFromRoomName()
                            + " (" + req.getFromDay() + " • " + req.getFromTimeSlot() + ") has been cancelled.";
                    StudentRepository.getInstance().addScheduleUpdate(subj, msg, targetYear, dept, sec);
                } else {
                    TimetableRepository.getInstance().bookRoomSlot(
                            req.getRoomName(),
                            req.getDay(),
                            req.getTimeSlot(),
                            req.getNote(),
                            req.getInstructorName(),
                            req.getInstructorEmail()
                    );
                }
                break;
            }
        }
        checkAndMarkConflicts();
    }

    public void rejectReservationRequest(String requestId, String adminNote) {
        for (ReservationRequest req : reservationRequests) {
            if (req.getId().equalsIgnoreCase(requestId)) {
                req.setStatus("Rejected");
                req.setNote(adminNote != null && !adminNote.trim().isEmpty() ? adminNote : "Declined by Admin due to schedule priority");
                break;
            }
        }
        checkAndMarkConflicts();
    }

    public void suggestAlternativeRoom(String requestId, String alternativeRoomId, String adminNote) {
        Room altRoom = getRoomById(alternativeRoomId);
        String altName = altRoom != null ? altRoom.getName() : "Lab B";

        for (ReservationRequest req : reservationRequests) {
            if (req.getId().equalsIgnoreCase(requestId)) {
                req.setStatus("Alternative Suggested");
                req.setAlternativeSuggestedRoomName(altName);
                req.setNote("Admin suggested alternative: " + altName + ". " + (adminNote != null ? adminNote : ""));
                break;
            }
        }
        checkAndMarkConflicts();
    }

    public void cancelReservationRequest(String requestId) {
        for (int i = 0; i < reservationRequests.size(); i++) {
            ReservationRequest req = reservationRequests.get(i);
            if (req.getId().equalsIgnoreCase(requestId)) {
                reservationRequests.remove(i);
                break;
            }
        }
        checkAndMarkConflicts();
    }

    public int getPendingCount() {
        int count = 0;
        for (ReservationRequest req : reservationRequests) {
            if ("Pending".equalsIgnoreCase(req.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public int getConflictsCount() {
        int count = 0;
        for (ReservationRequest req : reservationRequests) {
            if (req.hasConflict() && "Pending".equalsIgnoreCase(req.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public int getAvailableRoomsCount(DebugClockOverlay clock) {
        TimetableRepository repo = TimetableRepository.getInstance();
        int count = 0;
        for (Room room : roomMap.values()) {
            if (!room.isAvailable()) continue;
            String live = repo.getLiveRoomDirectoryStatus(room.getName(), clock);
            if ("Available".equalsIgnoreCase(live)) {
                count++;
            }
        }
        return count;
    }

    public int getAvailableRoomsCount() {
        return getAvailableRoomsCount(null);
    }

    public void checkAndMarkConflicts() {
        Map<String, List<ReservationRequest>> slotGroupMap = new HashMap<>();

        for (ReservationRequest req : reservationRequests) {
            req.setHasConflict(false);
            if ("Pending".equalsIgnoreCase(req.getStatus())) {
                String key = req.getRoomId() + "_" + req.getDay() + "_" + req.getTimeSlot();
                slotGroupMap.computeIfAbsent(key, k -> new ArrayList<>()).add(req);
            }
        }

        for (List<ReservationRequest> group : slotGroupMap.values()) {
            if (group != null && group.size() > 1) {
                for (ReservationRequest req : group) {
                    req.setHasConflict(true);
                }
            }
        }
    }

    private void initRooms() {
        addRoom("hall_1", "Hall 1", 0, "120 Seats • General Lectures", true, "Available");
        addRoom("hall_2", "Hall 2", 0, "100 Seats • General Lectures", true, "Available");
        addRoom("hall_3", "Hall 3", 0, "150 Seats • Large Lectures", true, "Available");
        addRoom("auditorium_1", "Auditorium 1", 0, "300 Seats • Main Events", true, "Available");

        addRoom("lab_a", "Lab A", 1, "30 Workstations • General CS", true, "Available");
        addRoom("lab_1", "Lab 1", 1, "25 Workstations • General Lab", true, "Available");
        addRoom("lab_2", "Lab 2", 1, "30 Workstations • Linux & Networking", true, "Available");

        addRoom("auditorium_2", "Auditorium 2", 2, "200 Seats • Multimedia", true, "Available");
        addRoom("lab_b", "Lab B", 2, "30 Workstations • AI & Data Science", true, "Available");
        addRoom("lab_3", "Lab 3", 2, "28 Workstations • General Lab", true, "Available");
        addRoom("lab_4", "Lab 4", 2, "30 Workstations • Software Eng.", true, "Available");

        addRoom("auditorium_3", "Auditorium 3", 3, "250 Seats • Large Lectures", true, "Available");
        addRoom("lab_c", "Lab C", 3, "32 Workstations • High Performance", true, "Available");
        addRoom("lab_5", "Lab 5", 3, "30 Workstations • Cybersecurity", true, "Available");
        addRoom("lab_6", "Lab 6", 3, "25 Workstations • General Lab", true, "Available");

        addRoom("lab_d", "Lab D", 4, "30 Workstations • Embedded Systems", true, "Available");
        addRoom("lab_7", "Lab 7", 4, "28 Workstations • Robotics & IoT", true, "Available");
        addRoom("lab_8", "Lab 8", 4, "25 Workstations • General Lab", true, "Available");
    }

    private void addRoom(String id, String name, int floor, String subtitle, boolean isAvailable, String statusText) {
        Map<String, List<TimeSlot>> schedule = createDefaultSchedule(isAvailable);
        Room room = new Room(id, name, floor, subtitle, isAvailable, statusText, schedule);
        roomMap.put(id, room);
    }

    private Map<String, List<TimeSlot>> createDefaultSchedule(boolean isAvailable) {
        Map<String, List<TimeSlot>> map = new HashMap<>();
        String[] days = {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday"};

        for (String day : days) {
            List<TimeSlot> slots = new ArrayList<>();
            slots.add(new TimeSlot(day + "_1", "9:00 AM – 11:00 AM", !isAvailable, isAvailable ? "Available" : "Occupied"));
            slots.add(new TimeSlot(day + "_2", "11:00 AM – 1:00 PM", !isAvailable, isAvailable ? "Available" : "Occupied"));
            slots.add(new TimeSlot(day + "_3", "1:00 PM – 3:00 PM", false, "Available"));
            slots.add(new TimeSlot(day + "_4", "3:00 PM – 5:00 PM", false, "Available"));
            map.put(day, slots);
        }
        return map;
    }
}
