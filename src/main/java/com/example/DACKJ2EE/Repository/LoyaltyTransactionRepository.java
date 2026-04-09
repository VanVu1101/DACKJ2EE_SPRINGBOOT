package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.LoyaltyTransaction;
import com.example.DACKJ2EE.Model.LoyaltyTransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LoyaltyTransactionRepository extends JpaRepository<LoyaltyTransaction, Long> {
    List<LoyaltyTransaction> findTop50ByUser_UsernameOrderByCreatedAtDesc(String username);

    @Query("SELECT COALESCE(SUM(t.pointsDelta), 0) FROM LoyaltyTransaction t WHERE t.type = :type")
    Long sumPointsByType(@Param("type") LoyaltyTransactionType type);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM LoyaltyTransaction t WHERE t.type = :type")
    Double sumAmountByType(@Param("type") LoyaltyTransactionType type);
}
