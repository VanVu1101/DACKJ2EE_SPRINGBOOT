package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/wishlist")
public class WishlistController {

    private final UserService userService;

    public WishlistController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String viewWishlist(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String username = authentication.getName();
        User user = userService.findByUsername(username).orElseThrow();
        model.addAttribute("user", user); // Add user to model for sidebar
        model.addAttribute("favorites", user.getFavorites());
        return "users/wishlist";
    }
}
