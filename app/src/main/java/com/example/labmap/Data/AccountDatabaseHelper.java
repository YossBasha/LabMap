package com.example.labmap.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.labmap.model.UserAccount;

import java.util.Locale;

public class AccountDatabaseHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "labmap_accounts.db";
    private static final int DB_VERSION = 2;

    public static final String TABLE_ACCOUNTS = "accounts";
    public static final String COL_ID = "id";
    public static final String COL_EMAIL = "email";
    public static final String COL_PASSWORD = "password";
    public static final String COL_FULL_NAME = "full_name";
    public static final String COL_ROLE = "role";
    public static final String COL_YEAR_LEVEL = "year_level";
    public static final String COL_DEPARTMENT = "department";
    public static final String COL_SECTION = "section";
    public static final String COL_STUDENT_ID = "student_id";

    private static AccountDatabaseHelper instance;

    public static synchronized AccountDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new AccountDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private AccountDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_ACCOUNTS + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_EMAIL + " TEXT NOT NULL UNIQUE, "
                + COL_PASSWORD + " TEXT NOT NULL, "
                + COL_FULL_NAME + " TEXT NOT NULL, "
                + COL_ROLE + " TEXT NOT NULL, "
                + COL_YEAR_LEVEL + " INTEGER DEFAULT 0, "
                + COL_DEPARTMENT + " TEXT DEFAULT '', "
                + COL_SECTION + " TEXT DEFAULT '', "
                + COL_STUDENT_ID + " TEXT DEFAULT ''"
                + ")";
        db.execSQL(createTable);
        seedDefaultAccounts(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ACCOUNTS);
        onCreate(db);
    }

    private void seedDefaultAccounts(SQLiteDatabase db) {
        insertAccount(db, "amr@fci.kfs.edu.eg", "password123", "Amr",
                "student", 3, "IT", "Sec3", "202401303");
        insertAccount(db, "mostafa@fci.kfs.edu.eg", "password123", "Mostafa",
                "student", 3, "CS", "Sec4", "202401304");
        insertAccount(db, "it.sec3@fci.kfs.edu.eg", "password123", "Student (IT Sec3)",
                "student", 3, "IT", "Sec3", "202401303");
        insertAccount(db, "cs.sec4@fci.kfs.edu.eg", "password123", "Student (CS Sec4)",
                "student", 4, "CS", "Sec4", "202401404");
        insertAccount(db, "student.y2@fci.kfs.edu.eg", "password123", "Student (CS Sec2)",
                "student", 2, "CS", "Sec2", "202401202");
        insertAccount(db, "sarah.j@fci.kfs.edu.eg", "password123", "Eng. Sarah Johnson",
                "instructor", 0, "CS", "", "");
        insertAccount(db, "admin@fci.kfs.edu.eg", "password123", "Dept. Head Admin",
                "admin", 0, "CS", "", "");
    }

    private void insertAccount(SQLiteDatabase db, String email, String password, String fullName,
                               String role, int yearLevel, String department, String section, String studentId) {
        ContentValues values = new ContentValues();
        values.put(COL_EMAIL, email.trim().toLowerCase(Locale.ROOT));
        values.put(COL_PASSWORD, password);
        values.put(COL_FULL_NAME, fullName);
        values.put(COL_ROLE, role);
        values.put(COL_YEAR_LEVEL, yearLevel);
        values.put(COL_DEPARTMENT, department);
        values.put(COL_SECTION, section);
        values.put(COL_STUDENT_ID, studentId);
        db.insertWithOnConflict(TABLE_ACCOUNTS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public boolean registerStudent(String email, String password, String fullName,
                                   int yearLevel, String department, String section, String studentId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_EMAIL, email.trim().toLowerCase(Locale.ROOT));
        values.put(COL_PASSWORD, password);
        values.put(COL_FULL_NAME, fullName.trim());
        values.put(COL_ROLE, "student");
        values.put(COL_YEAR_LEVEL, yearLevel);
        values.put(COL_DEPARTMENT, department.trim());
        values.put(COL_SECTION, section.trim());
        values.put(COL_STUDENT_ID, studentId.trim());
        long rowId = db.insert(TABLE_ACCOUNTS, null, values);
        return rowId != -1;
    }

    public UserAccount authenticate(String email, String password) {
        if (email == null || password == null) return null;
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_ACCOUNTS,
                null,
                COL_EMAIL + " = ? AND " + COL_PASSWORD + " = ?",
                new String[]{email.trim().toLowerCase(Locale.ROOT), password},
                null, null, null
        )) {
            if (cursor.moveToFirst()) {
                return fromCursor(cursor);
            }
        }
        return null;
    }

    public UserAccount getAccountByEmail(String email) {
        if (email == null || email.trim().isEmpty()) return null;
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE_ACCOUNTS,
                null,
                COL_EMAIL + " = ?",
                new String[]{email.trim().toLowerCase(Locale.ROOT)},
                null, null, null
        )) {
            if (cursor.moveToFirst()) {
                return fromCursor(cursor);
            }
        }
        return null;
    }

    private UserAccount fromCursor(Cursor c) {
        return new UserAccount(
                c.getLong(c.getColumnIndexOrThrow(COL_ID)),
                c.getString(c.getColumnIndexOrThrow(COL_EMAIL)),
                c.getString(c.getColumnIndexOrThrow(COL_PASSWORD)),
                c.getString(c.getColumnIndexOrThrow(COL_FULL_NAME)),
                c.getString(c.getColumnIndexOrThrow(COL_ROLE)),
                c.getInt(c.getColumnIndexOrThrow(COL_YEAR_LEVEL)),
                c.getString(c.getColumnIndexOrThrow(COL_DEPARTMENT)),
                c.getString(c.getColumnIndexOrThrow(COL_SECTION)),
                c.getString(c.getColumnIndexOrThrow(COL_STUDENT_ID))
        );
    }
}
