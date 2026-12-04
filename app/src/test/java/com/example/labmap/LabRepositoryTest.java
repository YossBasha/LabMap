package com.example.labmap;

import com.example.labmap.model.ReservationRequest;
import com.example.labmap.model.Room;
import com.example.labmap.repository.LabRepository;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class LabRepositoryTest {
    private LabRepository repository;

    @Before
    public void setUp() {
        repository = LabRepository.getInstance();
    }

    @Test
    public void testGetRoomsForFloor() {
        List<Room> floor1Rooms = repository.getRoomsForFloor(1);
        assertNotNull(floor1Rooms);
        assertFalse(floor1Rooms.isEmpty());
        for (Room room : floor1Rooms) {
            assertEquals(1, room.getFloor());
        }
    }

    @Test
    public void testSearchRooms() {
        List<Room> searchResult = repository.searchRooms(1, "Lab A", false);
        assertNotNull(searchResult);
        assertEquals(1, searchResult.size());
        assertEquals("Lab A", searchResult.get(0).getName());
    }

    @Test
    public void testReservationRequestLifecycle() {
        int initialCount = repository.getActiveRequestCount();
        repository.addReservationRequest("lab_b", "Tuesday", "11:00 AM – 1:00 PM");
        assertEquals(initialCount + 1, repository.getActiveRequestCount());

        List<ReservationRequest> requests = repository.getReservationRequests();
        assertFalse(requests.isEmpty());
        ReservationRequest latest = requests.get(0);
        assertEquals("Lab B", latest.getRoomName());
        assertEquals("Tuesday", latest.getDay());

        repository.cancelReservationRequest(latest.getId());
        assertEquals(initialCount, repository.getActiveRequestCount());
    }
}
