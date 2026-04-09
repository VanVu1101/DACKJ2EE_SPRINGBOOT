package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Service.UserService;
import com.example.DACKJ2EE.Service.EmailService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UserService userService;
    private final EmailService emailService;

    public AuthController(UserService userService, EmailService emailService) {
        this.userService = userService;
        this.emailService = emailService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String showRegistrationForm(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@Valid @ModelAttribute("user") User user,
                               BindingResult result,
                               Model model,
                               @RequestParam(value = "confirmPassword", required = false) String confirmPassword) {

        if (result.hasErrors()) {
            return "register";
        }

        if (userService.findByUsername(user.getUsername()).isPresent()) {
            model.addAttribute("message", "Username already exists!");
            return "register";
        }

        if (confirmPassword != null && !confirmPassword.trim().isEmpty() && !user.getPassword().equals(confirmPassword)) {
             model.addAttribute("message", "Passwords do not match!");
             return "register";
        }

        try {
            userService.save(user);
            emailService.sendWelcomeEmail(user.getEmail(), user.getUsername());
            return "redirect:/login?success";
        } catch (Exception e) {
            model.addAttribute("message", "Registration failed: " + e.getMessage());
            return "register";
        }
    }

    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam("email") String emailOrUsername,
                                        Model model,
                                        HttpServletRequest request) {
        // Cho phep nguoi dung nhap email hoac username de de tim tai khoan hon.
        String token = userService.generateResetToken(emailOrUsername);
        if (token != null) {
            String appUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
            String resetLink = appUrl + "/reset-password?token=" + token;

            try {
                String recipient = resolveResetRecipient(emailOrUsername);
                emailService.sendResetPasswordEmail(recipient, resetLink);
                model.addAttribute("message", "Đã gửi liên kết đặt lại mật khẩu. Vui lòng kiểm tra email.");
            } catch (Exception e) {
                model.addAttribute("error", "Không thể gửi email lúc này. Vui lòng thử lại sau.");
            }
        } else {
            model.addAttribute("error", "Địa chỉ email này không liên kết với tài khoản nào hoặc username không tồn tại.");
        }
        return "forgot-password";
    }

    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam("token") String token, Model model) {
        User user = userService.findByResetToken(token);
        if (user == null) {
            model.addAttribute("error", "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.");
            return "reset-password";
        }
        model.addAttribute("token", token);
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String processResetPassword(@RequestParam("token") String token,
                                       @RequestParam("password") String password,
                                       @RequestParam("confirmPassword") String confirmPassword,
                                       Model model) {
        User user = userService.findByResetToken(token);
        if (user == null) {
            model.addAttribute("error", "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.");
            return "reset-password";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Mật khẩu xác nhận không khớp.");
            model.addAttribute("token", token);
            return "reset-password";
        }

        userService.changePassword(user, password);
        model.addAttribute("message", "Bạn đã đổi mật khẩu thành công.");
        return "login";
    }

    // Uu tien su dung email nhap vao; neu nhap username thi lay email gan voi username do.
    private String resolveResetRecipient(String emailOrUsername) {
        if (emailOrUsername != null && emailOrUsername.contains("@")) {
            return emailOrUsername.trim();
        }
        return userService.findByUsername(emailOrUsername == null ? "" : emailOrUsername.trim())
                .map(User::getEmail)
                .orElse(emailOrUsername == null ? "" : emailOrUsername.trim());
    }
}
