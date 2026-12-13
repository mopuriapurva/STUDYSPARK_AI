# StudySpark SQLite Database Schema

The centralized SQLite database (`database/studyspark.db`) is managed by **Flyway** (`database/migrations/V1__init_schema.sql`) and accessed exclusively through the Spring Boot backend using Spring Data JPA / Hibernate (`SQLiteDialect`).

## Tables Overview

1. **Users & Gamification**
   - `users`: Core authentication credentials (`email`, `password_hash`, `full_name`, `role`, `otp_code`, `otp_expires_at`).
   - `user_profiles`: Academic info, `xp_points`, `level`, `current_streak`, `longest_streak`, `language` (`en`/`te`/`hi`), `theme_mode`, `accent_color`.
   - `study_streaks`: Daily study activity log (`minutes_studied`, `tasks_completed`, `xp_earned`).
   - `achievements` & `user_achievements`: Unlockable badges and XP rewards.
   - `notifications`: User alerts and achievement notifications.

2. **Academic Organization**
   - `subjects`, `chapters`, `syllabus_topics`: Hierarchical syllabus tracking.
   - `tasks`: Tasks, assignments, projects, exam prep with priority, due dates, and completion tracking.
   - `notes`: Text, voice, and handwriting notes with pinning and optional document attachments.
   - `timetable_classes`: Weekly recurring class schedule.
   - `goals`: Daily/weekly/monthly measurable study targets.

3. **Learning & Focus**
   - `flashcard_decks` & `flashcards`: SM-2 spaced repetition fields (`ease_factor`, `interval_days`, `repetition_count`, `next_review_at`).
   - `quizzes`, `quiz_questions`, `quiz_attempts`, `quiz_answers`: Quizzes and timed mock tests.
   - `focus_sessions`: Pomodoro sessions with Focus Tree type and growth stage (`SEED`, `SPROUT`, `SAPLING`, `MATURE`).

4. **Performance, Documents & Collaboration**
   - `attendance_records` & `academic_records`: Subject attendance and assessment scores.
   - `exams` & `exam_subjects`: Exam planner and readiness tracking.
   - `study_groups`, `group_members`, `group_resources`: Collaborative study groups and forums.
   - `uploaded_documents`, `pdf_conversations`, `pdf_messages`: Managed document storage metadata and Chat with PDF history.
