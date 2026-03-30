package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Category;
import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Repository.CategoryRepository;
import com.example.DACKJ2EE.Repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public List<Product> getLatestProducts() {
        return productRepository.findTop8ByOrderByIdDesc();
    }

    public List<Product> getTopRatedProducts() {
        return productRepository.findTop8ByOrderByAverageRatingDesc();
    }

    public List<Product> getRelatedProducts(Long categoryId, Long productId) {
        return productRepository.findRelatedProducts(categoryId, productId);
    }

    public List<Product> searchProducts(String keyword, Long categoryId) {
        String normalizedKeyword = (keyword == null || keyword.trim().isEmpty()) ? null : keyword.trim();
        return productRepository.searchProducts(normalizedKeyword, categoryId);
    }

    public Page<Product> searchProducts(String keyword, List<Long> categoryIds, Double minPrice, Double maxPrice, Pageable pageable) {
        Specification<Product> spec = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isEmpty()) {
                predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), "%" + keyword.toLowerCase() + "%"));
            }
            if (categoryIds != null && !categoryIds.isEmpty()) {
                predicates.add(root.get("category").get("id").in(categoryIds));
            }
            if (minPrice != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        return productRepository.findAll(spec, pageable);
    }

    public Optional<Product> getProductById(Long id) {
        return productRepository.findById(id);
    }

    public Product createProduct(Product product) {
        product.setCategory(resolveCategory(product));
        return productRepository.save(product);
    }

    public Product updateProduct(Long id, Product product) {
        Optional<Product> existingProduct = productRepository.findById(id);
        if (existingProduct.isPresent()) {
            Product target = existingProduct.get();
            target.setName(product.getName());
            target.setPrice(product.getPrice());
            target.setQuantity(product.getQuantity());
            target.setImage(product.getImage());
            target.setDescription(product.getDescription());
            target.setCategory(resolveCategory(product));

            // Merge images
            if (product.getImages() != null && !product.getImages().isEmpty()) {
                // Determine if we should clear or append
                // Since this method is usually called with NEW images to add, we should append.
                // But we must be careful not to add duplicates if the list contains existing ones.
                // However, the controller passes a list of NEW ProductImage objects.

                for (com.example.DACKJ2EE.Model.ProductImage img : product.getImages()) {
                    img.setProduct(target); // Ensure back-reference
                    target.getImages().add(img);
                }
                // No need to clear target.getImages()
            }

            return productRepository.save(target);
        }
        return null;
    }

    public void deleteProduct(Long id) {
        productRepository.deleteById(id);
    }

    public void deleteProductImage(Long productId, Long imageId) {
        Optional<Product> p = productRepository.findById(productId);
        if (p.isPresent()) {
            Product product = p.get();
            product.getImages().removeIf(img -> img.getId().equals(imageId));
            productRepository.save(product);
        }
    }

    public void reduceStock(Long productId, int quantity) {
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            product.setQuantity(Math.max(0, product.getQuantity() - quantity));
            productRepository.save(product);
        }
    }

    public void increaseStock(Long productId, int quantity) {
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            product.setQuantity(product.getQuantity() + quantity);
            productRepository.save(product);
        }
    }

    public void updateSoldCount(Long productId, int quantity) {
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            product.setSoldCount(product.getSoldCount() + quantity);
            productRepository.save(product);
        }
    }

    private Category resolveCategory(Product product) {
        if (product.getCategory() == null) {
            return null;
        }
        if (product.getCategory().getId() != null) {
            return categoryRepository.findById(product.getCategory().getId()).orElse(null);
        }
        return null;
    }
}