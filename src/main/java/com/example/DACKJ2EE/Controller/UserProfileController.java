package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Service.ProductImageStorageService;
import com.example.DACKJ2EE.Service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/profile")
public class UserProfileController {

    private final UserService userService;
    private final ProductImageStorageService storageService;

    public UserProfileController(UserService userService, ProductImageStorageService storageService) {
        this.userService = userService;
        this.storageService = storageService;
    }

    @GetMapping
    public String showProfile(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String username = authentication.getName();
        User user = userService.findByUsername(username).orElseThrow();
        model.addAttribute("user", user);
        return "users/profile";
    }

    @PostMapping("/update")
    public String updateProfile(@RequestParam("email") String email,
                                @RequestParam("phone") String phone,
                                @RequestParam(value = "fullName", required = false) String fullName,
                                @RequestParam(value = "address", required = false) String address,
                                @RequestParam(value = "avatarFile", required = false) MultipartFile avatarFile,
                                Authentication authentication,
                                RedirectAttributes attributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String username = authentication.getName();
        User user = userService.findByUsername(username).orElseThrow();

        user.setEmail(email);
        user.setPhone(phone);
        user.setFullName(fullName);
        user.setAddress(address);

        try {
            if (avatarFile != null && !avatarFile.isEmpty()) {
                String avatarPath = storageService.store(avatarFile);
                if (avatarPath != null) {
                    user.setAvatar(avatarPath);
                }
            }

            userService.updateUser(user);
            attributes.addFlashAttribute("message", "Profile updated successfully!");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", "Error updating profile: " + e.getMessage());
        }
        return "redirect:/profile";
    }

    @PostMapping("/change-password")
    public String changePassword(@RequestParam("currentPassword") String currentPassword,
                                 @RequestParam("newPassword") String newPassword,
                                 @RequestParam("confirmPassword") String confirmPassword,
                                 Authentication authentication,
                                 RedirectAttributes attributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String username = authentication.getName();
        User user = userService.findByUsername(username).orElseThrow();

        if (!userService.checkPassword(user, currentPassword)) {
            attributes.addFlashAttribute("error", "Incorrect current password");
            return "redirect:/profile";
        }

        if (!newPassword.equals(confirmPassword)) {
            attributes.addFlashAttribute("error", "New password and confirmation do not match");
            return "redirect:/profile";
        }

        userService.changePassword(user, newPassword);
        attributes.addFlashAttribute("message", "Password changed successfully!");
        return "redirect:/profile";
    }
}

