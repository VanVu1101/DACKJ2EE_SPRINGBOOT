package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Repository.ReviewRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/reviews")
public class AdminReviewController {

    private final ReviewRepository reviewRepository;

    public AdminReviewController(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    @GetMapping
    public String listReviews(Model model) {
        model.addAttribute("reviews", reviewRepository.findAll());
        return "admin/reviews/list";
    }

    @GetMapping("/delete/{id}")
    public String deleteReview(@PathVariable Long id, RedirectAttributes attributes) {
        if (reviewRepository.existsById(id)) {
            reviewRepository.deleteById(id);
            attributes.addFlashAttribute("message", "Đã xóa đánh giá thành công.");
        } else {
            attributes.addFlashAttribute("error", "Không tìm thấy đánh giá.");
        }
        return "redirect:/admin/reviews";
    }
}

