package com.example.labmap;

import com.example.labmap.model.ReservationRequest;
import com.example.labmap.repository.LabRepository;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class AdminRepositoryTest {
    private LabRepository repository;

    @Before
    public void setUp() {
        repository = LabRepository.getInstance();
    }

    @Test
    public void testConflictDetection() {
        List<ReservationRequest> requests = repository.getReservationRequests();
        assertNotNull(requests);
        assertTrue(requests.size() >= 2);

        int conflictCount = repository.getConflictsCount();
        assertTrue(conflictCount >= 2);
    }

    @Test
    public void testApproveRequest() {
        List<ReservationRequest> requests = repository.getReservationRequests();
        ReservationRequest req = requests.get(0);
        String reqId = req.getId();

        repository.approveReservationRequest(reqId);

        List<ReservationRequest> updatedRequests = repository.getReservationRequests();
        ReservationRequest approvedReq = null;
        for (ReservationRequest r : updatedRequests) {
            if (r.getId().equalsIgnoreCase(reqId)) {
                approvedReq = r;
                break;
            }
        }

        assertNotNull(approvedReq);
        assertEquals("Approved", approvedReq.getStatus());
    }

    @Test
    public void testSuggestAlternativeRoom() {
        List<ReservationRequest> requests = repository.getReservationRequests();
        ReservationRequest req = requests.get(1);
        String reqId = req.getId();

        repository.suggestAlternativeRoom(reqId, "lab_b", "Lab 3 is busy, please use Lab B");

        List<ReservationRequest> updatedRequests = repository.getReservationRequests();
        ReservationRequest suggestedReq = null;
        for (ReservationRequest r : updatedRequests) {
            if (r.getId().equalsIgnoreCase(reqId)) {
                suggestedReq = r;
                break;
            }
        }

        assertNotNull(suggestedReq);
        assertEquals("Alternative Suggested", suggestedReq.getStatus());
        assertEquals("Lab B", suggestedReq.getAlternativeSuggestedRoomName());
    }
}
