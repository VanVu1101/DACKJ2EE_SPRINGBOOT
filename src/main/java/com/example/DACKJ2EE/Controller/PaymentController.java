package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Repository.OrderRepository;
import org.springframework.stereotype.Controller;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
@RequestMapping("/payment")
public class PaymentController {

    private final OrderRepository orderRepository;

    public PaymentController(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @GetMapping("/success")
    public String paymentSuccess(@RequestParam(required = false) Long orderId, Model model) {
        if (orderId != null) {
            Order order = orderRepository.findById(orderId).orElse(null);
            model.addAttribute("order", order);
        }
        return "payment/success";
    }
}
