package com.example.labmap.repository;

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
        initSampleRequests();
    }

    public static synchronized LabRepository getInstance() {
        if (instance == null) {
            instance = new LabRepository();
        }
        return instance;
    }

    public List<Room> getRoomsForFloor(int floor) {
        List<Room> result = new ArrayList<>();
        for (Room room : roomMap.values()) {
            if (room.getFloor() == floor) {
                result.add(room);
            }
        }
        return result;
    }

    public List<Room> searchRooms(int floor, String query, boolean availableOnly) {
        List<Room> result = new ArrayList<>();
        String lowerQuery = query == null ? "" : query.trim().toLowerCase();
        for (Room room : roomMap.values()) {
            if (floor >= 0 && room.getFloor() != floor) {
                continue;
            }
            if (availableOnly && !room.isAvailable()) {
                continue;
            }
            if (lowerQuery.isEmpty()
                    || room.getName().toLowerCase().contains(lowerQuery)
                    || room.getSubtitle().toLowerCase().contains(lowerQuery)) {
                result.add(room);
            }
        }
        return result;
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

    public void addReservationRequest(String roomId, String day, String timeSlotText) {
        addReservationRequestWithInstructor(roomId, day, timeSlotText, "Eng. Sarah Johnson", "sarah.j@fci.kfs.edu.eg");
    }

    public void addReservationRequestWithInstructor(String roomId, String day, String timeSlotText, String instructorName, String instructorEmail) {
        Room room = getRoomById(roomId);
        String roomName = room != null ? room.getName() : "Lab A";
        String subtitle = room != null ? "Floor " + room.getFloor() + " • " + room.getSubtitle() : "Floor 1 • General CS";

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
    }

    public void approveReservationRequest(String requestId) {
        for (ReservationRequest req : reservationRequests) {
            if (req.getId().equalsIgnoreCase(requestId)) {
                req.setStatus("Approved");
                req.setNote("Approved by Department Admin");

                // Mark slot in room as occupied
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

    public int getActiveRequestCount() {
        return reservationRequests.size();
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

    public int getAvailableRoomsCount() {
        int count = 0;
        for (Room room : roomMap.values()) {
            if (room.isAvailable()) {
                count++;
            }
        }
        return count;
    }

    public void checkAndMarkConflicts() {
        Map<String, List<ReservationRequest>> slotGroupMap = new HashMap<>();

        for (ReservationRequest req : reservationRequests) {
            req.setHasConflict(false);
            if ("Pending".equalsIgnoreCase(req.getStatus())) {
                String key = req.getRoomId() + "_" + req.getDay() + "_" + req.getTimeSlot();
                if (!slotGroupMap.containsKey(key)) {
                    slotGroupMap.put(key, new ArrayList<>());
                }
                List<ReservationRequest> group = slotGroupMap.get(key);
                if (group != null) {
                    group.add(req);
                }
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
        // Ground Floor
        addRoom("hall_1", "Hall 1", 0, "120 Seats • General Lectures", true, "Available");
        addRoom("hall_2", "Hall 2", 0, "100 Seats • Free at 2:00 PM", false, "In Use");
        addRoom("hall_3", "Hall 3", 0, "150 Seats • Large Lectures", true, "Available");
        addRoom("auditorium_1", "Auditorium 1", 0, "300 Seats • Main Events", true, "Available");

        // Floor 1
        addRoom("lab_a", "Lab A", 1, "30 Workstations • General CS", true, "Available");
        addRoom("lab_1", "Lab 1", 1, "25 Workstations • Free at 4:00 PM", false, "In Use");
        addRoom("lab_2", "Lab 2", 1, "30 Workstations • Linux & Networking", true, "Available");

        // Floor 2
        addRoom("auditorium_2", "Auditorium 2", 2, "200 Seats • Multimedia", true, "Available");
        addRoom("lab_b", "Lab B", 2, "30 Workstations • AI & Data Science", true, "Available");
        addRoom("lab_3", "Lab 3", 2, "28 Workstations • Free at 3:00 PM", false, "In Use");
        addRoom("lab_4", "Lab 4", 2, "30 Workstations • Software Eng.", true, "Available");

        // Floor 3
        addRoom("auditorium_3", "Auditorium 3", 3, "250 Seats • Free at 5:00 PM", false, "In Use");
        addRoom("lab_c", "Lab C", 3, "32 Workstations • High Performance", true, "Available");
        addRoom("lab_5", "Lab 5", 3, "30 Workstations • Cybersecurity", true, "Available");
        addRoom("lab_6", "Lab 6", 3, "25 Workstations • Free at 1:00 PM", false, "In Use");

        // Floor 4
        addRoom("lab_d", "Lab D", 4, "30 Workstations • Embedded Systems", true, "Available");
        addRoom("lab_7", "Lab 7", 4, "28 Workstations • Robotics & IoT", true, "Available");
        addRoom("lab_8", "Lab 8", 4, "25 Workstations • Free at 4:00 PM", false, "In Use");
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
            if (isAvailable) {
                slots.add(new TimeSlot(day + "_1", "9:00 AM – 11:00 AM", false, "Available"));
                slots.add(new TimeSlot(day + "_2", "11:00 AM – 1:00 PM", false, "Available"));
                slots.add(new TimeSlot(day + "_3", "1:00 PM – 3:00 PM", false, "Available"));
                slots.add(new TimeSlot(day + "_4", "3:00 PM – 5:00 PM", false, "Available"));
            } else {
                slots.add(new TimeSlot(day + "_1", "9:00 AM – 11:00 AM", true, "Occupied"));
                slots.add(new TimeSlot(day + "_2", "11:00 AM – 1:00 PM", true, "Occupied"));
                slots.add(new TimeSlot(day + "_3", "1:00 PM – 3:00 PM", false, "Available"));
                slots.add(new TimeSlot(day + "_4", "3:00 PM – 5:00 PM", false, "Available"));
            }
            map.put(day, slots);
        }
        return map;
    }

    private void initSampleRequests() {
        // Request 1: Eng. Sarah Johnson for Lab 3
        ReservationRequest req1 = new ReservationRequest(
                "01",
                "lab_3",
                "Lab 3",
                "Floor 2 • 28 Workstations",
                "Wednesday",
                "10:00 AM – 1:00 PM",
                "Pending",
                "Requesting Lab 3 for Computer Networks practical midterm exam.",
                "Eng. Sarah Johnson",
                "sarah.j@fci.kfs.edu.eg"
        );

        // Request 2: Conflicting request by Eng. Mohamed Hassan for the SAME lab and slot!
        ReservationRequest req2 = new ReservationRequest(
                "02",
                "lab_3",
                "Lab 3",
                "Floor 2 • 28 Workstations",
                "Wednesday",
                "10:00 AM – 1:00 PM",
                "Pending",
                "Requesting Lab 3 for Operational Research lab section extra practice.",
                "Eng. Mohamed Hassan",
                "m.hassan@fci.kfs.edu.eg"
        );

        // Request 3: Eng. Tariq Mansour for Lab B
        ReservationRequest req3 = new ReservationRequest(
                "03",
                "lab_b",
                "Lab B",
                "Floor 2 • 30 Workstations",
                "Monday",
                "1:00 PM – 3:00 PM",
                "Pending",
                "Requesting Lab B for AI lab project demonstrations.",
                "Eng. Tariq Mansour",
                "tariq.m@fci.kfs.edu.eg"
        );

        reservationRequests.add(req1);
        reservationRequests.add(req2);
        reservationRequests.add(req3);
        requestIdCounter.set(4);
        checkAndMarkConflicts();
    }
}
