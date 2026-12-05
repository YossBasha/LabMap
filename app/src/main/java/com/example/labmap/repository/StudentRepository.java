package com.example.labmap.repository;

import com.example.labmap.model.InstructorInfo;
import com.example.labmap.model.ScheduleUpdate;
import com.example.labmap.model.Subject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StudentRepository {
    private static StudentRepository instance;

    private final Map<String, Subject> subjectMap = new LinkedHashMap<>();
    private final List<ScheduleUpdate> scheduleUpdates = new ArrayList<>();

    private StudentRepository() {
        initSubjects();
        initScheduleUpdates();
    }

    public static synchronized StudentRepository getInstance() {
        if (instance == null) {
            instance = new StudentRepository();
        }
        return instance;
    }

    public List<Subject> getSubjectsForYear(int yearLevel) {
        List<Subject> result = new ArrayList<>();
        for (Subject subject : subjectMap.values()) {
            if (subject.getYearLevel() == yearLevel) {
                result.add(subject);
            }
        }
        return result;
    }

    public List<Subject> searchSubjects(int yearLevel, String query) {
        List<Subject> result = new ArrayList<>();
        String lower = query == null ? "" : query.trim().toLowerCase();
        for (Subject subject : subjectMap.values()) {
            if (yearLevel > 0 && subject.getYearLevel() != yearLevel) {
                continue;
            }
            if (lower.isEmpty()
                    || subject.getName().toLowerCase().contains(lower)
                    || subject.getCode().toLowerCase().contains(lower)) {
                result.add(subject);
            }
        }
        return result;
    }

    public List<ScheduleUpdate> getScheduleUpdatesForYear(int yearLevel) {
        List<ScheduleUpdate> result = new ArrayList<>();
        for (ScheduleUpdate update : scheduleUpdates) {
            if (update.getTargetYearLevel() == yearLevel || update.getTargetYearLevel() == 0) {
                result.add(update);
            }
        }
        return result;
    }

    private void initSubjects() {
        // YEAR 1 SUBJECTS
        addSubject(new Subject(
                "pf101",
                "CS101",
                "Programming Fundamentals",
                1,
                "PF",
                "Auditorium 1",
                "Introduction to C++ programming, variables, control structures, and pointers.",
                Arrays.asList(
                        new InstructorInfo("Eng. Sarah Johnson", "sarah.j@fci.kfs.edu.eg", "Sec 1 & Sec 2", "Lab A", "Sun & Tue 10 AM - 12 PM"),
                        new InstructorInfo("Eng. Hassan Mahmoud", "hassan.m@fci.kfs.edu.eg", "Sec 3 & Sec 4", "Lab 1", "Mon & Wed 1 PM - 3 PM")
                )
        ));

        addSubject(new Subject(
                "dl102",
                "CS102",
                "Digital Logic Design",
                1,
                "DL",
                "Hall 1",
                "Boolean algebra, logic gates, combinational and sequential circuit design.",
                Collections.singletonList(
                        new InstructorInfo("Eng. Ahmed Ali", "ahmed.ali@fci.kfs.edu.eg", "Sec 1, 2 & 3", "Lab 2", "Sun 12 PM - 2 PM")
                )
        ));

        // YEAR 2 SUBJECTS
        addSubject(new Subject(
                "ca201",
                "CS201",
                "Computer Architecture",
                2,
                "CA",
                "Hall 1",
                "MIPS Instruction set architecture, ALU design, memory hierarchy, and pipelining.",
                Arrays.asList(
                        new InstructorInfo("Dr. Sarah Johnson", "instructor.acc_example@fci.kfs.edu.eg", "Sec 1 IT & Sec 2 IT", "Lab 4", "Sun & Tue 11 AM - 1 PM"),
                        new InstructorInfo("Eng. Omar Farouk", "omar.f@fci.kfs.edu.eg", "Sec 3 CS", "Lab D", "Mon 1 PM - 3 PM")
                )
        ));

        addSubject(new Subject(
                "or202",
                "OR202",
                "Operational Research",
                2,
                "OR",
                "Hall 3",
                "Linear programming, Simplex method, transportation models, and network analysis.",
                Collections.singletonList(
                        new InstructorInfo("Eng. Mohamed Hassan", "m.hassan@fci.kfs.edu.eg", "All IT & CS", "Hall 3", "Sun & Mon 9 AM - 11 AM")
                )
        ));

        addSubject(new Subject(
                "dsa203",
                "CS203",
                "Data Structures & Algorithms",
                2,
                "DS",
                "Auditorium 2",
                "Arrays, linked lists, stacks, queues, trees, graphs, sorting and searching algorithms.",
                Collections.singletonList(
                        new InstructorInfo("Eng. Layla Ibrahim", "layla.i@fci.kfs.edu.eg", "Sec 1 & Sec 2", "Lab B", "Tue & Thu 10 AM - 12 PM")
                )
        ));

        // YEAR 3 SUBJECTS
        addSubject(new Subject(
                "cn301",
                "IT301",
                "Computer Networks",
                3,
                "CN",
                "Auditorium 2",
                "OSI model, TCP/IP protocol stack, IP addressing, subnetting, routing protocols, and socket programming.",
                Arrays.asList(
                        new InstructorInfo("Eng. Tariq Mansour", "tariq.m@fci.kfs.edu.eg", "Sec 1 IT", "Lab 3", "Wed 10 AM - 1 PM"),
                        new InstructorInfo("Eng. Nour El-Din", "nour.e@fci.kfs.edu.eg", "Sec 2 CS", "Lab 2", "Thu 1 PM - 3 PM")
                )
        ));

        addSubject(new Subject(
                "os302",
                "CS302",
                "Operating Systems",
                3,
                "OS",
                "Auditorium 3",
                "Process synchronization, deadlock management, CPU scheduling, memory management, and file systems.",
                Collections.singletonList(
                        new InstructorInfo("Eng. Mostafa Reda", "m.reda@fci.kfs.edu.eg", "Sec 1 & Sec 2", "Lab 5", "Sun & Tue 1 PM - 3 PM")
                )
        ));

        addSubject(new Subject(
                "db303",
                "CS303",
                "Database Systems",
                3,
                "DB",
                "Hall 2",
                "Relational model, SQL syntax, ER diagramming, normalization, transactions, and indexing.",
                Collections.singletonList(
                        new InstructorInfo("Eng. Dina Khaled", "dina.k@fci.kfs.edu.eg", "Sec 1 & Sec 2", "Lab C", "Mon & Wed 11 AM - 1 PM")
                )
        ));

        // YEAR 4 SUBJECTS
        addSubject(new Subject(
                "ai401",
                "CS401",
                "Artificial Intelligence",
                4,
                "AI",
                "Auditorium 3",
                "Search algorithms, knowledge representation, machine learning basics, and neural networks.",
                Collections.singletonList(
                        new InstructorInfo("Eng. Youssef Nabil", "youssef.n@fci.kfs.edu.eg", "Sec 1 CS", "Lab B", "Tue 9 AM - 11 AM")
                )
        ));

        addSubject(new Subject(
                "sec402",
                "IT402",
                "Cybersecurity & Cryptography",
                4,
                "SEC",
                "Auditorium 1",
                "Symmetric and asymmetric encryption, digital signatures, network security, and vulnerability testing.",
                Collections.singletonList(
                        new InstructorInfo("Eng. Rania Hamdy", "rania.h@fci.kfs.edu.eg", "Sec 1 & Sec 2", "Lab 5", "Wed 1 PM - 3 PM")
                )
        ));
    }

    private void addSubject(Subject subject) {
        subjectMap.put(subject.getId(), subject);
    }

    private void initScheduleUpdates() {
        scheduleUpdates.add(new ScheduleUpdate(
                "up1",
                "Computer Networks",
                "📢 Notice: Computer Networks Lab (Sec 1) relocated from Lab 3 to Lab B for Wednesday 1:00 PM slot.",
                "15 mins ago",
                3,
                false
        ));

        scheduleUpdates.add(new ScheduleUpdate(
                "up2",
                "Computer Architecture",
                "📢 Notice: Computer Architecture Section 2 IT moved to Hall 1 at 9:00 AM on Tuesday.",
                "1 hour ago",
                2,
                false
        ));

        scheduleUpdates.add(new ScheduleUpdate(
                "up3",
                "Programming Fundamentals",
                "📢 Notice: Programming Fundamentals Lab 1 extra session scheduled for Thursday 11:00 AM.",
                "2 hours ago",
                1,
                false
        ));
    }
}
