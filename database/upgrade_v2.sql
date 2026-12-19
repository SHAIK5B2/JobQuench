-- Run this ONLY if you already created the database with the first version of schema.sql.
-- New installs do not need it (schema.sql already contains these columns).
-- Adds profile pictures and the per-user e-mail notification switch.
USE `jobquench_app`;
ALTER TABLE `users` ADD COLUMN `avatar_path` VARCHAR(255) NULL;
ALTER TABLE `users` ADD COLUMN `email_notifications` TINYINT(1) NULL;
