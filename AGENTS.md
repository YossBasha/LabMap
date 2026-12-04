# AGENTS.md - LabMap Project Instructions & Architecture

## Overview
**LabMap** is an Android application designed for university faculty and students to view campus directory room statuses, inspect weekly teaching schedules, manage lab reservation requests, and edit class sessions.

## Project Structure
- **Package:** `com.example.labmap`
- **Root Directory:** `C:/Users/yossu/AndroidStudioProjects/LabMap`
- **Main Activity:** `MainActivity.java`
- **Repository Data:** `TimetableRepository.java`
- **Overlay Component:** `DebugClockOverlay.java`

## Key UI Screens & XML Layouts
- `activity_sign_in.xml` / `activity_main.xml`: Instructor Login & Account Dropdown Selector
- `activity_schedule.xml`: Main Weekly Teaching Schedule Matrix & Course Cards
- `activity_directory.xml`: Interactive Campus Directory (Floor 0 to Floor 4) with horizontal swipe gestures
- `activity_lab_details.xml`: Room Schedule Details with interactive time slot selection
- `activity_current_requests.xml`: Active Reservation Requests & Cancellation Management
- `activity_profile.xml`: Instructor Account Profile & Notification Preferences
- `dialog_manage_class.xml`: Class Reschedule & Cancellation Request Popup
- `dialog_request_sent.xml`: Reservation Request Sent Confirmation

## Design System & Styling
- **Theme:** Dark Mode (`#0B1014` background, `#151E24` surface cards)
- **Primary Color:** Lime Green (`#B8F87B`, `@color/labmap_lime`)
- **Accent Color:** Violet (`#BBA8FF`, `@color/labmap_violet`)
- **Occupied/In-Use Badge:** Orange (`#FFC47C`, `@color/labmap_orange`)
- **Button Styles:**
  - `@style/LabMapButton`: Primary lime action buttons
  - `@style/LabMapSecondaryButton`: Secondary outlined buttons
  - `@style/LabMapDangerButton`: Danger red buttons

## Build & Testing
- **Assemble Command:** `./gradlew :app:assembleDebug`
- **Unit Test Command:** `./gradlew :app:testDebugUnitTest`

## Rules for AI Agents
1. **Buffer Safety:** Always use `write_file` or `replace_file_content` for file modifications. Never run direct disk modification tools (`sed -i`, `perl`).
2. **Resource References:** Always use `app:tint` for tinting vector icons.
3. **No Unrequested Git Push:** Do not push to remote repositories unless explicitly requested by the user.
