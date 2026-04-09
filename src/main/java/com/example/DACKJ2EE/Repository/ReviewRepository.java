package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.Review;
import com.example.DACKJ2EE.Model.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByProductId(Long productId);
    List<Review> findByUserId(Long userId);
    List<Review> findByProductIdAndStatusOrderByCreatedAtDesc(Long productId, ReviewStatus status);
    List<Review> findAllByOrderByCreatedAtDesc();
    Optional<Review> findByUserIdAndProductId(Long userId, Long productId);
    List<Review> findByStatusOrderByCreatedAtDesc(ReviewStatus status);

    long countByProductIdAndStatus(Long productId, ReviewStatus status);

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM Review r WHERE r.product.id = :productId AND r.status = :status")
    double findAverageRatingByProductIdAndStatus(@Param("productId") Long productId, @Param("status") ReviewStatus status);
}
