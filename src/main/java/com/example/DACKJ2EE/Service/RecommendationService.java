package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Repository.OrderDetailRepository;
import com.example.DACKJ2EE.Repository.ProductRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    private static final String RECENT_VIEWED_SESSION_KEY = "recentlyViewedProductIds";
    private static final int MAX_RECENT_VIEWED = 15;

    private static final long FOR_YOU_CACHE_TTL_MS = 3 * 60 * 1000L;
    private static final long ALSO_BOUGHT_CACHE_TTL_MS = 5 * 60 * 1000L;
    private static final int CACHE_MAX_ENTRIES = 256;

    private final ProductRepository productRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final UserService userService;
    private final ConcurrentHashMap<String, CachedValue<?>> cache = new ConcurrentHashMap<>();

    public RecommendationService(ProductRepository productRepository,
                                 OrderDetailRepository orderDetailRepository,
                                 UserService userService) {
        this.productRepository = productRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.userService = userService;
    }

    public void trackViewedProduct(HttpSession session, Long productId) {
        if (session == null || productId == null) {
            return;
        }

        List<Long> viewed = getRecentlyViewedIds(session);
        viewed.remove(productId);
        viewed.add(0, productId);

        if (viewed.size() > MAX_RECENT_VIEWED) {
            viewed = new ArrayList<>(viewed.subList(0, MAX_RECENT_VIEWED));
        }

        session.setAttribute(RECENT_VIEWED_SESSION_KEY, viewed);
    }

    public List<Product> getForYouRecommendations(String username, HttpSession session, Long excludeProductId, int limit) {
        return getForYouRecommendationCards(username, session, excludeProductId, limit).stream()
                .map(RecommendationCard::product)
                .toList();
    }

    public List<RecommendationCard> getForYouRecommendationCards(String username, HttpSession session, Long excludeProductId, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 16));
        String cacheKey = buildForYouCacheKey(username, session, excludeProductId, safeLimit);
        return getCached(cacheKey, FOR_YOU_CACHE_TTL_MS,
                () -> buildForYouRecommendationCards(username, session, excludeProductId, safeLimit));
    }

    public List<Product> getAlsoBoughtRecommendations(Long productId, int limit) {
        return getAlsoBoughtRecommendationCards(productId, limit).stream()
                .map(RecommendationCard::product)
                .toList();
    }

    public List<RecommendationCard> getAlsoBoughtRecommendationCards(Long productId, int limit) {
        if (productId == null) {
            return List.of();
        }

        int safeLimit = Math.max(1, Math.min(limit, 12));
        String cacheKey = "alsoBought|" + productId + '|' + safeLimit;
        return getCached(cacheKey, ALSO_BOUGHT_CACHE_TTL_MS,
                () -> buildAlsoBoughtRecommendationCards(productId, safeLimit));
    }

    private List<RecommendationCard> buildForYouRecommendationCards(String username, HttpSession session, Long excludeProductId, int limit) {
        RecommendationContext context = buildRecommendationContext(username, session);
        Set<Long> excludedIds = new LinkedHashSet<>();
        if (excludeProductId != null) {
            excludedIds.add(excludeProductId);
        }

        List<ScoredRecommendation> scored = productRepository.findAll().stream()
                .filter(product -> product.getId() != null)
                .filter(product -> product.getQuantity() > 0)
                .filter(product -> !excludedIds.contains(product.getId()))
                .map(product -> toScoredRecommendation(product, context, false))
                .sorted(RecommendationScoreComparator.INSTANCE)
                .limit(limit)
                .toList();

        return scored.stream().map(ScoredRecommendation::card).toList();
    }

    private List<RecommendationCard> buildAlsoBoughtRecommendationCards(Long productId, int limit) {
        List<Object[]> rows = orderDetailRepository.findAlsoBoughtProductScores(productId, PageRequest.of(0, limit * 4));
        Map<Long, Double> coBuyScores = new HashMap<>();
        for (Object[] row : rows) {
            Long relatedProductId = castToLong(row[0]);
            Long qty = castToLong(row[1]);
            if (relatedProductId != null && !relatedProductId.equals(productId)) {
                coBuyScores.merge(relatedProductId, 1.0d + ((qty != null ? qty : 1L) * 0.65d), Double::sum);
            }
        }

        List<ScoredRecommendation> scored = productRepository.findAll().stream()
                .filter(product -> product.getId() != null)
                .filter(product -> product.getQuantity() > 0)
                .filter(product -> !productId.equals(product.getId()))
                .map(product -> {
                    double directScore = coBuyScores.getOrDefault(product.getId(), 0d);
                    double popularityScore = popularityScore(product);
                    double score = directScore * 2.2d + popularityScore;
                    return new ScoredRecommendation(
                            product,
                            score,
                            "Khách mua sản phẩm này cũng mua",
                            "bg-primary-subtle text-primary-emphasis"
                    );
                })
                .sorted(RecommendationScoreComparator.INSTANCE)
                .limit(limit)
                .toList();

        return scored.stream().map(ScoredRecommendation::card).toList();
    }

    private RecommendationContext buildRecommendationContext(String username, HttpSession session) {
        List<Long> viewedIds = getRecentlyViewedIds(session);
        List<Product> viewedProducts = viewedIds.isEmpty() ? List.of() : productRepository.findByIdIn(viewedIds);

        Set<Long> favoriteIds = username != null && !username.isBlank()
                ? userService.getFavoriteProductIds(username)
                : Set.of();
        List<Product> favoriteProducts = favoriteIds.isEmpty() ? List.of() : productRepository.findByIdIn(new ArrayList<>(favoriteIds));

        List<Object[]> purchasedRows = username != null && !username.isBlank()
                ? orderDetailRepository.findPurchasedProductScoresByUsername(username, PageRequest.of(0, 24))
                : List.of();
        Map<Long, Long> purchasedQuantities = new HashMap<>();
        List<Long> purchasedIds = new ArrayList<>();
        for (Object[] row : purchasedRows) {
            Long productId = castToLong(row[0]);
            Long qty = castToLong(row[1]);
            if (productId != null) {
                purchasedIds.add(productId);
                purchasedQuantities.put(productId, qty != null ? qty : 1L);
            }
        }
        List<Product> purchasedProducts = purchasedIds.isEmpty() ? List.of() : productRepository.findByIdIn(purchasedIds);

        Map<Long, Double> categoryAffinity = new HashMap<>();
        Map<Long, Long> categoryHitCount = new HashMap<>();
        Map<Long, Long> directViewed = new HashMap<>();
        Map<Long, Long> directFavorite = new HashMap<>();
        Map<Long, Long> directPurchased = new HashMap<>();
        Set<Long> viewedCategoryIds = new LinkedHashSet<>();
        Set<Long> favoriteCategoryIds = new LinkedHashSet<>();
        Set<Long> purchasedCategoryIds = new LinkedHashSet<>();

        for (int i = 0; i < viewedIds.size(); i++) {
            Long productId = viewedIds.get(i);
            directViewed.put(productId, (long) i);
        }
        for (Product product : viewedProducts) {
            addCategoryWeight(categoryAffinity, categoryHitCount, product, 1.05d);
            if (product.getCategory() != null && product.getCategory().getId() != null) {
                viewedCategoryIds.add(product.getCategory().getId());
            }
        }
        for (Product product : favoriteProducts) {
            if (product.getId() != null) {
                directFavorite.put(product.getId(), 1L);
            }
            addCategoryWeight(categoryAffinity, categoryHitCount, product, 1.75d);
            if (product.getCategory() != null && product.getCategory().getId() != null) {
                favoriteCategoryIds.add(product.getCategory().getId());
            }
        }
        for (Product product : purchasedProducts) {
            if (product.getId() != null) {
                directPurchased.put(product.getId(), purchasedQuantities.getOrDefault(product.getId(), 1L));
            }
            long qty = purchasedQuantities.getOrDefault(product.getId(), 1L);
            addCategoryWeight(categoryAffinity, categoryHitCount, product, 2.65d + Math.min(1.6d, qty * 0.18d));
            if (product.getCategory() != null && product.getCategory().getId() != null) {
                purchasedCategoryIds.add(product.getCategory().getId());
            }
        }

        return new RecommendationContext(
                directViewed,
                directFavorite,
                directPurchased,
                purchasedQuantities,
                categoryAffinity,
                viewedCategoryIds,
                favoriteCategoryIds,
                purchasedCategoryIds,
                viewedIds,
                favoriteIds,
                purchasedIds.stream().collect(Collectors.toCollection(LinkedHashSet::new))
        );
    }

    private ScoredRecommendation toScoredRecommendation(Product product, RecommendationContext context, boolean alsoBought) {
        double score = popularityScore(product);
        RecommendationReason reason = RecommendationReason.POPULAR;

        Long productId = product.getId();
        Long categoryId = product.getCategory() != null ? product.getCategory().getId() : null;

        if (alsoBought) {
            score += 1.2d;
            reason = RecommendationReason.ALSO_BOUGHT;
        }

        if (context.directPurchased.containsKey(productId)) {
            long qty = context.purchasedQuantities.getOrDefault(productId, 1L);
            score += 4.6d + Math.min(2.4d, qty * 0.35d);
            reason = RecommendationReason.PURCHASED;
        }

        if (context.directFavorite.containsKey(productId)) {
            score += 3.35d;
            if (reason.priority() < RecommendationReason.FAVORITE.priority()) {
                reason = RecommendationReason.FAVORITE;
            }
        }

        if (context.directViewed.containsKey(productId)) {
            long viewedIndex = context.directViewed.get(productId);
            score += Math.max(1.15d, 2.9d - (viewedIndex * 0.18d));
            if (reason.priority() < RecommendationReason.VIEWED.priority()) {
                reason = RecommendationReason.VIEWED;
            }
        }

        double categoryBonus = categoryId != null ? context.categoryAffinity.getOrDefault(categoryId, 0d) : 0d;
        score += categoryBonus * 1.8d;

        if (reason == RecommendationReason.POPULAR && categoryId != null) {
            if (context.purchasedCategoryIds.contains(categoryId)) {
                reason = RecommendationReason.CATEGORY_PURCHASED;
            } else if (context.favoriteCategoryIds.contains(categoryId)) {
                reason = RecommendationReason.CATEGORY_FAVORITE;
            } else if (context.viewedCategoryIds.contains(categoryId)) {
                reason = RecommendationReason.CATEGORY_VIEWED;
            }
        }

        return new ScoredRecommendation(product, score, reason.label(), reason.badgeClass());
    }

    private double popularityScore(Product product) {
        double soldScore = Math.log1p(Math.max(0, product.getSoldCount())) * 0.9d;
        double ratingScore = Math.max(0d, product.getAverageRating()) * 0.55d;
        double reviewScore = Math.log1p(Math.max(0, product.getReviewCount())) * 0.18d;
        return soldScore + ratingScore + reviewScore;
    }

    private void addCategoryWeight(Map<Long, Double> categoryAffinity,
                                   Map<Long, Long> categoryHitCount,
                                   Product product,
                                   double weight) {
        if (product == null || product.getCategory() == null || product.getCategory().getId() == null) {
            return;
        }
        Long categoryId = product.getCategory().getId();
        long hitCount = categoryHitCount.merge(categoryId, 1L, Long::sum);
        double adjustedWeight = weight + Math.min(0.75d, hitCount * 0.08d);
        categoryAffinity.merge(categoryId, adjustedWeight, Double::sum);
    }

    private String buildForYouCacheKey(String username, HttpSession session, Long excludeProductId, int limit) {
        String viewerFingerprint = fingerprint(getRecentlyViewedIds(session));
        String favoriteFingerprint = fingerprint(username == null || username.isBlank()
                ? Set.of()
                : userService.getFavoriteProductIds(username));

        String purchasedFingerprint = "";
        if (username != null && !username.isBlank()) {
            List<Object[]> purchasedRows = orderDetailRepository.findPurchasedProductScoresByUsername(username, PageRequest.of(0, 24));
            List<String> parts = new ArrayList<>();
            for (Object[] row : purchasedRows) {
                Long productId = castToLong(row[0]);
                Long qty = castToLong(row[1]);
                if (productId != null) {
                    parts.add(productId + ":" + (qty != null ? qty : 1L));
                }
            }
            purchasedFingerprint = String.join(",", parts);
        }

        return "foryou|" + safe(username) + '|' + safe(excludeProductId) + '|' + limit + '|' + viewerFingerprint + '|' + favoriteFingerprint + '|' + purchasedFingerprint;
    }

    private String fingerprint(Iterable<Long> values) {
        List<Long> sorted = new ArrayList<>();
        for (Long value : values) {
            if (value != null) {
                sorted.add(value);
            }
        }
        sorted.sort(Long::compareTo);
        return sorted.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private String safe(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private <T> T getCached(String key, long ttlMillis, Supplier<T> supplier) {
        pruneCache();
        long now = System.currentTimeMillis();
        CachedValue<?> cached = cache.get(key);
        if (cached != null && cached.expiresAt > now) {
            @SuppressWarnings("unchecked")
            T value = (T) cached.value;
            return value;
        }

        T value = supplier.get();
        cache.put(key, new CachedValue<>(value, now + ttlMillis));
        if (cache.size() > CACHE_MAX_ENTRIES) {
            pruneCache();
        }
        return value;
    }

    private void pruneCache() {
        long now = System.currentTimeMillis();
        cache.entrySet().removeIf(entry -> entry.getValue().expiresAt <= now);
    }

    private List<Long> getRecentlyViewedIds(HttpSession session) {
        if (session == null) {
            return new ArrayList<>();
        }

        Object value = session.getAttribute(RECENT_VIEWED_SESSION_KEY);
        if (value instanceof List<?> rawList) {
            return rawList.stream()
                    .filter(Objects::nonNull)
                    .map(item -> {
                        if (item instanceof Long l) {
                            return l;
                        }
                        if (item instanceof Integer i) {
                            return i.longValue();
                        }
                        if (item instanceof Number n) {
                            return n.longValue();
                        }
                        return null;
                    })
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));
        }

        return new ArrayList<>();
    }

    private Long castToLong(Object value) {
        if (value instanceof Long l) {
            return l;
        }
        if (value instanceof Integer i) {
            return i.longValue();
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        return null;
    }

    public record RecommendationCard(Product product, String reason, String badgeClass) {
    }

    private record CachedValue<T>(T value, long expiresAt) {
    }

    private record RecommendationContext(
            Map<Long, Long> directViewed,
            Map<Long, Long> directFavorite,
            Map<Long, Long> directPurchased,
            Map<Long, Long> purchasedQuantities,
            Map<Long, Double> categoryAffinity,
            Set<Long> viewedCategoryIds,
            Set<Long> favoriteCategoryIds,
            Set<Long> purchasedCategoryIds,
            List<Long> viewedIds,
            Set<Long> favoriteIds,
            Set<Long> purchasedIds
    ) {
    }

    private record ScoredRecommendation(Product product, double score, String reason, String badgeClass) {
        RecommendationCard card() {
            return new RecommendationCard(product, reason, badgeClass);
        }
    }

    private enum RecommendationReason {
        PURCHASED(5, "Vì bạn đã mua", "bg-success-subtle text-success-emphasis"),
        FAVORITE(4, "Vì bạn đã yêu thích", "bg-danger-subtle text-danger-emphasis"),
        VIEWED(3, "Vì bạn đã xem", "bg-info-subtle text-info-emphasis"),
        CATEGORY_PURCHASED(2, "Vì bạn hay mua danh mục này", "bg-warning-subtle text-warning-emphasis"),
        CATEGORY_FAVORITE(2, "Vì bạn quan tâm danh mục này", "bg-warning-subtle text-warning-emphasis"),
        CATEGORY_VIEWED(1, "Vì bạn vừa xem danh mục này", "bg-secondary-subtle text-secondary-emphasis"),
        ALSO_BOUGHT(4, "Khách mua sản phẩm này cũng mua", "bg-primary-subtle text-primary-emphasis"),
        POPULAR(0, "Sản phẩm nổi bật", "bg-light text-dark");

        private final int priority;
        private final String label;
        private final String badgeClass;

        RecommendationReason(int priority, String label, String badgeClass) {
            this.priority = priority;
            this.label = label;
            this.badgeClass = badgeClass;
        }

        int priority() {
            return priority;
        }

        String label() {
            return label;
        }

        String badgeClass() {
            return badgeClass;
        }
    }

    private enum RecommendationScoreComparator implements Comparator<ScoredRecommendation> {
        INSTANCE;

        @Override
        public int compare(ScoredRecommendation a, ScoredRecommendation b) {
            int cmp = Double.compare(b.score, a.score);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(b.product().getSoldCount(), a.product().getSoldCount());
            if (cmp != 0) return cmp;
            cmp = Double.compare(b.product().getAverageRating(), a.product().getAverageRating());
            if (cmp != 0) return cmp;
            Long aId = a.product().getId();
            Long bId = b.product().getId();
            if (aId == null && bId == null) return 0;
            if (aId == null) return 1;
            if (bId == null) return -1;
            return Long.compare(bId, aId);
        }
    }
}

