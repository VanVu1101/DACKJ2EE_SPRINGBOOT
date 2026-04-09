package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Repository.VoucherRepository;
import com.example.DACKJ2EE.Service.CategoryService;
import com.example.DACKJ2EE.Service.ProductService;
import com.example.DACKJ2EE.Service.RecommendationService;
import com.example.DACKJ2EE.Service.ReviewService;
import com.example.DACKJ2EE.Service.UserService;
import com.example.DACKJ2EE.Service.FlashSaleService;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final UserService userService;
    private final ReviewService reviewService;
    private final RecommendationService recommendationService;
    private final FlashSaleService flashSaleService;
    private final VoucherRepository voucherRepository;

    public ProductController(ProductService productService,
                             CategoryService categoryService,
                             UserService userService,
                             ReviewService reviewService,
                             RecommendationService recommendationService,
                             FlashSaleService flashSaleService,
                             VoucherRepository voucherRepository) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.userService = userService;
        this.reviewService = reviewService;
        this.recommendationService = recommendationService;
        this.flashSaleService = flashSaleService;
        this.voucherRepository = voucherRepository;
    }

    @GetMapping({"", "/"})
    public String listProducts(@RequestParam(value = "keyword", required = false) String keyword,
                               @RequestParam(value = "categoryIds", required = false) List<Long> categoryIds,
                               @RequestParam(value = "minPrice", required = false) Double minPrice,
                               @RequestParam(value = "maxPrice", required = false) Double maxPrice,
                               @RequestParam(value = "sort", defaultValue = "id_desc") String sort,
                               @RequestParam(value = "page", defaultValue = "0") int page,
                               @RequestParam(value = "size", defaultValue = "12") int size,
                               Model model,
                               Authentication authentication,
                               HttpServletRequest request) {

        String sortField = "id";
        Sort.Direction sortDirection = Sort.Direction.DESC;

        if (sort.equals("price_asc")) {
            sortField = "price";
            sortDirection = Sort.Direction.ASC;
        } else if (sort.equals("price_desc")) {
            sortField = "price";
            sortDirection = Sort.Direction.DESC;
        } else if (sort.equals("name_asc")) {
            sortField = "name";
            sortDirection = Sort.Direction.ASC;
        } else if (sort.equals("name_desc")) {
            sortField = "name";
            sortDirection = Sort.Direction.DESC;
        } else if (sort.equals("best_selling")) {
            sortField = "soldCount";
            sortDirection = Sort.Direction.DESC;
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sortField));

        Page<Product> products = productService.searchProducts(keyword, categoryIds, minPrice, maxPrice, pageable);

        model.addAttribute("products", products);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("keyword", keyword);
        model.addAttribute("categoryIds", categoryIds);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("sort", sort);

        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("favoriteIds", userService.getFavoriteProductIds(authentication.getName()));
        }

        if ("XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return "products/list-fragment :: product-grid";
        }

        addFlashSaleAttrs(model);
        return "products/index";
    }

    @GetMapping("/suggestions")
    @ResponseBody
    public List<ProductService.SearchSuggestion> suggestions(
            @RequestParam("q") String query,
            @RequestParam(value = "limit", defaultValue = "8") int limit) {
        return productService.getSearchSuggestions(query, limit);
    }

    @GetMapping("/{id}")
    public String productDetail(@PathVariable Long id,
                                Model model,
                                Authentication authentication,
                                HttpSession session) {
        Optional<Product> productOpt = productService.getProductById(id);
        if (productOpt.isEmpty()) {
            return "redirect:/products";
        }
        Product product = productOpt.get();
        recommendationService.trackViewedProduct(session, product.getId());

        model.addAttribute("product", product);
        model.addAttribute("relatedProducts", product.getCategory() != null
                ? productService.getRelatedProducts(product.getCategory().getId(), product.getId())
                : Collections.emptyList());
        model.addAttribute("reviews", reviewService.getReviewsByProduct(id));
        model.addAttribute("vouchers", voucherRepository.findAll());
        model.addAttribute("alsoBoughtRecommendations", recommendationService.getAlsoBoughtRecommendationCards(id, 4));

        String username = authentication != null && authentication.isAuthenticated() ? authentication.getName() : null;
        model.addAttribute("forYouRecommendations", recommendationService.getForYouRecommendationCards(username, session, id, 4));

        if (username != null) {
            model.addAttribute("favoriteIds", userService.getFavoriteProductIds(username));
        }

        addFlashSaleAttrs(model);
        return "products/detail";
    }

    private void addFlashSaleAttrs(Model model) {
        FlashSaleService.FlashSaleView view = flashSaleService.getFlashSaleView();
        model.addAttribute("flashSaleEnabled", view.enabled());
        model.addAttribute("flashSaleActive", view.active());
        model.addAttribute("flashSaleTitle", view.title());
        model.addAttribute("flashSaleCountdownPrefix", view.countdownPrefix());
        model.addAttribute("flashSaleTargetIso", view.targetIso());
    }

    // removed admin methods
}
