-- JobQuench database schema (MySQL 8). Generated from the JPA entities so that it matches them exactly.
-- Usage: mysql -u <user> -p < database/schema.sql
CREATE DATABASE IF NOT EXISTS `jobquench_app` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `jobquench_app`;

SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS `academic_years` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `label` VARCHAR(20) NOT NULL,
  `start_year` INT NOT NULL,
  `end_year` INT NOT NULL,
  `is_current` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_academic_years_label` (`label`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `alumni_opportunities` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `alumni_id` BIGINT NOT NULL,
  `title` VARCHAR(150) NOT NULL,
  `company` VARCHAR(150) NULL,
  `location` VARCHAR(120) NULL,
  `description` TEXT NULL,
  `apply_url` VARCHAR(255) NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `alumni_profiles` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `graduation_year` INT NULL,
  `department_id` BIGINT NULL,
  `current_company` VARCHAR(150) NULL,
  `current_job_role` VARCHAR(120) NULL,
  `industry` VARCHAR(100) NULL,
  `experience_years` INT NULL,
  `career_journey` TEXT NULL,
  `interview_tips` TEXT NULL,
  `linkedin_url` VARCHAR(255) NULL,
  `open_to_mentorship` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_alumni_profiles_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `application_documents` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `application_id` BIGINT NOT NULL,
  `document_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_application_documents_application_id_document_id` (`application_id`, `document_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `application_status_history` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `application_id` BIGINT NOT NULL,
  `from_status` VARCHAR(25) NULL,
  `to_status` VARCHAR(25) NOT NULL,
  `changed_by` BIGINT NULL,
  `remarks` VARCHAR(500) NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `audit_logs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `user_id` BIGINT NULL,
  `user_email` VARCHAR(150) NULL,
  `action` VARCHAR(80) NOT NULL,
  `entity_type` VARCHAR(60) NULL,
  `entity_id` BIGINT NULL,
  `details` VARCHAR(1000) NULL,
  `ip_address` VARCHAR(60) NULL,
  PRIMARY KEY (`id`),
  KEY `idx_audit_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `companies` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `name` VARCHAR(150) NOT NULL,
  `description` TEXT NULL,
  `industry` VARCHAR(100) NULL,
  `website` VARCHAR(255) NULL,
  `location` VARCHAR(150) NULL,
  `company_email` VARCHAR(150) NULL,
  `contact_person` VARCHAR(120) NULL,
  `logo_path` VARCHAR(255) NULL,
  `status` VARCHAR(20) NOT NULL,
  `verification_remarks` VARCHAR(500) NULL,
  `verified_at` DATETIME(6) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_companies_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `company_reviews` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `company_id` BIGINT NOT NULL,
  `author_id` BIGINT NOT NULL,
  `job_role` VARCHAR(120) NULL,
  `rating` INT NOT NULL,
  `review_text` TEXT NULL,
  `hidden` TINYINT(1) NOT NULL,
  `flagged` TINYINT(1) NOT NULL,
  `moderation_note` VARCHAR(500) NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `conversation_participants` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `conversation_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_conversation_participants_conversation_id_user_id` (`conversation_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `conversations` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `last_message_at` DATETIME(6) NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `course_progress` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `course_id` BIGINT NOT NULL,
  `status` VARCHAR(20) NOT NULL,
  `completed_lessons` INT NOT NULL,
  `started_at` DATETIME(6) NULL,
  `completed_at` DATETIME(6) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_course_progress_student_id_course_id` (`student_id`, `course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `courses` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `description` TEXT NULL,
  `category` VARCHAR(30) NOT NULL,
  `skill_id` BIGINT NULL,
  `course_url` VARCHAR(400) NULL,
  `duration_hours` INT NULL,
  `difficulty` VARCHAR(20) NOT NULL,
  `instructor` VARCHAR(120) NULL,
  `career_relevance` VARCHAR(500) NULL,
  `total_lessons` INT NOT NULL,
  `active` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `departments` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `code` VARCHAR(20) NOT NULL,
  `name` VARCHAR(120) NOT NULL,
  `active` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_departments_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `document_verifications` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `document_id` BIGINT NOT NULL,
  `status` VARCHAR(20) NOT NULL,
  `remarks` VARCHAR(500) NULL,
  `verified_by` BIGINT NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `documents` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `owner_id` BIGINT NOT NULL,
  `type` VARCHAR(20) NOT NULL,
  `title` VARCHAR(150) NULL,
  `original_name` VARCHAR(255) NOT NULL,
  `stored_name` VARCHAR(255) NOT NULL,
  `content_type` VARCHAR(100) NULL,
  `size_bytes` BIGINT NOT NULL,
  `verification_status` VARCHAR(20) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `drive_registrations` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `drive_id` BIGINT NOT NULL,
  `student_id` BIGINT NOT NULL,
  `attended` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_drive_registrations_drive_id_student_id` (`drive_id`, `student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `feedback` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `category` VARCHAR(60) NOT NULL,
  `subject` VARCHAR(200) NOT NULL,
  `message` VARCHAR(2000) NOT NULL,
  `rating` INT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `interview_experiences` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `review_id` BIGINT NOT NULL,
  `difficulty` VARCHAR(10) NOT NULL,
  `technical_questions` TEXT NULL,
  `hr_experience` TEXT NULL,
  `experience_text` TEXT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_interview_experiences_review_id` (`review_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `interviews` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `application_id` BIGINT NULL,
  `student_id` BIGINT NOT NULL,
  `company_id` BIGINT NOT NULL,
  `job_id` BIGINT NULL,
  `round_name` VARCHAR(100) NOT NULL,
  `interview_date` DATE NOT NULL,
  `start_time` TIME(6) NOT NULL,
  `end_time` TIME(6) NOT NULL,
  `location` VARCHAR(200) NULL,
  `meeting_link` VARCHAR(255) NULL,
  `interviewer` VARCHAR(120) NULL,
  `status` VARCHAR(20) NOT NULL,
  `result` VARCHAR(20) NOT NULL,
  `feedback` VARCHAR(1000) NULL,
  `created_by` BIGINT NULL,
  `reminder_sent` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_interview_date` (`interview_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `job_applications` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `job_id` BIGINT NOT NULL,
  `student_id` BIGINT NOT NULL,
  `resume_id` BIGINT NULL,
  `status` VARCHAR(25) NOT NULL,
  `cover_note` VARCHAR(1000) NULL,
  `match_percentage` INT NULL,
  `applied_at` DATETIME(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_application_job_student` (`job_id`, `student_id`),
  KEY `idx_application_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `jobs` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `company_id` BIGINT NOT NULL,
  `posted_by` BIGINT NOT NULL,
  `title` VARCHAR(150) NOT NULL,
  `description` TEXT NOT NULL,
  `responsibilities` TEXT NULL,
  `required_qualification` VARCHAR(255) NULL,
  `min_cgpa` DECIMAL(4,2) NULL,
  `max_backlogs` INT NULL,
  `graduation_year` INT NULL,
  `location` VARCHAR(150) NULL,
  `employment_type` VARCHAR(20) NOT NULL,
  `salary_package` DECIMAL(10,2) NULL,
  `application_deadline` DATETIME(6) NOT NULL,
  `vacancies` INT NOT NULL,
  `interview_process` TEXT NULL,
  `status` VARCHAR(25) NOT NULL,
  `review_remarks` VARCHAR(500) NULL,
  `reviewed_by` BIGINT NULL,
  `reviewed_at` DATETIME(6) NULL,
  `deadline_notified` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_jobs_status` (`status`),
  KEY `idx_jobs_deadline` (`application_deadline`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `mentorship_requests` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `alumni_id` BIGINT NOT NULL,
  `message` VARCHAR(1000) NULL,
  `status` VARCHAR(20) NOT NULL,
  `response_message` VARCHAR(1000) NULL,
  `responded_at` DATETIME(6) NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `messages` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `conversation_id` BIGINT NOT NULL,
  `sender_id` BIGINT NOT NULL,
  `receiver_id` BIGINT NOT NULL,
  `content` VARCHAR(2000) NOT NULL,
  `is_read` TINYINT(1) NOT NULL,
  `read_at` DATETIME(6) NULL,
  PRIMARY KEY (`id`),
  KEY `idx_message_conversation` (`conversation_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `notifications` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `type` VARCHAR(30) NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `message` VARCHAR(1000) NULL,
  `link` VARCHAR(255) NULL,
  `is_read` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_notification_user_read` (`user_id`, `is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `placement_drives` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `name` VARCHAR(150) NOT NULL,
  `company_id` BIGINT NULL,
  `job_role` VARCHAR(120) NULL,
  `drive_type` VARCHAR(30) NOT NULL,
  `drive_date` DATE NOT NULL,
  `start_time` TIME(6) NOT NULL,
  `end_time` TIME(6) NULL,
  `venue` VARCHAR(200) NULL,
  `min_cgpa` DECIMAL(4,2) NULL,
  `max_backlogs` INT NULL,
  `graduation_year` INT NULL,
  `eligibility_notes` VARCHAR(500) NULL,
  `registration_deadline` DATETIME(6) NULL,
  `description` TEXT NULL,
  `created_by` BIGINT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `placement_records` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `company_id` BIGINT NOT NULL,
  `job_id` BIGINT NULL,
  `application_id` BIGINT NULL,
  `job_role` VARCHAR(150) NOT NULL,
  `salary_package` DECIMAL(10,2) NULL,
  `offer_date` DATE NULL,
  `joining_date` DATE NULL,
  `status` VARCHAR(20) NOT NULL,
  `remarks` VARCHAR(500) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_placement_student_company_role` (`student_id`, `company_id`, `job_role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `recruiter_profiles` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `company_id` BIGINT NULL,
  `designation` VARCHAR(100) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_recruiter_profiles_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `resumes` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `original_name` VARCHAR(255) NOT NULL,
  `stored_name` VARCHAR(255) NOT NULL,
  `content_type` VARCHAR(100) NULL,
  `size_bytes` BIGINT NOT NULL,
  `is_active` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `roles` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `name` VARCHAR(30) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_roles_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `saved_courses` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `course_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_saved_courses_student_id_course_id` (`student_id`, `course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `skills` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `name` VARCHAR(80) NOT NULL,
  `category` VARCHAR(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_skills_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `student_certifications` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `name` VARCHAR(150) NOT NULL,
  `issuer` VARCHAR(150) NULL,
  `issue_date` DATE NULL,
  `credential_url` VARCHAR(255) NULL,
  `document_id` BIGINT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `student_experiences` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `type` VARCHAR(20) NOT NULL,
  `organization` VARCHAR(150) NOT NULL,
  `job_role` VARCHAR(120) NOT NULL,
  `start_date` DATE NULL,
  `end_date` DATE NULL,
  `description` TEXT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `student_profiles` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `user_id` BIGINT NOT NULL,
  `registration_number` VARCHAR(40) NULL,
  `department_id` BIGINT NULL,
  `degree` VARCHAR(80) NULL,
  `academic_year_id` BIGINT NULL,
  `graduation_year` INT NULL,
  `cgpa` DECIMAL(4,2) NULL,
  `backlog_count` INT NOT NULL,
  `linkedin_url` VARCHAR(255) NULL,
  `github_url` VARCHAR(255) NULL,
  `portfolio_url` VARCHAR(255) NULL,
  `preferred_location` VARCHAR(120) NULL,
  `preferred_employment_type` VARCHAR(20) NULL,
  `profile_completion` INT NOT NULL,
  `placement_eligible` TINYINT(1) NOT NULL,
  `eligibility_remarks` VARCHAR(500) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_profiles_user_id` (`user_id`),
  UNIQUE KEY `uk_student_profiles_registration_number` (`registration_number`),
  KEY `idx_student_grad_year` (`graduation_year`),
  KEY `idx_student_department` (`department_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `student_projects` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `title` VARCHAR(150) NOT NULL,
  `description` TEXT NULL,
  `tech_stack` VARCHAR(255) NULL,
  `project_url` VARCHAR(255) NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `student_skills` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `student_id` BIGINT NOT NULL,
  `skill_id` BIGINT NOT NULL,
  `proficiency` INT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_skills_student_id_skill_id` (`student_id`, `skill_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `survey_answers` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `response_id` BIGINT NOT NULL,
  `question_id` BIGINT NOT NULL,
  `option_id` BIGINT NULL,
  `answer_text` VARCHAR(2000) NULL,
  `rating_value` INT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `survey_options` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `question_id` BIGINT NOT NULL,
  `option_text` VARCHAR(255) NOT NULL,
  `order_index` INT NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `survey_questions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `survey_id` BIGINT NOT NULL,
  `question_text` VARCHAR(500) NOT NULL,
  `type` VARCHAR(20) NOT NULL,
  `required` TINYINT(1) NOT NULL,
  `order_index` INT NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `survey_responses` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `survey_id` BIGINT NOT NULL,
  `respondent_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_survey_responses_survey_id_respondent_id` (`survey_id`, `respondent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `surveys` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `description` VARCHAR(1000) NULL,
  `target_role` VARCHAR(30) NULL,
  `deadline` DATETIME(6) NULL,
  `status` VARCHAR(20) NOT NULL,
  `created_by` BIGINT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `system_settings` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `setting_key` VARCHAR(100) NOT NULL,
  `setting_value` VARCHAR(500) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_system_settings_setting_key` (`setting_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6) NOT NULL,
  `updated_at` DATETIME(6) NOT NULL,
  `email` VARCHAR(150) NOT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `full_name` VARCHAR(120) NOT NULL,
  `phone` VARCHAR(20) NULL,
  `status` VARCHAR(20) NOT NULL,
  `activation_token` VARCHAR(100) NULL,
  `reset_token` VARCHAR(100) NULL,
  `reset_token_expiry` DATETIME(6) NULL,
  `last_login_at` DATETIME(6) NULL,
  `avatar_path` VARCHAR(255) NULL,
  `email_notifications` TINYINT(1) NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_email` (`email`),
  KEY `idx_users_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `alumni_skills` (
  `alumni_id` BIGINT NOT NULL,
  `skill_id` BIGINT NOT NULL,
  PRIMARY KEY (`alumni_id`, `skill_id`),
  KEY `idx_alumni_skills_skill_id` (`skill_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `job_required_skills` (
  `job_id` BIGINT NOT NULL,
  `skill_id` BIGINT NOT NULL,
  PRIMARY KEY (`job_id`, `skill_id`),
  KEY `idx_job_required_skills_skill_id` (`skill_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `job_eligible_departments` (
  `job_id` BIGINT NOT NULL,
  `department_id` BIGINT NOT NULL,
  PRIMARY KEY (`job_id`, `department_id`),
  KEY `idx_job_eligible_departments_department_id` (`department_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `user_roles` (
  `user_id` BIGINT NOT NULL,
  `role_id` BIGINT NOT NULL,
  PRIMARY KEY (`user_id`, `role_id`),
  KEY `idx_user_roles_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Foreign keys (added after all tables exist; the order of the CREATE statements does not matter)
ALTER TABLE `alumni_opportunities` ADD CONSTRAINT `fk_alumni_opportunities_alumni_id` FOREIGN KEY (`alumni_id`) REFERENCES `alumni_profiles` (`id`);
ALTER TABLE `alumni_profiles` ADD CONSTRAINT `fk_alumni_profiles_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `alumni_profiles` ADD CONSTRAINT `fk_alumni_profiles_department_id` FOREIGN KEY (`department_id`) REFERENCES `departments` (`id`);
ALTER TABLE `application_documents` ADD CONSTRAINT `fk_application_documents_application_id` FOREIGN KEY (`application_id`) REFERENCES `job_applications` (`id`);
ALTER TABLE `application_documents` ADD CONSTRAINT `fk_application_documents_document_id` FOREIGN KEY (`document_id`) REFERENCES `documents` (`id`);
ALTER TABLE `application_status_history` ADD CONSTRAINT `fk_application_status_history_application_id` FOREIGN KEY (`application_id`) REFERENCES `job_applications` (`id`);
ALTER TABLE `application_status_history` ADD CONSTRAINT `fk_application_status_history_changed_by` FOREIGN KEY (`changed_by`) REFERENCES `users` (`id`);
ALTER TABLE `company_reviews` ADD CONSTRAINT `fk_company_reviews_company_id` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`);
ALTER TABLE `company_reviews` ADD CONSTRAINT `fk_company_reviews_author_id` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`);
ALTER TABLE `conversation_participants` ADD CONSTRAINT `fk_conversation_participants_conversation_id` FOREIGN KEY (`conversation_id`) REFERENCES `conversations` (`id`);
ALTER TABLE `conversation_participants` ADD CONSTRAINT `fk_conversation_participants_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `courses` ADD CONSTRAINT `fk_courses_skill_id` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`);
ALTER TABLE `course_progress` ADD CONSTRAINT `fk_course_progress_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `course_progress` ADD CONSTRAINT `fk_course_progress_course_id` FOREIGN KEY (`course_id`) REFERENCES `courses` (`id`);
ALTER TABLE `documents` ADD CONSTRAINT `fk_documents_owner_id` FOREIGN KEY (`owner_id`) REFERENCES `users` (`id`);
ALTER TABLE `document_verifications` ADD CONSTRAINT `fk_document_verifications_document_id` FOREIGN KEY (`document_id`) REFERENCES `documents` (`id`);
ALTER TABLE `document_verifications` ADD CONSTRAINT `fk_document_verifications_verified_by` FOREIGN KEY (`verified_by`) REFERENCES `users` (`id`);
ALTER TABLE `drive_registrations` ADD CONSTRAINT `fk_drive_registrations_drive_id` FOREIGN KEY (`drive_id`) REFERENCES `placement_drives` (`id`);
ALTER TABLE `drive_registrations` ADD CONSTRAINT `fk_drive_registrations_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `feedback` ADD CONSTRAINT `fk_feedback_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `interviews` ADD CONSTRAINT `fk_interviews_application_id` FOREIGN KEY (`application_id`) REFERENCES `job_applications` (`id`);
ALTER TABLE `interviews` ADD CONSTRAINT `fk_interviews_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `interviews` ADD CONSTRAINT `fk_interviews_company_id` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`);
ALTER TABLE `interviews` ADD CONSTRAINT `fk_interviews_job_id` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`);
ALTER TABLE `interviews` ADD CONSTRAINT `fk_interviews_created_by` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`);
ALTER TABLE `interview_experiences` ADD CONSTRAINT `fk_interview_experiences_review_id` FOREIGN KEY (`review_id`) REFERENCES `company_reviews` (`id`);
ALTER TABLE `jobs` ADD CONSTRAINT `fk_jobs_company_id` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`);
ALTER TABLE `jobs` ADD CONSTRAINT `fk_jobs_posted_by` FOREIGN KEY (`posted_by`) REFERENCES `users` (`id`);
ALTER TABLE `jobs` ADD CONSTRAINT `fk_jobs_reviewed_by` FOREIGN KEY (`reviewed_by`) REFERENCES `users` (`id`);
ALTER TABLE `job_applications` ADD CONSTRAINT `fk_job_applications_job_id` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`);
ALTER TABLE `job_applications` ADD CONSTRAINT `fk_job_applications_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `job_applications` ADD CONSTRAINT `fk_job_applications_resume_id` FOREIGN KEY (`resume_id`) REFERENCES `resumes` (`id`);
ALTER TABLE `mentorship_requests` ADD CONSTRAINT `fk_mentorship_requests_student_id` FOREIGN KEY (`student_id`) REFERENCES `users` (`id`);
ALTER TABLE `mentorship_requests` ADD CONSTRAINT `fk_mentorship_requests_alumni_id` FOREIGN KEY (`alumni_id`) REFERENCES `alumni_profiles` (`id`);
ALTER TABLE `messages` ADD CONSTRAINT `fk_messages_conversation_id` FOREIGN KEY (`conversation_id`) REFERENCES `conversations` (`id`);
ALTER TABLE `messages` ADD CONSTRAINT `fk_messages_sender_id` FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`);
ALTER TABLE `messages` ADD CONSTRAINT `fk_messages_receiver_id` FOREIGN KEY (`receiver_id`) REFERENCES `users` (`id`);
ALTER TABLE `notifications` ADD CONSTRAINT `fk_notifications_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `placement_drives` ADD CONSTRAINT `fk_placement_drives_company_id` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`);
ALTER TABLE `placement_drives` ADD CONSTRAINT `fk_placement_drives_created_by` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`);
ALTER TABLE `placement_records` ADD CONSTRAINT `fk_placement_records_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `placement_records` ADD CONSTRAINT `fk_placement_records_company_id` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`);
ALTER TABLE `placement_records` ADD CONSTRAINT `fk_placement_records_job_id` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`);
ALTER TABLE `placement_records` ADD CONSTRAINT `fk_placement_records_application_id` FOREIGN KEY (`application_id`) REFERENCES `job_applications` (`id`);
ALTER TABLE `recruiter_profiles` ADD CONSTRAINT `fk_recruiter_profiles_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `recruiter_profiles` ADD CONSTRAINT `fk_recruiter_profiles_company_id` FOREIGN KEY (`company_id`) REFERENCES `companies` (`id`);
ALTER TABLE `resumes` ADD CONSTRAINT `fk_resumes_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `saved_courses` ADD CONSTRAINT `fk_saved_courses_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `saved_courses` ADD CONSTRAINT `fk_saved_courses_course_id` FOREIGN KEY (`course_id`) REFERENCES `courses` (`id`);
ALTER TABLE `student_certifications` ADD CONSTRAINT `fk_student_certifications_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `student_certifications` ADD CONSTRAINT `fk_student_certifications_document_id` FOREIGN KEY (`document_id`) REFERENCES `documents` (`id`);
ALTER TABLE `student_experiences` ADD CONSTRAINT `fk_student_experiences_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `student_profiles` ADD CONSTRAINT `fk_student_profiles_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `student_profiles` ADD CONSTRAINT `fk_student_profiles_department_id` FOREIGN KEY (`department_id`) REFERENCES `departments` (`id`);
ALTER TABLE `student_profiles` ADD CONSTRAINT `fk_student_profiles_academic_year_id` FOREIGN KEY (`academic_year_id`) REFERENCES `academic_years` (`id`);
ALTER TABLE `student_projects` ADD CONSTRAINT `fk_student_projects_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `student_skills` ADD CONSTRAINT `fk_student_skills_student_id` FOREIGN KEY (`student_id`) REFERENCES `student_profiles` (`id`);
ALTER TABLE `student_skills` ADD CONSTRAINT `fk_student_skills_skill_id` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`);
ALTER TABLE `surveys` ADD CONSTRAINT `fk_surveys_created_by` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`);
ALTER TABLE `survey_answers` ADD CONSTRAINT `fk_survey_answers_response_id` FOREIGN KEY (`response_id`) REFERENCES `survey_responses` (`id`);
ALTER TABLE `survey_answers` ADD CONSTRAINT `fk_survey_answers_question_id` FOREIGN KEY (`question_id`) REFERENCES `survey_questions` (`id`);
ALTER TABLE `survey_answers` ADD CONSTRAINT `fk_survey_answers_option_id` FOREIGN KEY (`option_id`) REFERENCES `survey_options` (`id`);
ALTER TABLE `survey_options` ADD CONSTRAINT `fk_survey_options_question_id` FOREIGN KEY (`question_id`) REFERENCES `survey_questions` (`id`);
ALTER TABLE `survey_questions` ADD CONSTRAINT `fk_survey_questions_survey_id` FOREIGN KEY (`survey_id`) REFERENCES `surveys` (`id`);
ALTER TABLE `survey_responses` ADD CONSTRAINT `fk_survey_responses_survey_id` FOREIGN KEY (`survey_id`) REFERENCES `surveys` (`id`);
ALTER TABLE `survey_responses` ADD CONSTRAINT `fk_survey_responses_respondent_id` FOREIGN KEY (`respondent_id`) REFERENCES `users` (`id`);
ALTER TABLE `alumni_skills` ADD CONSTRAINT `fk_alumni_skills_alumni_id` FOREIGN KEY (`alumni_id`) REFERENCES `alumni_profiles` (`id`);
ALTER TABLE `alumni_skills` ADD CONSTRAINT `fk_alumni_skills_skill_id` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`);
ALTER TABLE `job_required_skills` ADD CONSTRAINT `fk_job_required_skills_job_id` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`);
ALTER TABLE `job_required_skills` ADD CONSTRAINT `fk_job_required_skills_skill_id` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`);
ALTER TABLE `job_eligible_departments` ADD CONSTRAINT `fk_job_eligible_departments_job_id` FOREIGN KEY (`job_id`) REFERENCES `jobs` (`id`);
ALTER TABLE `job_eligible_departments` ADD CONSTRAINT `fk_job_eligible_departments_department_id` FOREIGN KEY (`department_id`) REFERENCES `departments` (`id`);
ALTER TABLE `user_roles` ADD CONSTRAINT `fk_user_roles_user_id` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `user_roles` ADD CONSTRAINT `fk_user_roles_role_id` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`);

SET FOREIGN_KEY_CHECKS = 1;
