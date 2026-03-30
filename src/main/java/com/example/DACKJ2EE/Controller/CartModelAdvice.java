package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Cart;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class CartModelAdvice {

    private static final String CART_KEY = "CART";

    @Value("${app.cart.max-item-quantity:99}")
    private int cartMaxItemQuantity;

    @ModelAttribute("cartItemCount")
    public int cartItemCount(HttpSession session) {
        Object cartObject = session.getAttribute(CART_KEY);
        if (cartObject instanceof Cart cart) {
            return cart.getTotalQuantity();
        }
        return 0;
    }

    @ModelAttribute("cartMaxItemQuantity")
    public int cartMaxItemQuantity() {
        return cartMaxItemQuantity;
    }

    @ModelAttribute("isAuthenticated")
    public boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    @ModelAttribute("currentUsername")
    public String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return "";
        }
        return authentication.getName();
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
