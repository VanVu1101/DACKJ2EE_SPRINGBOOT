package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Optional<User> findByResetToken(String resetToken);

    List<User> findTop10ByOrderByLoyaltyPointsDesc();
    List<User> findTop10ByOrderByLoyaltyLifetimePointsDesc();
}
