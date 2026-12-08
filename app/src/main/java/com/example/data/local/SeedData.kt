package com.example.data.local

object SeedData {
    val faculty = listOf(
        FacultyEntity(
            id = "fac_vance",
            name = "Dr. Elena Vance",
            email = "elena.vance@university.edu",
            department = "Computer Science",
            roleTitle = "Associate Professor",
            maxWeeklyHours = 12,
            preferredWindow = "Morning",
            ssoBadgeId = "SSO-CS-1042",
            isCoordinator = true
        ),
        FacultyEntity(
            id = "fac_thorne",
            name = "Prof. Marcus Thorne",
            email = "marcus.thorne@university.edu",
            department = "Mathematics",
            roleTitle = "Senior Professor",
            maxWeeklyHours = 10,
            preferredWindow = "Morning",
            ssoBadgeId = "SSO-MA-1018"
        ),
        FacultyEntity(
            id = "fac_nair",
            name = "Dr. Priya Nair",
            email = "priya.nair@university.edu",
            department = "Physics",
            roleTitle = "Assistant Professor",
            maxWeeklyHours = 12,
            preferredWindow = "Midday",
            ssoBadgeId = "SSO-PH-1089"
        ),
        FacultyEntity(
            id = "fac_sato",
            name = "Dr. Kenji Sato",
            email = "kenji.sato@university.edu",
            department = "Data Science",
            roleTitle = "Associate Professor",
            maxWeeklyHours = 12,
            preferredWindow = "Afternoon",
            ssoBadgeId = "SSO-DS-1104"
        ),
        FacultyEntity(
            id = "fac_alvarez",
            name = "Dr. Sofia Alvarez",
            email = "sofia.alvarez@university.edu",
            department = "Electrical Eng",
            roleTitle = "Professor",
            maxWeeklyHours = 10,
            preferredWindow = "Morning",
            ssoBadgeId = "SSO-EE-1031"
        ),
        FacultyEntity(
            id = "fac_mensah",
            name = "Dr. Kwame Mensah",
            email = "kwame.mensah@university.edu",
            department = "Computer Science",
            roleTitle = "Lecturer",
            maxWeeklyHours = 14,
            preferredWindow = "Flexible",
            ssoBadgeId = "SSO-CS-1147"
        ),
        FacultyEntity(
            id = "fac_lindqvist",
            name = "Dr. Astrid Lindqvist",
            email = "astrid.lindqvist@university.edu",
            department = "Mathematics",
            roleTitle = "Assistant Professor",
            maxWeeklyHours = 12,
            preferredWindow = "Afternoon",
            ssoBadgeId = "SSO-MA-1172"
        ),
        FacultyEntity(
            id = "fac_patel",
            name = "Prof. Rohan Patel",
            email = "rohan.patel@university.edu",
            department = "Data Science",
            roleTitle = "Visiting Chair",
            maxWeeklyHours = 8,
            preferredWindow = "Midday",
            ssoBadgeId = "SSO-DS-1009",
            isCoordinator = true
        )
    )

    val rooms = listOf(
        RoomEntity("rm_a101", "A-101", "Turing Hall", "Lecture Hall", 120, "Dual 4K Projector, Lecture Capture"),
        RoomEntity("rm_a204", "A-204", "Turing Hall", "Smart Studio", 60, "Interactive Wall, Hybrid Audio"),
        RoomEntity("rm_b102", "B-102", "Euler Wing", "Lecture Hall", 90, "Chalkboard Matrix, Projector"),
        RoomEntity("rm_b205", "B-205", "Euler Wing", "Seminar Room", 35, "Roundtable, Smartboard"),
        RoomEntity("rm_c301", "C-301", "Maxwell Labs", "Computer Lab", 45, "45 Workstations, GPU Cluster Access"),
        RoomEntity("rm_c302", "C-302", "Maxwell Labs", "Computer Lab", 40, "40 Linux Terminals, Dual Screens"),
        RoomEntity("rm_d110", "D-110", "Faraday Annex", "Physics Lab", 36, "Optics & Electronics Benches"),
        RoomEntity("rm_d212", "D-212", "Faraday Annex", "Seminar Room", 30, "Whiteboard, Video Conferencing"),
        RoomEntity("rm_e105", "E-105", "Shannon Center", "Lecture Hall", 100, "Acoustic Paneling, 4K Display"),
        RoomEntity("rm_e208", "E-208", "Shannon Center", "Smart Studio", 50, "Collaborative Pods, Smartboard")
    )

    val sessions = listOf(
        // Monday (1)
        TimetableSessionEntity(
            id = "ses_01", semester = "Fall 2026", courseCode = "CS-301",
            courseTitle = "Algorithms & Complexity", section = "Sec A", department = "Computer Science",
            facultyId = "fac_vance", roomId = "rm_a101", dayOfWeek = 1, startHour = 9, durationHours = 2,
            enrolledCount = 86, status = "Scheduled", notes = "Core CS lecture"
        ),
        TimetableSessionEntity(
            id = "ses_02", semester = "Fall 2026", courseCode = "MA-204",
            courseTitle = "Linear Algebra II", section = "Sec A", department = "Mathematics",
            facultyId = "fac_thorne", roomId = "rm_a101", dayOfWeek = 1, startHour = 10, durationHours = 1,
            enrolledCount = 74, status = "Scheduled", notes = "Intentional Room A-101 overlap with CS-301"
        ),
        TimetableSessionEntity(
            id = "ses_03", semester = "Fall 2026", courseCode = "DS-210",
            courseTitle = "Applied Statistics", section = "Sec B", department = "Data Science",
            facultyId = "fac_sato", roomId = "rm_c301", dayOfWeek = 1, startHour = 13, durationHours = 2,
            enrolledCount = 42, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_04", semester = "Fall 2026", courseCode = "PH-112",
            courseTitle = "Electromagnetism", section = "Sec A", department = "Physics",
            facultyId = "fac_nair", roomId = "rm_d110", dayOfWeek = 1, startHour = 11, durationHours = 2,
            enrolledCount = 32, status = "Scheduled"
        ),

        // Tuesday (2) - Dr. Vance overloaded on Tuesday + Faculty conflict
        TimetableSessionEntity(
            id = "ses_05", semester = "Fall 2026", courseCode = "CS-410",
            courseTitle = "Distributed Systems", section = "Sec A", department = "Computer Science",
            facultyId = "fac_vance", roomId = "rm_a204", dayOfWeek = 2, startHour = 9, durationHours = 2,
            enrolledCount = 54, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_06", semester = "Fall 2026", courseCode = "CS-415",
            courseTitle = "Compiler Design", section = "Sec A", department = "Computer Science",
            facultyId = "fac_vance", roomId = "rm_c302", dayOfWeek = 2, startHour = 10, durationHours = 2,
            enrolledCount = 38, status = "Scheduled", notes = "Intentional Dr. Vance overlap at 10:00"
        ),
        TimetableSessionEntity(
            id = "ses_07", semester = "Fall 2026", courseCode = "CS-105",
            courseTitle = "Intro to Systems", section = "Sec C", department = "Computer Science",
            facultyId = "fac_vance", roomId = "rm_e105", dayOfWeek = 2, startHour = 13, durationHours = 2,
            enrolledCount = 92, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_08", semester = "Fall 2026", courseCode = "CS-320",
            courseTitle = "Software Engineering", section = "Sec A", department = "Computer Science",
            facultyId = "fac_vance", roomId = "rm_a204", dayOfWeek = 2, startHour = 15, durationHours = 2,
            enrolledCount = 56, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_09", semester = "Fall 2026", courseCode = "EE-301",
            courseTitle = "Signals & Systems", section = "Sec A", department = "Electrical Eng",
            facultyId = "fac_alvarez", roomId = "rm_b102", dayOfWeek = 2, startHour = 9, durationHours = 2,
            enrolledCount = 68, status = "Scheduled"
        ),

        // Wednesday (3)
        TimetableSessionEntity(
            id = "ses_10", semester = "Fall 2026", courseCode = "CS-301",
            courseTitle = "Algorithms & Complexity", section = "Sec A", department = "Computer Science",
            facultyId = "fac_vance", roomId = "rm_a101", dayOfWeek = 3, startHour = 9, durationHours = 2,
            enrolledCount = 86, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_11", semester = "Fall 2026", courseCode = "DS-402",
            courseTitle = "Machine Learning Lab", section = "Sec A", department = "Data Science",
            facultyId = "fac_sato", roomId = "rm_c301", dayOfWeek = 3, startHour = 14, durationHours = 2,
            enrolledCount = 44, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_12", semester = "Fall 2026", courseCode = "MA-310",
            courseTitle = "Probability Theory", section = "Sec A", department = "Mathematics",
            facultyId = "fac_lindqvist", roomId = "rm_b205", dayOfWeek = 3, startHour = 13, durationHours = 2,
            enrolledCount = 31, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_13", semester = "Fall 2026", courseCode = "CS-202",
            courseTitle = "Computer Architecture", section = "Sec B", department = "Computer Science",
            facultyId = "fac_mensah", roomId = "rm_e208", dayOfWeek = 3, startHour = 11, durationHours = 2,
            enrolledCount = 46, status = "Scheduled"
        ),

        // Thursday (4)
        TimetableSessionEntity(
            id = "ses_14", semester = "Fall 2026", courseCode = "EE-305",
            courseTitle = "Embedded Control", section = "Sec A", department = "Electrical Eng",
            facultyId = "fac_alvarez", roomId = "rm_d110", dayOfWeek = 4, startHour = 10, durationHours = 2,
            enrolledCount = 34, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_15", semester = "Fall 2026", courseCode = "PH-210",
            courseTitle = "Quantum Foundations", section = "Sec A", department = "Physics",
            facultyId = "fac_nair", roomId = "rm_b102", dayOfWeek = 4, startHour = 11, durationHours = 2,
            enrolledCount = 61, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_16", semester = "Fall 2026", courseCode = "DS-330",
            courseTitle = "Data Visualization", section = "Sec A", department = "Data Science",
            facultyId = "fac_patel", roomId = "rm_e208", dayOfWeek = 4, startHour = 14, durationHours = 2,
            enrolledCount = 47, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_17", semester = "Fall 2026", courseCode = "CS-202",
            courseTitle = "Computer Architecture", section = "Sec B", department = "Computer Science",
            facultyId = "fac_mensah", roomId = "rm_c302", dayOfWeek = 4, startHour = 9, durationHours = 2,
            enrolledCount = 40, status = "Scheduled"
        ),

        // Friday (5)
        TimetableSessionEntity(
            id = "ses_18", semester = "Fall 2026", courseCode = "MA-204",
            courseTitle = "Linear Algebra II", section = "Sec A", department = "Mathematics",
            facultyId = "fac_thorne", roomId = "rm_b102", dayOfWeek = 5, startHour = 9, durationHours = 2,
            enrolledCount = 74, status = "Scheduled"
        ),
        TimetableSessionEntity(
            id = "ses_19", semester = "Fall 2026", courseCode = "DS-402",
            courseTitle = "Machine Learning Seminar", section = "Sec A", department = "Data Science",
            facultyId = "fac_patel", roomId = "rm_d212", dayOfWeek = 5, startHour = 11, durationHours = 2,
            enrolledCount = 26, status = "Scheduled"
        )
    )

    val historicalPatterns = listOf(
        HistoricalPatternEntity("hist_01", "Spring 2026", "CS-301", "Algorithms & Complexity", "Computer Science", "fac_vance", "rm_a101", 1, 9, 2, 88, 96, 100),
        HistoricalPatternEntity("hist_02", "Fall 2025", "MA-204", "Linear Algebra II", "Mathematics", "fac_thorne", "rm_b102", 1, 11, 2, 76, 94, 98),
        HistoricalPatternEntity("hist_03", "Spring 2026", "CS-415", "Compiler Design", "Computer Science", "fac_mensah", "rm_c302", 4, 14, 2, 39, 92, 97),
        HistoricalPatternEntity("hist_04", "Fall 2025", "CS-320", "Software Engineering", "Computer Science", "fac_vance", "rm_e208", 5, 10, 2, 52, 91, 96),
        HistoricalPatternEntity("hist_05", "Spring 2026", "DS-210", "Applied Statistics", "Data Science", "fac_sato", "rm_c301", 1, 13, 2, 41, 95, 100),
        HistoricalPatternEntity("hist_06", "Fall 2025", "PH-112", "Electromagnetism", "Physics", "fac_nair", "rm_d110", 1, 11, 2, 33, 93, 99),
        HistoricalPatternEntity("hist_07", "Spring 2026", "EE-301", "Signals & Systems", "Electrical Eng", "fac_alvarez", "rm_b102", 2, 9, 2, 65, 95, 100),
        HistoricalPatternEntity("hist_08", "Spring 2026", "DS-402", "Machine Learning Lab", "Data Science", "fac_sato", "rm_c301", 3, 14, 2, 44, 97, 100),
        HistoricalPatternEntity("hist_09", "Fall 2025", "MA-310", "Probability Theory", "Mathematics", "fac_lindqvist", "rm_b205", 3, 13, 2, 30, 90, 95),
        HistoricalPatternEntity("hist_10", "Spring 2026", "CS-202", "Computer Architecture", "Computer Science", "fac_mensah", "rm_e208", 3, 11, 2, 45, 92, 98),
        HistoricalPatternEntity("hist_11", "Fall 2025", "PH-210", "Quantum Foundations", "Physics", "fac_nair", "rm_b102", 4, 11, 2, 58, 91, 97),
        HistoricalPatternEntity("hist_12", "Spring 2026", "DS-330", "Data Visualization", "Data Science", "fac_patel", "rm_e208", 4, 14, 2, 46, 94, 100)
    )

    val initialAuditLogs = listOf(
        ScheduleAuditLogEntity(
            timestampMillis = System.currentTimeMillis() - 86_400_000L,
            actorName = "SSO Sync Service",
            actionSummary = "Imported 19 baseline Fall 2026 course sections from institutional registrar.",
            source = "Auto-Scheduler"
        ),
        ScheduleAuditLogEntity(
            timestampMillis = System.currentTimeMillis() - 43_200_000L,
            actorName = "Dr. Elena Vance",
            actionSummary = "Flagged 2 timetable conflicts and 1 Tuesday workload spike for historical review.",
            source = "Manual"
        )
    )
}
