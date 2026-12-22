package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.dto.FieldReportRequest;
import com.terrawatch.disaster.dto.StaffRegisterRequest;
import com.terrawatch.disaster.entity.FieldReport;
import com.terrawatch.disaster.entity.Role;
import com.terrawatch.disaster.entity.User;
import com.terrawatch.disaster.repository.AuthorityAlertRepository;
import com.terrawatch.disaster.repository.DispatchAssignmentRepository;
import com.terrawatch.disaster.repository.FieldReportRepository;
import com.terrawatch.disaster.repository.UserRepository;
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
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Instant;
import java.util.*;

@Controller
public class StaffController {

    private static final Set<String> VALID_DUTY_STATUSES = Set.of("ON_DUTY", "EN_ROUTE", "ON_SITE", "OFF_DUTY");

    private final UserRepository userRepo;
    private final FieldReportRepository reportRepo;
    private final DispatchAssignmentRepository dispatchRepo;
    private final AuthorityAlertRepository alertRepo;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;

    public StaffController(UserRepository userRepo,
                           FieldReportRepository reportRepo,
                           DispatchAssignmentRepository dispatchRepo,
                           AuthorityAlertRepository alertRepo,
                           PasswordEncoder passwordEncoder,
                           OtpService otpService) {
        this.userRepo = userRepo;
        this.reportRepo = reportRepo;
        this.dispatchRepo = dispatchRepo;
        this.alertRepo = alertRepo;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
    }

    @GetMapping("/staff")
    public String staffWorkspace(Authentication auth, Model model) {
        User current = userRepo.findByEmail(auth.getName()).orElseThrow();
        model.addAttribute("staffUser", current);
        model.addAttribute("reports", reportRepo.findAllByOrderByCreatedAtDesc());
        model.addAttribute("missions", dispatchRepo.findAll());
        model.addAttribute("unreadAlerts", alertRepo.findByAcknowledgedFalseOrderByCreatedAtDesc());
        model.addAttribute("staffRoster", userRepo.findAll().stream()
                .filter(u -> u.getRole() != Role.ROLE_ADMIN)
                .toList());
        model.addAttribute("reportForm", new FieldReportRequest("CASUALTY_UPDATE", "MODERATE", "", "", 0, "", null, null));
        return "staff";
    }

    @PostMapping("/staff/register")
    public String registerStaff(@Valid @ModelAttribute("staffForm") StaffRegisterRequest form,
                                BindingResult errors,
                                RedirectAttributes redirectAttributes) {
        if (errors.hasErrors() || !form.password().equals(form.confirmPassword())) {
            redirectAttributes.addFlashAttribute("setupError",
                    "Provide a valid name, email, mobile number (10-15 digits), and matching password (8+ chars).");
            return "redirect:/login";
        }
        String email = form.email().trim().toLowerCase(Locale.ROOT);
        String digits = OtpService.digitsOnly(form.phone());
        if (digits.length() < 10 || digits.length() > 15) {
            redirectAttributes.addFlashAttribute("setupError", "Provide a valid mobile number (10-15 digits) for OTP login.");
            return "redirect:/login";
        }
        if (userRepo.findByEmail(email).isPresent()) {
            redirectAttributes.addFlashAttribute("setupError", "An account with this email already exists.");
            return "redirect:/login";
        }
        if (userRepo.findAll().stream().anyMatch(u -> digits.equals(OtpService.digitsOnly(u.getPhone())))) {
            redirectAttributes.addFlashAttribute("setupError", "That mobile number is already registered to another account.");
            return "redirect:/login";
        }

        User staff = new User();
        staff.setFullName(form.fullName().trim());
        staff.setEmail(email);
        staff.setPhone(form.phone().trim());
        staff.setDepartment(form.department() == null || form.department().isBlank()
                ? "Field Rescue Operations" : form.department().trim());
        staff.setRadioCallsign(form.radioCallsign() == null ? "" : form.radioCallsign().trim().toUpperCase(Locale.ROOT));
        staff.setAssignedRegion(form.assignedRegion() == null || form.assignedRegion().isBlank()
                ? "North Valley Sector" : form.assignedRegion().trim());
        // Always enforce lowest-privilege field staff role on public registration
        staff.setRole(Role.ROLE_RESCUER);
        staff.setDutyStatus("OFF_DUTY");
        staff.setPasswordHash(passwordEncoder.encode(form.password()));
        staff.setActive(true);
        userRepo.save(staff);

        redirectAttributes.addFlashAttribute("createdName", staff.getFullName());
        redirectAttributes.addAttribute("created", staff.getEmail());
        return "redirect:/login";
    }

    @PostMapping("/staff/otp/request")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> requestOtp(@RequestBody Map<String, String> body) {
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
                    .body(Map.of("error", "Administrator accounts must sign in using Admin Login with CAPTCHA."));
        }

        OtpService.IssueResult issued = otpService.issueOtp(user.getPhone(), user.getId());
        if (!issued.issued()) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", issued.error()));
        }
        // Dispatch issued.code() via SMS provider (e.g., Twilio/SNS) in production.
        return ResponseEntity.ok(Map.of(
                "sent", true,
                "maskedPhone", OtpService.maskPhone(user.getPhone()),
                "expiresInSeconds", issued.expiresInSeconds()
        ));
    }

    @PostMapping("/staff/otp/verify")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> verifyOtp(@RequestBody Map<String, String> body,
                                                         HttpServletRequest request) {
        String phone = body.get("phone");
        String otp = body.get("otp");
        OtpService.VerifyResult res = otpService.verifyAndConsume(phone, otp);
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
                user.getEmail(),
                null,
                List.of(new SimpleGrantedAuthority(user.getRole().name()))
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        return ResponseEntity.ok(Map.of(
                "authenticated", true,
                "redirect", "/staff",
                "fullName", user.getFullName(),
                "role", user.getRole().name()
        ));
    }

    @PostMapping("/staff/shift")
    public String updateShift(@RequestParam String dutyStatus,
                              Authentication auth,
                              RedirectAttributes redirectAttributes) {
        String normalized = dutyStatus == null ? "" : dutyStatus.trim().toUpperCase(Locale.ROOT);
        if (!VALID_DUTY_STATUSES.contains(normalized)) {
            redirectAttributes.addFlashAttribute("staffError", "Invalid duty status.");
            return "redirect:/staff";
        }
        User current = userRepo.findByEmail(auth.getName()).orElseThrow();
        current.setDutyStatus(normalized);
        if ("OFF_DUTY".equals(normalized)) {
            current.setShiftStartedAt(null);
        } else if (current.getShiftStartedAt() == null) {
            current.setShiftStartedAt(Instant.now());
        }
        userRepo.save(current);
        redirectAttributes.addFlashAttribute("staffSuccess", "Shift status updated to " + normalized.replace('_', ' ') + ".");
        return "redirect:/staff";
    }

    @PostMapping("/staff/reports")
    public String submitReport(@Valid @ModelAttribute("reportForm") FieldReportRequest form,
                               BindingResult errors,
                               Authentication auth,
                               RedirectAttributes redirectAttributes) {
        if (errors.hasErrors()) {
            redirectAttributes.addFlashAttribute("staffError", "Please complete all required field report fields.");
            return "redirect:/staff";
        }
        User current = userRepo.findByEmail(auth.getName()).orElseThrow();
        FieldReport report = new FieldReport();
        report.setReportCode("SIT-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT));
        report.setReportType(form.reportType().trim().toUpperCase(Locale.ROOT));
        report.setUrgency(form.urgency().trim().toUpperCase(Locale.ROOT));
        report.setTitle(form.title().trim());
        report.setSummary(form.summary().trim());
        report.setAffectedCount(form.affectedCount());
        report.setSuppliesNeeded(form.suppliesNeeded() == null ? "" : form.suppliesNeeded().trim());
        report.setLatitude(form.latitude());
        report.setLongitude(form.longitude());
        report.setSubmittedBy(current.getFullName());
        report.setSubmittedByEmail(current.getEmail());
        reportRepo.save(report);

        redirectAttributes.addFlashAttribute("staffSuccess", "Field report " + report.getReportCode() + " transmitted.");
        return "redirect:/staff";
    }
}
