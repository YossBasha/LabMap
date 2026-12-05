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

    public List<Subject> getSubjectsForStudent(int yearLevel, String department, String section) {
        List<Subject> yearSubjects = getSubjectsForYear(yearLevel);
        String dept = department != null ? department.trim().toLowerCase() : "";
        if (yearLevel != 3 || dept.isEmpty()) {
            return yearSubjects;
        }
        String secNum = section != null ? section.trim().toLowerCase().replace("sec", "").trim() : "";
        List<Subject> filtered = new ArrayList<>();
        for (Subject subject : yearSubjects) {
            boolean matchesTrack = false;
            for (InstructorInfo info : subject.getInstructors()) {
                String s = info.getSections() != null ? info.getSections().toLowerCase() : "";
                if (dept.equals("bio") && s.contains("bio")) {
                    matchesTrack = true;
                } else if (dept.equals("cs") && s.contains("cs")) {
                    matchesTrack = true;
                } else if (dept.equals("it") && s.contains("it")) {
                    matchesTrack = true;
                } else if (dept.equals("is") && s.contains("is")) {
                    matchesTrack = true;
                }
            }
            if (!matchesTrack) continue;

            List<InstructorInfo> matchingInstructors = new ArrayList<>();
            for (InstructorInfo info : subject.getInstructors()) {
                String s = info.getSections() != null ? info.getSections().toLowerCase() : "";
                boolean trackOk = (dept.equals("bio") && s.contains("bio"))
                        || (dept.equals("cs") && s.contains("cs"))
                        || (dept.equals("it") && s.contains("it"))
                        || (dept.equals("is") && s.contains("is"));
                if (!trackOk) continue;

                if (secNum.isEmpty() || s.contains("lecture") || s.contains("all")
                        || s.contains("sec " + secNum) || s.contains("sec" + secNum)
                        || (s.contains("1-3") && ("1".equals(secNum) || "2".equals(secNum) || "3".equals(secNum)))
                        || (s.contains("1-4") && ("1".equals(secNum) || "2".equals(secNum) || "3".equals(secNum) || "4".equals(secNum)))
                        || (s.contains("2-3") && ("2".equals(secNum) || "3".equals(secNum)))) {
                    matchingInstructors.add(info);
                }
            }
            if (matchingInstructors.isEmpty()) {
                matchingInstructors = subject.getInstructors();
            }
            filtered.add(new Subject(
                    subject.getId(),
                    subject.getCode(),
                    subject.getName(),
                    subject.getYearLevel(),
                    subject.getBadgeText(),
                    subject.getLectureHall(),
                    subject.getDescription(),
                    matchingInstructors
            ));
        }
        return filtered;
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

    public void addScheduleUpdate(String subjectName, String message, int targetYearLevel,
                                  String targetDepartment, String targetSection) {
        String id = "up_" + System.currentTimeMillis();
        scheduleUpdates.add(0, new ScheduleUpdate(
                id,
                subjectName,
                message,
                System.currentTimeMillis(),
                targetYearLevel,
                targetDepartment,
                targetSection,
                false
        ));
    }

    public List<ScheduleUpdate> getScheduleUpdatesForStudent(int yearLevel, String department, String section) {
        List<ScheduleUpdate> result = new ArrayList<>();
        String stuDept = department != null ? department.trim().toLowerCase() : "";
        String stuSecNum = section != null ? section.trim().toLowerCase().replace("sec", "").trim() : "";

        for (ScheduleUpdate update : scheduleUpdates) {
            if (update.isRead()) continue;
            if (update.getTargetYearLevel() != 0 && update.getTargetYearLevel() != yearLevel) {
                continue;
            }
            String updDept = update.getTargetDepartment().trim().toLowerCase();
            if (!updDept.isEmpty() && !stuDept.isEmpty() && !updDept.equals(stuDept)) {
                continue;
            }
            String updSec = update.getTargetSection().trim().toLowerCase();
            if (!updSec.isEmpty() && !stuSecNum.isEmpty()
                    && !updSec.contains("lecture") && !updSec.contains("all")) {
                boolean matches = updSec.contains("sec " + stuSecNum) || updSec.contains("sec" + stuSecNum)
                        || (updSec.contains("1-3") && ("1".equals(stuSecNum) || "2".equals(stuSecNum) || "3".equals(stuSecNum)))
                        || (updSec.contains("1-4") && ("1".equals(stuSecNum) || "2".equals(stuSecNum) || "3".equals(stuSecNum) || "4".equals(stuSecNum)))
                        || (updSec.contains("2-3") && ("2".equals(stuSecNum) || "3".equals(stuSecNum)));
                if (!matches) continue;
            }
            result.add(update);
        }
        return result;
    }

    public void markScheduleUpdateRead(String updateId) {
        for (ScheduleUpdate update : scheduleUpdates) {
            if (update.getId().equals(updateId)) {
                update.setRead(true);
                break;
            }
        }
    }

    private void initSubjects() {
        // YEAR 1 SUBJECTS
        addSubject(new Subject(
                "pf101",
                "CS101",
                "أساسيات البرمجة (Programming Fundamentals)",
                1,
                "PF",
                "Auditorium 1",
                "Introduction to structured programming, control flow, arrays, functions, and modular problem solving.",
                Arrays.asList(
                        new InstructorInfo("م/ صفاء", "safa@labmap.edu", "Sec 1 & Sec 2", "Lab 2", "Sun 9:00 AM - 11:00 AM"),
                        new InstructorInfo("م/ محمد سامي", "mohamed.samy@labmap.edu", "Sec 3 & Sec 4", "Lab 3", "Wed 3:00 PM - 5:00 PM")
                )
        ));

        addSubject(new Subject(
                "dl102",
                "CS102",
                "تصميم المنطق الرقمي (Digital Logic Design)",
                1,
                "DL",
                "Hall 1",
                "Boolean algebra, Karnaugh maps, combinational circuits, flip-flops, and sequential logic.",
                Arrays.asList(
                        new InstructorInfo("م/ هبه الرحمن", "heba.elrahman@labmap.edu", "Sec 1 & Sec 2", "Lab 8", "Mon 11:00 AM - 1:00 PM"),
                        new InstructorInfo("م/ آلاء صحصاح", "alaa.sahsah@labmap.edu", "Sec 3 & Sec 4", "Lab A", "Mon 9:00 AM - 11:00 AM")
                )
        ));

        // YEAR 2 SUBJECTS
        addSubject(new Subject(
                "dsa201",
                "CS201",
                "هياكل البيانات (Data Structures)",
                2,
                "DS",
                "Auditorium 2",
                "Linear lists, stacks, queues, trees, heaps, hash tables, and graph traversal.",
                Arrays.asList(
                        new InstructorInfo("م/ عبدالله رشوان", "abdullah.rashwan@labmap.edu", "Sec 1 & Sec 2", "Lab 1", "Mon 11:00 AM - 1:00 PM"),
                        new InstructorInfo("م/ أسماء", "asmaa@labmap.edu", "Sec 3 & Sec 4", "Lab 2", "Tue 9:00 AM - 11:00 AM")
                )
        ));

        addSubject(new Subject(
                "db202",
                "CS202",
                "قواعد البيانات (Database Systems)",
                2,
                "DB",
                "Hall 2",
                "Entity-relationship modeling, relational algebra, SQL queries, normalization, and transactions.",
                Arrays.asList(
                        new InstructorInfo("م/ ندى ناصف", "nada.nassef@labmap.edu", "Sec 1", "Lab A", "Thu 11:00 AM - 1:00 PM"),
                        new InstructorInfo("م/ إبراهيم محمد", "ibrahim.mohamed@labmap.edu", "Sec 2", "Lab 3", "Mon 9:00 AM - 11:00 AM")
                )
        ));

        // YEAR 3 SUBJECTS (CS, IT, IS, Bio)
        addSubject(new Subject(
                "se301",
                "CS301",
                "هندسة البرمجيات (Software Engineering)",
                3,
                "SE",
                "Auditorium 2",
                "Software process models, requirements analysis, UML modeling, design patterns, and testing.",
                Arrays.asList(
                        new InstructorInfo("أ.م.د/ رضا مبروك / د/ محمد عطية", "reda.mabrouk@labmap.edu", "Lecture (CS / IT / IS)", "Auditorium 2", "Sun 11:00 AM - 1:00 PM"),
                        new InstructorInfo("م/ منار الحسيني", "manar.elhosseiny@labmap.edu", "Sec 1-4 (CS / IT / IS)", "Lab 4 / Lab B / Lab A / Lab C", "Sun, Tue & Wed"),
                        new InstructorInfo("م/ عبدالله رشوان", "abdullah.rashwan@labmap.edu", "Sec 2-3 CS & Sec 3 IT", "Lab 1", "Mon 11:00 AM - 1:00 PM & Tue 9:00 AM - 11:00 AM")
                )
        ));

        addSubject(new Subject(
                "ca302",
                "CS302",
                "معماريات الحاسب (Computer Architecture)",
                3,
                "CA",
                "Auditorium 2",
                "Instruction set architecture, datapath and control unit design, pipelining, and cache hierarchy.",
                Arrays.asList(
                        new InstructorInfo("د/ مصطفى البار", "mostafa.elbar@labmap.edu", "Lecture (CS / IT / IS)", "Auditorium 2", "Wed 11:00 AM - 1:00 PM"),
                        new InstructorInfo("م/ هبه الرحمن", "heba.elrahman@labmap.edu", "Sec 1 CS & Sec 3-4 CS", "Lab B / Lab C / Lab 8", "Sun & Tue"),
                        new InstructorInfo("م/ مرام", "maram@labmap.edu", "Sec 1-3 IT & Sec 2 CS", "Lab 4 / Lab 3 / Lab D", "Sun & Tue"),
                        new InstructorInfo("م/ آلاء صحصاح", "alaa.sahsah@labmap.edu", "Sec 1 & Sec 3 IS", "Lab A / Lab 2", "Mon 9:00 AM - 1:00 PM")
                )
        ));

        addSubject(new Subject(
                "net303",
                "IT303",
                "شبكات الحاسب (Computer Networks)",
                3,
                "NET",
                "Auditorium 3",
                "Layered network architectures, TCP/IP suite, switching, routing protocols, and network administration.",
                Arrays.asList(
                        new InstructorInfo("د/ انراب", "enrab@labmap.edu", "Lecture (CS / IT / IS / Bio)", "Auditorium 3 / Hall 1", "Wed 9:00 AM - 11:00 AM & 11:00 AM - 1:00 PM"),
                        new InstructorInfo("م/ أنسام حمدي", "ansam.hamdy@labmap.edu", "Sec 1 & Sec 3 CS / IT / IS", "Lab D / Lab C / Lab 6", "Sun, Mon, Tue & Wed"),
                        new InstructorInfo("م/ محمد سامي", "mohamed.samy@labmap.edu", "Sec 2 CS, Sec 3 IS & Sec 1 Bio", "Lab 3 / Lab 4", "Mon, Tue & Wed")
                )
        ));

        addSubject(new Subject(
                "or304",
                "OR304",
                "بحوث عمليات (Operations Research)",
                3,
                "OR",
                "Auditorium 3",
                "Linear programming, simplex optimization, duality, network flow, and decision models.",
                Arrays.asList(
                        new InstructorInfo("د/ مصطفى البار", "mostafa.elbar@labmap.edu", "Lecture (CS / IT / IS)", "Auditorium 3", "Wed 3:00 PM - 5:00 PM"),
                        new InstructorInfo("م/ روان علي", "rawan.ali@labmap.edu", "Sec 1-4 CS & Sec 1-3 IS", "Hall 3", "Sun 1:00 PM - 5:00 PM"),
                        new InstructorInfo("م/ مرام", "maram@labmap.edu", "Sec 1-3 IT", "Hall 1", "Mon 11:00 AM - 1:00 PM")
                )
        ));

        addSubject(new Subject(
                "num305",
                "MA305",
                "تحليل عددي (Numerical Analysis)",
                3,
                "NUM",
                "Auditorium 2",
                "Root-finding methods, linear systems, interpolation, numerical integration, and differential equations.",
                Arrays.asList(
                        new InstructorInfo("د/ عادل عطا", "adel.ata@labmap.edu", "Lecture & Sections (CS / IS / Bio)", "Auditorium 2", "Sun, Tue & Wed"),
                        new InstructorInfo("أ.د/ أسامة أبوسعدة", "osama.abusada@labmap.edu", "Lecture (Bio)", "Hall 2", "Wed 9:00 AM - 11:00 AM")
                )
        ));

        addSubject(new Subject(
                "mm306",
                "IT306",
                "مقدمة في تكنولوجيا الوسائط المتعددة (Multimedia Technology)",
                3,
                "MM",
                "Auditorium 3",
                "Digital audio, image representation, video compression, and multimedia system processing.",
                Arrays.asList(
                        new InstructorInfo("أ.م.د/ مي رمضان", "mai.ramadan@labmap.edu", "Lecture (IT)", "Auditorium 3", "Sun 1:00 PM - 3:00 PM"),
                        new InstructorInfo("م/ أسماء", "asmaa@labmap.edu", "Sec 1 & Sec 2 IT", "Lab 6", "Sun 9:00 AM - 11:00 AM & Wed 1:00 PM - 3:00 PM"),
                        new InstructorInfo("م/ محمد سامي", "mohamed.samy@labmap.edu", "Sec 3 IT", "Lab 3", "Tue 9:00 AM - 11:00 AM")
                )
        ));

        addSubject(new Subject(
                "mob307",
                "IT307",
                "الهواتف الذكية (Mobile Programming)",
                3,
                "MOB",
                "Hall 1",
                "Mobile application lifecycle, UI layouts, state management, local storage, and device APIs.",
                Arrays.asList(
                        new InstructorInfo("د/ انراب", "enrab@labmap.edu", "Lecture (IT)", "Hall 1", "Mon 9:00 AM - 11:00 AM"),
                        new InstructorInfo("م/ فاطمة شوقي", "fatma.shawky@labmap.edu", "Sec 1, 2 & 3 IT", "Lab 7 / Lab B / Lab 1", "Sun, Mon & Tue")
                )
        ));

        addSubject(new Subject(
                "erp308",
                "IS308",
                "تخطيط موارد الشركات (Enterprise Resource Planning)",
                3,
                "ERP",
                "Hall 2",
                "Integrated business processes, supply chain modules, financial workflows, and enterprise systems.",
                Arrays.asList(
                        new InstructorInfo("د/ معتصم درار", "moatasem.darar@labmap.edu", "Lecture (IS)", "Hall 2", "Mon 3:00 PM - 5:00 PM"),
                        new InstructorInfo("م/ سما تركي", "sama.torky@labmap.edu", "Sec 1 & Sec 2 IS", "Lab A / Lab C", "Sun & Mon"),
                        new InstructorInfo("م/ إبراهيم محمد", "ibrahim.mohamed@labmap.edu", "Sec 3 IS", "Lab 3", "Mon 9:00 AM - 11:00 AM")
                )
        ));

        addSubject(new Subject(
                "cg309",
                "CS309",
                "الرسم بالحاسب (Computer Graphics)",
                3,
                "CG",
                "Auditorium 1",
                "2D/3D transformations, rasterization, shading models, lighting, and rendering pipelines.",
                Arrays.asList(
                        new InstructorInfo("أ.م.د/ علاء اللقاني", "alaa.ellagany@labmap.edu", "Lecture (CS)", "Auditorium 1", "Mon 1:00 PM - 3:00 PM"),
                        new InstructorInfo("م/ هبه الرحمن", "heba.elrahman@labmap.edu", "Sec 1 & Sec 3 CS", "Lab 7", "Sun 9:00 AM - 11:00 AM & Wed 1:00 PM - 3:00 PM"),
                        new InstructorInfo("م/ صفاء", "safa@labmap.edu", "Sec 2 & Sec 4 CS", "Lab 2 / Lab B", "Tue 3:00 PM - 5:00 PM & Wed 1:00 PM - 3:00 PM")
                )
        ));

        // YEAR 4 SUBJECTS
        addSubject(new Subject(
                "ai401",
                "CS401",
                "الذكاء الاصطناعي (Artificial Intelligence)",
                4,
                "AI",
                "Auditorium 3",
                "Informed and adversarial search, knowledge representation, probabilistic reasoning, and machine learning.",
                Collections.singletonList(
                        new InstructorInfo("أ.م.د/ رضا مبروك", "reda.mabrouk@labmap.edu", "Lecture & Sections", "Lab B", "Tue 11:00 AM - 1:00 PM")
                )
        ));

        addSubject(new Subject(
                "sec402",
                "IT402",
                "أمن المعلومات والتشفير (Cybersecurity & Cryptography)",
                4,
                "SEC",
                "Auditorium 1",
                "Symmetric/asymmetric ciphers, hashing, authentication protocols, and network defense.",
                Collections.singletonList(
                        new InstructorInfo("د/ معتصم درار", "moatasem.darar@labmap.edu", "Lecture & Sections", "Lab 5", "Thu 11:00 AM - 1:00 PM")
                )
        ));
    }

    private void addSubject(Subject subject) {
        subjectMap.put(subject.getId(), subject);
    }
}
