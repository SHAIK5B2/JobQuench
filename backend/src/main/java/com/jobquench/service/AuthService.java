package com.jobquench.service;

import com.jobquench.dto.AuthDtos.*;
import com.jobquench.dto.MessageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.CompanyStatus;
import com.jobquench.entity.enums.NotificationType;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.exception.*;
import com.jobquench.repository.*;
import com.jobquench.security.JwtService;
import com.jobquench.security.SecurityUtils;
import com.jobquench.security.TokenBlacklistService;
import com.jobquench.security.UserPrincipal;
import com.jobquench.util.ProfileCompletion;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    private static final Set<RoleName> SELF_REGISTRATION_ROLES = Set.of(RoleName.STUDENT, RoleName.RECRUITER, RoleName.ALUMNI);

    private final UserRepository users;
    private final RoleRepository roles;
    private final DepartmentRepository departments;
    private final StudentProfileRepository students;
    private final RecruiterProfileRepository recruiters;
    private final AlumniProfileRepository alumni;
    private final CompanyRepository companies;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlacklistService blacklist;
    private final EmailService emailService;
    private final NotificationService notifications;
    private final AuditService audit;

    @Value("${app.auth.require-email-verification:false}")
    private boolean requireVerification;
    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    @Transactional
    public RegisterResponse register(RegisterRequest req) {
        if (!SELF_REGISTRATION_ROLES.contains(req.role())) {
            throw new ForbiddenException("Self-registration is only available for STUDENT, RECRUITER and ALUMNI accounts");
        }
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw new ConflictException("An account with this email already exists");

        Department department = null;
        if (req.departmentId() != null) {
            department = departments.findById(req.departmentId()).orElseThrow(() -> new BadRequestException("Unknown department"));
        }
        switch (req.role()) {
            case STUDENT -> {
                if (isBlank(req.registrationNumber()) || department == null || req.graduationYear() == null) {
                    throw new BadRequestException("Registration number, department and graduation year are required for students");
                }
                if (students.existsByRegistrationNumberIgnoreCase(req.registrationNumber().trim())) {
                    throw new ConflictException("This registration number is already registered");
                }
            }
            case RECRUITER -> {
                if (isBlank(req.companyName())) throw new BadRequestException("Company name is required for recruiters");
            }
            default -> { }
        }

        User user = new User();
        user.setEmail(email);
        user.setFullName(req.fullName().trim());
        user.setPhone(isBlank(req.phone()) ? null : req.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.getRoles().add(roles.findByName(req.role()).orElseThrow(() -> new IllegalStateException("Roles are not initialised")));
        if (requireVerification) {
            user.setStatus(AccountStatus.INACTIVE);
            user.setActivationToken(UUID.randomUUID().toString());
        } else {
            user.setStatus(AccountStatus.ACTIVE);
        }
        user = users.save(user);

        switch (req.role()) {
            case STUDENT -> {
                StudentProfile p = new StudentProfile();
                p.setUser(user);
                p.setRegistrationNumber(req.registrationNumber().trim());
                p.setDepartment(department);
                p.setGraduationYear(req.graduationYear());
                p.setProfileCompletion(ProfileCompletion.compute(p, false));
                students.save(p);
            }
            case RECRUITER -> {
                RecruiterProfile r = new RecruiterProfile();
                r.setUser(user);
                String companyName = req.companyName().trim();
                Company company = companies.findByNameIgnoreCase(companyName).orElse(null);
                if (company == null) {
                    company = new Company();
                    company.setName(companyName);
                    company.setStatus(CompanyStatus.PENDING);
                    company = companies.save(company);
                    r.setCompany(company);
                    notifications.sendToRole(RoleName.PLACEMENT_OFFICER, NotificationType.COMPANY,
                            "New company awaiting verification", companyName + " registered a recruiter account.", "/officer/companies");
                } else {
                    // joining an existing company must be confirmed by a placement officer
                    notifications.sendToRole(RoleName.PLACEMENT_OFFICER, NotificationType.COMPANY,
                            "Recruiter requests to join " + companyName, user.getFullName() + " (" + email
                                    + ") registered for an existing company. Assign the recruiter to the company.", "/officer/recruiters");
                }
                recruiters.save(r);
            }
            case ALUMNI -> {
                AlumniProfile a = new AlumniProfile();
                a.setUser(user);
                a.setDepartment(department);
                a.setGraduationYear(req.graduationYear());
                a.setCurrentCompany(isBlank(req.currentCompany()) ? null : req.currentCompany().trim());
                a.setCurrentJobRole(isBlank(req.currentJobRole()) ? null : req.currentJobRole().trim());
                alumni.save(a);
            }
            default -> { }
        }

        if (requireVerification) {
            String link = frontendUrl + "/activate?token=" + user.getActivationToken();
            emailService.send(email, "Activate your JobQuench account",
                    "Hello " + user.getFullName() + ",\n\nPlease activate your account using this link:\n" + link);
            log.info("Activation link for {}: {}", email, link);
        } else {
            emailService.send(email, "Welcome to JobQuench", "Hello " + user.getFullName() + ", your JobQuench account is ready.");
        }
        audit.logAs(user.getId(), email, "REGISTER", "User", user.getId(), "Role " + req.role());
        return new RegisterResponse(requireVerification
                ? "Registration successful. Please check your e-mail to activate your account."
                : "Registration successful. You can now sign in.", requireVerification);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = users.findByEmailIgnoreCase(email).orElse(null);
        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            audit.logAs(user == null ? null : user.getId(), email, "LOGIN_FAILED", "User", user == null ? null : user.getId(), "Bad credentials");
            throw new UnauthorizedException("Invalid email or password");
        }
        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new ForbiddenException(user.getActivationToken() != null
                    ? "Your account is not activated yet. Please use the activation link sent to your e-mail."
                    : "Your account is inactive. Please contact the administrator.");
        }
        if (user.getStatus() == AccountStatus.SUSPENDED) throw new ForbiddenException("Your account has been suspended. Please contact the administrator.");
        if (req.role() != null && !user.hasRole(req.role())) {
            throw new UnauthorizedException("This account does not have the selected role");
        }
        user.setLastLoginAt(LocalDateTime.now());
        users.save(user);
        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        audit.logAs(user.getId(), email, "LOGIN", "User", user.getId(), null);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), UserSummary.from(user));
    }

    @Transactional
    public AuthResponse loginWithGoogle(GoogleTokenVerifier.GoogleIdentity id) {
        User user = users.findByEmailIgnoreCase(id.email()).orElse(null);
        if (user == null) throw new GoogleSignupRequiredException(id.email(), id.name());
        if (user.getStatus() == AccountStatus.SUSPENDED) throw new ForbiddenException("Your account has been suspended. Please contact the administrator.");
        if (user.getStatus() == AccountStatus.INACTIVE) {
            // Google has verified the address, so an e-mail activation that was still pending can be completed here.
            if (user.getActivationToken() == null) throw new ForbiddenException("Your account is inactive. Please contact the administrator.");
            user.setStatus(AccountStatus.ACTIVE);
            user.setActivationToken(null);
        }
        user.setLastLoginAt(LocalDateTime.now());
        users.save(user);
        String token = jwtService.generateToken(new UserPrincipal(user));
        audit.logAs(user.getId(), user.getEmail(), "LOGIN_GOOGLE", "User", user.getId(), null);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), UserSummary.from(user));
    }

    public static class GoogleSignupRequiredException extends RuntimeException {
        public final String email; public final String fullName;
        public GoogleSignupRequiredException(String email, String fullName) { super("No JobQuench account for " + email); this.email = email; this.fullName = fullName; }
    }

    public void logout(String bearerHeader) {
        if (bearerHeader != null && bearerHeader.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.parse(bearerHeader.substring(7));
                blacklist.revoke(claims.getId(), claims.getExpiration());
            } catch (Exception ignored) {
                // already invalid
            }
        }
        SecurityUtils.currentPrincipalOpt().ifPresent(p -> audit.logAs(p.getId(), p.getEmail(), "LOGOUT", "User", p.getId(), null));
    }

    @Transactional
    public MessageResponse forgotPassword(String emailRaw) {
        String email = emailRaw.trim().toLowerCase();
        users.findByEmailIgnoreCase(email).ifPresent(user -> {
            if (user.getStatus() == AccountStatus.ACTIVE) {
                user.setResetToken(UUID.randomUUID().toString());
                user.setResetTokenExpiry(LocalDateTime.now().plusHours(1));
                users.save(user);
                String link = frontendUrl + "/reset-password?token=" + user.getResetToken();
                emailService.send(email, "Reset your JobQuench password",
                        "Hello " + user.getFullName() + ",\n\nUse this link within 1 hour to reset your password:\n" + link
                                + "\n\nIf you did not request this, ignore this e-mail.");
                log.info("Password reset link for {}: {}", email, link);
                audit.logAs(user.getId(), email, "PASSWORD_RESET_REQUESTED", "User", user.getId(), null);
            }
        });
        return new MessageResponse("If an account exists for this e-mail, a password reset link has been sent.");
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest req) {
        User user = users.findByResetToken(req.token())
                .orElseThrow(() -> new BadRequestException("Reset link is invalid or has already been used"));
        if (user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Reset link has expired. Please request a new one.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        users.save(user);
        audit.logAs(user.getId(), user.getEmail(), "PASSWORD_RESET", "User", user.getId(), null);
        return new MessageResponse("Password has been reset. You can now sign in.");
    }

    @Transactional
    public MessageResponse changePassword(ChangePasswordRequest req) {
        User user = users.findById(SecurityUtils.currentUserId()).orElseThrow(() -> new UnauthorizedException("Authentication required"));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        users.save(user);
        audit.log("PASSWORD_CHANGED", "User", user.getId(), null);
        return new MessageResponse("Password changed successfully");
    }

    @Transactional
    public MessageResponse activate(String token) {
        User user = users.findByActivationToken(token).orElseThrow(() -> new BadRequestException("Activation link is invalid or already used"));
        user.setStatus(AccountStatus.ACTIVE);
        user.setActivationToken(null);
        users.save(user);
        audit.logAs(user.getId(), user.getEmail(), "ACCOUNT_ACTIVATED", "User", user.getId(), null);
        return new MessageResponse("Account activated. You can now sign in.");
    }

    @Transactional(readOnly = true)
    public UserSummary me() {
        return UserSummary.from(users.findById(SecurityUtils.currentUserId()).orElseThrow(() -> new UnauthorizedException("Authentication required")));
    }

    @Transactional
    public UserSummary updateAccount(UpdateAccountRequest req) {
        User user = users.findById(SecurityUtils.currentUserId()).orElseThrow(() -> new UnauthorizedException("Authentication required"));
        user.setFullName(req.fullName().trim());
        user.setPhone(isBlank(req.phone()) ? null : req.phone().trim());
        return UserSummary.from(users.save(user));
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }
}
