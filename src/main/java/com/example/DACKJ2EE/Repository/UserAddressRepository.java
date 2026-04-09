package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.UserAddress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAddressRepository extends JpaRepository<UserAddress, Long> {
    List<UserAddress> findByUser_UsernameOrderByIsDefaultDescIdDesc(String username);
    Optional<UserAddress> findByIdAndUser_Username(Long id, String username);
    Optional<UserAddress> findFirstByUser_UsernameAndIsDefaultTrue(String username);
}

