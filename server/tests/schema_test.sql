PRAGMA foreign_keys = ON;

-- Verify schema constraints and relational integrity
INSERT INTO users (name, username, email, password_hash) VALUES
  ('Tester One', 'tester1', 'tester1@swivly.test', '$2y$10$examplehash1'),
  ('Tester Two', 'tester2', 'tester2@swivly.test', '$2y$10$examplehash2');

INSERT INTO groups (owner_id, name, description, category, invite_code)
VALUES (1, 'Kotlin Peers', 'Belajar Kotlin & Compose', 'Programming', 'SWV-TEST01');

INSERT INTO group_members (group_id, user_id, role) VALUES (1, 1, 'owner'), (1, 2, 'member');

INSERT INTO goals (user_id, group_id, title, category, target_progress, current_progress)
VALUES (1, 1, 'Belajar Compose 30 Hari', 'Programming', 30, 5);

INSERT INTO journals (user_id, goal_id, group_id, what_learned, duration_minutes)
VALUES (1, 1, 1, 'Mempelajari Modifier dan Animation Spring di Compose', 45);

INSERT INTO challenges (group_id, creator_id, title, duration_days, target_value, start_date, end_date)
VALUES (1, 1, '7 Days Coding Challenge', 7, 7, '2026-12-10', '2026-12-17');

INSERT INTO challenge_members (challenge_id, user_id, total_progress, completion_rate)
VALUES (1, 1, 3, 42.9);

SELECT COUNT(*) AS users_count FROM users;
SELECT COUNT(*) AS tables_count FROM sqlite_master WHERE type='table';
