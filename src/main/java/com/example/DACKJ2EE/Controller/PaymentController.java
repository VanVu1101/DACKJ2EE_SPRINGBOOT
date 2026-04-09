package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Model.OrderDetail;
import com.example.DACKJ2EE.Model.OrderStatus;
import com.example.DACKJ2EE.Repository.OrderRepository;
import com.example.DACKJ2EE.Service.EmailService;
import com.example.DACKJ2EE.Service.LoyaltyService;
import com.example.DACKJ2EE.Service.PayPalService;
import com.example.DACKJ2EE.Service.PaymentAuditService;
import com.example.DACKJ2EE.Service.ProductService;
import com.example.DACKJ2EE.Service.VoucherService;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/payment")
public class PaymentController {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final LoyaltyService loyaltyService;
    private final VoucherService voucherService;
    private final PayPalService payPalService;
    private final PaymentAuditService paymentAuditService;
    private final EmailService emailService;
    private final SimpMessagingTemplate messagingTemplate;

    public PaymentController(OrderRepository orderRepository,
                             ProductService productService,
                             LoyaltyService loyaltyService,
                             VoucherService voucherService,
                             PayPalService payPalService,
                             PaymentAuditService paymentAuditService,
                             EmailService emailService,
                             SimpMessagingTemplate messagingTemplate) {
        this.orderRepository = orderRepository;
        this.productService = productService;
        this.loyaltyService = loyaltyService;
        this.voucherService = voucherService;
        this.payPalService = payPalService;
        this.paymentAuditService = paymentAuditService;
        this.emailService = emailService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping("/success")
    public String paymentSuccess(@RequestParam(required = false) Long orderId, Model model) {
        if (orderId != null) {
            Order order = orderRepository.findById(orderId).orElse(null);
            model.addAttribute("order", order);
        }
        return "payment/success";
    }

    @RequestMapping(value = "/paypal/success", method = {RequestMethod.GET, RequestMethod.POST})
    public String paypalSuccess(@RequestParam(required = false) Long orderId,
                                @RequestParam(required = false) String token,
                                @RequestParam(required = false) String payerId,
                                Model model,
                                RedirectAttributes attributes) {
        Order order = resolvePayPalOrder(orderId, token);
        if (order == null) {
            return redirectError(attributes, orderId, token, "Khong tim thay don hang de xac nhan thanh toan PayPal.");
        }

        if (!isPayPalPayment(order.getPaymentMethod())) {
            paymentAuditService.logPayPalEvent(order, "CALLBACK", order.getPaypalOrderId(), token, "INVALID_METHOD", "Don hang khong su dung PayPal.");
            return redirectError(attributes, orderId != null ? orderId : order.getId(), token, "Don hang nay khong su dung PayPal.");
        }

        if (isBlank(token)) {
            paymentAuditService.logPayPalEvent(order, "CALLBACK", order.getPaypalOrderId(), null, "MISSING_TOKEN", "Callback PayPal thieu token.");
            return redirectError(attributes, order.getId(), token, "Thieu token xac nhan PayPal.");
        }

        if (order.getPaypalOrderId() == null || order.getPaypalOrderId().isBlank()) {
            paymentAuditService.logPayPalEvent(order, "CALLBACK", null, token, "MISSING_PAYPAL_ORDER_ID", "Order chua luu paypalOrderId.");
            return redirectError(attributes, order.getId(), token, "Don hang chua co thong tin paypalOrderId.");
        }

        if (!order.getPaypalOrderId().equals(token)) {
            paymentAuditService.logPayPalEvent(order, "CALLBACK", order.getPaypalOrderId(), token, "TOKEN_MISMATCH", "Token callback khong khop paypalOrderId da luu.");
            return redirectError(attributes, order.getId(), token, "Token callback khong khop giao dich PayPal da tao.");
        }

        if (order.getStatus() != OrderStatus.PROCESSING) {
            try {
                payPalService.captureOrder(order.getPaypalOrderId());
            } catch (Exception e) {
                paymentAuditService.logPayPalEvent(order, "CAPTURE", order.getPaypalOrderId(), token, "CAPTURE_FAILED", e.getMessage());
                return redirectError(attributes, order.getId(), token, "Thanh toan PayPal chua hoan tat: " + e.getMessage());
            }

            order.setStatus(OrderStatus.PROCESSING);
            orderRepository.save(order);

            // Ghi lich su tru diem khi thanh toan da duoc PayPal xac nhan.
            loyaltyService.recordOrderRedeem(order);
            paymentAuditService.logPayPalEvent(order, "CAPTURE", order.getPaypalOrderId(), token, payerId != null ? payerId : "CAPTURED", "Capture PayPal thanh cong.");

            if (order.getUser() != null && order.getUser().getEmail() != null && !order.getUser().getEmail().isEmpty()) {
                emailService.sendOrderConfirmation(order.getUser().getEmail(), order);
            }

            try {
                messagingTemplate.convertAndSend("/topic/admin-notifications", "Có đơn hàng PayPal mới #" + order.getId() + " - " + order.getCustomerName());
            } catch (Exception e) {
                System.err.println("Failed to send WebSocket notification: " + e.getMessage());
            }

            attributes.addFlashAttribute("message", "Thanh toan PayPal thanh cong!");
        } else {
            paymentAuditService.logPayPalEvent(order, "CAPTURE", order.getPaypalOrderId(), token, "ALREADY_CAPTURED", "Bo qua callback trung lap vi don da PROCESSING.");
        }

        model.addAttribute("order", order);
        return "payment/success";
    }

    @RequestMapping(value = "/paypal/cancel", method = {RequestMethod.GET, RequestMethod.POST})
    public String paypalCancel(@RequestParam(required = false) Long orderId,
                               @RequestParam(required = false) String token,
                               RedirectAttributes attributes) {
        Order order = resolvePayPalOrder(orderId, token);
        if (order == null) {
            return redirectError(attributes, orderId, token, "Khong tim thay don hang can huy.");
        }

        paymentAuditService.logPayPalEvent(order, "CANCEL", order.getPaypalOrderId(), token, "CANCEL_REQUESTED", "Nguoi dung huy thanh toan tren PayPal.");

        if (order.getStatus() != OrderStatus.CANCELLED) {
            rollbackOrder(order);
        }

        attributes.addFlashAttribute("message", "Ban da huy thanh toan PayPal. Don hang da duoc hoan tac.");
        return "redirect:/orders/" + order.getId();
    }

    @RequestMapping(value = "/error", method = {RequestMethod.GET, RequestMethod.POST})
    public String paymentError(@RequestParam(required = false) Long orderId,
                               @RequestParam(required = false) String reason,
                               Model model) {
        if (orderId != null) {
            model.addAttribute("order", orderRepository.findById(orderId).orElse(null));
        }
        model.addAttribute("reason", reason != null && !reason.isBlank() ? reason : "Giao dich thanh toan gap loi. Vui long thu lai.");
        return "payment/error";
    }

    private Order resolvePayPalOrder(Long orderId, String token) {
        if (orderId != null) {
            Order order = orderRepository.findById(orderId).orElse(null);
            if (order != null) {
                return order;
            }
        }
        if (token != null && !token.isBlank()) {
            return orderRepository.findByPaypalOrderId(token).orElse(null);
        }
        return null;
    }

    private void rollbackOrder(Order order) {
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
        paymentAuditService.logPayPalEvent(order, "ROLLBACK", order.getPaypalOrderId(), null, "CANCELLED", "Da rollback don hang PayPal ve CANCELLED.");
    }

    private String redirectError(RedirectAttributes attributes, Long orderId, String token, String reason) {
        attributes.addFlashAttribute("message", reason);
        String safeReason = reason == null ? "Loi thanh toan" : reason;
        Long resolvedOrderId = orderId;
        if (resolvedOrderId == null && token != null && !token.isBlank()) {
            Order order = orderRepository.findByPaypalOrderId(token).orElse(null);
            resolvedOrderId = order != null ? order.getId() : null;
        }
        return "redirect:/payment/error?orderId=" + (resolvedOrderId == null ? "" : resolvedOrderId) + "&reason=" + org.springframework.web.util.UriUtils.encode(safeReason, java.nio.charset.StandardCharsets.UTF_8);
    }

    private boolean isPayPalPayment(String paymentMethod) {
        return paymentMethod != null && paymentMethod.trim().equalsIgnoreCase("PAYPAL");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
