# JobQuench REST API

Generated from the controllers in `backend/src/main/java/com/jobquench/controller`. Base URL: `http://localhost:8080`. Interactive docs: `/swagger-ui.html` (springdoc) when the backend is running.

**Authentication.** Call `POST /api/auth/login` and send the returned token as `Authorization: Bearer <token>` on every other request (except the public auth endpoints). Tokens are invalidated on logout (in-memory blacklist, cleared on restart).

**Errors.** JSON `{timestamp, status, error, message, path, fieldErrors?}`. 400 validation / invalid state transition, 401 unauthenticated, 403 forbidden or ineligible, 404 not found, 409 conflict (duplicate application, interview overlap).

**Paging.** List endpoints accept `page` (0-based), `size`, `sort=field,asc|desc` and return `{content, page, size, totalElements, totalPages}`. Sort fields are whitelisted per endpoint.

**WebSocket.** STOMP over `/ws`; send `Authorization: Bearer <token>` in the CONNECT headers. Subscribe to `/user/queue/notifications`, `/user/queue/messages`, `/user/queue/read-receipts`; send chat messages to `/app/chat.send`.


## Account

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| DELETE | `/api/account/avatar` | Any authenticated user |  |  |
| POST | `/api/account/avatar` | Any authenticated user | multipart `file` | file |
| PUT | `/api/account/preferences` | Any authenticated user | `PreferencesRequest` |  |
| GET | `/api/users/{id}/avatar` | Any authenticated user |  |  |

## Admin

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/admin/academic-years` | ADMIN |  |  |
| POST | `/api/admin/academic-years` | ADMIN | `AcademicYearRequest` |  |
| DELETE | `/api/admin/academic-years/{id}` | ADMIN |  |  |
| PUT | `/api/admin/academic-years/{id}` | ADMIN | `AcademicYearRequest` |  |
| GET | `/api/admin/audit-logs` | ADMIN |  | action, user, entityType, page, size |
| GET | `/api/admin/backups` | ADMIN |  |  |
| POST | `/api/admin/backups` | ADMIN |  |  |
| POST | `/api/admin/backups/restore` | ADMIN | `RestoreRequest` |  |
| DELETE | `/api/admin/backups/{name}` | ADMIN |  |  |
| GET | `/api/admin/backups/{name}/download` | ADMIN |  |  |
| GET | `/api/admin/departments` | ADMIN |  |  |
| POST | `/api/admin/departments` | ADMIN | `DepartmentRequest` |  |
| DELETE | `/api/admin/departments/{id}` | ADMIN |  |  |
| PUT | `/api/admin/departments/{id}` | ADMIN | `DepartmentRequest` |  |
| GET | `/api/admin/email/status` | ADMIN |  |  |
| POST | `/api/admin/email/test` | ADMIN | `TestEmailRequest` |  |
| GET | `/api/admin/settings` | ADMIN |  |  |
| PUT | `/api/admin/settings` | ADMIN | `SettingsRequest` |  |
| GET | `/api/admin/stats` | ADMIN |  |  |
| GET | `/api/admin/users` | ADMIN |  | q, role, status, page, size, sort |
| POST | `/api/admin/users` | ADMIN | `CreateUserRequest` |  |
| DELETE | `/api/admin/users/{id}` | ADMIN |  |  |
| GET | `/api/admin/users/{id}` | ADMIN |  |  |
| PUT | `/api/admin/users/{id}` | ADMIN | `UpdateUserRequest` |  |
| POST | `/api/admin/users/{id}/reset-password` | ADMIN | `ResetPasswordByAdminRequest` |  |
| PUT | `/api/admin/users/{id}/roles` | ADMIN | `RolesRequest` |  |
| PUT | `/api/admin/users/{id}/status` | ADMIN | `StatusRequest` |  |

## Ai

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| POST | `/api/ai/chat` | Any authenticated user | `ChatRequest` |  |
| GET | `/api/ai/status` | Any authenticated user |  |  |

## Alumni

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/alumni` | Any authenticated user |  | q, company, industry, jobRole, departmentId, graduationYear, page, size, sort |
| GET | `/api/alumni/filters` | Any authenticated user |  |  |
| GET | `/api/alumni/me` | ALUMNI |  |  |
| PUT | `/api/alumni/me` | ALUMNI | `AlumniRequest` |  |
| GET | `/api/alumni/opportunities` | Any authenticated user |  |  |
| POST | `/api/alumni/opportunities` | ALUMNI | `OpportunityRequest` |  |
| DELETE | `/api/alumni/opportunities/{id}` | ALUMNI, PLACEMENT_OFFICER, ADMIN |  |  |
| GET | `/api/alumni/{id}` | Any authenticated user |  |  |
| PUT | `/api/alumni/{id}` | PLACEMENT_OFFICER, ADMIN | `AlumniRequest` |  |
| POST | `/api/mentorship` | STUDENT | `MentorshipCreateRequest` |  |
| GET | `/api/mentorship/my` | STUDENT, ALUMNI |  |  |
| DELETE | `/api/mentorship/{id}` | STUDENT |  |  |
| PUT | `/api/mentorship/{id}/respond` | ALUMNI | `MentorshipRespondRequest` |  |

## Application

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/applications` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  | q, status, jobId, companyId, departmentId, page, size, sort |
| POST | `/api/applications` | STUDENT | `ApplyRequest` |  |
| GET | `/api/applications/job/{jobId}` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  | q, status, departmentId, minCgpa, maxBacklogs, skill, page, size, sort |
| POST | `/api/applications/job/{jobId}/notify` | RECRUITER, PLACEMENT_OFFICER, ADMIN | `NotifyApplicantsRequest` |  |
| GET | `/api/applications/my` | STUDENT |  | page, size, sort |
| GET | `/api/applications/{id}` | Any authenticated user |  |  |
| GET | `/api/applications/{id}/history` | Any authenticated user |  |  |
| PUT | `/api/applications/{id}/status` | Any authenticated user | `StatusUpdateRequest` |  |
| POST | `/api/applications/{id}/withdraw` | STUDENT |  |  |

## Auth

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/auth/activate` | Public |  | token |
| POST | `/api/auth/change-password` | Any authenticated user | `ChangePasswordRequest` |  |
| POST | `/api/auth/forgot-password` | Public | `ForgotPasswordRequest` |  |
| POST | `/api/auth/login` | Public | `LoginRequest` |  |
| POST | `/api/auth/logout` | Any authenticated user |  |  |
| GET | `/api/auth/me` | Any authenticated user |  |  |
| PUT | `/api/auth/me` | Any authenticated user | `UpdateAccountRequest` |  |
| POST | `/api/auth/register` | Public | `RegisterRequest` |  |
| POST | `/api/auth/reset-password` | Public | `ResetPasswordRequest` |  |

## Chat

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/chat/conversations` | STUDENT, ALUMNI |  |  |
| GET | `/api/chat/conversations/{id}/messages` | STUDENT, ALUMNI |  | page, size |
| PUT | `/api/chat/conversations/{id}/read` | STUDENT, ALUMNI |  |  |
| POST | `/api/chat/messages` | STUDENT, ALUMNI | `SendMessageRequest` |  |
| GET | `/api/chat/unread-count` | STUDENT, ALUMNI |  |  |

## Company

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/companies` | Any authenticated user |  | q, status, page, size, sort |
| POST | `/api/companies` | RECRUITER, PLACEMENT_OFFICER, ADMIN | `CompanyRequest` |  |
| GET | `/api/companies/my` | RECRUITER |  |  |
| DELETE | `/api/companies/{id}` | ADMIN |  |  |
| GET | `/api/companies/{id}` | Any authenticated user |  |  |
| PUT | `/api/companies/{id}` | RECRUITER, PLACEMENT_OFFICER, ADMIN | `CompanyRequest` |  |
| GET | `/api/companies/{id}/logo` | Any authenticated user |  |  |
| POST | `/api/companies/{id}/logo` | RECRUITER, PLACEMENT_OFFICER, ADMIN | multipart `file` | file |
| GET | `/api/companies/{id}/recruiters` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  |  |
| GET | `/api/companies/{id}/stats` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  |  |
| POST | `/api/companies/{id}/verify` | PLACEMENT_OFFICER, ADMIN | `VerifyCompanyRequest` |  |
| GET | `/api/recruiters` | PLACEMENT_OFFICER, ADMIN |  | q, companyId, unassigned, page, size |
| PUT | `/api/recruiters/{id}/company` | PLACEMENT_OFFICER, ADMIN | `AssignRecruiterRequest` |  |
| PATCH | `/api/recruiters/{id}/status` | PLACEMENT_OFFICER, ADMIN | `RecruiterStatusRequest` |  |

## Course

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/courses` | Any authenticated user |  | q, category, difficulty, skill, savedOnly, inProgress, completed, page, size, sort |
| POST | `/api/courses` | PLACEMENT_OFFICER, ADMIN | `CourseRequest` |  |
| GET | `/api/courses/progress` | STUDENT |  |  |
| GET | `/api/courses/recommended` | STUDENT |  | jobId |
| DELETE | `/api/courses/{id}` | PLACEMENT_OFFICER, ADMIN |  |  |
| GET | `/api/courses/{id}` | Any authenticated user |  |  |
| PUT | `/api/courses/{id}` | PLACEMENT_OFFICER, ADMIN | `CourseRequest` |  |
| POST | `/api/courses/{id}/lessons/complete` | STUDENT |  |  |
| DELETE | `/api/courses/{id}/save` | STUDENT |  |  |
| POST | `/api/courses/{id}/save` | STUDENT |  |  |
| POST | `/api/courses/{id}/start` | STUDENT |  |  |

## Dashboard

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/dashboard` | Any authenticated user |  |  |

## Document

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/documents` | PLACEMENT_OFFICER, ADMIN |  | status, type, q, page, size |
| POST | `/api/documents` | Any authenticated user | multipart `file` | file, type, title |
| GET | `/api/documents/my` | Any authenticated user |  |  |
| DELETE | `/api/documents/{id}` | Any authenticated user |  |  |
| GET | `/api/documents/{id}/download` | Any authenticated user |  |  |
| GET | `/api/documents/{id}/verifications` | Any authenticated user |  |  |
| POST | `/api/documents/{id}/verify` | PLACEMENT_OFFICER, ADMIN | `VerifyRequest` |  |

## Drive

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/drives` | Any authenticated user |  | type, q, upcomingOnly, page, size, sort |
| POST | `/api/drives` | PLACEMENT_OFFICER, ADMIN | `DriveRequest` |  |
| GET | `/api/drives/my` | STUDENT |  |  |
| DELETE | `/api/drives/{id}` | PLACEMENT_OFFICER, ADMIN |  |  |
| GET | `/api/drives/{id}` | Any authenticated user |  |  |
| PUT | `/api/drives/{id}` | PLACEMENT_OFFICER, ADMIN | `DriveRequest` |  |
| DELETE | `/api/drives/{id}/register` | STUDENT |  |  |
| POST | `/api/drives/{id}/register` | STUDENT |  |  |
| GET | `/api/drives/{id}/registrations` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  |  |
| PUT | `/api/drives/{id}/registrations/{studentId}/attendance` | PLACEMENT_OFFICER, ADMIN | `AttendanceRequest` |  |

## Interview

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/interviews` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  | status, q, page, size, sort |
| POST | `/api/interviews` | RECRUITER, PLACEMENT_OFFICER, ADMIN | `InterviewRequest` |  |
| GET | `/api/interviews/calendar` | Any authenticated user |  |  |
| GET | `/api/interviews/my` | STUDENT |  |  |
| GET | `/api/interviews/{id}` | Any authenticated user |  |  |
| PUT | `/api/interviews/{id}` | RECRUITER, PLACEMENT_OFFICER, ADMIN | `InterviewUpdateRequest` |  |
| POST | `/api/interviews/{id}/cancel` | RECRUITER, PLACEMENT_OFFICER, ADMIN | `CancelRequest` |  |
| POST | `/api/interviews/{id}/result` | RECRUITER, PLACEMENT_OFFICER, ADMIN | `ResultRequest` |  |

## Job

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/jobs` | Any authenticated user |  | q, status, companyId, location, employmentType, departmentId, eligibleOnly, page, size, sort |
| POST | `/api/jobs` | RECRUITER, PLACEMENT_OFFICER, ADMIN | `JobRequest` |  |
| GET | `/api/jobs/recommended` | STUDENT |  | limit |
| DELETE | `/api/jobs/{id}` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  |  |
| GET | `/api/jobs/{id}` | Any authenticated user |  |  |
| PUT | `/api/jobs/{id}` | RECRUITER, PLACEMENT_OFFICER, ADMIN | `JobRequest` |  |
| POST | `/api/jobs/{id}/approve` | PLACEMENT_OFFICER, ADMIN | `ReviewRequest` |  |
| POST | `/api/jobs/{id}/close` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  |  |
| GET | `/api/jobs/{id}/eligibility` | STUDENT |  |  |
| POST | `/api/jobs/{id}/open` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  |  |
| POST | `/api/jobs/{id}/reject` | PLACEMENT_OFFICER, ADMIN | `ReviewRequest` |  |
| POST | `/api/jobs/{id}/submit` | RECRUITER, PLACEMENT_OFFICER, ADMIN |  |  |

## Lookup

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/lookups/academic-years` | Any authenticated user |  |  |
| GET | `/api/lookups/companies` | Any authenticated user |  |  |
| GET | `/api/lookups/departments` | Any authenticated user |  |  |
| GET | `/api/lookups/skills` | Any authenticated user |  |  |

## Notification

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/notifications` | Any authenticated user |  | page, size, unreadOnly |
| POST | `/api/notifications/broadcast` | PLACEMENT_OFFICER, ADMIN | `NotificationDto` |  |
| GET | `/api/notifications/count` | Any authenticated user |  |  |
| PUT | `/api/notifications/read-all` | Any authenticated user |  |  |
| DELETE | `/api/notifications/{id}` | Any authenticated user |  |  |
| PUT | `/api/notifications/{id}/read` | Any authenticated user |  |  |

## Placement

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/placements` | PLACEMENT_OFFICER, ADMIN |  | q, status, departmentId, companyId, academicYearId, graduationYear, page, size, sort |
| POST | `/api/placements` | PLACEMENT_OFFICER, ADMIN | `PlacementRequest` |  |
| GET | `/api/placements/my` | STUDENT |  |  |
| GET | `/api/placements/students` | PLACEMENT_OFFICER, ADMIN |  | state, q, departmentId, page, size, sort |
| DELETE | `/api/placements/{id}` | PLACEMENT_OFFICER, ADMIN |  |  |
| PUT | `/api/placements/{id}` | PLACEMENT_OFFICER, ADMIN | `PlacementRequest` |  |

## Report

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/reports` | PLACEMENT_OFFICER, ADMIN |  |  |
| GET | `/api/reports/{key}` | PLACEMENT_OFFICER, ADMIN |  | departmentId, academicYearId, graduationYear, companyId |
| GET | `/api/reports/{key}/export` | PLACEMENT_OFFICER, ADMIN |  | format, departmentId, academicYearId, graduationYear, companyId |

## ResumeAnalyzer

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| POST | `/api/resumes/{id}/analyze` | STUDENT, PLACEMENT_OFFICER, ADMIN | `AnalyzeRequest` |  |

## Review

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/reviews` | Any authenticated user |  | companyId, jobRole, interviewOnly, moderation, page, size |
| POST | `/api/reviews` | STUDENT, ALUMNI | `ReviewRequest` |  |
| GET | `/api/reviews/company/{companyId}/summary` | Any authenticated user |  |  |
| DELETE | `/api/reviews/{id}` | Any authenticated user |  |  |
| PUT | `/api/reviews/{id}` | STUDENT, ALUMNI | `ReviewRequest` |  |
| POST | `/api/reviews/{id}/moderate` | PLACEMENT_OFFICER, ADMIN | `ModerateRequest` |  |
| POST | `/api/reviews/{id}/report` | STUDENT, ALUMNI, RECRUITER |  |  |

## Student

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/students` | PLACEMENT_OFFICER, ADMIN |  | q, departmentId, graduationYear, academicYearId, placed, page, size, sort |
| GET | `/api/students/me` | STUDENT |  |  |
| PUT | `/api/students/me` | STUDENT | `StudentProfileRequest` |  |
| GET | `/api/students/{id}` | Any authenticated user |  |  |
| PUT | `/api/students/{id}` | Any authenticated user | `StudentProfileRequest` |  |
| PUT | `/api/students/{id}/eligibility` | PLACEMENT_OFFICER, ADMIN | `EligibilityUpdateRequest` |  |
| POST | `/api/students/{id}/resume` | Any authenticated user | multipart `file` | file |
| GET | `/api/students/{id}/resume/download` | Any authenticated user |  | resumeId |
| GET | `/api/students/{id}/resumes` | Any authenticated user |  |  |

## Survey

| Method | Path | Access | Body | Query params |
|---|---|---|---|---|
| GET | `/api/feedback` | PLACEMENT_OFFICER, ADMIN |  | category, page, size |
| POST | `/api/feedback` | Any authenticated user | `FeedbackRequest` |  |
| GET | `/api/feedback/my` | Any authenticated user |  |  |
| GET | `/api/surveys` | Any authenticated user |  | status, page, size |
| POST | `/api/surveys` | PLACEMENT_OFFICER, ADMIN | `SurveyRequest` |  |
| DELETE | `/api/surveys/{id}` | PLACEMENT_OFFICER, ADMIN |  |  |
| GET | `/api/surveys/{id}` | Any authenticated user |  |  |
| PUT | `/api/surveys/{id}` | PLACEMENT_OFFICER, ADMIN | `SurveyRequest` |  |
| POST | `/api/surveys/{id}/close` | PLACEMENT_OFFICER, ADMIN |  |  |
| POST | `/api/surveys/{id}/publish` | PLACEMENT_OFFICER, ADMIN |  |  |
| POST | `/api/surveys/{id}/respond` | Any authenticated user | `SubmitRequest` |  |
| GET | `/api/surveys/{id}/results` | PLACEMENT_OFFICER, ADMIN |  |  |
