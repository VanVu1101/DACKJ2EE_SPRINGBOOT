package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Category;
import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Model.StockUpdatePayload;
import com.example.DACKJ2EE.Repository.CategoryRepository;
import com.example.DACKJ2EE.Repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import jakarta.persistence.criteria.Predicate;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired(required = false)
    private SimpMessagingTemplate messagingTemplate;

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
        Specification<Product> filterSpec = buildFilterSpec(categoryIds, minPrice, maxPrice);
        String normalizedKeyword = normalize(keyword);

        if (normalizedKeyword.isEmpty()) {
            Specification<Product> exactSpec = filterSpec.and(buildKeywordSpec(keyword));
            return productRepository.findAll(exactSpec, pageable);
        }

        List<Product> filteredProducts = productRepository.findAll(filterSpec);
        List<ScoredProduct> scoredProducts = filteredProducts.stream()
                .map(product -> new ScoredProduct(product, calculateSearchScore(product, normalizedKeyword)))
                .filter(sp -> sp.score >= 0.34d)
                .collect(Collectors.toList());

        if (scoredProducts.isEmpty()) {
            Specification<Product> exactSpec = filterSpec.and(buildKeywordSpec(keyword));
            return productRepository.findAll(exactSpec, pageable);
        }

        Comparator<ScoredProduct> comparator = buildComparator(pageable.getSort(), normalizedKeyword);
        List<Product> ranked = scoredProducts.stream()
                .sorted(comparator)
                .map(ScoredProduct::product)
                .collect(Collectors.toList());

        return toPage(ranked, pageable);
    }

    public List<SearchSuggestion> getSearchSuggestions(String query, int limit) {
        String normalizedQuery = normalize(query);
        if (normalizedQuery.isEmpty()) {
            return List.of();
        }

        return productRepository.findAll().stream()
                .map(product -> new ScoredProduct(product, calculateSearchScore(product, normalizedQuery)))
                .filter(sp -> sp.score >= 0.30d)
                .sorted(Comparator.comparingDouble(ScoredProduct::score).reversed()
                        .thenComparing(sp -> sp.product().getSoldCount(), Comparator.reverseOrder()))
                .limit(Math.max(1, Math.min(limit, 12)))
                .map(sp -> new SearchSuggestion(
                        sp.product().getId(),
                        sp.product().getName(),
                        sp.product().getCategory() != null ? sp.product().getCategory().getName() : "Khac",
                        sp.product().getPrice()))
                .collect(Collectors.toList());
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
                for (com.example.DACKJ2EE.Model.ProductImage img : product.getImages()) {
                    img.setProduct(target);
                    target.getImages().add(img);
                }
            }

            Product saved = productRepository.save(target);
            publishStockUpdate(saved);
            return saved;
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
            Product saved = productRepository.save(product);
            publishStockUpdate(saved);
        }
    }

    public void increaseStock(Long productId, int quantity) {
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isPresent()) {
            Product product = productOpt.get();
            product.setQuantity(product.getQuantity() + quantity);
            Product saved = productRepository.save(product);
            publishStockUpdate(saved);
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

    private Specification<Product> buildFilterSpec(List<Long> categoryIds, Double minPrice, Double maxPrice) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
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
    }

    private Specification<Product> buildKeywordSpec(String keyword) {
        return (root, query, criteriaBuilder) -> {
            if (keyword == null || keyword.trim().isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            return criteriaBuilder.like(
                    criteriaBuilder.lower(root.get("name")),
                    "%" + keyword.trim().toLowerCase() + "%");
        };
    }

    private Comparator<ScoredProduct> buildComparator(Sort sort, String normalizedKeyword) {
        if (sort == null || sort.isUnsorted()) {
            return Comparator.comparingDouble(ScoredProduct::score).reversed();
        }

        Sort.Order order = sort.iterator().next();
        String property = order.getProperty();
        boolean asc = order.getDirection().isAscending();

        if ("price".equals(property)) {
            Comparator<ScoredProduct> cmp = Comparator.comparingDouble((ScoredProduct sp) -> sp.product().getPrice());
            return (asc ? cmp : cmp.reversed())
                    .thenComparing(Comparator.comparingDouble(ScoredProduct::score).reversed())
                    .thenComparing(sp -> sp.product().getSoldCount(), Comparator.reverseOrder());
        }

        if ("name".equals(property)) {
            Comparator<ScoredProduct> cmp = Comparator.comparing(sp -> normalize(sp.product().getName()));
            return (asc ? cmp : cmp.reversed())
                    .thenComparing(Comparator.comparingDouble(ScoredProduct::score).reversed());
        }

        if ("soldCount".equals(property)) {
            Comparator<ScoredProduct> cmp = Comparator.comparingInt((ScoredProduct sp) -> sp.product().getSoldCount());
            return (asc ? cmp : cmp.reversed())
                    .thenComparing(Comparator.comparingDouble(ScoredProduct::score).reversed());
        }

        Comparator<ScoredProduct> defaultComparator = Comparator.comparingDouble(ScoredProduct::score).reversed()
                .thenComparing(sp -> sp.product().getSoldCount(), Comparator.reverseOrder())
                .thenComparing(sp -> sp.product().getId(), Comparator.reverseOrder());

        return asc ? defaultComparator.reversed() : defaultComparator;
    }

    private double calculateSearchScore(Product product, String normalizedKeyword) {
        String name = normalize(product.getName());
        String category = normalize(product.getCategory() != null ? product.getCategory().getName() : "");
        String price = String.valueOf((long) product.getPrice());

        double score = 0d;

        if (name.contains(normalizedKeyword)) {
            score += 0.75d;
        }
        if (!category.isEmpty() && category.contains(normalizedKeyword)) {
            score += 0.45d;
        }
        if (price.contains(normalizedKeyword)) {
            score += 0.35d;
        }

        if (name.startsWith(normalizedKeyword)) {
            score += 0.20d;
        }

        String[] queryTokens = normalizedKeyword.split("\\s+");
        String[] nameTokens = name.split("\\s+");
        String[] categoryTokens = category.split("\\s+");

        for (String token : queryTokens) {
            if (token.isBlank()) {
                continue;
            }
            if (name.contains(token)) {
                score += 0.18d;
            }
            if (!category.isEmpty() && category.contains(token)) {
                score += 0.10d;
            }
            double bestNameSimilarity = maxTokenSimilarity(token, nameTokens);
            double bestCategorySimilarity = maxTokenSimilarity(token, categoryTokens);
            score += (bestNameSimilarity * 0.22d) + (bestCategorySimilarity * 0.10d);
        }

        return score;
    }

    private double maxTokenSimilarity(String queryToken, String[] targetTokens) {
        double best = 0d;
        for (String target : targetTokens) {
            if (target.isBlank()) {
                continue;
            }
            int distance = levenshteinDistance(queryToken, target);
            int maxLen = Math.max(queryToken.length(), target.length());
            if (maxLen == 0) {
                continue;
            }
            double similarity = 1d - ((double) distance / (double) maxLen);
            if (similarity > best) {
                best = similarity;
            }
        }
        return Math.max(0d, best);
    }

    private int levenshteinDistance(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost);
            }
        }
        return dp[a.length()][b.length()];
    }

    private Page<Product> toPage(List<Product> products, Pageable pageable) {
        int total = products.size();
        int start = (int) pageable.getOffset();
        if (start >= total) {
            return new PageImpl<>(List.of(), pageable, total);
        }
        int end = Math.min(start + pageable.getPageSize(), total);
        return new PageImpl<>(products.subList(start, end), pageable, total);
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        String lower = text.trim().toLowerCase();
        String normalized = Normalizer.normalize(lower, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return normalized.replace('đ', 'd').replaceAll("\\s+", " ").trim();
    }

    private void publishStockUpdate(Product product) {
        if (messagingTemplate == null || product == null || product.getId() == null) {
            return;
        }
        try {
            messagingTemplate.convertAndSend("/topic/stock-updates",
                    new StockUpdatePayload(product.getId(), product.getQuantity()));
        } catch (Exception ignored) {
        }
    }

    private record ScoredProduct(Product product, double score) {
    }

    public record SearchSuggestion(Long id, String name, String categoryName, double price) {
    }
}
