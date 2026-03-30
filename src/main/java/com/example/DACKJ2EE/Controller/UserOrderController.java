package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Cart;
import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Repository.OrderRepository;
import com.example.DACKJ2EE.Service.ProductService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/orders")
public class UserOrderController {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private static final String CART_KEY = "CART";

    public UserOrderController(OrderRepository orderRepository, ProductService productService) {
        this.orderRepository = orderRepository;
        this.productService = productService;
    }

    private Cart getCart(HttpSession session) {
        Cart cart = (Cart) session.getAttribute(CART_KEY);
        if (cart == null) {
            cart = new Cart();
            session.setAttribute(CART_KEY, cart);
        }
        return cart;
    }

    @GetMapping
    public String listOrders(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        String username = authentication.getName();
        List<Order> orders = orderRepository.findByUser_UsernameOrderByCreatedAtDesc(username);
        model.addAttribute("orders", orders);
        return "orders/history";
    }

    @GetMapping("/{id}")
    public String viewOrder(@PathVariable Long id, Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        Order order = orderRepository.findById(id).orElse(null);
        if (order == null) {
            return "redirect:/orders";
        }

        // Security check: ensure the order belongs to the logged-in user
        String username = authentication.getName();
        if (order.getUser() == null || !order.getUser().getUsername().equals(username)) {
            return "redirect:/orders";
        }

        model.addAttribute("order", order);
        return "orders/detail";
    }

    @PostMapping("/{id}/cancel")
    public String cancelOrder(@PathVariable Long id, Authentication authentication, RedirectAttributes attributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        Order order = orderRepository.findById(id).orElse(null);
        if (order == null) {
            attributes.addFlashAttribute("message", "Đơn hàng không tồn tại.");
            return "redirect:/orders";
        }

        String username = authentication.getName();
        if (order.getUser() == null || !order.getUser().getUsername().equals(username)) {
            return "redirect:/orders";
        }

        if (order.getStatus() != com.example.DACKJ2EE.Model.OrderStatus.PROCESSING) {
            attributes.addFlashAttribute("message", "Chỉ có thể hủy đơn hàng khi đang chờ xử lý.");
            return "redirect:/orders/" + id;
        }

        // Restore stock
        for (var detail : order.getOrderDetails()) {
            productService.increaseStock(detail.getProduct().getId(), detail.getQuantity());
        }

        order.setStatus(com.example.DACKJ2EE.Model.OrderStatus.CANCELLED);
        orderRepository.save(order);

        attributes.addFlashAttribute("message", "Đã hủy đơn hàng thành công.");
        return "redirect:/orders/" + id;
    }

    @PostMapping("/{id}/reorder")
    public String reorder(@PathVariable Long id, HttpSession session, RedirectAttributes attributes, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }

        Order order = orderRepository.findById(id).orElse(null);
        if (order == null) {
            return "redirect:/orders";
        }

        String username = authentication.getName();
        if (order.getUser() == null || !order.getUser().getUsername().equals(username)) {
            return "redirect:/orders";
        }

        Cart cart = getCart(session);
        int addedCount = 0;

        for (var detail : order.getOrderDetails()) {
             var product = productService.getProductById(detail.getProduct().getId()).orElse(null);
             if (product != null && product.getQuantity() > 0) {
                 // Check stock
                 int qtyToAdd = detail.getQuantity();
                 if (qtyToAdd > product.getQuantity()) {
                     qtyToAdd = product.getQuantity(); // Add only available
                 }

                 // Add to cart
                 cart.addProduct(product, qtyToAdd, detail.getSize());
                 addedCount++;
             }
        }

        if (addedCount > 0) {
            attributes.addFlashAttribute("message", "Đã thêm sản phẩm từ đơn hàng cũ vào giỏ.");
            return "redirect:/cart";
        } else {
            attributes.addFlashAttribute("message", "Sản phẩm trong đơn hàng này hiện đã hết hàng.");
            return "redirect:/orders";
        }
    }
}
