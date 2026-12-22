package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.dto.SetupAdminRequest;
import com.terrawatch.disaster.dto.StaffRegisterRequest;
import com.terrawatch.disaster.entity.Role;
import com.terrawatch.disaster.entity.User;
import com.terrawatch.disaster.repository.DisasterIncidentRepository;
import com.terrawatch.disaster.repository.UnregisteredVillageRepository;
import com.terrawatch.disaster.repository.UserRepository;
import com.terrawatch.disaster.service.CaptchaService;
import com.terrawatch.disaster.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api")
public class AuthRestController {

    private final UserRepository userRepo;
    private final DisasterIncidentRepository incidentRepo;
    private final UnregisteredVillageRepository villageRepo;
    private final PasswordEncoder passwordEncoder;
    private final CaptchaService captchaService;
    private final OtpService otpService;

    public AuthRestController(UserRepository userRepo,
                              DisasterIncidentRepository incidentRepo,
                              UnregisteredVillageRepository villageRepo,
                              PasswordEncoder passwordEncoder,
                              CaptchaService captchaService,
                              OtpService otpService) {
        this.userRepo = userRepo;
        this.incidentRepo = incidentRepo;
        this.villageRepo = villageRepo;
        this.passwordEncoder = passwordEncoder;
        this.captchaService = captchaService;
        this.otpService = otpService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        long adminCount = userRepo.countByRole(Role.ROLE_ADMIN);
        return Map.of(
                "status", "UP",
                "service", "terrawatch-disaster-management",
                "incidents", incidentRepo.count(),
                "unregisteredVillages", villageRepo.count(),
                "adminCount", adminCount,
                "maxAdminUsers", AuthController.MAX_ADMIN_USERS
        );
    }

    @GetMapping("/auth/captcha")
    public ResponseEntity<CaptchaService.CaptchaChallenge> captcha() {
        return ResponseEntity.ok()
                .header("Cache-Control", "no-store")
                .body(captchaService.generate());
    }

    @GetMapping("/auth/status")
    public Map<String, Object> status() {
        long adminCount = userRepo.countByRole(Role.ROLE_ADMIN);
        long staffCount = userRepo.count() - adminCount;
        return Map.of(
                "adminCount", adminCount,
                "maxAdminUsers", AuthController.MAX_ADMIN_USERS,
                "adminSlotsRemaining", Math.max(0, AuthController.MAX_ADMIN_USERS - adminCount),
                "staffCount", Math.max(0, staffCount)
        );
    }

    @PostMapping("/auth/setup-admin")
    public ResponseEntity<Map<String, Object>> setupAdmin(@Valid @RequestBody SetupAdminRequest req) {
        long adminCount = userRepo.countByRole(Role.ROLE_ADMIN);
        if (adminCount >= AuthController.MAX_ADMIN_USERS) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Maximum limit of " + AuthController.MAX_ADMIN_USERS + " administrator accounts reached."));
        }
        if (!req.password().equals(req.confirmPassword())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Password and confirmation do not match."));
        }
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (userRepo.findByEmail(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists."));
        }

        User admin = new User();
        admin.setFullName(req.fullName().trim());
        admin.setEmail(email);
        admin.setDepartment(req.department() == null || req.department().isBlank()
                ? "Disaster Response Command" : req.department().trim());
        admin.setRadioCallsign(req.radioCallsign() == null ? "" : req.radioCallsign().trim().toUpperCase(Locale.ROOT));
        admin.setAssignedRegion("All Sectors");
        admin.setRole(Role.ROLE_ADMIN);
        admin.setPasswordHash(passwordEncoder.encode(req.password()));
        admin.setActive(true);
        User saved = userRepo.save(admin);

        long updatedCount = userRepo.countByRole(Role.ROLE_ADMIN);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "created", true,
                "id", saved.getId(),
                "email", saved.getEmail(),
                "fullName", saved.getFullName(),
                "role", saved.getRole().name(),
                "adminSlotsRemaining", Math.max(0, AuthController.MAX_ADMIN_USERS - updatedCount)
        ));
    }

    @PostMapping("/auth/register-staff")
    public ResponseEntity<Map<String, Object>> registerStaff(@Valid @RequestBody StaffRegisterRequest req) {
        if (!req.password().equals(req.confirmPassword())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Password and confirmation do not match."));
        }
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        String digits = OtpService.digitsOnly(req.phone());
        if (digits.length() < 10 || digits.length() > 15) {
            return ResponseEntity.badRequest().body(Map.of("error", "Provide a valid mobile number (10-15 digits)."));
        }
        if (userRepo.findByEmail(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "An account with this email already exists."));
        }
        if (userRepo.findAll().stream().anyMatch(u -> digits.equals(OtpService.digitsOnly(u.getPhone())))) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "That mobile number is already registered."));
        }

        User staff = new User();
        staff.setFullName(req.fullName().trim());
        staff.setEmail(email);
        staff.setPhone(req.phone().trim());
        staff.setDepartment(req.department() == null || req.department().isBlank()
                ? "Field Rescue Operations" : req.department().trim());
        staff.setRadioCallsign(req.radioCallsign() == null ? "" : req.radioCallsign().trim().toUpperCase(Locale.ROOT));
        staff.setAssignedRegion(req.assignedRegion() == null || req.assignedRegion().isBlank()
                ? "North Valley Sector" : req.assignedRegion().trim());
        staff.setRole(Role.ROLE_RESCUER);
        staff.setDutyStatus("OFF_DUTY");
        staff.setPasswordHash(passwordEncoder.encode(req.password()));
        staff.setActive(true);
        User saved = userRepo.save(staff);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "created", true,
                "id", saved.getId(),
                "email", saved.getEmail(),
                "maskedPhone", OtpService.maskPhone(saved.getPhone()),
                "fullName", saved.getFullName(),
                "role", saved.getRole().name()
        ));
    }

    @PostMapping("/auth/staff/otp/request")
    public ResponseEntity<Map<String, Object>> requestStaffOtp(@RequestBody Map<String, String> body) {
        String digits = OtpService.digitsOnly(body.get("phone"));
        if (digits.length() < 10 || digits.length() > 15) {
            return ResponseEntity.badRequest().body(Map.of("error", "Enter a valid registered mobile number (10-15 digits)."));
        }
        Optional<User> found = userRepo.findAll().stream()
                .filter(u -> digits.equals(OtpService.digitsOnly(u.getPhone())))
                .findFirst();
        if (found.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "No staff account is registered with that mobile number."));
        }
        User user = found.get();
        if (user.getRole() == Role.ROLE_ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Administrator accounts must sign in using CAPTCHA login."));
        }
        OtpService.IssueResult issued = otpService.issueOtp(user.getPhone(), user.getId());
        if (!issued.issued()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", issued.error()));
        }
        // Send issued.code() via SMS provider (e.g., Twilio/SNS) in production.
        return ResponseEntity.ok()
                .header("Cache-Control", "no-store")
                .body(Map.of(
                        "sent", true,
                        "maskedPhone", OtpService.maskPhone(user.getPhone()),
                        "expiresInSeconds", issued.expiresInSeconds()
                ));
    }

    @PostMapping("/auth/staff/otp/verify")
    public ResponseEntity<Map<String, Object>> verifyStaffOtp(@RequestBody Map<String, String> body,
                                                              HttpServletRequest request) {
        OtpService.VerifyResult res = otpService.verifyAndConsume(body.get("phone"), body.get("otp"));
        if (!res.verified()) {
            HttpStatus status = res.locked() ? HttpStatus.TOO_MANY_REQUESTS : HttpStatus.UNAUTHORIZED;
            return ResponseEntity.status(status).body(Map.of("error", res.error()));
        }
        User user = userRepo.findById(res.userId()).orElse(null);
        if (user == null || user.getRole() == Role.ROLE_ADMIN) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Staff account unavailable for OTP sign-in."));
        }
        user.setLastLoginAt(Instant.now());
        userRepo.save(user);

        Authentication auth = new UsernamePasswordAuthenticationToken(
                user.getEmail(), null, List.of(new SimpleGrantedAuthority(user.getRole().name()))
        );
        SecurityContext ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(auth);
        SecurityContextHolder.setContext(ctx);
        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, ctx);

        return ResponseEntity.ok(Map.of(
                "authenticated", true,
                "id", user.getId(),
                "fullName", user.getFullName(),
                "role", user.getRole().name()
        ));
    }
}
