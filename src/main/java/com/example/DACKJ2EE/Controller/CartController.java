package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Cart;
import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Model.OrderDetail;
import com.example.DACKJ2EE.Model.OrderStatus;
import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Model.Voucher;
import com.example.DACKJ2EE.Repository.OrderRepository;
import com.example.DACKJ2EE.Service.EmailService;
import com.example.DACKJ2EE.Service.ProductService;
import com.example.DACKJ2EE.Service.UserService;
import com.example.DACKJ2EE.Service.VoucherService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class CartController {

    private static final String CART_KEY = "CART";
    private final ProductService productService;
    private final VoucherService voucherService;
    private final OrderRepository orderRepository;
    private final UserService userService;
    private final int maxItemQuantity;
    private final SimpMessagingTemplate messagingTemplate;
    private final EmailService emailService;

    public CartController(ProductService productService,
                          VoucherService voucherService,
                          OrderRepository orderRepository,
                          UserService userService,
                          @Value("${app.cart.max-item-quantity:99}") int maxItemQuantity,
                          SimpMessagingTemplate messagingTemplate,
                          EmailService emailService) {
        this.productService = productService;
        this.voucherService = voucherService;
        this.orderRepository = orderRepository;
        this.userService = userService;
        this.maxItemQuantity = maxItemQuantity;
        this.messagingTemplate = messagingTemplate;
        this.emailService = emailService;
    }

    @GetMapping("/cart")
    public String viewCart(HttpSession session, Model model) {
        Cart cart = getCart(session);
        model.addAttribute("cartItems", cart.getItems());
        model.addAttribute("totalQuantity", cart.getTotalQuantity());
        model.addAttribute("totalPrice", cart.getTotalPrice());
        model.addAttribute("appliedVoucher", cart.getVoucher());
        model.addAttribute("discountAmount", cart.getDiscountAmount());
        model.addAttribute("totalPriceAfterDiscount", cart.getTotalPriceAfterDiscount());

        model.addAttribute("availableVouchers", voucherService.findAllActiveVouchers());
        return "cart/view";
    }

    @GetMapping("/cart/checkout")
    public String checkoutPage(HttpSession session, Model model, RedirectAttributes attributes) {
        Cart cart = getCart(session);
        if (cart.getItems().isEmpty()) {
            attributes.addFlashAttribute("message", "Gio hang dang trong, khong the dat hang.");
            return "redirect:/cart";
        }

        model.addAttribute("order", new Order());
        model.addAttribute("cartItems", cart.getItems());
        model.addAttribute("totalQuantity", cart.getTotalQuantity());
        model.addAttribute("totalPrice", cart.getTotalPrice());
        model.addAttribute("appliedVoucher", cart.getVoucher());
        model.addAttribute("discountAmount", cart.getDiscountAmount());
        model.addAttribute("totalPriceAfterDiscount", cart.getTotalPriceAfterDiscount());

        model.addAttribute("availableVouchers", voucherService.findAllActiveVouchers());
        return "cart/checkout";
    }

    @PostMapping("/cart/checkout")
    public String placeOrder(@ModelAttribute Order order,
                             HttpSession session,
                             Principal principal,
                             RedirectAttributes attributes) {
        Cart cart = getCart(session);
        if (cart.getItems().isEmpty()) {
            attributes.addFlashAttribute("message", "Gio hang dang trong, khong the dat hang.");
            return "redirect:/cart";
        }

        if (isBlank(order.getCustomerName()) || isBlank(order.getAddress()) || isBlank(order.getPhone())) {
            attributes.addFlashAttribute("message", "Vui long nhap day du ten, dia chi va so dien thoai.");
            return "redirect:/cart/checkout";
        }

        // Set user if logged in
        if (principal != null) {
            String username = principal.getName();
            User user = userService.findByUsername(username).orElse(null);
            order.setUser(user);
        }

        order.setTotal(cart.getTotalPrice());

        // Use discounted price if voucher applied
        if (cart.getVoucher() != null) {
            order.setTotal(cart.getTotalPriceAfterDiscount());
            voucherService.incrementUsage(cart.getVoucher());
            // You might want to save voucher code in order or discount amount
        }

        // Create Order Details
        for (var item : cart.getItems()) {
            OrderDetail detail = new OrderDetail();
            detail.setOrder(order);
            detail.setProduct(item.getProduct());
            detail.setQuantity(item.getQuantity());
            detail.setPrice(item.getProduct().getPrice());
            detail.setSize(item.getSize());
            order.addOrderDetail(detail);

            // Reduce Stock
            productService.reduceStock(item.getProduct().getId(), item.getQuantity());
        }

        order.setStatus(OrderStatus.PROCESSING);
        orderRepository.save(order);
        cart.clear();

        // Send real-time notification to admin
        try {
            messagingTemplate.convertAndSend("/topic/admin-notifications", "Có đơn hàng mới #" + order.getId() + " - " + order.getCustomerName());
        } catch (Exception e) {
            System.err.println("Failed to send WebSocket notification: " + e.getMessage());
        }

        // Send confirmation email
        if (order.getUser() != null && order.getUser().getEmail() != null && !order.getUser().getEmail().isEmpty()) {
            emailService.sendOrderConfirmation(order.getUser().getEmail(), order);
        }

        attributes.addFlashAttribute("message", "Đặt hàng thành công!");


        return "redirect:/payment/success?orderId=" + order.getId();
    }

    @PostMapping("/cart/add/{id}")
    public String addToCart(@PathVariable Long id,
                            @RequestParam(value = "quantity", defaultValue = "1") int quantity,
                            @RequestParam(value = "size", defaultValue = "Free Size") String size,
                            @RequestParam(value = "redirect", required = false) String redirect,
                            HttpSession session,
                            RedirectAttributes attributes) {
        int safeQuantity = Math.max(1, quantity);

        Product product = productService.getProductById(id).orElse(null);
        if (product == null) {
            attributes.addFlashAttribute("message", "Không tìm thấy sản phẩm để thêm vào giỏ hàng!");
            return "redirect:/";
        }

        int maxAllowed = Math.min(maxItemQuantity, Math.max(product.getQuantity(), 0));
        if (maxAllowed <= 0) {
            attributes.addFlashAttribute("message", "Sản phẩm đã hết hàng.");
            return "redirect:/product/" + id;
        }
        if (safeQuantity > maxAllowed) {
            attributes.addFlashAttribute("message", "Số lượng vượt quá tồn kho. Tối đa có thể mua: " + maxAllowed + ".");
            return "redirect:/product/" + id;
        }

        Cart cart = getCart(session);
        int currentQuantity = cart.getQuantityOf(id, size);
        if (currentQuantity + safeQuantity > maxAllowed) {
            attributes.addFlashAttribute("message", "Số lượng vượt quá tồn kho. Trong giỏ hiện có " + currentQuantity + ", tối đa là " + maxAllowed + ".");
            return "redirect:/product/" + id;
        }

        cart.addProduct(product, safeQuantity, size);
        attributes.addFlashAttribute("message", "Đã thêm sản phẩm vào giỏ hàng!");

        if ("product".equals(redirect)) {
            return "redirect:/product/" + id;
        }
        if ("list".equals(redirect)) {
            return "redirect:/products";
        }

        return "redirect:/cart";
    }

    @PostMapping("/cart/update/{id}")
    public String updateQuantity(@PathVariable Long id,
                                 @RequestParam("quantity") int quantity,
                                 @RequestParam(value = "size", defaultValue = "Free Size") String size,
                                 HttpSession session,
                                 RedirectAttributes attributes) {
        Product product = productService.getProductById(id).orElse(null);
        if (product == null) {
            attributes.addFlashAttribute("message", "Sản phẩm không còn tồn tại.");
            // We need to know size to remove? Or just remove all of that product?
            // Since we don't know size if product is null (Wait, id is passed).
            // But remove needs size.
            // If product logic is broken, maybe just clear cart or ignore.
            // For now, let's assume valid ID.
            return "redirect:/cart";
        }

        int maxAllowed = Math.min(maxItemQuantity, Math.max(product.getQuantity(), 0));
        if (quantity > maxAllowed) {
            attributes.addFlashAttribute("message", "Số lượng vượt quá tồn kho. Tối đa có thể mua: " + maxAllowed + ".");
            return "redirect:/cart";
        }

        getCart(session).updateQuantity(id, size, quantity);
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove/{id}")
    public String removeItem(@PathVariable Long id, @RequestParam(value = "size", defaultValue = "Free Size") String size, HttpSession session) {
        getCart(session).remove(id, size);
        return "redirect:/cart";
    }

    @PostMapping("/cart/clear")
    public String clearCart(HttpSession session) {
        getCart(session).clear();
        return "redirect:/cart";
    }

    @PostMapping("/cart/voucher/apply")
    public String applyVoucher(@RequestParam("code") String code,
                               @RequestParam(value = "redirect", required = false) String redirect,
                               HttpSession session,
                               RedirectAttributes attributes) {
        String redirectUrl = "redirect:/cart";
        if ("checkout".equals(redirect)) {
            redirectUrl = "redirect:/cart/checkout";
        }

        if (isStringEmpty(code)) {
            attributes.addFlashAttribute("message", "Vui lòng nhập mã giảm giá.");
            return redirectUrl;
        }

        Voucher voucher = voucherService.findByCode(code).orElse(null);
        if (voucher == null) {
            attributes.addFlashAttribute("message", "Mã giảm giá không tồn tại.");
            return redirectUrl;
        }

        Cart cart = getCart(session);
        if (!voucherService.isValid(voucher, cart.getTotalPrice())) {
            attributes.addFlashAttribute("message", "Mã giảm giá không hợp lệ (Hết hạn, hết lượt dùng hoặc chưa đủ đơn tối thiểu).");
            return redirectUrl;
        }

        cart.setVoucher(voucher);
        attributes.addFlashAttribute("message", "Áp dụng mã giảm giá thành công!");
        return redirectUrl;
    }

    @PostMapping("/cart/voucher/remove")
    public String removeVoucher(@RequestParam(value = "redirect", required = false) String redirect, HttpSession session, RedirectAttributes attributes) {
        Cart cart = getCart(session);
        cart.setVoucher(null);
        attributes.addFlashAttribute("message", "Đã hủy mã giảm giá.");

        if ("checkout".equals(redirect)) {
            return "redirect:/cart/checkout";
        }
        return "redirect:/cart";
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private boolean isStringEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    @GetMapping("/cart/fragment")
    public String getCartFragment(HttpSession session, Model model) {
        Cart cart = getCart(session);
        model.addAttribute("cartItems", cart.getItems());
        model.addAttribute("totalQuantity", cart.getTotalQuantity());
        model.addAttribute("totalPrice", cart.getTotalPrice());
        model.addAttribute("appliedVoucher", cart.getVoucher());
        model.addAttribute("discountAmount", cart.getDiscountAmount());
        model.addAttribute("totalPriceAfterDiscount", cart.getTotalPriceAfterDiscount());
        return "fragments/public-layout :: cart_drawer_content";
    }

    private Cart getCart(HttpSession session) {
        Object existing = session.getAttribute(CART_KEY);
        if (existing instanceof Cart cart) {
            return cart;
        }

        Cart newCart = new Cart();
        session.setAttribute(CART_KEY, newCart);
        return newCart;
    }
}
