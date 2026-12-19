import { lazy, Suspense } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import PublicLayout from './components/PublicLayout.jsx';
import { Loader } from './components/ui.jsx';
import { useAuth } from './context/AuthContext.jsx';

const Home = lazy(() => import('./pages/public/Home.jsx'));
const About = lazy(() => import('./pages/public/About.jsx'));
const Login = lazy(() => import('./pages/public/Login.jsx'));
const Register = lazy(() => import('./pages/public/Register.jsx'));
const ForgotPassword = lazy(() => import('./pages/public/ForgotPassword.jsx'));
const ResetPassword = lazy(() => import('./pages/public/ResetPassword.jsx'));
const ActivateAccount = lazy(() => import('./pages/public/ActivateAccount.jsx'));
const NotFound = lazy(() => import('./pages/public/NotFound.jsx'));
const SharedChat = lazy(() => import('./pages/shared/Chat.jsx'));
const SharedReviews = lazy(() => import('./pages/shared/Reviews.jsx'));
const SharedSurveys = lazy(() => import('./pages/shared/Surveys.jsx'));
const SharedNotifications = lazy(() => import('./pages/shared/Notifications.jsx'));
const OfficerCompanies = lazy(() => import('./pages/officer/Companies.jsx'));
const StudentDashboard = lazy(() => import('./pages/student/Dashboard.jsx'));
const StudentProfile = lazy(() => import('./pages/student/Profile.jsx'));
const StudentProfileEdit = lazy(() => import('./pages/student/ProfileEdit.jsx'));
const StudentResumes = lazy(() => import('./pages/student/Resumes.jsx'));
const StudentResumeAnalyzer = lazy(() => import('./pages/student/ResumeAnalyzer.jsx'));
const StudentJobs = lazy(() => import('./pages/student/Jobs.jsx'));
const StudentJobDetails = lazy(() => import('./pages/student/JobDetails.jsx'));
const StudentApplications = lazy(() => import('./pages/student/Applications.jsx'));
const StudentDrives = lazy(() => import('./pages/student/Drives.jsx'));
const StudentInterviews = lazy(() => import('./pages/student/Interviews.jsx'));
const StudentPlacement = lazy(() => import('./pages/student/Placement.jsx'));
const StudentCourses = lazy(() => import('./pages/student/Courses.jsx'));
const StudentAlumniDirectory = lazy(() => import('./pages/student/AlumniDirectory.jsx'));
const StudentAlumniDetails = lazy(() => import('./pages/student/AlumniDetails.jsx'));
const StudentMentorship = lazy(() => import('./pages/student/Mentorship.jsx'));
const StudentFeedback = lazy(() => import('./pages/student/Feedback.jsx'));
const RecruiterDashboard = lazy(() => import('./pages/recruiter/Dashboard.jsx'));
const RecruiterCompany = lazy(() => import('./pages/recruiter/Company.jsx'));
const RecruiterJobs = lazy(() => import('./pages/recruiter/Jobs.jsx'));
const RecruiterJobForm = lazy(() => import('./pages/recruiter/JobForm.jsx'));
const RecruiterApplicants = lazy(() => import('./pages/recruiter/Applicants.jsx'));
const RecruiterApplicationDetails = lazy(() => import('./pages/recruiter/ApplicationDetails.jsx'));
const RecruiterInterviews = lazy(() => import('./pages/recruiter/Interviews.jsx'));
const RecruiterAnalytics = lazy(() => import('./pages/recruiter/Analytics.jsx'));
const OfficerDashboard = lazy(() => import('./pages/officer/Dashboard.jsx'));
const OfficerStudents = lazy(() => import('./pages/officer/Students.jsx'));
const OfficerStudentDetails = lazy(() => import('./pages/officer/StudentDetails.jsx'));
const OfficerRecruiters = lazy(() => import('./pages/officer/Recruiters.jsx'));
const OfficerJobs = lazy(() => import('./pages/officer/Jobs.jsx'));
const OfficerDrives = lazy(() => import('./pages/officer/Drives.jsx'));
const OfficerInterviews = lazy(() => import('./pages/officer/Interviews.jsx'));
const OfficerApplications = lazy(() => import('./pages/officer/Applications.jsx'));
const OfficerPlacements = lazy(() => import('./pages/officer/Placements.jsx'));
const OfficerDocuments = lazy(() => import('./pages/officer/Documents.jsx'));
const OfficerAlumni = lazy(() => import('./pages/officer/Alumni.jsx'));
const OfficerCourses = lazy(() => import('./pages/officer/Courses.jsx'));
const OfficerSurveys = lazy(() => import('./pages/officer/Surveys.jsx'));
const OfficerReviewModeration = lazy(() => import('./pages/officer/ReviewModeration.jsx'));
const OfficerFeedback = lazy(() => import('./pages/officer/Feedback.jsx'));
const OfficerAnalytics = lazy(() => import('./pages/officer/Analytics.jsx'));
const StudentSkillGap = lazy(() => import('./pages/student/SkillGap.jsx'));
const OfficerReports = lazy(() => import('./pages/officer/Reports.jsx'));
const AdminDashboard = lazy(() => import('./pages/admin/Dashboard.jsx'));
const AdminUsers = lazy(() => import('./pages/admin/Users.jsx'));
const AdminRoles = lazy(() => import('./pages/admin/Roles.jsx'));
const AdminDepartments = lazy(() => import('./pages/admin/Departments.jsx'));
const AdminAcademicYears = lazy(() => import('./pages/admin/AcademicYears.jsx'));
const AdminSettings = lazy(() => import('./pages/admin/Settings.jsx'));
const AdminAuditLogs = lazy(() => import('./pages/admin/AuditLogs.jsx'));
const AdminBackups = lazy(() => import('./pages/admin/Backups.jsx'));
const AlumniDashboard = lazy(() => import('./pages/alumni/Dashboard.jsx'));
const AlumniProfile = lazy(() => import('./pages/alumni/Profile.jsx'));
const AlumniOpportunities = lazy(() => import('./pages/alumni/Opportunities.jsx'));
const AlumniMentorship = lazy(() => import('./pages/alumni/Mentorship.jsx'));

function HomeRedirect() {
  const { user, homePath } = useAuth();
  return user ? <Navigate to={homePath} replace /> : <Home />;
}

export default function App() {
  return (
    <Suspense fallback={<Loader />}>
      <Routes>
        <Route element={<PublicLayout />}>
          <Route path="/" element={<HomeRedirect />} />
          <Route path="/about" element={<About />} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/forgot-password" element={<ForgotPassword />} />
          <Route path="/reset-password" element={<ResetPassword />} />
          <Route path="/activate" element={<ActivateAccount />} />
        </Route>

        <Route element={<ProtectedRoute roles={['STUDENT']} />}>
        <Route path="/student" element={<Layout role="STUDENT" />}>
          <Route index element={<StudentDashboard />} />
          <Route path="profile" element={<StudentProfile />} />
          <Route path="profile/edit" element={<StudentProfileEdit />} />
          <Route path="resumes" element={<StudentResumes />} />
          <Route path="resume-analyzer" element={<StudentResumeAnalyzer />} />
          <Route path="skill-gap" element={<StudentSkillGap />} />
          <Route path="jobs" element={<StudentJobs />} />
          <Route path="jobs/:id" element={<StudentJobDetails />} />
          <Route path="applications" element={<StudentApplications />} />
          <Route path="drives" element={<StudentDrives />} />
          <Route path="interviews" element={<StudentInterviews />} />
          <Route path="placement" element={<StudentPlacement />} />
          <Route path="courses" element={<StudentCourses />} />
          <Route path="alumni" element={<StudentAlumniDirectory />} />
          <Route path="alumni/:id" element={<StudentAlumniDetails />} />
          <Route path="mentorship" element={<StudentMentorship />} />
          <Route path="feedback" element={<StudentFeedback />} />
          <Route path="chat" element={<SharedChat />} />
          <Route path="reviews" element={<SharedReviews />} />
          <Route path="surveys" element={<SharedSurveys />} />
          <Route path="notifications" element={<SharedNotifications />} />
        </Route>
        </Route>
        <Route element={<ProtectedRoute roles={['RECRUITER']} />}>
        <Route path="/recruiter" element={<Layout role="RECRUITER" />}>
          <Route index element={<RecruiterDashboard />} />
          <Route path="company" element={<RecruiterCompany />} />
          <Route path="jobs" element={<RecruiterJobs />} />
          <Route path="jobs/new" element={<RecruiterJobForm />} />
          <Route path="jobs/:id/edit" element={<RecruiterJobForm />} />
          <Route path="jobs/:id/applicants" element={<RecruiterApplicants />} />
          <Route path="applications" element={<RecruiterApplicants />} />
          <Route path="applications/:id" element={<RecruiterApplicationDetails />} />
          <Route path="interviews" element={<RecruiterInterviews />} />
          <Route path="analytics" element={<RecruiterAnalytics />} />
          <Route path="chat" element={<SharedChat />} />
          <Route path="notifications" element={<SharedNotifications />} />
        </Route>
        </Route>
        <Route element={<ProtectedRoute roles={['PLACEMENT_OFFICER']} />}>
        <Route path="/officer" element={<Layout role="PLACEMENT_OFFICER" />}>
          <Route index element={<OfficerDashboard />} />
          <Route path="students" element={<OfficerStudents />} />
          <Route path="students/:id" element={<OfficerStudentDetails />} />
          <Route path="companies" element={<OfficerCompanies />} />
          <Route path="recruiters" element={<OfficerRecruiters />} />
          <Route path="jobs" element={<OfficerJobs />} />
          <Route path="drives" element={<OfficerDrives />} />
          <Route path="interviews" element={<OfficerInterviews />} />
          <Route path="applications" element={<OfficerApplications />} />
          <Route path="placements" element={<OfficerPlacements />} />
          <Route path="documents" element={<OfficerDocuments />} />
          <Route path="alumni" element={<OfficerAlumni />} />
          <Route path="courses" element={<OfficerCourses />} />
          <Route path="surveys" element={<OfficerSurveys />} />
          <Route path="reviews" element={<OfficerReviewModeration />} />
          <Route path="feedback" element={<OfficerFeedback />} />
          <Route path="reports" element={<OfficerReports />} />
          <Route path="analytics" element={<OfficerAnalytics />} />
          <Route path="applications/:id" element={<RecruiterApplicationDetails />} />
          <Route path="chat" element={<SharedChat />} />
          <Route path="notifications" element={<SharedNotifications />} />
        </Route>
        </Route>
        <Route element={<ProtectedRoute roles={['ADMIN']} />}>
        <Route path="/admin" element={<Layout role="ADMIN" />}>
          <Route index element={<AdminDashboard />} />
          <Route path="users" element={<AdminUsers />} />
          <Route path="roles" element={<AdminRoles />} />
          <Route path="departments" element={<AdminDepartments />} />
          <Route path="academic-years" element={<AdminAcademicYears />} />
          <Route path="settings" element={<AdminSettings />} />
          <Route path="audit-logs" element={<AdminAuditLogs />} />
          <Route path="backups" element={<AdminBackups />} />
          <Route path="companies" element={<OfficerCompanies />} />
          <Route path="notifications" element={<SharedNotifications />} />
        </Route>
        </Route>
        <Route element={<ProtectedRoute roles={['ALUMNI']} />}>
        <Route path="/alumni" element={<Layout role="ALUMNI" />}>
          <Route index element={<AlumniDashboard />} />
          <Route path="profile" element={<AlumniProfile />} />
          <Route path="opportunities" element={<AlumniOpportunities />} />
          <Route path="mentorship" element={<AlumniMentorship />} />
          <Route path="chat" element={<SharedChat />} />
          <Route path="reviews" element={<SharedReviews />} />
          <Route path="surveys" element={<SharedSurveys />} />
          <Route path="notifications" element={<SharedNotifications />} />
        </Route>
        </Route>

        <Route path="*" element={<NotFound />} />
      </Routes>
    </Suspense>
  );
}
