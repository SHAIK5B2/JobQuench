-- JobQuench sample / demo data (MySQL 8).  Run AFTER schema.sql, on an empty database:
--   mysql -u <user> -p < database/sample_data.sql
-- Demo passwords:  admin@jobquench.com -> Admin@12345      every other demo account -> Password@123
-- These accounts and records exist only to let you try the system; delete them before real use.
-- Passwords are stored as BCrypt hashes (the same format the application uses).
USE jobquench_app;

-- ---------------------------------------------------------------- reference data (also seeded by the app at startup)
INSERT IGNORE INTO roles(name, created_at, updated_at) VALUES
 ('STUDENT',NOW(6),NOW(6)),('RECRUITER',NOW(6),NOW(6)),('PLACEMENT_OFFICER',NOW(6),NOW(6)),('ADMIN',NOW(6),NOW(6)),('ALUMNI',NOW(6),NOW(6));

INSERT IGNORE INTO departments(code, name, active, created_at, updated_at) VALUES
 ('CSE','Computer Science and Engineering',1,NOW(6),NOW(6)),('IT','Information Technology',1,NOW(6),NOW(6)),
 ('ECE','Electronics and Communication Engineering',1,NOW(6),NOW(6)),('EEE','Electrical and Electronics Engineering',1,NOW(6),NOW(6)),
 ('MECH','Mechanical Engineering',1,NOW(6),NOW(6)),('CIVIL','Civil Engineering',1,NOW(6),NOW(6)),
 ('AIDS','Artificial Intelligence and Data Science',1,NOW(6),NOW(6)),('MBA','Master of Business Administration',1,NOW(6),NOW(6)),
 ('MCA','Master of Computer Applications',1,NOW(6),NOW(6));

INSERT IGNORE INTO academic_years(label, start_year, end_year, is_current, created_at, updated_at) VALUES
 ('2025-2026',2025,2026,1,NOW(6),NOW(6)),('2024-2025',2024,2025,0,NOW(6),NOW(6));

INSERT IGNORE INTO skills(name, category, created_at, updated_at) VALUES
 ('Java','TECHNICAL',NOW(6),NOW(6)),('Python','TECHNICAL',NOW(6),NOW(6)),('SQL','TECHNICAL',NOW(6),NOW(6)),('React','TECHNICAL',NOW(6),NOW(6)),
 ('JavaScript','TECHNICAL',NOW(6),NOW(6)),('Spring Boot','TECHNICAL',NOW(6),NOW(6)),('HTML','TECHNICAL',NOW(6),NOW(6)),('CSS','TECHNICAL',NOW(6),NOW(6)),
 ('Git','TECHNICAL',NOW(6),NOW(6)),('Docker','TECHNICAL',NOW(6),NOW(6)),('AWS','TECHNICAL',NOW(6),NOW(6)),('Data Structures','TECHNICAL',NOW(6),NOW(6)),
 ('Machine Learning','TECHNICAL',NOW(6),NOW(6)),('REST APIs','TECHNICAL',NOW(6),NOW(6)),('MySQL','TECHNICAL',NOW(6),NOW(6)),
 ('Communication','SOFT',NOW(6),NOW(6)),('Problem Solving','SOFT',NOW(6),NOW(6)),('Teamwork','SOFT',NOW(6),NOW(6));

-- ---------------------------------------------------------------- users
INSERT IGNORE INTO users(email, password_hash, full_name, phone, status, created_at, updated_at) VALUES
 ('admin@jobquench.com','$2y$10$ZiNKgk6H8WvyFlal/QPkJ.DyN2Z8rEwc5N6PQWIdEQZnuODfPPrQ6','System Administrator','9000000001','ACTIVE',NOW(6),NOW(6)),
 ('officer@jobquench.com','$2y$10$H0y19n6A4GsB76yMhAflkeH1GFPpCFabsKAnAnkIxjlEgkZwSob0W','Priya Raman','9000000002','ACTIVE',NOW(6),NOW(6)),
 ('recruiter@technova.example.com','$2y$10$H0y19n6A4GsB76yMhAflkeH1GFPpCFabsKAnAnkIxjlEgkZwSob0W','Meera Nair','9000000003','ACTIVE',NOW(6),NOW(6)),
 ('recruiter@cloudwave.example.com','$2y$10$H0y19n6A4GsB76yMhAflkeH1GFPpCFabsKAnAnkIxjlEgkZwSob0W','Arjun Rao','9000000004','ACTIVE',NOW(6),NOW(6)),
 ('student1@jobquench.com','$2y$10$H0y19n6A4GsB76yMhAflkeH1GFPpCFabsKAnAnkIxjlEgkZwSob0W','Anita Sharma','9000000011','ACTIVE',NOW(6),NOW(6)),
 ('student2@jobquench.com','$2y$10$H0y19n6A4GsB76yMhAflkeH1GFPpCFabsKAnAnkIxjlEgkZwSob0W','Rahul Verma','9000000012','ACTIVE',NOW(6),NOW(6)),
 ('student3@jobquench.com','$2y$10$H0y19n6A4GsB76yMhAflkeH1GFPpCFabsKAnAnkIxjlEgkZwSob0W','Sneha Iyer','9000000013','ACTIVE',NOW(6),NOW(6)),
 ('student4@jobquench.com','$2y$10$H0y19n6A4GsB76yMhAflkeH1GFPpCFabsKAnAnkIxjlEgkZwSob0W','Karthik Menon','9000000014','ACTIVE',NOW(6),NOW(6)),
 ('alumni@jobquench.com','$2y$10$H0y19n6A4GsB76yMhAflkeH1GFPpCFabsKAnAnkIxjlEgkZwSob0W','Divya Krishnan','9000000021','ACTIVE',NOW(6),NOW(6));

INSERT IGNORE INTO user_roles(user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON
   (u.email='admin@jobquench.com' AND r.name='ADMIN')
OR (u.email='officer@jobquench.com' AND r.name='PLACEMENT_OFFICER')
OR (u.email LIKE 'recruiter@%.example.com' AND r.name='RECRUITER')
OR (u.email LIKE 'student%@jobquench.com' AND r.name='STUDENT')
OR (u.email='alumni@jobquench.com' AND r.name='ALUMNI');

-- ---------------------------------------------------------------- companies and recruiters
INSERT INTO companies(name, description, industry, website, location, company_email, contact_person, status, verified_at, created_at, updated_at)
SELECT * FROM (
  SELECT 'TechNova Solutions' n,'Product engineering company building SaaS platforms.' d,'Software' i,'https://technova.example.com' w,'Chennai' l,'hr@technova.example.com' e,'Meera Nair' c,'APPROVED' s,NOW(6) v,NOW(6) a,NOW(6) b
  UNION ALL SELECT 'CloudWave Systems','Cloud infrastructure and DevOps services.','Cloud','https://cloudwave.example.com','Bengaluru','careers@cloudwave.example.com','Arjun Rao','APPROVED',NOW(6),NOW(6),NOW(6)
  UNION ALL SELECT 'DataBridge Analytics','Data engineering and AI consulting.','Analytics','https://databridge.example.com','Hyderabad','jobs@databridge.example.com','Kavya Reddy','PENDING',NULL,NOW(6),NOW(6)
) x WHERE NOT EXISTS (SELECT 1 FROM companies c WHERE c.name = x.n);

INSERT IGNORE INTO recruiter_profiles(user_id, company_id, designation, created_at, updated_at)
SELECT u.id, c.id, 'Talent Acquisition Lead', NOW(6), NOW(6) FROM users u JOIN companies c ON c.name='TechNova Solutions' WHERE u.email='recruiter@technova.example.com';
INSERT IGNORE INTO recruiter_profiles(user_id, company_id, designation, created_at, updated_at)
SELECT u.id, c.id, 'HR Manager', NOW(6), NOW(6) FROM users u JOIN companies c ON c.name='CloudWave Systems' WHERE u.email='recruiter@cloudwave.example.com';

-- ---------------------------------------------------------------- students
INSERT IGNORE INTO student_profiles(user_id, registration_number, department_id, degree, academic_year_id, graduation_year, cgpa, backlog_count,
                                    preferred_location, profile_completion, placement_eligible, created_at, updated_at)
SELECT u.id, s.reg, d.id, 'B.E', ay.id, s.gy, s.cgpa, s.bl, s.loc, s.pc, 1, NOW(6), NOW(6)
FROM (
  SELECT 'student1@jobquench.com' em,'REG2022CSE001' reg,'CSE' dep,2026 gy,8.70 cgpa,0 bl,'Chennai' loc,70 pc
  UNION ALL SELECT 'student2@jobquench.com','REG2022IT002','IT',2026,7.40,1,'Bengaluru',55
  UNION ALL SELECT 'student3@jobquench.com','REG2022CSE003','CSE',2026,9.10,0,'Hyderabad',80
  UNION ALL SELECT 'student4@jobquench.com','REG2022ECE004','ECE',2026,6.80,2,'Chennai',45
) s JOIN users u ON u.email=s.em JOIN departments d ON d.code=s.dep JOIN academic_years ay ON ay.label='2025-2026';

INSERT IGNORE INTO student_skills(student_id, skill_id, proficiency, created_at, updated_at)
SELECT sp.id, sk.id, m.prof, NOW(6), NOW(6)
FROM (
  SELECT 'student1@jobquench.com' em,'Java' sk,4 prof UNION ALL SELECT 'student1@jobquench.com','Spring Boot',3 UNION ALL SELECT 'student1@jobquench.com','SQL',4
  UNION ALL SELECT 'student1@jobquench.com','Git',3 UNION ALL SELECT 'student1@jobquench.com','React',3
  UNION ALL SELECT 'student2@jobquench.com','Python',3 UNION ALL SELECT 'student2@jobquench.com','SQL',3 UNION ALL SELECT 'student2@jobquench.com','JavaScript',2
  UNION ALL SELECT 'student3@jobquench.com','Java',5 UNION ALL SELECT 'student3@jobquench.com','Spring Boot',4 UNION ALL SELECT 'student3@jobquench.com','Docker',3
  UNION ALL SELECT 'student3@jobquench.com','AWS',3 UNION ALL SELECT 'student3@jobquench.com','SQL',4 UNION ALL SELECT 'student3@jobquench.com','Data Structures',5
  UNION ALL SELECT 'student4@jobquench.com','C',2
) m JOIN users u ON u.email=m.em JOIN student_profiles sp ON sp.user_id=u.id JOIN skills sk ON sk.name=m.sk;

INSERT INTO student_projects(student_id, title, description, tech_stack, created_at, updated_at)
SELECT sp.id, 'Library Management System', 'Web application to manage books, members and fines.', 'Java, Spring Boot, MySQL', NOW(6), NOW(6)
FROM student_profiles sp JOIN users u ON u.id=sp.user_id WHERE u.email='student1@jobquench.com'
  AND NOT EXISTS (SELECT 1 FROM student_projects p WHERE p.student_id=sp.id AND p.title='Library Management System');

-- ---------------------------------------------------------------- alumni
INSERT IGNORE INTO alumni_profiles(user_id, graduation_year, department_id, current_company, current_job_role, industry, experience_years,
                                   career_journey, interview_tips, open_to_mentorship, created_at, updated_at)
SELECT u.id, 2019, d.id, 'TechNova Solutions', 'Senior Software Engineer', 'Software', 6,
       'Joined as a trainee through campus placement and moved into backend engineering.',
       'Practise data structures daily and be ready to explain your projects in depth.', 1, NOW(6), NOW(6)
FROM users u JOIN departments d ON d.code='CSE' WHERE u.email='alumni@jobquench.com';

-- ---------------------------------------------------------------- jobs
INSERT INTO jobs(company_id, posted_by, title, description, responsibilities, required_qualification, min_cgpa, max_backlogs, graduation_year, location,
                 employment_type, salary_package, application_deadline, vacancies, interview_process, status, reviewed_by, reviewed_at, deadline_notified, created_at, updated_at)
SELECT c.id, u.id, 'Software Engineer Trainee', 'Build and maintain backend services for our SaaS platform.', 'Develop REST APIs, write tests, participate in code reviews.',
       'B.E/B.Tech in CSE/IT', 7.00, 1, 2026, 'Chennai', 'FULL_TIME', 6.50, DATE_ADD(NOW(6), INTERVAL 30 DAY), 5,
       'Online aptitude test, technical interview, HR interview', 'OPEN', o.id, NOW(6), 0, NOW(6), NOW(6)
FROM companies c JOIN users u ON u.email='recruiter@technova.example.com' JOIN users o ON o.email='officer@jobquench.com'
WHERE c.name='TechNova Solutions' AND NOT EXISTS (SELECT 1 FROM jobs j WHERE j.company_id=c.id AND j.title='Software Engineer Trainee');

INSERT INTO jobs(company_id, posted_by, title, description, responsibilities, required_qualification, min_cgpa, max_backlogs, graduation_year, location,
                 employment_type, salary_package, application_deadline, vacancies, interview_process, status, reviewed_by, reviewed_at, deadline_notified, created_at, updated_at)
SELECT c.id, u.id, 'Cloud Support Engineer', 'Support and automate cloud infrastructure for enterprise clients.', 'Monitor systems, automate deployments, resolve incidents.',
       'B.E/B.Tech in any branch', 6.50, 2, 2026, 'Bengaluru', 'FULL_TIME', 5.20, DATE_ADD(NOW(6), INTERVAL 20 DAY), 8,
       'Group discussion, technical interview', 'OPEN', o.id, NOW(6), 0, NOW(6), NOW(6)
FROM companies c JOIN users u ON u.email='recruiter@cloudwave.example.com' JOIN users o ON o.email='officer@jobquench.com'
WHERE c.name='CloudWave Systems' AND NOT EXISTS (SELECT 1 FROM jobs j WHERE j.company_id=c.id AND j.title='Cloud Support Engineer');

INSERT INTO jobs(company_id, posted_by, title, description, responsibilities, required_qualification, min_cgpa, max_backlogs, graduation_year, location,
                 employment_type, salary_package, application_deadline, vacancies, interview_process, status, deadline_notified, created_at, updated_at)
SELECT c.id, u.id, 'Full Stack Intern', 'Six-month internship working on React and Spring Boot features.', 'Implement UI components and API endpoints.',
       'Pursuing B.E/B.Tech', 7.50, 0, 2026, 'Chennai', 'INTERNSHIP', 3.00, DATE_ADD(NOW(6), INTERVAL 45 DAY), 3,
       'Technical interview', 'PENDING_APPROVAL', 0, NOW(6), NOW(6)
FROM companies c JOIN users u ON u.email='recruiter@technova.example.com'
WHERE c.name='TechNova Solutions' AND NOT EXISTS (SELECT 1 FROM jobs j WHERE j.company_id=c.id AND j.title='Full Stack Intern');

INSERT IGNORE INTO job_required_skills(job_id, skill_id)
SELECT j.id, s.id FROM jobs j JOIN skills s ON
   (j.title='Software Engineer Trainee' AND s.name IN ('Java','Spring Boot','SQL','Git'))
OR (j.title='Cloud Support Engineer' AND s.name IN ('AWS','Docker','Python'))
OR (j.title='Full Stack Intern' AND s.name IN ('React','Java','JavaScript'));

INSERT IGNORE INTO job_eligible_departments(job_id, department_id)
SELECT j.id, d.id FROM jobs j JOIN departments d ON
   (j.title IN ('Software Engineer Trainee','Full Stack Intern') AND d.code IN ('CSE','IT'))
OR (j.title='Cloud Support Engineer' AND d.code IN ('CSE','IT','ECE'));

-- ---------------------------------------------------------------- applications and a placement
INSERT IGNORE INTO job_applications(job_id, student_id, status, cover_note, match_percentage, applied_at, created_at, updated_at)
SELECT j.id, sp.id, a.st, a.note, a.mp, DATE_SUB(NOW(6), INTERVAL a.ago DAY), NOW(6), NOW(6)
FROM (
  SELECT 'student1@jobquench.com' em,'Software Engineer Trainee' jt,'SHORTLISTED' st,'Keen to work on backend systems.' note,92 mp,3 ago
  UNION ALL SELECT 'student3@jobquench.com','Software Engineer Trainee','ACCEPTED','Excited about this opportunity.',98,10
  UNION ALL SELECT 'student2@jobquench.com','Cloud Support Engineer','APPLIED','Interested in cloud operations.',48,1
) a JOIN users u ON u.email=a.em JOIN student_profiles sp ON sp.user_id=u.id JOIN jobs j ON j.title=a.jt;

INSERT IGNORE INTO placement_records(student_id, company_id, job_id, application_id, job_role, salary_package, offer_date, joining_date, status, created_at, updated_at)
SELECT sp.id, c.id, j.id, ja.id, 'Software Engineer Trainee', 6.50, DATE_SUB(CURDATE(), INTERVAL 5 DAY), DATE_ADD(CURDATE(), INTERVAL 90 DAY), 'ACCEPTED', NOW(6), NOW(6)
FROM users u JOIN student_profiles sp ON sp.user_id=u.id JOIN jobs j ON j.title='Software Engineer Trainee' JOIN companies c ON c.id=j.company_id
JOIN job_applications ja ON ja.job_id=j.id AND ja.student_id=sp.id WHERE u.email='student3@jobquench.com';

-- ---------------------------------------------------------------- drives
INSERT INTO placement_drives(name, company_id, job_role, drive_type, drive_date, start_time, end_time, venue, min_cgpa, max_backlogs, graduation_year,
                             eligibility_notes, registration_deadline, description, created_by, created_at, updated_at)
SELECT 'TechNova Campus Drive 2026', c.id, 'Software Engineer Trainee', 'PLACEMENT_DRIVE', DATE_ADD(CURDATE(), INTERVAL 21 DAY), '09:30:00', '16:00:00',
       'Main Auditorium', 7.00, 1, 2026, 'CSE and IT students only', DATE_ADD(NOW(6), INTERVAL 14 DAY),
       'Aptitude test followed by technical and HR rounds.', o.id, NOW(6), NOW(6)
FROM companies c JOIN users o ON o.email='officer@jobquench.com'
WHERE c.name='TechNova Solutions' AND NOT EXISTS (SELECT 1 FROM placement_drives d WHERE d.name='TechNova Campus Drive 2026');

INSERT INTO placement_drives(name, company_id, drive_type, drive_date, start_time, end_time, venue, graduation_year, registration_deadline, description, created_by, created_at, updated_at)
SELECT 'Resume Building Workshop', NULL, 'TRAINING_SESSION', DATE_ADD(CURDATE(), INTERVAL 7 DAY), '14:00:00', '16:00:00', 'Seminar Hall 2', 2026,
       DATE_ADD(NOW(6), INTERVAL 5 DAY), 'Hands-on session on writing effective resumes.', o.id, NOW(6), NOW(6)
FROM users o WHERE o.email='officer@jobquench.com' AND NOT EXISTS (SELECT 1 FROM placement_drives d WHERE d.name='Resume Building Workshop');

-- ---------------------------------------------------------------- courses
INSERT INTO courses(title, description, category, skill_id, course_url, duration_hours, difficulty, instructor, career_relevance, total_lessons, active, created_at, updated_at)
SELECT x.t, x.d, x.c, s.id, x.u, x.h, x.l, x.i, x.r, x.n, 1, NOW(6), NOW(6)
FROM (
  SELECT 'Java Programming Fundamentals' t,'Core Java syntax, OOP and collections.' d,'JAVA_PROGRAMMING' c,'Java' sk,'https://www.example.com/courses/java-fundamentals' u,30 h,'BEGINNER' l,'Placement Cell Faculty' i,'Foundation for backend roles' r,12 n
  UNION ALL SELECT 'Spring Boot REST APIs','Build secured REST services with Spring Boot.','WEB_DEVELOPMENT','Spring Boot','https://www.example.com/courses/spring-boot',25,'INTERMEDIATE','Placement Cell Faculty','Backend developer roles',10
  UNION ALL SELECT 'SQL for Beginners','Querying and designing relational databases.','DATABASE_MANAGEMENT','SQL','https://www.example.com/courses/sql',15,'BEGINNER','Placement Cell Faculty','Required by most software roles',8
  UNION ALL SELECT 'AWS Cloud Essentials','Core AWS services and deployment basics.','CLOUD_COMPUTING','AWS','https://www.example.com/courses/aws',20,'BEGINNER','Industry Partner','Cloud and DevOps roles',9
  UNION ALL SELECT 'Docker for Developers','Containers, images and compose.','CLOUD_COMPUTING','Docker','https://www.example.com/courses/docker',10,'INTERMEDIATE','Industry Partner','DevOps and backend roles',6
  UNION ALL SELECT 'Aptitude and Reasoning','Quantitative aptitude and logical reasoning practice.','APTITUDE',NULL,'https://www.example.com/courses/aptitude',20,'BEGINNER','Training Cell','Clears the first screening round',10
) x LEFT JOIN skills s ON s.name=x.sk WHERE NOT EXISTS (SELECT 1 FROM courses c WHERE c.title=x.t);

-- ---------------------------------------------------------------- reviews
INSERT INTO company_reviews(company_id, author_id, job_role, rating, review_text, hidden, flagged, created_at, updated_at)
SELECT c.id, u.id, 'Software Engineer Trainee', 4, 'Supportive team and a well-organised interview process.', 0, 0, NOW(6), NOW(6)
FROM companies c JOIN users u ON u.email='alumni@jobquench.com'
WHERE c.name='TechNova Solutions' AND NOT EXISTS (SELECT 1 FROM company_reviews r WHERE r.company_id=c.id AND r.author_id=u.id);

INSERT INTO interview_experiences(review_id, difficulty, technical_questions, hr_experience, experience_text, created_at, updated_at)
SELECT r.id, 'MEDIUM', 'OOP concepts, SQL joins, a coding problem on arrays.', 'Questions about projects and relocation.', 'Three rounds over one day.', NOW(6), NOW(6)
FROM company_reviews r JOIN users u ON u.id=r.author_id AND u.email='alumni@jobquench.com'
WHERE NOT EXISTS (SELECT 1 FROM interview_experiences e WHERE e.review_id=r.id);

-- ---------------------------------------------------------------- survey
INSERT INTO surveys(title, description, target_role, deadline, status, created_by, created_at, updated_at)
SELECT 'Placement Experience Survey', 'Tell us how the placement process can improve.', 'STUDENT', DATE_ADD(NOW(6), INTERVAL 30 DAY), 'PUBLISHED', o.id, NOW(6), NOW(6)
FROM users o WHERE o.email='officer@jobquench.com' AND NOT EXISTS (SELECT 1 FROM surveys s WHERE s.title='Placement Experience Survey');

INSERT INTO survey_questions(survey_id, question_text, type, required, order_index, created_at, updated_at)
SELECT s.id, q.t, q.ty, 1, q.o, NOW(6), NOW(6)
FROM surveys s JOIN (
  SELECT 'How would you rate the placement preparation support?' t,'RATING' ty,0 o
  UNION ALL SELECT 'Which area needs the most support?','MULTIPLE_CHOICE',1
  UNION ALL SELECT 'Any suggestions for the placement cell?','TEXT',2
) q WHERE s.title='Placement Experience Survey'
  AND NOT EXISTS (SELECT 1 FROM survey_questions x WHERE x.survey_id=s.id);

INSERT INTO survey_options(question_id, option_text, order_index, created_at, updated_at)
SELECT q.id, o.t, o.i, NOW(6), NOW(6)
FROM survey_questions q JOIN surveys s ON s.id=q.survey_id AND s.title='Placement Experience Survey' JOIN (
  SELECT 'Aptitude training' t,0 i UNION ALL SELECT 'Technical training',1 UNION ALL SELECT 'Mock interviews',2 UNION ALL SELECT 'Resume guidance',3
) o WHERE q.order_index=1 AND NOT EXISTS (SELECT 1 FROM survey_options x WHERE x.question_id=q.id);
