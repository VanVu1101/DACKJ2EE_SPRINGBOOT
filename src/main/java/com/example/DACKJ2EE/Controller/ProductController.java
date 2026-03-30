package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Service.CategoryService;
import com.example.DACKJ2EE.Service.ProductService;
import com.example.DACKJ2EE.Service.ReviewService;
import com.example.DACKJ2EE.Service.UserService;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletRequest;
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

@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final UserService userService;
    private final ReviewService reviewService;

    public ProductController(ProductService productService,
                             CategoryService categoryService,
                             UserService userService,
                             ReviewService reviewService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.userService = userService;
        this.reviewService = reviewService;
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
            // Note: For true "Best Selling", we need to join order details.
            // As a fallback for this assignment scope, we can use reviewCount or simply id_desc
            // If we want real implementation, we need custom repository method.
            // Let's use reviewCount as a proxy for popularity if available, or just id_desc.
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

        return "products/index";
    }

    @GetMapping("/{id}")
    public String productDetail(@PathVariable Long id, Model model, Authentication authentication) {
        Optional<Product> productOpt = productService.getProductById(id);
        if (productOpt.isEmpty()) {
            return "redirect:/products";
        }
        Product product = productOpt.get();

        model.addAttribute("product", product);
        model.addAttribute("relatedProducts", productService.getRelatedProducts(product.getCategory().getId(), product.getId()));
        model.addAttribute("reviews", reviewService.getReviewsByProduct(id));

        if (authentication != null && authentication.isAuthenticated()) {
             model.addAttribute("favoriteIds", userService.getFavoriteProductIds(authentication.getName()));
        }

        return "products/detail";
    }

    // removed admin methods
}
