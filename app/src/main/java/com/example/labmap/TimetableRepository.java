package com.example.labmap;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class TimetableRepository {
    public static final int STATUS_AVAILABLE = 0;
    public static final int STATUS_OCCUPIED = 1;
    public static final int STATUS_INSTRUCTOR = 2;
    public static final int STATUS_UNAVAILABLE = 3;

    public static final int START_OF_DAY_MINUTES = 9 * 60;  // 9:00 AM
    public static final int END_OF_DAY_MINUTES = 17 * 60;  // 5:00 PM

    public static final int[] SLOT_END_MINUTES = {
            11 * 60,
            13 * 60,
            15 * 60,
            17 * 60
    };

    public static class InstructorAccount {
        public final String id;
        public final String email;
        public final String name;
        public final String role;
        public final Set<String> courses = new LinkedHashSet<>();

        public InstructorAccount(String id, String email, String name, String role) {
            this.id = id;
            this.email = email;
            this.name = name;
            this.role = role;
        }

        public String getCoursesSummary() {
            if (courses.isEmpty()) return "General Faculty";
            return String.join(" • ", courses);
        }
    }

    public static class SlotEntry {
        public final int status;
        public final String desc;
        public final String ownerEmail;

        public SlotEntry(int status, String desc, String ownerEmail) {
            this.status = status;
            this.desc = desc;
            this.ownerEmail = ownerEmail;
        }
    }

    public static class TimetableSeed {
        public final String track;
        public final int day;
        public final int slot;
        public final String room;
        public final String course;
        public final String sessionType;
        public final String instructorName;
        public final String instructorEmail;

        public TimetableSeed(String track, int day, int slot, String room, String course,
                             String sessionType, String instructorName, String instructorEmail) {
            this.track = track;
            this.day = day;
            this.slot = slot;
            this.room = room;
            this.course = course;
            this.sessionType = sessionType;
            this.instructorName = instructorName;
            this.instructorEmail = instructorEmail;
        }
    }

    public List<InstructorAccount> getAllAccounts() {
        return new ArrayList<>(accountList);
    }

    public static class ScheduledClassItem {
        public final String track;
        public final int day;
        public final int slot;
        public final String room;
        public final String course;
        public final String sessionType;
        public final String instructorName;
        public final String instructorEmail;

        public ScheduledClassItem(TimetableSeed seed) {
            this.track = seed.track;
            this.day = seed.day;
            this.slot = seed.slot;
            this.room = seed.room;
            this.course = seed.course;
            this.sessionType = seed.sessionType;
            this.instructorName = seed.instructorName;
            this.instructorEmail = seed.instructorEmail;
        }

        public String getDayName() {
            String[] days = {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday"};
            return (day >= 0 && day < days.length) ? days[day] : "Day " + day;
        }

        public String getSlotTime() {
            String[] slots = {"9:00 AM – 11:00 AM", "11:00 AM – 1:00 PM", "1:00 PM – 3:00 PM", "3:00 PM – 5:00 PM"};
            return (slot >= 0 && slot < slots.length) ? slots[slot] : "Slot " + slot;
        }

        public String getTitle() {
            return course + " • " + sessionType;
        }
    }

    private final Map<String, InstructorAccount> accountsByEmail = new LinkedHashMap<>();
    private final List<InstructorAccount> accountList = new ArrayList<>();
    private final List<TimetableSeed> allSeeds = new ArrayList<>();
    private InstructorAccount currentInstructor;

    private static TimetableRepository instance;

    public static synchronized TimetableRepository getInstance() {
        if (instance == null) {
            instance = new TimetableRepository();
        }
        return instance;
    }

    public TimetableRepository() {
        init();
    }

    private void init() {
        accountsByEmail.clear();
        accountList.clear();
        allSeeds.clear();

        // Admin account for sign-in flow
        addAccount("ADM01", "admin@fci.kfs.edu.eg", "Dept. Head Admin", "Admin");

        addAccount("INS01", "instructor.acc_example@fci.kfs.edu.eg", "Dr. Sarah Johnson", "Professor");
        addAccount("INS02", "sarah.j@fci.kfs.edu.eg", "Eng. Sarah Johnson", "Teaching Assistant");
        seed("Y2", 0, 0, "Lab 4", "Computer Architecture", "Sec 1 IT", "Eng. Sarah Johnson", "sarah.j@fci.kfs.edu.eg");
        seed("Y2", 1, 1, "Hall 3", "Operational Research", "All IT", "Eng. Sarah Johnson", "sarah.j@fci.kfs.edu.eg");
        seed("Y2", 2, 0, "Hall 1", "Computer Architecture", "Sec 2 IT", "Eng. Sarah Johnson", "sarah.j@fci.kfs.edu.eg");

        // Professors & Doctors
        addAccount("P01", "reda.mabrouk@labmap.edu", "أ.م.د/ رضا مبروك", "Professor");
        addAccount("P02", "adel.ata@labmap.edu", "د/ عادل عطا", "Professor");
        addAccount("P03", "osama.abusada@labmap.edu", "أ.د/ أسامة أبوسعدة", "Professor");
        addAccount("P04", "enrab@labmap.edu", "د/ انراب", "Professor");
        addAccount("P05", "osama.elagamy@labmap.edu", "أ.د/ أسامة العجمي", "Professor");
        addAccount("P06", "mostafa.elbar@labmap.edu", "د/ مصطفى البار", "Professor");
        addAccount("P07", "mohamed.attia@labmap.edu", "د/ محمد عطية", "Professor");
        addAccount("P08", "moatasem.darar@labmap.edu", "د/ معتصم درار", "Professor");
        addAccount("P09", "alaa.ellagany@labmap.edu", "أ.م.د/ علاء اللقاني", "Professor");
        addAccount("P10", "mai.ramadan@labmap.edu", "أ.م.د/ مي رمضان", "Professor");

        // Teaching Assistants / Lab Instructors
        addAccount("TA01", "safa@labmap.edu", "م/ صفاء", "Teaching Assistant");
        addAccount("TA02", "amal.magdy@labmap.edu", "م/ أمل مجدي", "Teaching Assistant");
        addAccount("TA03", "asmaa@labmap.edu", "م/ أسماء", "Teaching Assistant");
        addAccount("TA04", "mohamed.samy@labmap.edu", "م/ محمد سامي", "Teaching Assistant");
        addAccount("TA05", "nada.nassef@labmap.edu", "م/ ندى ناصف", "Teaching Assistant");
        addAccount("TA06", "ansam.hamdy@labmap.edu", "م/ أنسام حمدي", "Teaching Assistant");
        addAccount("TA07", "manar.elhosseiny@labmap.edu", "م/ منار الحسيني", "Teaching Assistant");
        addAccount("TA08", "maram@labmap.edu", "م/ مرام", "Teaching Assistant");
        addAccount("TA09", "heba.elrahman@labmap.edu", "م/ هبه الرحمن", "Teaching Assistant");
        addAccount("TA10", "rawan.ali@labmap.edu", "م/ روان علي", "Teaching Assistant");
        addAccount("TA11", "abdullah.rashwan@labmap.edu", "م/ عبدالله رشوان", "Teaching Assistant");
        addAccount("TA12", "hadeel.farag@labmap.edu", "م/ هديل فرج", "Teaching Assistant");
        addAccount("TA13", "fatma.shawky@labmap.edu", "م/ فاطمة شوقي", "Teaching Assistant");
        addAccount("TA14", "sama.torky@labmap.edu", "م/ سما تركي", "Teaching Assistant");
        addAccount("TA15", "alaa.sahsah@labmap.edu", "م/ آلاء صحصاح", "Teaching Assistant");
        addAccount("TA16", "ibrahim.mohamed@labmap.edu", "م/ إبراهيم محمد", "Teaching Assistant");

        // --- Sheet 1: المستوى الثالث (بايو) ---
        seed("Bio", 0, 0, "Lab 2", "نظم دعم القرار", "Sec 1", "م/ صفاء", "safa@labmap.edu");
        seed("Bio", 0, 1, "Lab A", "تحليل وتصميم النظم", "Sec 1", "م/ أمل مجدي", "amal.magdy@labmap.edu");
        seed("Bio", 0, 2, "Hall 1", "التمثيل المرئي للمعلومات الطبية", "Lecture", "أ.م.د/ رضا مبروك", "reda.mabrouk@labmap.edu");
        seed("Bio", 0, 3, "Hall 1", "التمثيل المرئي للمعلومات الطبية", "Lecture", "أ.م.د/ رضا مبروك", "reda.mabrouk@labmap.edu");

        seed("Bio", 2, 0, "Lab 2", "تحليل وتصميم الخوارزميات", "Sec 1", "م/ أسماء", "asmaa@labmap.edu");
        seed("Bio", 2, 1, "Auditorium 2", "تحليل عددي", "Sec 1", "د/ عادل عطا", "adel.ata@labmap.edu");

        seed("Bio", 3, 0, "Hall 2", "تحليل عددي", "Lecture", "أ.د/ أسامة أبوسعدة", "osama.abusada@labmap.edu");
        seed("Bio", 3, 1, "Hall 1", "شبكات الحاسب", "Lecture", "د/ انراب", "enrab@labmap.edu");
        seed("Bio", 3, 2, "Hall 1", "المعلوماتية الحيوية الهيكلية", "Lecture", "أ.د/ أسامة العجمي", "osama.elagamy@labmap.edu");
        seed("Bio", 3, 3, "Lab 3", "شبكات الحاسب", "Sec 1", "م/ محمد سامي", "mohamed.samy@labmap.edu");

        seed("Bio", 4, 0, "Hall 1", "تحليل وتصميم الخوارزميات", "Lecture", "د/ مصطفى البار", "mostafa.elbar@labmap.edu");
        seed("Bio", 4, 1, "Lab A", "التمثيل المرئي للمعلومات الطبية", "Sec 1", "م/ ندى ناصف", "nada.nassef@labmap.edu");
        seed("Bio", 4, 3, "Hall 1", "تحليل وتصميم النظم", "Lecture", "د/ محمد عطية / د/ معتصم درار", "mohamed.attia@labmap.edu");

        // --- Sheet 2: المستوى الثالث (علوم الحاسب) ---
        seed("CS", 0, 0, "Lab D", "شبكات الحاسب", "Sec 1", "م/ أنسام حمدي", "ansam.hamdy@labmap.edu");
        seed("CS", 0, 0, "Hall 3", "تحليل عددي", "Sec 2-3", "د/ عادل عطا", "adel.ata@labmap.edu");
        seed("CS", 0, 0, "Lab C", "معماريات الحاسب", "Sec 4", "م/ هبه الرحمن", "heba.elrahman@labmap.edu");
        seed("CS", 0, 0, "Lab 7", "الرسم بالحاسب", "Sec 1", "م/ هبه الرحمن", "heba.elrahman@labmap.edu");
        seed("CS", 0, 1, "Auditorium 2", "هندسة البرمجيات", "Lecture", "أ.م.د/ رضا مبروك / د/ محمد عطية", "reda.mabrouk@labmap.edu");
        seed("CS", 0, 2, "Lab 4", "هندسة البرمجيات", "Sec 1", "م/ منار الحسيني", "manar.elhosseiny@labmap.edu");
        seed("CS", 0, 2, "Lab D", "معماريات الحاسب", "Sec 2", "م/ مرام", "maram@labmap.edu");
        seed("CS", 0, 3, "Hall 3", "بحوث عمليات", "Sec 1-4", "م/ روان علي", "rawan.ali@labmap.edu");

        seed("CS", 1, 1, "Lab 1", "هندسة البرمجيات", "Sec 2", "م/ عبدالله رشوان", "abdullah.rashwan@labmap.edu");
        seed("CS", 1, 1, "Lab 8", "معماريات الحاسب", "Sec 3", "م/ هبه الرحمن", "heba.elrahman@labmap.edu");
        seed("CS", 1, 1, "Lab 3", "شبكات الحاسب", "Sec 4", "م/ هديل فرج", "hadeel.farag@labmap.edu");
        seed("CS", 1, 2, "Auditorium 1", "الرسم بالحاسب", "Lecture", "أ.م.د/ علاء اللقاني", "alaa.ellagany@labmap.edu");
        seed("CS", 1, 3, "Lab 3", "شبكات الحاسب", "Sec 2", "م/ محمد سامي", "mohamed.samy@labmap.edu");

        seed("CS", 2, 0, "Auditorium 2", "تحليل عددي", "Sec 1", "د/ عادل عطا", "adel.ata@labmap.edu");
        seed("CS", 2, 0, "Lab C", "شبكات الحاسب", "Sec 3", "م/ أنسام حمدي", "ansam.hamdy@labmap.edu");
        seed("CS", 2, 0, "Lab 1", "هندسة البرمجيات", "Sec 3", "م/ عبدالله رشوان", "abdullah.rashwan@labmap.edu");
        seed("CS", 2, 1, "Auditorium 2", "تحليل عددي", "Lecture", "د/ عادل عطا", "adel.ata@labmap.edu");
        seed("CS", 2, 3, "Lab B", "معماريات الحاسب", "Sec 1", "م/ هبه الرحمن", "heba.elrahman@labmap.edu");
        seed("CS", 2, 3, "Lab 2", "الرسم بالحاسب", "Sec 2", "م/ صفاء", "safa@labmap.edu");

        seed("CS", 3, 0, "Auditorium 3", "شبكات الحاسب", "Lecture", "د/ انراب", "enrab@labmap.edu");
        seed("CS", 3, 1, "Auditorium 2", "معماريات الحاسب", "Lecture", "د/ مصطفى البار", "mostafa.elbar@labmap.edu");
        seed("CS", 3, 2, "Lab A", "هندسة البرمجيات", "Sec 4", "م/ منار الحسيني", "manar.elhosseiny@labmap.edu");
        seed("CS", 3, 2, "Lab 7", "الرسم بالحاسب", "Sec 3", "م/ هبه الرحمن", "heba.elrahman@labmap.edu");
        seed("CS", 3, 2, "Lab B", "الرسم بالحاسب", "Sec 4", "م/ صفاء", "safa@labmap.edu");
        seed("CS", 3, 3, "Auditorium 3", "بحوث عمليات", "Lecture", "د/ مصطفى البار", "mostafa.elbar@labmap.edu");

        // --- Sheet 3: المستوى الثالث (تكنولوجيا المعلومات) ---
        seed("IT", 0, 0, "Lab 4", "معماريات الحاسب", "Sec 1", "م/ مرام", "maram@labmap.edu");
        seed("IT", 0, 0, "Lab 6", "مقدمة في تكنولوجيا الوسائط المتعددة", "Sec 2", "م/ أسماء", "asmaa@labmap.edu");
        seed("IT", 0, 0, "Lab 1", "الهواتف الذكية", "Sec 3", "م/ فاطمة شوقي", "fatma.shawky@labmap.edu");
        seed("IT", 0, 1, "Auditorium 2", "هندسة البرمجيات", "Lecture", "أ.م.د/ رضا مبروك / د/ محمد عطية", "reda.mabrouk@labmap.edu");
        seed("IT", 0, 2, "Auditorium 3", "مقدمة في تكنولوجيا الوسائط المتعددة", "Lecture", "أ.م.د/ مي رمضان", "mai.ramadan@labmap.edu");
        seed("IT", 0, 3, "Lab 3", "معماريات الحاسب", "Sec 3", "م/ مرام", "maram@labmap.edu");

        seed("IT", 1, 0, "Hall 1", "الهواتف الذكية", "Lecture", "د/ انراب", "enrab@labmap.edu");
        seed("IT", 1, 1, "Hall 1", "بحوث عمليات", "Sec 1-3", "م/ مرام", "maram@labmap.edu");
        seed("IT", 1, 2, "Lab C", "شبكات الحاسب", "Sec 1", "م/ أنسام حمدي", "ansam.hamdy@labmap.edu");
        seed("IT", 1, 2, "Lab B", "الهواتف الذكية", "Sec 2", "م/ فاطمة شوقي", "fatma.shawky@labmap.edu");

        seed("IT", 2, 0, "Lab 7", "الهواتف الذكية", "Sec 1", "م/ فاطمة شوقي", "fatma.shawky@labmap.edu");
        seed("IT", 2, 0, "Lab D", "معماريات الحاسب", "Sec 2", "م/ مرام", "maram@labmap.edu");
        seed("IT", 2, 0, "Lab 3", "مقدمة في تكنولوجيا الوسائط المتعددة", "Sec 3", "م/ محمد سامي", "mohamed.samy@labmap.edu");
        seed("IT", 2, 1, "Lab B", "هندسة البرمجيات", "Sec 1", "م/ منار الحسيني", "manar.elhosseiny@labmap.edu");
        seed("IT", 2, 1, "Lab D", "شبكات الحاسب", "Sec 2", "م/ أنسام حمدي", "ansam.hamdy@labmap.edu");
        seed("IT", 2, 1, "Lab 1", "هندسة البرمجيات", "Sec 3", "م/ عبدالله رشوان", "abdullah.rashwan@labmap.edu");

        seed("IT", 3, 0, "Auditorium 3", "شبكات الحاسب", "Lecture", "د/ انراب", "enrab@labmap.edu");
        seed("IT", 3, 1, "Auditorium 2", "معماريات الحاسب", "Lecture", "د/ مصطفى البار", "mostafa.elbar@labmap.edu");
        seed("IT", 3, 2, "Lab 6", "شبكات الحاسب", "Sec 3", "م/ أنسام حمدي", "ansam.hamdy@labmap.edu");
        seed("IT", 3, 2, "Lab 6", "مقدمة في تكنولوجيا الوسائط المتعددة", "Sec 1", "م/ أسماء", "asmaa@labmap.edu");
        seed("IT", 3, 2, "Lab C", "هندسة البرمجيات", "Sec 2", "م/ منار الحسيني", "manar.elhosseiny@labmap.edu");
        seed("IT", 3, 3, "Auditorium 3", "بحوث عمليات", "Lecture", "د/ مصطفى البار", "mostafa.elbar@labmap.edu");

        // --- Sheet 4: المستوى الثالث (نظم المعلومات) ---
        seed("IS", 0, 0, "Lab A", "تخطيط موارد الشركات", "Sec 1", "م/ سما تركي", "sama.torky@labmap.edu");
        seed("IS", 0, 0, "Lab 5", "هندسة البرمجيات", "Sec 2", "م/ منار الحسيني", "manar.elhosseiny@labmap.edu");
        seed("IS", 0, 1, "Auditorium 2", "هندسة البرمجيات", "Lecture", "أ.م.د/ رضا مبروك / د/ محمد عطية", "reda.mabrouk@labmap.edu");
        seed("IS", 0, 2, "Hall 3", "بحوث عمليات", "Sec 1-3", "م/ روان علي", "rawan.ali@labmap.edu");

        seed("IS", 1, 0, "Lab A", "معماريات الحاسب", "Sec 1", "م/ آلاء صحصاح", "alaa.sahsah@labmap.edu");
        seed("IS", 1, 0, "Lab C", "تخطيط موارد الشركات", "Sec 2", "م/ سما تركي", "sama.torky@labmap.edu");
        seed("IS", 1, 0, "Lab 3", "تخطيط موارد الشركات", "Sec 3", "م/ إبراهيم محمد", "ibrahim.mohamed@labmap.edu");
        seed("IS", 1, 1, "Lab 8", "شبكات الحاسب", "Sec 1", "م/ آلاء صحصاح", "alaa.sahsah@labmap.edu");
        seed("IS", 1, 1, "Lab 7", "شبكات الحاسب", "Sec 2", "م/ أنسام حمدي", "ansam.hamdy@labmap.edu");
        seed("IS", 1, 1, "Lab 2", "معماريات الحاسب", "Sec 3", "م/ آلاء صحصاح", "alaa.sahsah@labmap.edu");
        seed("IS", 1, 2, "Lab 1", "هندسة البرمجيات", "Sec 1", "م/ عبدالله رشوان", "abdullah.rashwan@labmap.edu");
        seed("IS", 1, 2, "Lab 1", "شبكات الحاسب", "Sec 2", "م/ محمد سامي", "mohamed.samy@labmap.edu");
        seed("IS", 1, 3, "Hall 2", "تخطيط موارد الشركات", "Lecture", "د/ معتصم درار", "moatasem.darar@labmap.edu");

        seed("IS", 2, 0, "Auditorium 2", "تحليل عددي", "Sec 1-3", "د/ عادل عطا", "adel.ata@labmap.edu");
        seed("IS", 2, 1, "Auditorium 2", "تحليل عددي", "Lecture", "د/ عادل عطا", "adel.ata@labmap.edu");
        seed("IS", 2, 2, "Lab 4", "شبكات الحاسب", "Sec 3", "م/ محمد سامي", "mohamed.samy@labmap.edu");
        seed("IS", 2, 3, "Lab 5", "معماريات الحاسب", "Sec 2", "م/ آلاء صحصاح", "alaa.sahsah@labmap.edu");
        seed("IS", 2, 3, "Lab 1", "هندسة البرمجيات", "Sec 3", "م/ عبدالله رشوان", "abdullah.rashwan@labmap.edu");

        seed("IS", 3, 0, "Auditorium 3", "شبكات الحاسب", "Lecture", "د/ انراب", "enrab@labmap.edu");
        seed("IS", 3, 1, "Auditorium 2", "معماريات الحاسب", "Lecture", "د/ مصطفى البار", "mostafa.elbar@labmap.edu");
        seed("IS", 3, 3, "Auditorium 3", "بحوث عمليات", "Lecture", "د/ مصطفى البار", "mostafa.elbar@labmap.edu");

        // --- Year 1, Year 2, Year 4 baseline seeds so room availability & instructor views stay consistent ---
        seed("Y1", 0, 0, "Auditorium 1", "Programming Fundamentals", "Lecture", "Eng. Sarah Johnson", "sarah.j@fci.kfs.edu.eg");
        seed("Y1", 0, 2, "Lab A", "Programming Fundamentals", "Sec 1", "Eng. Sarah Johnson", "sarah.j@fci.kfs.edu.eg");
        seed("Y1", 1, 1, "Hall 1", "Digital Logic Design", "Lecture", "Eng. Ahmed Ali", "ahmed.ali@fci.kfs.edu.eg");
        seed("Y1", 2, 0, "Lab 2", "Digital Logic Design", "Sec 1", "Eng. Ahmed Ali", "ahmed.ali@fci.kfs.edu.eg");
        seed("Y1", 3, 1, "Lab 1", "Programming Fundamentals", "Sec 3", "Eng. Hassan Mahmoud", "hassan.m@fci.kfs.edu.eg");

        seed("Y2", 0, 3, "Lab D", "Computer Architecture", "Sec 3 CS", "Eng. Omar Farouk", "omar.f@fci.kfs.edu.eg");
        seed("Y2", 2, 2, "Auditorium 2", "Data Structures & Algorithms", "Lecture", "Eng. Layla Ibrahim", "layla.i@fci.kfs.edu.eg");
        seed("Y2", 3, 1, "Lab B", "Data Structures & Algorithms", "Sec 1", "Eng. Layla Ibrahim", "layla.i@fci.kfs.edu.eg");

        seed("Y4", 0, 1, "Auditorium 3", "Artificial Intelligence", "Lecture", "Eng. Youssef Nabil", "youssef.n@fci.kfs.edu.eg");
        seed("Y4", 1, 0, "Lab B", "Artificial Intelligence", "Sec 1", "Eng. Youssef Nabil", "youssef.n@fci.kfs.edu.eg");
        seed("Y4", 2, 2, "Auditorium 1", "Cybersecurity & Cryptography", "Lecture", "Eng. Rania Hamdy", "rania.h@fci.kfs.edu.eg");
        seed("Y4", 3, 2, "Lab 5", "Cybersecurity & Cryptography", "Sec 1", "Eng. Rania Hamdy", "rania.h@fci.kfs.edu.eg");

        currentInstructor = accountsByEmail.get("manar.elhosseiny@labmap.edu");
        if (currentInstructor == null && !accountList.isEmpty()) {
            currentInstructor = accountList.get(0);
        }
    }

    private void addAccount(String id, String email, String name, String role) {
        InstructorAccount account = new InstructorAccount(id, email, name, role);
        accountsByEmail.put(email.toLowerCase(Locale.ROOT), account);
        accountList.add(account);
    }

    private void seed(String track, int day, int slot, String room, String course,
                      String sessionType, String instructorName, String instructorEmail) {
        TimetableSeed entry = new TimetableSeed(
                track, day, slot, room, course, sessionType, instructorName, instructorEmail
        );
        allSeeds.add(entry);

        InstructorAccount acc = accountsByEmail.get(instructorEmail.toLowerCase(Locale.ROOT));
        if (acc != null) {
            acc.courses.add(course);
        }
    }

    public InstructorAccount getCurrentInstructor() {
        return currentInstructor;
    }

    public void setCurrentInstructor(InstructorAccount instructor) {
        this.currentInstructor = instructor;
    }

    public List<ScheduledClassItem> getCurrentInstructorClasses() {
        List<ScheduledClassItem> result = new ArrayList<>();
        if (currentInstructor == null) return result;
        for (TimetableSeed seed : allSeeds) {
            if (seed.instructorEmail.equalsIgnoreCase(currentInstructor.email)) {
                result.add(new ScheduledClassItem(seed));
            }
        }
        return result;
    }

    public InstructorAccount resolveAccount(String rawInput) {
        if (rawInput == null || rawInput.trim().isEmpty() || accountList.isEmpty()) {
            return null;
        }

        String cleaned = rawInput.trim().toLowerCase(Locale.ROOT);
        if (accountsByEmail.containsKey(cleaned)) {
            return accountsByEmail.get(cleaned);
        }

        for (InstructorAccount acc : accountList) {
            if (acc.id.equalsIgnoreCase(cleaned)
                    || acc.email.equalsIgnoreCase(cleaned)
                    || acc.name.toLowerCase(Locale.ROOT).contains(cleaned)
                    || acc.email.toLowerCase(Locale.ROOT).startsWith(cleaned)) {
                return acc;
            }
        }

        return null;
    }

    public int getActiveMinutesOfDay(DebugClockOverlay clock) {
        if (clock != null && clock.isSimulated()) {
            return clock.getSimulatedMinutesOfDay();
        }
        Calendar now = Calendar.getInstance();
        return now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
    }

    public int getActiveDayIndex(DebugClockOverlay clock) {
        if (clock != null && clock.isSimulated()) {
            return clock.getSimulatedDayIndex();
        }
        int calDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        switch (calDay) {
            case Calendar.SUNDAY:
                return 0;
            case Calendar.MONDAY:
                return 1;
            case Calendar.TUESDAY:
                return 2;
            case Calendar.WEDNESDAY:
                return 3;
            case Calendar.THURSDAY:
                return 4;
            default:
                return -1;
        }
    }

    public SlotEntry[][] getDetailedRoomSchedule(String roomName, DebugClockOverlay clock) {
        SlotEntry[][] schedule = new SlotEntry[5][4];

        for (int d = 0; d < 5; d++) {
            for (int s = 0; s < 4; s++) {
                schedule[d][s] = new SlotEntry(STATUS_AVAILABLE, "Available for reservation", null);
            }
        }

        String activeEmail = (currentInstructor != null) ? currentInstructor.email : "";

        for (TimetableSeed seed : allSeeds) {
            if (!seed.room.equalsIgnoreCase(roomName)) continue;

            boolean isCurrentOwner = seed.instructorEmail.equalsIgnoreCase(activeEmail);
            String label = seed.course + " • " + seed.sessionType + " (" + seed.instructorName + ")";
            SlotEntry existing = schedule[seed.day][seed.slot];

            if (existing.status == STATUS_INSTRUCTOR) {
                continue;
            }

            if (isCurrentOwner) {
                schedule[seed.day][seed.slot] = new SlotEntry(
                        STATUS_INSTRUCTOR,
                        seed.course + " • " + seed.sessionType,
                        seed.instructorEmail
                );
            } else if (existing.status == STATUS_AVAILABLE) {
                schedule[seed.day][seed.slot] = new SlotEntry(
                        STATUS_OCCUPIED,
                        label,
                        seed.instructorEmail
                );
            } else if (!existing.desc.contains(label) && !existing.desc.contains(" | ")) {
                schedule[seed.day][seed.slot] = new SlotEntry(
                        STATUS_OCCUPIED,
                        existing.desc + " | " + label,
                        existing.ownerEmail
                );
            }
        }

        int todayIndex = getActiveDayIndex(clock);
        int nowMinutes = getActiveMinutesOfDay(clock);
        boolean outsideHours = nowMinutes < START_OF_DAY_MINUTES || nowMinutes >= END_OF_DAY_MINUTES;

        for (int d = 0; d < 5; d++) {
            for (int s = 0; s < 4; s++) {
                SlotEntry entry = schedule[d][s];
                if (entry.status == STATUS_INSTRUCTOR) continue;

                boolean isToday = (d == todayIndex);
                boolean isPastDay = (todayIndex != -1 && d < todayIndex);
                boolean slotEndedToday = isToday && (nowMinutes >= SLOT_END_MINUTES[s]);

                if (outsideHours) {
                    schedule[d][s] = new SlotEntry(STATUS_UNAVAILABLE, "Unavailable outside operating hours", null);
                } else if (isPastDay || slotEndedToday) {
                    schedule[d][s] = new SlotEntry(STATUS_AVAILABLE, "Available for reservation", null);
                }
            }
        }

        return schedule;
    }

    public String getLiveRoomDirectoryStatus(String roomName, DebugClockOverlay clock) {
        int nowMinutes = getActiveMinutesOfDay(clock);
        if (nowMinutes < START_OF_DAY_MINUTES || nowMinutes >= END_OF_DAY_MINUTES) {
            return "Unavailable";
        }

        int dayIndex = getActiveDayIndex(clock);
        if (dayIndex < 0 || dayIndex >= 5) {
            return "Available";
        }

        SlotEntry[][] roomSchedule = getDetailedRoomSchedule(roomName, clock);
        for (int s = 0; s < 4; s++) {
            int startMinutes = 9 * 60 + s * 120;
            int endMinutes = SLOT_END_MINUTES[s];
            if (nowMinutes >= startMinutes && nowMinutes < endMinutes) {
                int status = roomSchedule[dayIndex][s].status;
                if (status == STATUS_OCCUPIED || status == STATUS_INSTRUCTOR) {
                    return "In use";
                }
                return "Available";
            }
        }

        return "Available";
    }

    public String getDynamicRoomSubtitle(String roomName, String rawSubtitle, DebugClockOverlay clock) {
        String base = rawSubtitle != null ? rawSubtitle.trim() : "";

        String[] markers = {" • Free at ", " • Free until ", " • Available", " • Unavailable"};
        for (String marker : markers) {
            int idx = base.indexOf(marker);
            if (idx != -1) {
                base = base.substring(0, idx).trim();
            }
        }

        int nowMinutes = getActiveMinutesOfDay(clock);
        if (nowMinutes < START_OF_DAY_MINUTES || nowMinutes >= END_OF_DAY_MINUTES) {
            return formatWithSuffix(base, "Unavailable");
        }

        int dayIndex = getActiveDayIndex(clock);
        if (dayIndex < 0 || dayIndex >= 5) {
            return formatWithSuffix(base, "Available");
        }

        SlotEntry[][] schedule = getDetailedRoomSchedule(roomName, clock);
        String[] slotStartLabels = {"9:00 AM", "11:00 AM", "1:00 PM", "3:00 PM"};
        String[] slotEndLabels = {"11:00 AM", "1:00 PM", "3:00 PM", "5:00 PM"};

        for (int s = 0; s < 4; s++) {
            int startMin = 9 * 60 + s * 120;
            int endMin = SLOT_END_MINUTES[s];
            if (nowMinutes >= startMin && nowMinutes < endMin) {
                int st = schedule[dayIndex][s].status;
                if (st == STATUS_OCCUPIED || st == STATUS_INSTRUCTOR) {
                    return formatWithSuffix(base, "Free at " + slotEndLabels[s]);
                }
                for (int next = s + 1; next < 4; next++) {
                    int nextSt = schedule[dayIndex][next].status;
                    if (nextSt == STATUS_OCCUPIED || nextSt == STATUS_INSTRUCTOR) {
                        return formatWithSuffix(base, "Free until " + slotStartLabels[next]);
                    }
                }
                return formatWithSuffix(base, "Available");
            }
        }

        return formatWithSuffix(base, "Available");
    }

    private String formatWithSuffix(String base, String suffix) {
        return base.isEmpty() ? suffix : base + " • " + suffix;
    }

    public List<ScheduledClassItem> getStudentClassesForYear(int yearLevel) {
        return getStudentClassesForYear(yearLevel, "CS", "");
    }

    public List<ScheduledClassItem> getStudentClassesForYear(int yearLevel, String department, String section) {
        List<ScheduledClassItem> result = new ArrayList<>();
        if (yearLevel == 3) {
            String targetTrack = (department != null && !department.trim().isEmpty()) ? department.trim() : "CS";
            String normSec = section != null ? section.trim().toLowerCase(Locale.ROOT) : "";
            String secNum = normSec.replace("sec", "").trim();

            for (TimetableSeed seed : allSeeds) {
                if (!targetTrack.equalsIgnoreCase(seed.track)) continue;
                if (!secNum.isEmpty()) {
                    String st = seed.sessionType != null ? seed.sessionType.toLowerCase(Locale.ROOT) : "";
                    boolean isLecture = st.contains("lecture") || st.contains("all");
                    boolean matchesSec = st.contains("sec " + secNum) || st.contains("sec" + secNum)
                            || (st.contains("1-3") && ("1".equals(secNum) || "2".equals(secNum) || "3".equals(secNum)))
                            || (st.contains("1-4") && ("1".equals(secNum) || "2".equals(secNum) || "3".equals(secNum) || "4".equals(secNum)))
                            || (st.contains("2-3") && ("2".equals(secNum) || "3".equals(secNum)));
                    if (!isLecture && !matchesSec) continue;
                }
                result.add(new ScheduledClassItem(seed));
            }
            return result;
        }

        String yearTrack = "Y" + yearLevel;
        for (TimetableSeed seed : allSeeds) {
            if (yearTrack.equalsIgnoreCase(seed.track)) {
                result.add(new ScheduledClassItem(seed));
            }
        }
        return result;
    }

    public List<ScheduledClassItem> getAllScheduledClasses() {
        List<ScheduledClassItem> result = new ArrayList<>();
        for (TimetableSeed seed : allSeeds) {
            result.add(new ScheduledClassItem(seed));
        }
        return result;
    }

    public static int parseDayIndex(String dayName) {
        if (dayName == null) return 0;
        switch (dayName.trim().toLowerCase(Locale.ROOT)) {
            case "sunday": return 0;
            case "monday": return 1;
            case "tuesday": return 2;
            case "wednesday": return 3;
            case "thursday": return 4;
            default: return 0;
        }
    }

    public static int parseSlotIndex(String slotTime) {
        if (slotTime == null) return 0;
        String s = slotTime.trim();
        if (s.startsWith("9:00") || s.startsWith("9 AM")) return 0;
        if (s.startsWith("11:00") || s.startsWith("11 AM")) return 1;
        if (s.startsWith("1:00") || s.startsWith("1 PM") || s.startsWith("13:00")) return 2;
        if (s.startsWith("3:00") || s.startsWith("3 PM") || s.startsWith("15:00")) return 3;
        return 0;
    }

    public void bookRoomSlot(String room, String day, String slotTime, String note,
                             String instructorName, String instructorEmail) {
        int dayIdx = parseDayIndex(day);
        int slotIdx = parseSlotIndex(slotTime);
        String courseLabel = (note != null && !note.trim().isEmpty()) ? note.trim() : "Reserved Lab Session";
        String ownerName = (instructorName != null && !instructorName.isEmpty()) ? instructorName : "Instructor";
        String ownerEmail = (instructorEmail != null && !instructorEmail.isEmpty()) ? instructorEmail : "";

        allSeeds.add(new TimetableSeed("RES", dayIdx, slotIdx, room, courseLabel, "Reserved", ownerName, ownerEmail));
        InstructorAccount acc = accountsByEmail.get(ownerEmail.toLowerCase(Locale.ROOT));
        if (acc != null) {
            acc.courses.add(courseLabel);
        }
    }

    public TimetableSeed rescheduleClass(String fromRoom, String fromDay, String fromSlotTime,
                                         String classTitle, String toRoom, String toDay, String toSlotTime,
                                         String instructorName, String instructorEmail) {
        int oldDayIdx = parseDayIndex(fromDay);
        int oldSlotIdx = parseSlotIndex(fromSlotTime);
        int newDayIdx = parseDayIndex(toDay);
        int newSlotIdx = parseSlotIndex(toSlotTime);
        String normalizedTitle = classTitle != null ? classTitle.trim() : "";

        for (int i = 0; i < allSeeds.size(); i++) {
            TimetableSeed oldSeed = allSeeds.get(i);
            boolean roomMatches = fromRoom == null || fromRoom.isEmpty() || oldSeed.room.equalsIgnoreCase(fromRoom);
            boolean slotMatches = oldSeed.day == oldDayIdx && oldSeed.slot == oldSlotIdx;
            boolean courseMatches = normalizedTitle.isEmpty()
                    || normalizedTitle.toLowerCase(Locale.ROOT).contains(oldSeed.course.toLowerCase(Locale.ROOT))
                    || oldSeed.course.toLowerCase(Locale.ROOT).contains(normalizedTitle.toLowerCase(Locale.ROOT));

            if (roomMatches && slotMatches && courseMatches) {
                TimetableSeed movedSeed = new TimetableSeed(
                        oldSeed.track,
                        newDayIdx,
                        newSlotIdx,
                        toRoom,
                        oldSeed.course,
                        oldSeed.sessionType,
                        oldSeed.instructorName,
                        oldSeed.instructorEmail
                );
                allSeeds.set(i, movedSeed);
                return movedSeed;
            }
        }

        String courseName = normalizedTitle.isEmpty() ? "Rescheduled Class" : normalizedTitle;
        String ownerName = (instructorName != null && !instructorName.isEmpty()) ? instructorName : "Instructor";
        String ownerEmail = (instructorEmail != null && !instructorEmail.isEmpty()) ? instructorEmail : "";
        TimetableSeed created = new TimetableSeed("CS", newDayIdx, newSlotIdx, toRoom, courseName, "Rescheduled", ownerName, ownerEmail);
        allSeeds.add(created);
        return created;
    }

    public TimetableSeed cancelClass(String room, String day, String slotTime, String classTitle) {
        int dayIdx = parseDayIndex(day);
        int slotIdx = parseSlotIndex(slotTime);
        String normalizedTitle = classTitle != null ? classTitle.trim() : "";

        for (int i = 0; i < allSeeds.size(); i++) {
            TimetableSeed oldSeed = allSeeds.get(i);
            boolean roomMatches = room == null || room.isEmpty() || oldSeed.room.equalsIgnoreCase(room);
            boolean slotMatches = oldSeed.day == dayIdx && oldSeed.slot == slotIdx;
            boolean courseMatches = normalizedTitle.isEmpty()
                    || normalizedTitle.toLowerCase(Locale.ROOT).contains(oldSeed.course.toLowerCase(Locale.ROOT))
                    || oldSeed.course.toLowerCase(Locale.ROOT).contains(normalizedTitle.toLowerCase(Locale.ROOT));

            if (roomMatches && slotMatches && courseMatches) {
                allSeeds.remove(i);
                return oldSeed;
            }
        }
        return null;
    }
}
