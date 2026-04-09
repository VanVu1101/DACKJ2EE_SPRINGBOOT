package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Cart;
import com.example.DACKJ2EE.Model.CartItem;
import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Model.OrderDetail;
import com.example.DACKJ2EE.Model.OrderStatus;
import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Model.UserAddress;
import com.example.DACKJ2EE.Model.Voucher;
import com.example.DACKJ2EE.Repository.OrderRepository;
import com.example.DACKJ2EE.Service.EmailService;
import com.example.DACKJ2EE.Service.LoyaltyService;
import com.example.DACKJ2EE.Service.PayPalService;
import com.example.DACKJ2EE.Service.PaymentAuditService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Controller
public class CartController {

    private static final String CART_KEY = "CART";
    private static final String CHECKOUT_SELECTED_KEYS_SESSION_KEY = "CART_CHECKOUT_SELECTED_KEYS";

    private final ProductService productService;
    private final VoucherService voucherService;
    private final OrderRepository orderRepository;
    private final UserService userService;
    private final LoyaltyService loyaltyService;
    private final int maxItemQuantity;
    private final SimpMessagingTemplate messagingTemplate;
    private final EmailService emailService;
    private final com.example.DACKJ2EE.Service.UserAddressService userAddressService;
    private final PayPalService payPalService;
    private final PaymentAuditService paymentAuditService;

    public CartController(ProductService productService,
                          VoucherService voucherService,
                          OrderRepository orderRepository,
                          UserService userService,
                          LoyaltyService loyaltyService,
                          @Value("${app.cart.max-item-quantity:99}") int maxItemQuantity,
                          SimpMessagingTemplate messagingTemplate,
                          EmailService emailService,
                          com.example.DACKJ2EE.Service.UserAddressService userAddressService,
                          PayPalService payPalService,
                          PaymentAuditService paymentAuditService) {
        this.productService = productService;
        this.voucherService = voucherService;
        this.orderRepository = orderRepository;
        this.userService = userService;
        this.loyaltyService = loyaltyService;
        this.maxItemQuantity = maxItemQuantity;
        this.messagingTemplate = messagingTemplate;
        this.emailService = emailService;
        this.userAddressService = userAddressService;
        this.payPalService = payPalService;
        this.paymentAuditService = paymentAuditService;
    }

    @GetMapping("/cart")
    public String viewCart(HttpSession session, Model model, Principal principal) {
        Cart cart = getCart(session);
        addCartPricingModel(model, cart);
        addLoyaltyModel(model, cart, principal);
        model.addAttribute("availableVouchers", voucherService.findAllActiveVouchers());
        model.addAttribute("paypalConfigured", payPalService.isConfigured());
        return "cart/view";
    }

    @GetMapping("/cart/checkout")
    public String checkoutPage(HttpSession session, Model model, RedirectAttributes attributes, Principal principal) {
        Cart baseCart = getCart(session);
        Cart checkoutCart = getCheckoutCart(session, baseCart);
        if (checkoutCart.getItems().isEmpty()) {
            attributes.addFlashAttribute("message", "Gio hang dang trong, khong the dat hang.");
            return "redirect:/cart";
        }

        Order order = new Order();
        if (principal != null) {
            User user = userService.findByUsername(principal.getName()).orElse(null);
            if (user != null) {
                model.addAttribute("addresses", userAddressService.findByUsername(user.getUsername()));
                UserAddress defaultAddress = userAddressService.findDefaultAddress(user.getUsername()).orElse(null);
                if (defaultAddress != null) {
                    order.setCustomerName(defaultAddress.getRecipientName());
                    order.setPhone(defaultAddress.getPhone());
                    order.setAddress(defaultAddress.getAddressLine());
                } else {
                    order.setCustomerName(user.getFullName() != null ? user.getFullName() : user.getUsername());
                    order.setPhone(user.getPhone());
                    order.setAddress(user.getAddress());
                }
            }
        }

        model.addAttribute("order", order);
        addCartPricingModel(model, checkoutCart);
        addLoyaltyModel(model, checkoutCart, principal);
        model.addAttribute("checkoutPartial", isPartialCheckout(session, baseCart));
        model.addAttribute("availableVouchers", voucherService.findAllActiveVouchers());
        model.addAttribute("paypalConfigured", payPalService.isConfigured());
        return "cart/checkout";
    }

    @PostMapping("/cart/checkout-selected")
    public String checkoutSelected(@RequestParam(value = "selectedKeys", required = false) List<String> selectedKeys,
                                   HttpSession session,
                                   RedirectAttributes attributes) {
        Cart cart = getCart(session);
        storeSelectedCheckoutKeys(session, cart, selectedKeys);

        Cart checkoutCart = getCheckoutCart(session, cart);
        if (checkoutCart.getItems().isEmpty()) {
            attributes.addFlashAttribute("message", "Vui long chon it nhat 1 san pham de thanh toan.");
            return "redirect:/cart";
        }
        return "redirect:/cart/checkout";
    }

    @PostMapping("/cart/checkout")
    public String placeOrder(@ModelAttribute Order order,
                             HttpSession session,
                             Principal principal,
                             RedirectAttributes attributes) {
        Cart baseCart = getCart(session);
        Cart cart = getCheckoutCart(session, baseCart);
        if (cart.getItems().isEmpty()) {
            attributes.addFlashAttribute("message", "Gio hang dang trong, khong the dat hang.");
            return "redirect:/cart";
        }

        if (isBlank(order.getCustomerName()) || isBlank(order.getAddress()) || isBlank(order.getPhone())) {
            attributes.addFlashAttribute("message", "Vui long nhap day du ten, dia chi va so dien thoai.");
            return "redirect:/cart/checkout";
        }

        String username = null;
        User user = null;
        if (principal != null) {
            username = principal.getName();
            user = userService.findByUsername(username).orElse(null);
            order.setUser(user);
        }

        String paymentMethod = normalizePaymentMethod(order.getPaymentMethod());
        order.setPaymentMethod(paymentMethod);
        order.setTotal(cart.getTotalPrice());

        if (cart.getVoucher() != null) {
            var validation = voucherService.validate(cart.getVoucher(), cart.getTotalPrice(), username);
            if (!validation.valid()) {
                cart.setVoucher(null);
                attributes.addFlashAttribute("voucherError", validation.message());
                return "redirect:/cart/checkout";
            }
            order.setVoucherCode(cart.getVoucher().getCode());
            voucherService.incrementUsage(cart.getVoucher());
        }

        // Kiem tra lai diem loyalty o thoi diem submit de tranh du lieu session cu.
        if (user != null && cart.getLoyaltyPointsUsed() > 0) {
            int maxUsableNow = loyaltyService.calculateMaxUsablePoints(user, cart);
            if (cart.getLoyaltyPointsUsed() > maxUsableNow) {
                cart.clearLoyaltyDiscount();
                attributes.addFlashAttribute("loyaltyError", "Diem loyalty vua thay doi, vui long ap dung lai.");
                return "redirect:/cart/checkout";
            }
            order.setLoyaltyPointsUsed(cart.getLoyaltyPointsUsed());
            order.setLoyaltyDiscountAmount(cart.getLoyaltyDiscountAmount());
            user.setLoyaltyPoints(user.getLoyaltyPoints() - cart.getLoyaltyPointsUsed());
            userService.updateUser(user);
        }

        // Tong tien cuoi cùng sau voucher + loyalty.
        order.setTotal(cart.getTotalPriceAfterDiscount());

        // Create Order Details
        for (var item : cart.getItems()) {
            OrderDetail detail = new OrderDetail();
            detail.setOrder(order);
            detail.setProduct(item.getProduct());
            detail.setQuantity(item.getQuantity());
            detail.setPrice(item.getProduct().getPrice());
            detail.setSize(item.getSize());
            order.addOrderDetail(detail);

            // Tru ton kho ngay sau khi dat don.
            productService.reduceStock(item.getProduct().getId(), item.getQuantity());
        }

        order.setStatus(OrderStatus.PENDING);
        orderRepository.save(order);

        if (isPayPalPayment(paymentMethod)) {
            try {
                PayPalService.CreateOrderResult createOrderResult = payPalService.createApprovalUrl(order);
                order.setPaypalOrderId(createOrderResult.paypalOrderId());
                orderRepository.save(order);

                paymentAuditService.logPayPalEvent(
                        order,
                        "CREATE",
                        order.getPaypalOrderId(),
                        null,
                        "CREATED",
                        "Tao don PayPal thanh cong, cho nguoi dung phe duyet."
                );

                // Ghi lich su tru diem nhat quan voi cac phuong thuc thanh toan khac.
                loyaltyService.recordOrderRedeem(order);

                removePurchasedItems(baseCart, cart);
                clearCheckoutSelection(session);
                attributes.addFlashAttribute("message", "Da tao don hang va chuyen sang PayPal de thanh toan.");
                return "redirect:" + createOrderResult.approvalUrl();
            } catch (Exception e) {
                paymentAuditService.logPayPalEvent(
                        order,
                        "CREATE",
                        order.getPaypalOrderId(),
                        null,
                        "CREATE_FAILED",
                        e.getMessage()
                );
                rollbackPendingOrder(order);
                attributes.addFlashAttribute("message", "Khong the khoi tao thanh toan PayPal. Vui long thu lai.");
                String reason = e.getMessage() == null || e.getMessage().isBlank()
                        ? "Khoi tao giao dich PayPal that bai"
                        : e.getMessage();
                return "redirect:/payment/error?orderId=" + order.getId()
                        + "&reason="
                        + org.springframework.web.util.UriUtils.encode(reason, java.nio.charset.StandardCharsets.UTF_8);
            }
        }

        // Ghi lich su tru diem sau khi don da co ID.
        loyaltyService.recordOrderRedeem(order);

        removePurchasedItems(baseCart, cart);
        clearCheckoutSelection(session);

        try {
            messagingTemplate.convertAndSend("/topic/admin-notifications", "Có đơn hàng mới #" + order.getId() + " - " + order.getCustomerName());
        } catch (Exception e) {
            System.err.println("Failed to send WebSocket notification: " + e.getMessage());
        }

        if (order.getUser() != null && order.getUser().getEmail() != null && !order.getUser().getEmail().isEmpty()) {
            emailService.sendOrderConfirmation(order.getUser().getEmail(), order);
        }

        attributes.addFlashAttribute("message", "Đặt hàng thành công!");
        return "redirect:/payment/success?orderId=" + order.getId();
    }

    @PostMapping("/cart/loyalty/apply")
    public String applyLoyaltyPoints(@RequestParam("points") int points,
                                     @RequestParam(value = "redirect", required = false) String redirect,
                                     HttpSession session,
                                     Principal principal,
                                     RedirectAttributes attributes) {
        String redirectUrl = "checkout".equals(redirect) ? "redirect:/cart/checkout" : "redirect:/cart";
        if (principal == null) {
            attributes.addFlashAttribute("loyaltyError", "Vui long dang nhap de su dung diem loyalty.");
            return redirectUrl;
        }

        User user = userService.findByUsername(principal.getName()).orElse(null);
        Cart cart = getCart(session);
        if (user == null) {
            attributes.addFlashAttribute("loyaltyError", "Khong tim thay thong tin tai khoan.");
            return redirectUrl;
        }

        LoyaltyService.RedeemResult result = loyaltyService.applyPointsToCart(user, cart, points);
        if (result.success()) {
            attributes.addFlashAttribute("loyaltySuccess", result.message());
        } else {
            attributes.addFlashAttribute("loyaltyError", result.message());
        }
        return redirectUrl;
    }

    @PostMapping("/cart/loyalty/remove")
    public String removeLoyaltyPoints(@RequestParam(value = "redirect", required = false) String redirect,
                                      HttpSession session,
                                      RedirectAttributes attributes) {
        getCart(session).clearLoyaltyDiscount();
        attributes.addFlashAttribute("loyaltySuccess", "Da huy doi diem loyalty.");
        return "checkout".equals(redirect) ? "redirect:/cart/checkout" : "redirect:/cart";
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
            attributes.addFlashAttribute("message", "Số lượng vượt quá tồn kho. Tối đa có thể mua: " + maxAllowed + ".");
            return "redirect:/product/" + id;
        }

        cart.addProduct(product, safeQuantity, size);
        attributes.addFlashAttribute("message", "Đã thêm sản phẩm vào giỏ hàng!");
        return resolveCartRedirect(redirect);
    }

    @RequestMapping(value = "/cart/update/{id}", method = {RequestMethod.POST, RequestMethod.GET})
    public String updateCartItem(@PathVariable Long id,
                                 @RequestParam(value = "quantity", defaultValue = "1") int quantity,
                                 @RequestParam(value = "size", required = false) String size,
                                 @RequestParam(value = "redirect", required = false) String redirect,
                                 @RequestParam(value = "selectedKeys", required = false) List<String> selectedKeys,
                                 HttpSession session,
                                 RedirectAttributes attributes) {
        Cart cart = getCart(session);
        storeSelectedCheckoutKeys(session, cart, selectedKeys);

        String normalizedSize = (size == null || size.isBlank()) ? "Free Size" : size;

        Product product = productService.getProductById(id).orElse(null);
        if (product == null) {
            cart.remove(id, normalizedSize);
            attributes.addFlashAttribute("message", "Sản phẩm không còn tồn tại. Đã xoá khỏi giỏ hàng.");
            return resolveCartRedirect(redirect);
        }

        int maxAllowed = Math.min(maxItemQuantity, Math.max(product.getQuantity(), 0));
        if (maxAllowed <= 0) {
            cart.remove(id, normalizedSize);
            attributes.addFlashAttribute("message", "Sản phẩm đã hết hàng và đã được xoá khỏi giỏ.");
            return resolveCartRedirect(redirect);
        }

        int safeQuantity = Math.max(1, quantity);
        if (safeQuantity > maxAllowed) {
            safeQuantity = maxAllowed;
            attributes.addFlashAttribute("message", "Số lượng vượt tồn kho, hệ thống đã chỉnh về mức tối đa: " + maxAllowed + ".");
        }

        cart.updateQuantity(id, normalizedSize, safeQuantity);
        return resolveCartRedirect(redirect);
    }

    @RequestMapping(value = "/cart/remove/{id}", method = {RequestMethod.POST, RequestMethod.GET})
    public String removeFromCart(@PathVariable Long id,
                                 @RequestParam(value = "size", required = false) String size,
                                 @RequestParam(value = "redirect", required = false) String redirect,
                                 @RequestParam(value = "selectedKeys", required = false) List<String> selectedKeys,
                                 HttpSession session,
                                 RedirectAttributes attributes) {
        Cart cart = getCart(session);
        storeSelectedCheckoutKeys(session, cart, selectedKeys);
        cart.remove(id, size == null || size.isBlank() ? "Free Size" : size);
        attributes.addFlashAttribute("message", "Đã xoá sản phẩm khỏi giỏ hàng.");
        return resolveCartRedirect(redirect);
    }

    @GetMapping("/cart/clear")
    public String clearCart(HttpSession session) {
        session.removeAttribute(CART_KEY);
        return "redirect:/cart";
    }

    @PostMapping("/cart/voucher/apply")
    public String applyVoucher(@RequestParam("code") String code,
                               @RequestParam(value = "redirect", required = false) String redirect,
                               HttpSession session,
                               Principal principal,
                               RedirectAttributes attributes) {
        Cart cart = getCart(session);
        Voucher voucher = voucherService.findByCode(code).orElse(null);
        String redirectUrl = "checkout".equals(redirect) ? "redirect:/cart/checkout" : "redirect:/cart";

        if (voucher == null) {
            attributes.addFlashAttribute("voucherError", "Mã giảm giá không tồn tại.");
            return redirectUrl;
        }

        String username = principal != null ? principal.getName() : null;
        var validation = voucherService.validate(voucher, cart.getTotalPrice(), username);
        if (!validation.valid()) {
            attributes.addFlashAttribute("voucherError", validation.message());
            return redirectUrl;
        }

        cart.setVoucher(voucher);
        attributes.addFlashAttribute("voucherSuccess", validation.message());
        return redirectUrl;
    }

    @PostMapping("/cart/voucher/remove")
    public String removeVoucher(@RequestParam(value = "redirect", required = false) String redirect, HttpSession session, RedirectAttributes attributes) {
        Cart cart = getCart(session);
        cart.setVoucher(null);
        attributes.addFlashAttribute("voucherSuccess", "Da huy ma giam gia.");

        if ("checkout".equals(redirect)) {
            return "redirect:/cart/checkout";
        }
        return "redirect:/cart";
    }

    @GetMapping("/cart/fragment")
    public String getCartFragment(HttpSession session, Model model, Principal principal) {
        Cart cart = getCart(session);
        addCartPricingModel(model, cart);
        addLoyaltyModel(model, cart, principal);
        addDrawerModel(model, session, cart);
        return "fragments/public-layout :: cart_drawer_content";
    }

    // Ham dung chung de dong bo model tong tien tren moi man hinh gio hang.
    private void addCartPricingModel(Model model, Cart cart) {
        model.addAttribute("cartItems", cart.getItems());
        model.addAttribute("totalQuantity", cart.getTotalQuantity());
        model.addAttribute("totalPrice", cart.getTotalPrice());
        model.addAttribute("appliedVoucher", cart.getVoucher());
        model.addAttribute("discountAmount", cart.getDiscountAmount());
        model.addAttribute("loyaltyPointsUsed", cart.getLoyaltyPointsUsed());
        model.addAttribute("loyaltyDiscountAmount", cart.getLoyaltyDiscountAmount());
        model.addAttribute("totalDiscountAmount", cart.getTotalDiscountAmount());
        model.addAttribute("totalPriceAfterDiscount", cart.getTotalPriceAfterDiscount());
    }

    // Ham dung chung de do du lieu loyalty vao trang cart/checkout.
    private void addLoyaltyModel(Model model, Cart cart, Principal principal) {
        if (principal == null) {
            model.addAttribute("userLoyaltyPoints", 0);
            model.addAttribute("userMemberTier", null);
            model.addAttribute("maxRedeemablePoints", 0);
            model.addAttribute("estimatedEarnPoints", loyaltyService.estimateEarnPoints(cart.getTotalPriceAfterDiscount()));
            return;
        }

        User user = userService.findByUsername(principal.getName()).orElse(null);
        if (user == null) {
            model.addAttribute("userLoyaltyPoints", 0);
            model.addAttribute("userMemberTier", null);
            model.addAttribute("maxRedeemablePoints", 0);
            model.addAttribute("estimatedEarnPoints", loyaltyService.estimateEarnPoints(cart.getTotalPriceAfterDiscount()));
            return;
        }

        model.addAttribute("userLoyaltyPoints", user.getLoyaltyPoints());
        model.addAttribute("userMemberTier", user.getMemberTier());
        model.addAttribute("maxRedeemablePoints", loyaltyService.calculateMaxUsablePoints(user, cart));
        model.addAttribute("estimatedEarnPoints", loyaltyService.estimateEarnPoints(cart.getTotalPriceAfterDiscount(), user.getMemberTier()));
    }

    private void rollbackPendingOrder(Order order) {
        for (OrderDetail detail : order.getOrderDetails()) {
            productService.increaseStock(detail.getProduct().getId(), detail.getQuantity());
        }

        if (order.getVoucherCode() != null && !order.getVoucherCode().isBlank()) {
            voucherService.findByCode(order.getVoucherCode()).ifPresent(voucherService::decrementUsage);
        }

        OrderStatus oldStatus = order.getStatus();
        order.setStatus(OrderStatus.CANCELLED);
        loyaltyService.handleOrderStatusChanged(order, oldStatus, OrderStatus.CANCELLED);
        orderRepository.save(order);
    }

    private String normalizePaymentMethod(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isBlank()) {
            return "COD";
        }
        return paymentMethod.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isPayPalPayment(String paymentMethod) {
        return "PAYPAL".equalsIgnoreCase(paymentMethod);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String resolveCartRedirect(String redirect) {
        if (redirect == null || redirect.isBlank()) {
            return "redirect:/cart";
        }

        String candidate = redirect.trim();
        // Only allow app-internal absolute paths to prevent open redirect.
        if (candidate.startsWith("/") && !candidate.startsWith("//") && !candidate.contains("://")) {
            return "redirect:" + candidate;
        }
        return "redirect:/cart";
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

    private Cart getCheckoutCart(HttpSession session, Cart baseCart) {
        Set<String> selectedKeys = getSelectedCheckoutKeys(session, baseCart);
        if (selectedKeys.isEmpty()) {
            return baseCart;
        }

        Cart checkoutCart = new Cart();
        for (CartItem item : baseCart.getItems()) {
            String key = buildItemKey(item);
            if (selectedKeys.contains(key)) {
                checkoutCart.addProduct(item.getProduct(), item.getQuantity(), item.getSize());
            }
        }
        return checkoutCart;
    }

    private boolean isPartialCheckout(HttpSession session, Cart baseCart) {
        Set<String> selectedKeys = getSelectedCheckoutKeys(session, baseCart);
        if (selectedKeys.isEmpty()) {
            return false;
        }
        return selectedKeys.size() < toDrawerItems(baseCart).size();
    }

    private Set<String> getSelectedCheckoutKeys(HttpSession session, Cart cart) {
        Object raw = session.getAttribute(CHECKOUT_SELECTED_KEYS_SESSION_KEY);
        if (!(raw instanceof Set<?> rawSet)) {
            return Set.of();
        }

        List<String> values = new ArrayList<>();
        for (Object v : rawSet) {
            if (v instanceof String s) {
                values.add(s);
            }
        }

        Set<String> sanitized = sanitizeSelectedKeys(cart, values);
        if (sanitized.isEmpty()) {
            session.removeAttribute(CHECKOUT_SELECTED_KEYS_SESSION_KEY);
            return Set.of();
        }
        session.setAttribute(CHECKOUT_SELECTED_KEYS_SESSION_KEY, sanitized);
        return sanitized;
    }

    private void storeSelectedCheckoutKeys(HttpSession session, Cart cart, Collection<String> selectedKeys) {
        Set<String> sanitized = sanitizeSelectedKeys(cart, selectedKeys);
        if (sanitized.isEmpty()) {
            session.removeAttribute(CHECKOUT_SELECTED_KEYS_SESSION_KEY);
            return;
        }
        session.setAttribute(CHECKOUT_SELECTED_KEYS_SESSION_KEY, sanitized);
    }

    private Set<String> sanitizeSelectedKeys(Cart cart, Collection<String> selectedKeys) {
        if (selectedKeys == null || selectedKeys.isEmpty()) {
            return Set.of();
        }

        Set<String> availableKeys = new LinkedHashSet<>();
        for (CartItem item : cart.getItems()) {
            availableKeys.add(buildItemKey(item));
        }

        Set<String> sanitized = new LinkedHashSet<>();
        for (String key : selectedKeys) {
            if (key == null || key.isBlank()) {
                continue;
            }
            String normalized = key.trim();
            if (availableKeys.contains(normalized)) {
                sanitized.add(normalized);
            }
        }
        return sanitized;
    }

    private void clearCheckoutSelection(HttpSession session) {
        session.removeAttribute(CHECKOUT_SELECTED_KEYS_SESSION_KEY);
    }

    private void removePurchasedItems(Cart baseCart, Cart purchasedCart) {
        List<CartItem> purchasedItems = new ArrayList<>(purchasedCart.getItems());
        for (CartItem item : purchasedItems) {
            baseCart.remove(item.getProduct().getId(), item.getSize());
        }

        if (baseCart.getItems().isEmpty()) {
            baseCart.clear();
        }
    }

    private String buildItemKey(CartItem item) {
        if (item == null || item.getProduct() == null || item.getProduct().getId() == null) {
            return "";
        }
        String normalizedSize = (item.getSize() == null || item.getSize().isBlank()) ? "Free Size" : item.getSize();
        return item.getProduct().getId() + "_" + normalizedSize;
    }

    private record DrawerCartItem(String key, CartItem item) {}

    private void addDrawerModel(Model model, HttpSession session, Cart cart) {
        List<DrawerCartItem> drawerItems = toDrawerItems(cart);
        Map<String, List<DrawerCartItem>> groupedCartItems = new LinkedHashMap<>();
        for (DrawerCartItem entry : drawerItems) {
            String categoryName = "Khac";
            if (entry.item().getProduct() != null
                    && entry.item().getProduct().getCategory() != null
                    && entry.item().getProduct().getCategory().getName() != null
                    && !entry.item().getProduct().getCategory().getName().isBlank()) {
                categoryName = entry.item().getProduct().getCategory().getName();
            }
            groupedCartItems.computeIfAbsent(categoryName, k -> new ArrayList<>()).add(entry);
        }

        Set<String> selectedCheckoutKeys = getSelectedCheckoutKeys(session, cart);
        model.addAttribute("groupedCartItems", groupedCartItems);
        model.addAttribute("selectedCheckoutKeys", selectedCheckoutKeys);
        model.addAttribute("sameCategorySuggestions", findSameCategorySuggestions(cart, 6));
        model.addAttribute("bestSellingSuggestions", findBestSellingSuggestions(cart, 6));
    }

    private List<DrawerCartItem> toDrawerItems(Cart cart) {
        List<DrawerCartItem> result = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            result.add(new DrawerCartItem(buildItemKey(item), item));
        }
        return result;
    }

    private List<Product> findSameCategorySuggestions(Cart cart, int limit) {
        Set<Long> cartProductIds = new LinkedHashSet<>();
        Set<Long> cartCategoryIds = new LinkedHashSet<>();
        for (CartItem item : cart.getItems()) {
            if (item.getProduct() == null || item.getProduct().getId() == null) {
                continue;
            }
            cartProductIds.add(item.getProduct().getId());
            if (item.getProduct().getCategory() != null && item.getProduct().getCategory().getId() != null) {
                cartCategoryIds.add(item.getProduct().getCategory().getId());
            }
        }

        return productService.getAllProducts().stream()
                .filter(p -> p.getId() != null && !cartProductIds.contains(p.getId()))
                .filter(p -> p.getQuantity() > 0)
                .filter(p -> p.getCategory() != null && p.getCategory().getId() != null && cartCategoryIds.contains(p.getCategory().getId()))
                .sorted(Comparator.comparingInt(Product::getSoldCount).reversed().thenComparing(Product::getId, Comparator.reverseOrder()))
                .limit(Math.max(1, limit))
                .toList();
    }

    private List<Product> findBestSellingSuggestions(Cart cart, int limit) {
        Set<Long> cartProductIds = new LinkedHashSet<>();
        for (CartItem item : cart.getItems()) {
            if (item.getProduct() != null && item.getProduct().getId() != null) {
                cartProductIds.add(item.getProduct().getId());
            }
        }

        return productService.getAllProducts().stream()
                .filter(p -> p.getId() != null && !cartProductIds.contains(p.getId()))
                .filter(p -> p.getQuantity() > 0)
                .sorted(Comparator.comparingInt(Product::getSoldCount).reversed().thenComparing(Product::getId, Comparator.reverseOrder()))
                .limit(Math.max(1, limit))
                .toList();
    }
}
