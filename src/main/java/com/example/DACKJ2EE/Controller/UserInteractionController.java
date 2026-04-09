package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Service.ReviewService;
import com.example.DACKJ2EE.Service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/interaction")
public class UserInteractionController {

    private final UserService userService;
    private final ReviewService reviewService;

    public UserInteractionController(UserService userService, ReviewService reviewService) {
        this.userService = userService;
        this.reviewService = reviewService;
    }

    @PostMapping("/favorite/{productId}")
    public ResponseEntity<?> toggleFavorite(@PathVariable Long productId, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body("Please login first");
        }
        String username = authentication.getName();
        try {
            userService.toggleFavorite(username, productId);
            return ResponseEntity.ok().body("Success");
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/review/add")
    public String addReview(@RequestParam Long productId,
                            @RequestParam int rating,
                            @RequestParam String comment,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String username = authentication.getName();
        User user = userService.findByUsername(username).orElseThrow();

        try {
            var result = reviewService.addReview(user.getId(), productId, rating, comment);
            if (result.updated()) {
                redirectAttributes.addFlashAttribute("message", "Ban da cap nhat danh gia. Noi dung se duoc duyet lai.");
            } else {
                redirectAttributes.addFlashAttribute("message", "Danh gia da duoc gui va dang cho admin duyet.");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("message", "Khong the gui danh gia: " + e.getMessage());
        }

        return "redirect:/product/" + productId;
    }
}
