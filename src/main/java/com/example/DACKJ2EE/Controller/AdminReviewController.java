package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.ReviewStatus;
import com.example.DACKJ2EE.Service.ReviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/reviews")
public class AdminReviewController {

    private final ReviewService reviewService;

    public AdminReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public String listReviews(@RequestParam(value = "status", required = false) String status, Model model) {
        ReviewStatus selectedStatus = null;
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            try {
                selectedStatus = ReviewStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException ignored) {
                selectedStatus = null;
            }
        }

        model.addAttribute("reviews", reviewService.getReviewsByStatus(selectedStatus));
        model.addAttribute("statuses", ReviewStatus.values());
        model.addAttribute("selectedStatus", selectedStatus != null ? selectedStatus.name() : "ALL");
        return "admin/reviews/list";
    }

    @PostMapping("/approve/{id}")
    public String approveReview(@PathVariable Long id, RedirectAttributes attributes) {
        if (reviewService.approveReview(id)) {
            attributes.addFlashAttribute("message", "Đã duyệt đánh giá thành công.");
        } else {
            attributes.addFlashAttribute("error", "Không tìm thấy đánh giá.");
        }
        return "redirect:/admin/reviews";
    }

    @PostMapping("/hide/{id}")
    public String hideReview(@PathVariable Long id, RedirectAttributes attributes) {
        if (reviewService.hideReview(id)) {
            attributes.addFlashAttribute("message", "Đã ẩn đánh giá.");
        } else {
            attributes.addFlashAttribute("error", "Không tìm thấy đánh giá.");
        }
        return "redirect:/admin/reviews";
    }

    @PostMapping("/delete/{id}")
    public String deleteReview(@PathVariable Long id, RedirectAttributes attributes) {
        if (reviewService.deleteReview(id)) {
            attributes.addFlashAttribute("message", "Đã xóa đánh giá thành công.");
        } else {
            attributes.addFlashAttribute("error", "Không tìm thấy đánh giá.");
        }
        return "redirect:/admin/reviews";
    }
}
