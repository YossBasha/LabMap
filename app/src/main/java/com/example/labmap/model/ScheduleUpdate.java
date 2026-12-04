package com.example.labmap.model;

public class ScheduleUpdate {
    private String id;
    private String subjectName;
    private String message;
    private String timestamp;
    private int targetYearLevel;
    private boolean isRead;

    public ScheduleUpdate(String id, String subjectName, String message, String timestamp, int targetYearLevel, boolean isRead) {
        this.id = id;
        this.subjectName = subjectName;
        this.message = message;
        this.timestamp = timestamp;
        this.targetYearLevel = targetYearLevel;
        this.isRead = isRead;
    }

    public String getId() {
        return id;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public String getMessage() {
        return message;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public int getTargetYearLevel() {
        return targetYearLevel;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }
}
