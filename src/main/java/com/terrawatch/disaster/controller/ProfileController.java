package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.dto.PasswordChangeRequest;
import com.terrawatch.disaster.dto.ProfileUpdateRequest;
import com.terrawatch.disaster.entity.User;
import com.terrawatch.disaster.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public ProfileController(UserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public String viewProfile(Authentication auth, Model model) {
        User user = userRepo.findByEmail(auth.getName())
            .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
        model.addAttribute("activePage", "profile");
        model.addAttribute("user", user);
        model.addAttribute("profileForm", new ProfileUpdateRequest(
            user.getFullName(),
            user.getEmail(),
            user.getDepartment(),
            user.getAssignedRegion(),
            user.getPhone(),
            user.getRadioCallsign()
        ));
        model.addAttribute("passwordForm", new PasswordChangeRequest("", "", ""));
        return "profile";
    }

    @PostMapping
    public String updateProfile(
            Authentication auth,
            @Valid @ModelAttribute("profileForm") ProfileUpdateRequest form,
            BindingResult result,
            RedirectAttributes redirect
    ) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("profileError", "Please check your profile details and try again.");
            return "redirect:/profile";
        }
        User user = userRepo.findByEmail(auth.getName())
            .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
        user.setFullName(form.fullName().trim());
        user.setEmail(form.email().trim().toLowerCase());
        user.setDepartment(form.department() != null ? form.department().trim() : null);
        user.setAssignedRegion(form.assignedRegion() != null ? form.assignedRegion().trim() : null);
        user.setPhone(form.phone() != null ? form.phone().trim() : null);
        user.setRadioCallsign(form.radioCallsign() != null ? form.radioCallsign().trim().toUpperCase() : null);
        userRepo.save(user);
        redirect.addFlashAttribute("profileSuccess", "Profile changes saved.");
        return "redirect:/profile";
    }

    @PostMapping("/password")
    public String changePassword(
            Authentication auth,
            @Valid @ModelAttribute("passwordForm") PasswordChangeRequest form,
            BindingResult result,
            RedirectAttributes redirect
    ) {
        if (result.hasErrors() || !form.newPassword().equals(form.confirmPassword())) {
            redirect.addFlashAttribute("passwordError", "New passwords must match and be at least 8 characters.");
            return "redirect:/profile";
        }
        User user = userRepo.findByEmail(auth.getName())
            .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
        if (!passwordEncoder.matches(form.currentPassword(), user.getPasswordHash())) {
            redirect.addFlashAttribute("passwordError", "Current password is incorrect.");
            return "redirect:/profile";
        }
        user.setPasswordHash(passwordEncoder.encode(form.newPassword()));
        userRepo.save(user);
        redirect.addFlashAttribute("passwordSuccess", "Password updated successfully.");
        return "redirect:/profile";
    }
}
