package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Model.Review;
import com.example.DACKJ2EE.Model.ReviewStatus;
import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Repository.ProductRepository;
import com.example.DACKJ2EE.Repository.ReviewRepository;
import com.example.DACKJ2EE.Repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ReviewService {

    public record ReviewSubmitResult(Review review, boolean updated) {}

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmailService emailService;

    public ReviewSubmitResult addReview(Long userId, Long productId, int rating, String comment) {
        Optional<User> userOptional = userRepository.findById(userId);
        Optional<Product> productOptional = productRepository.findById(productId);

        if (userOptional.isEmpty() || productOptional.isEmpty()) {
            throw new IllegalArgumentException("User or Product not found");
        }

        User user = userOptional.get();
        Product product = productOptional.get();

        Review review = reviewRepository.findByUserIdAndProductId(userId, productId).orElse(null);
        boolean updated = review != null;

        if (!updated) {
            review = new Review();
            review.setUser(user);
            review.setProduct(product);
            review.setCreatedAt(LocalDateTime.now());
        }

        review.setRating(rating);
        review.setComment(comment);
        review.setStatus(ReviewStatus.PENDING);

        Review saved = reviewRepository.save(review);
        if (updated) {
            refreshProductRating(productId);
        }
        return new ReviewSubmitResult(saved, updated);
    }

    public List<Review> getReviewsByProduct(Long productId) {
        return reviewRepository.findByProductIdAndStatusOrderByCreatedAtDesc(productId, ReviewStatus.APPROVED);
    }

    public List<Review> getAllReviews() {
        return reviewRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Review> getReviewsByStatus(ReviewStatus status) {
        if (status == null) {
            return getAllReviews();
        }
        return reviewRepository.findByStatusOrderByCreatedAtDesc(status);
    }

    public boolean approveReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId).orElse(null);
        if (review == null) {
            return false;
        }

        ReviewStatus oldStatus = review.getStatus();
        review.setStatus(ReviewStatus.APPROVED);
        reviewRepository.save(review);
        refreshProductRating(review.getProduct().getId());

        if (oldStatus != ReviewStatus.APPROVED
                && review.getUser() != null
                && review.getUser().getEmail() != null
                && !review.getUser().getEmail().isBlank()) {
            emailService.sendReviewApprovedEmail(review.getUser().getEmail(), review);
        }
        return true;
    }

    public boolean hideReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId).orElse(null);
        if (review == null) {
            return false;
        }
        review.setStatus(ReviewStatus.HIDDEN);
        reviewRepository.save(review);
        refreshProductRating(review.getProduct().getId());
        return true;
    }

    public boolean deleteReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId).orElse(null);
        if (review == null) {
            return false;
        }

        Long productId = review.getProduct().getId();
        reviewRepository.delete(review);
        refreshProductRating(productId);
        return true;
    }

    private void refreshProductRating(Long productId) {
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            return;
        }

        long approvedCount = reviewRepository.countByProductIdAndStatus(productId, ReviewStatus.APPROVED);
        double avg = reviewRepository.findAverageRatingByProductIdAndStatus(productId, ReviewStatus.APPROVED);

        product.setReviewCount((int) approvedCount);
        product.setAverageRating(Math.round(avg * 10.0) / 10.0);
        productRepository.save(product);
    }
}
