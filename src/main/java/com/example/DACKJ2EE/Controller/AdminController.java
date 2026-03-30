package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Model.OrderStatus;
import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Repository.OrderRepository;
import com.example.DACKJ2EE.Repository.ProductRepository;
import com.example.DACKJ2EE.Repository.ReviewRepository;
import com.example.DACKJ2EE.Repository.UserRepository;
import com.example.DACKJ2EE.Repository.OrderDetailRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class AdminController {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final OrderDetailRepository orderDetailRepository;

    public AdminController(ProductRepository productRepository,
                           OrderRepository orderRepository,
                           UserRepository userRepository,
                           ReviewRepository reviewRepository,
                           OrderDetailRepository orderDetailRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.orderDetailRepository = orderDetailRepository;
    }

    @GetMapping("/admin")
    public String adminDashboard(Model model) {
        long productCount = productRepository.count();
        long orderCount = orderRepository.count();
        long userCount = userRepository.count();
        long reviewCount = reviewRepository.count();

        List<Order> allOrders = orderRepository.findAll();

        double totalRevenue = allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED)
                .mapToDouble(Order::getTotal)
                .sum();

        // Calculate revenue for last 7 days
        Map<LocalDate, Double> revenueMap = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        for (int i = 6; i >= 0; i--) {
            revenueMap.put(today.minusDays(i), 0.0);
        }

        allOrders.stream()
                .filter(o -> o.getStatus() == OrderStatus.COMPLETED && o.getCreatedAt() != null)
                .forEach(o -> {
                    LocalDate date = o.getCreatedAt().toLocalDate();
                    if (revenueMap.containsKey(date)) {
                        revenueMap.put(date, revenueMap.get(date) + o.getTotal());
                    }
                });

        List<String> dates = revenueMap.keySet().stream()
                .map(date -> date.format(DateTimeFormatter.ofPattern("dd/MM")))
                .collect(Collectors.toList());
        List<Double> revenues = new ArrayList<>(revenueMap.values());

        // Get recent orders (top 5)
        List<Order> recentOrders = allOrders.stream()
                .filter(o -> o.getCreatedAt() != null)
                .sorted(Comparator.comparing(Order::getCreatedAt).reversed())
                .limit(5)
                .collect(Collectors.toList());

        model.addAttribute("productCount", productCount);
        model.addAttribute("orderCount", orderCount);
        model.addAttribute("userCount", userCount);
        model.addAttribute("reviewCount", reviewCount);
        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("chartDates", dates);
        model.addAttribute("chartRevenues", revenues);
        model.addAttribute("recentOrders", recentOrders);

        // --- NEW CHARTS DATA ---

        // 1. Order Status Pie Chart
        List<Object[]> statusStats = orderRepository.countOrdersByStatus();
        List<String> statusLabels = new ArrayList<>();
        List<Long> statusData = new ArrayList<>();
        for (Object[] row : statusStats) {
            statusLabels.add(row[0].toString());
            statusData.add((Long) row[1]);
        }
        model.addAttribute("statusLabels", statusLabels);
        model.addAttribute("statusData", statusData);

        // 2. Top 5 Best Selling Products Bar Chart
        List<Object[]> topProducts = orderDetailRepository.findTopSellingProducts(PageRequest.of(0, 5));
        List<String> productLabels = new ArrayList<>();
        List<Long> productData = new ArrayList<>();
        for (Object[] row : topProducts) {
            Product p = (Product) row[0];
            productLabels.add(p.getName());
            productData.add((Long) row[1]);
        }
        model.addAttribute("productLabels", productLabels);
        model.addAttribute("productData", productData);

        // 3. Revenue by Category Bar Chart
        List<Object[]> revenueByCategory = orderDetailRepository.findRevenueByCategory();
        List<String> categoryLabels = new ArrayList<>();
        List<Double> categoryData = new ArrayList<>();
        for (Object[] row : revenueByCategory) {
            categoryLabels.add((String) row[0]);
            categoryData.add((Double) row[1]);
        }
        model.addAttribute("categoryLabels", categoryLabels);
        model.addAttribute("categoryData", categoryData);

        return "admin/dashboard";
    }
}
