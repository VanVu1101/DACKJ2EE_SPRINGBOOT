package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Model.User;
import com.example.DACKJ2EE.Service.ProductService;
import com.example.DACKJ2EE.Service.RecommendationService;
import com.example.DACKJ2EE.Service.ReviewService;
import com.example.DACKJ2EE.Service.UserService;
import com.example.DACKJ2EE.Service.FlashSaleService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
public class HomeController {

    private final ProductService productService;
    private final ReviewService reviewService;
    private final UserService userService;
    private final RecommendationService recommendationService;
    private final FlashSaleService flashSaleService;
    private final com.example.DACKJ2EE.Repository.VoucherRepository voucherRepository;

    public HomeController(ProductService productService,
                          ReviewService reviewService,
                          UserService userService,
                          RecommendationService recommendationService,
                          FlashSaleService flashSaleService,
                          com.example.DACKJ2EE.Repository.VoucherRepository voucherRepository) {
        this.productService = productService;
        this.reviewService = reviewService;
        this.userService = userService;
        this.recommendationService = recommendationService;
        this.flashSaleService = flashSaleService;
        this.voucherRepository = voucherRepository;
    }

    @GetMapping("/")
    public String home(Model model, Authentication authentication, HttpSession session) {
        String username = authentication != null && authentication.isAuthenticated() ? authentication.getName() : null;

        model.addAttribute("latestProducts", productService.getLatestProducts());
        model.addAttribute("topRatedProducts", productService.getTopRatedProducts());
        model.addAttribute("forYouRecommendations", recommendationService.getForYouRecommendationCards(username, session, null, 8));
        model.addAttribute("vouchers", voucherRepository.findAll());
        addFlashSaleAttrs(model);
        return "home";
    }

    @GetMapping("/product/{id}")
    public String productDetail(@PathVariable Long id,
                                Model model,
                                RedirectAttributes attributes,
                                Authentication authentication,
                                HttpSession session) {
        Optional<Product> optionalProduct = productService.getProductById(id);

        if (optionalProduct.isPresent()) {
            Product product = optionalProduct.get();
            recommendationService.trackViewedProduct(session, product.getId());

            model.addAttribute("product", product);
            model.addAttribute("reviews", reviewService.getReviewsByProduct(id));
            model.addAttribute("vouchers", voucherRepository.findAll());
            model.addAttribute("alsoBoughtRecommendations", recommendationService.getAlsoBoughtRecommendationCards(id, 4));

            String username = authentication != null && authentication.isAuthenticated() ? authentication.getName() : null;
            model.addAttribute("forYouRecommendations", recommendationService.getForYouRecommendationCards(username, session, id, 4));

            if (product.getCategory() != null) {
                model.addAttribute("relatedProducts", productService.getRelatedProducts(product.getCategory().getId(), id));
            } else {
                model.addAttribute("relatedProducts", java.util.Collections.emptyList());
            }

            boolean isFavorite = false;
            if (authentication != null && authentication.isAuthenticated()) {
                Optional<User> userOptional = userService.findByUsername(authentication.getName());
                if (userOptional.isPresent()) {
                    isFavorite = userOptional.get().getFavorites().contains(product);
                }
            }
            model.addAttribute("isFavorite", isFavorite);
            addFlashSaleAttrs(model);

            return "products/detail";
        } else {
            attributes.addFlashAttribute("message", "Khong tim thay san pham!");
            return "redirect:/";
        }
    }

    private void addFlashSaleAttrs(Model model) {
        FlashSaleService.FlashSaleView view = flashSaleService.getFlashSaleView();
        model.addAttribute("flashSaleEnabled", view.enabled());
        model.addAttribute("flashSaleActive", view.active());
        model.addAttribute("flashSaleTitle", view.title());
        model.addAttribute("flashSaleCountdownPrefix", view.countdownPrefix());
        model.addAttribute("flashSaleTargetIso", view.targetIso());
    }
}
