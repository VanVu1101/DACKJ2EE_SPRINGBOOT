package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Model.Review;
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

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    public Review addReview(Long userId, Long productId, int rating, String comment) {
        Optional<User> userOptional = userRepository.findById(userId);
        Optional<Product> productOptional = productRepository.findById(productId);

        if (userOptional.isPresent() && productOptional.isPresent()) {
            Review review = new Review();
            review.setUser(userOptional.get());
            review.setProduct(productOptional.get());
            review.setRating(rating);
            review.setComment(comment);
            review.setCreatedAt(LocalDateTime.now());
            Review savedReview = reviewRepository.save(review);

            // Update product statistics
            Product product = productOptional.get();
            int currentCount = product.getReviewCount();
            double newAverage = (product.getAverageRating() * currentCount + rating) / (currentCount + 1);

            product.setReviewCount(currentCount + 1);
            product.setAverageRating(Math.round(newAverage * 10.0) / 10.0); // Round to 1 decimal place
            productRepository.save(product);

            return savedReview;
        } else {
            throw new IllegalArgumentException("User or Product not found");
        }
    }

    public List<Review> getReviewsByProduct(Long productId) {
        return reviewRepository.findByProductId(productId);
    }
}
