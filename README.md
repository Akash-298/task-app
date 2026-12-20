# Todo Android (Jetpack Compose)

A full-featured offline Todo app for Android.

## Features
- Add, edit, and delete tasks
- Mark tasks complete/incomplete
- Task title + notes/description
- Due date (and optional time)
- Priority (Low / Medium / High)
- Local offline storage (Room database)
- Clean Material 3 UI (Jetpack Compose, Kotlin)
- Completed section
- Categories/tags with color labels
- Search, filter, and sort (due date, priority, created date, title)
- Reminders/notifications for due tasks
- Recurring tasks (daily/weekly/monthly/custom days) — next occurrence is created when completed
- Subtasks/checklist
- Swipe actions (swipe right to complete, swipe left to delete) with Undo
- Dark/light theme toggle
- Home-screen widget (shows pinned/upcoming tasks)
- Backup/export/import (JSON + CSV export, JSON import)
- Pin important tasks

## Get an installable APK (GitHub Actions)
1. Create a new GitHub repo and upload this project (the contents of this folder).
2. Push to `main` (or any branch). The workflow in `.github/workflows/build-apk.yml` will run.
3. In GitHub, open **Actions** > latest run > **Artifacts** > download **todo-debug-apk**.
4. Unzip it and install `app-debug.apk` on your Android phone (enable "Install unknown apps" if prompted).

## Build locally (Android Studio / VS Code)
- Requires JDK 17 and Android SDK.
- Open the folder in Android Studio and run, or use:
  - `gradle assembleDebug`
- APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Notes
- Notifications require granting notification permission (Android 13+).
- Exact alarms may be restricted on some devices/OS versions; the app falls back to an inexact alarm when needed.
- "Cloud sync & login (Firebase)" is **not** included in this build because it requires your own Firebase project config (`google-services.json`) and account setup. The app is fully offline and works without it. If you want Firebase sync, add your `google-services.json` and I can wire it in.
