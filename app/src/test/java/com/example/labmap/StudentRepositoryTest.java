package com.example.labmap;

import com.example.labmap.model.ScheduleUpdate;
import com.example.labmap.model.Subject;
import com.example.labmap.repository.StudentRepository;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class StudentRepositoryTest {
    private StudentRepository repository;

    @Before
    public void setUp() {
        repository = StudentRepository.getInstance();
    }

    @Test
    public void testGetSubjectsForYear() {
        List<Subject> year2Subjects = repository.getSubjectsForYear(2);
        assertNotNull(year2Subjects);
        assertFalse(year2Subjects.isEmpty());
        for (Subject subject : year2Subjects) {
            assertEquals(2, subject.getYearLevel());
        }

        List<Subject> year3Subjects = repository.getSubjectsForYear(3);
        assertNotNull(year3Subjects);
        assertFalse(year3Subjects.isEmpty());
        for (Subject subject : year3Subjects) {
            assertEquals(3, subject.getYearLevel());
        }
    }

    @Test
    public void testSearchSubjects() {
        List<Subject> result = repository.searchSubjects(3, "Networks");
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Computer Networks", result.get(0).getName());
        assertFalse(result.get(0).getInstructors().isEmpty());
    }

    @Test
    public void testGetScheduleUpdates() {
        List<ScheduleUpdate> updates = repository.getScheduleUpdatesForYear(3);
        assertNotNull(updates);
        assertFalse(updates.isEmpty());
        assertEquals("Computer Networks", updates.get(0).getSubjectName());
    }
}
