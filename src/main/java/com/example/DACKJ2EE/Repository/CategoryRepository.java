package com.example.DACKJ2EE.Repository;

import com.example.DACKJ2EE.Model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}