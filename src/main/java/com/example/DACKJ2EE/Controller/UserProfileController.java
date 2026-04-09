package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Service.LoyaltyService;
import com.example.DACKJ2EE.Service.ProductImageStorageService;
import com.example.DACKJ2EE.Service.UserAddressService;
import com.example.DACKJ2EE.Service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
    private final UserAddressService userAddressService;
    private final LoyaltyService loyaltyService;

    public UserProfileController(UserService userService,
                                 ProductImageStorageService storageService,
                                 UserAddressService userAddressService,
                                 LoyaltyService loyaltyService) {
        this.userService = userService;
        this.storageService = storageService;
        this.userAddressService = userAddressService;
        this.loyaltyService = loyaltyService;
    }

    @GetMapping
    public String showProfile(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String username = authentication.getName();
        User user = userService.findByUsername(username).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("addresses", userAddressService.findByUsername(username));
        model.addAttribute("loyaltyTransactions", loyaltyService.getRecentTransactions(username));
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

    @PostMapping("/addresses/add")
    public String addAddress(@RequestParam("recipientName") String recipientName,
                             @RequestParam("phone") String phone,
                             @RequestParam("addressLine") String addressLine,
                             @RequestParam(value = "defaultAddress", required = false) boolean defaultAddress,
                             Authentication authentication,
                             RedirectAttributes attributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        if (recipientName.isBlank() || phone.isBlank() || addressLine.isBlank()) {
            attributes.addFlashAttribute("error", "Vui long nhap day du thong tin dia chi.");
            return "redirect:/profile";
        }

        userAddressService.addAddress(authentication.getName(), recipientName.trim(), phone.trim(), addressLine.trim(), defaultAddress);
        attributes.addFlashAttribute("message", "Da them dia chi giao hang moi.");
        return "redirect:/profile";
    }

    @PostMapping("/addresses/{id}/update")
    public String updateAddress(@PathVariable("id") Long id,
                                @RequestParam("recipientName") String recipientName,
                                @RequestParam("phone") String phone,
                                @RequestParam("addressLine") String addressLine,
                                @RequestParam(value = "defaultAddress", required = false) boolean defaultAddress,
                                Authentication authentication,
                                RedirectAttributes attributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        boolean updated = userAddressService.updateAddress(authentication.getName(), id, recipientName.trim(), phone.trim(), addressLine.trim(), defaultAddress);
        if (!updated) {
            attributes.addFlashAttribute("error", "Khong tim thay dia chi de cap nhat.");
            return "redirect:/profile";
        }

        attributes.addFlashAttribute("message", "Cap nhat dia chi thanh cong.");
        return "redirect:/profile";
    }

    @PostMapping("/addresses/{id}/default")
    public String setDefaultAddress(@PathVariable("id") Long id,
                                    Authentication authentication,
                                    RedirectAttributes attributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        boolean updated = userAddressService.setDefault(authentication.getName(), id);
        if (!updated) {
            attributes.addFlashAttribute("error", "Khong tim thay dia chi mac dinh.");
            return "redirect:/profile";
        }

        attributes.addFlashAttribute("message", "Da chon dia chi mac dinh.");
        return "redirect:/profile";
    }

    @PostMapping("/addresses/{id}/delete")
    public String deleteAddress(@PathVariable("id") Long id,
                                Authentication authentication,
                                RedirectAttributes attributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        boolean deleted = userAddressService.deleteAddress(authentication.getName(), id);
        if (!deleted) {
            attributes.addFlashAttribute("error", "Khong tim thay dia chi de xoa.");
            return "redirect:/profile";
        }

        attributes.addFlashAttribute("message", "Da xoa dia chi giao hang.");
        return "redirect:/profile";
    }

    @PostMapping("/loyalty/redeem-voucher")
    public String redeemVoucherFromPoints(@RequestParam("points") int points,
                                          Authentication authentication,
                                          RedirectAttributes attributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        String username = authentication.getName();
        LoyaltyService.RedeemVoucherResult result = loyaltyService.redeemPointsToVoucher(username, points);
        if (result.success()) {
            attributes.addFlashAttribute("message", result.message());
        } else {
            attributes.addFlashAttribute("error", result.message());
        }
        return "redirect:/profile";
    }
}

