package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.dto.SetupAdminRequest;
import com.terrawatch.disaster.dto.StaffRegisterRequest;
import com.terrawatch.disaster.entity.Role;
import com.terrawatch.disaster.entity.User;
import com.terrawatch.disaster.repository.UserRepository;
import com.terrawatch.disaster.service.CaptchaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
public class AuthController {

    public static final long MAX_ADMIN_USERS = 2;

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final CaptchaService captchaService;

    public AuthController(UserRepository userRepo,
                          PasswordEncoder passwordEncoder,
                          CaptchaService captchaService) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.captchaService = captchaService;
    }

    @GetMapping("/captcha")
    @ResponseBody
    public ResponseEntity<CaptchaService.CaptchaChallenge> captcha() {
        return ResponseEntity.ok()
                .header("Cache-Control", "no-store")
                .body(captchaService.generate());
    }

    @GetMapping("/login")
    public String login(@RequestParam(value = "created", required = false) String createdEmail,
                        Authentication authentication,
                        Model model) {
        populateAuthModel(model, authentication, createdEmail);
        if (!model.containsAttribute("setupForm")) {
            model.addAttribute("setupForm", new SetupAdminRequest("", "", "", "", "ROLE_ADMIN", "", ""));
        }
        if (!model.containsAttribute("staffForm")) {
            model.addAttribute("staffForm", new StaffRegisterRequest("", "", "", "", "", "", "", ""));
        }
        return "login";
    }

    @PostMapping("/setup-admin")
    public String setupAdmin(@Valid @ModelAttribute("setupForm") SetupAdminRequest form,
                             BindingResult errors,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes,
                             Model model) {
        long adminCount = userRepo.countByRole(Role.ROLE_ADMIN);
        boolean adminSlotOpen = adminCount < MAX_ADMIN_USERS;
        boolean isAuthenticatedAdmin = authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        if (!adminSlotOpen && !isAuthenticatedAdmin) {
            redirectAttributes.addFlashAttribute("setupError",
                    "Maximum limit of " + MAX_ADMIN_USERS + " administrator accounts has been reached.");
            return "redirect:/login";
        }

        if (!errors.hasErrors() && !form.password().equals(form.confirmPassword())) {
            errors.rejectValue("confirmPassword", "mismatch", "Password and confirmation do not match.");
        }

        String normalizedEmail = form.email() == null ? "" : form.email().trim().toLowerCase(Locale.ROOT);
        if (!errors.hasErrors() && userRepo.findByEmail(normalizedEmail).isPresent()) {
            errors.rejectValue("email", "duplicate", "An account with this email already exists.");
        }

        Role assignedRole = Role.ROLE_ADMIN;
        if (isAuthenticatedAdmin && form.role() != null) {
            try {
                assignedRole = Role.valueOf(form.role().trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                assignedRole = Role.ROLE_ADMIN;
            }
        }
        if (!errors.hasErrors() && assignedRole == Role.ROLE_ADMIN && adminCount >= MAX_ADMIN_USERS) {
            errors.reject("adminLimit", "Maximum limit of " + MAX_ADMIN_USERS + " administrator accounts has been reached.");
        }

        if (errors.hasErrors()) {
            populateAuthModel(model, authentication, null);
            model.addAttribute("setupError", "Please review the highlighted fields and try again.");
            return "login";
        }

        User user = new User();
        user.setFullName(form.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setDepartment(form.department() == null || form.department().isBlank()
                ? "Disaster Response Command" : form.department().trim());
        user.setRadioCallsign(form.radioCallsign() == null ? "" : form.radioCallsign().trim());
        user.setAssignedRegion("Regional Sector");
        user.setRole(assignedRole);
        user.setPasswordHash(passwordEncoder.encode(form.password()));
        user.setActive(true);
        userRepo.save(user);

        redirectAttributes.addFlashAttribute("createdName", user.getFullName());
        redirectAttributes.addAttribute("created", user.getEmail());
        return "redirect:/login";
    }

    private void populateAuthModel(Model model, Authentication authentication, String createdEmail) {
        boolean isAuthenticated = authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal());
        boolean isAdmin = isAuthenticated && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        long adminCount = userRepo.countByRole(Role.ROLE_ADMIN);
        boolean adminSlotOpen = adminCount < MAX_ADMIN_USERS;
        CaptchaService.CaptchaChallenge challenge = captchaService.generate();

        List<Map<String, String>> accounts = userRepo.findAll().stream()
                .filter(u -> u.getRole() == Role.ROLE_ADMIN)
                .map(u -> Map.of(
                        "fullName", u.getFullName(),
                        "department", u.getDepartment() == null ? "" : u.getDepartment(),
                        "role", u.getRole().name(),
                        "emailDisplay", isAuthenticated ? u.getEmail() : maskEmail(u.getEmail())
                ))
                .toList();

        model.addAttribute("adminCount", adminCount);
        model.addAttribute("maxAdminUsers", MAX_ADMIN_USERS);
        model.addAttribute("adminSlotsRemaining", Math.max(0, MAX_ADMIN_USERS - adminCount));
        model.addAttribute("requiresSetup", adminSlotOpen);
        model.addAttribute("canCreateAccount", adminSlotOpen || isAdmin);
        model.addAttribute("isAuthenticated", isAuthenticated);
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("accounts", accounts);
        model.addAttribute("captchaId", challenge.captchaId());
        model.addAttribute("captchaDataUrl", challenge.svgDataUrl());
        model.addAttribute("createdEmail", createdEmail == null ? "" : createdEmail.trim());
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "***";
        String[] parts = email.split("@", 2);
        String prefix = parts[0].length() <= 2 ? parts[0].substring(0, 1) : parts[0].substring(0, 2);
        return prefix + "***@" + parts[1];
    }
}
