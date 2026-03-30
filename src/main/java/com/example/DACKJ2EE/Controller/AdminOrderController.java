package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Model.OrderStatus;
import com.example.DACKJ2EE.Repository.OrderRepository;
import com.example.DACKJ2EE.Service.EmailService;
import com.example.DACKJ2EE.Service.OrderExcelExporter;
import com.example.DACKJ2EE.Service.ProductService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/admin/orders")
public class AdminOrderController {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final EmailService emailService;

    public AdminOrderController(OrderRepository orderRepository, ProductService productService, EmailService emailService) {
        this.orderRepository = orderRepository;
        this.productService = productService;
        this.emailService = emailService;
    }

    @GetMapping({"", "/"})
    public String listOrders(Model model) {
        List<Order> orders = orderRepository.findAll().stream()
                .sorted(Comparator.comparing(Order::getId, Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .toList();
        model.addAttribute("orders", orders);
        model.addAttribute("statuses", Arrays.asList(OrderStatus.values()));
        return "admin/orders/list";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam("status") OrderStatus status,
                               RedirectAttributes attributes) {
        Order order = orderRepository.findById(id).orElse(null);
        if (order == null) {
            attributes.addFlashAttribute("message", "Khong tim thay don hang can cap nhat!");
            return "redirect:/admin/orders";
        }

        // Handle stock restoration if cancelling
        OrderStatus oldStatus = order.getStatus();

        if (status == OrderStatus.CANCELLED && oldStatus != OrderStatus.CANCELLED) {
            for (var detail : order.getOrderDetails()) {
                productService.increaseStock(detail.getProduct().getId(), detail.getQuantity());
            }
        }

        // Handle sold count
        if (status == OrderStatus.COMPLETED && oldStatus != OrderStatus.COMPLETED) {
            for (var detail : order.getOrderDetails()) {
                productService.updateSoldCount(detail.getProduct().getId(), detail.getQuantity());
            }
        } else if (oldStatus == OrderStatus.COMPLETED && status != OrderStatus.COMPLETED) {
            for (var detail : order.getOrderDetails()) {
                productService.updateSoldCount(detail.getProduct().getId(), -detail.getQuantity());
            }
        }

        order.setStatus(status);
        orderRepository.save(order);

        // Send status update email if user has email
        if (order.getUser() != null && order.getUser().getEmail() != null && !order.getUser().getEmail().isEmpty()) {
            emailService.sendOrderStatusUpdate(order.getUser().getEmail(), order);
        }

        attributes.addFlashAttribute("message", "Cap nhat trang thai don hang thanh cong!");
        return "redirect:/admin/orders";
    }

    @GetMapping("/export/excel")
    public void exportToExcel(HttpServletResponse response) throws IOException {
        response.setContentType("application/octet-stream");
        String headerKey = "Content-Disposition";
        String headerValue = "attachment; filename=orders.xlsx";
        response.setHeader(headerKey, headerValue);

        List<Order> listOrders = orderRepository.findAll(Sort.by("id").descending());

        OrderExcelExporter excelExporter = new OrderExcelExporter(listOrders);
        excelExporter.export(response);
    }
}
