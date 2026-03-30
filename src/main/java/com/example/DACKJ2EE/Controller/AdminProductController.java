package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Product;
import com.example.DACKJ2EE.Service.CategoryService;
import com.example.DACKJ2EE.Service.ProductImageStorageService;
import com.example.DACKJ2EE.Service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/admin/products")
public class AdminProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ProductImageStorageService imageStorageService;

    public AdminProductController(ProductService productService,
                                  CategoryService categoryService,
                                  ProductImageStorageService imageStorageService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.imageStorageService = imageStorageService;
    }

    @GetMapping({"", "/"})
    public String listProducts(@RequestParam(value = "keyword", required = false) String keyword,
                               @RequestParam(value = "categoryId", required = false) Long categoryId,
                               Model model) {
        model.addAttribute("products", productService.searchProducts(keyword, categoryId));
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("selectedCategoryId", categoryId);
        return "admin/products/list";
    }

    @GetMapping("/add")
    public String showAddForm(Model model) {
        model.addAttribute("product", new Product());
        model.addAttribute("categories", categoryService.getAllCategories());
        return "admin/products/form";
    }

    @PostMapping("/save")
    public String saveProduct(@ModelAttribute Product product,
                              @RequestParam("imageFile") MultipartFile imageFile,
                              @RequestParam(value = "extraImageFiles", required = false) MultipartFile[] extraImageFiles,
                              RedirectAttributes attributes) {
        try {
            product.setImage(imageStorageService.store(imageFile));

            if (extraImageFiles != null) {
                for (MultipartFile file : extraImageFiles) {
                    String extraImageUrl = imageStorageService.store(file);
                    if (extraImageUrl != null) {
                        com.example.DACKJ2EE.Model.ProductImage productImage = new com.example.DACKJ2EE.Model.ProductImage();
                        productImage.setImageUrl(extraImageUrl);
                        product.addImage(productImage);
                    }
                }
            }

            productService.createProduct(product);
            attributes.addFlashAttribute("message", "Them san pham thanh cong!");
        } catch (IOException e) {
            attributes.addFlashAttribute("message", "Upload anh that bai, vui long thu lai!");
            return "redirect:/admin/products/add";
        }
        return "redirect:/admin/products";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model, RedirectAttributes attributes) {
        return productService.getProductById(id)
                .map(product -> {
                    model.addAttribute("product", product);
                    model.addAttribute("categories", categoryService.getAllCategories());
                    return "admin/products/form";
                })
                .orElseGet(() -> {
                    attributes.addFlashAttribute("message", "Khong tim thay san pham can sua!");
                    return "redirect:/admin/products";
                });
    }

    @PostMapping("/update/{id}")
    public String updateProduct(@PathVariable Long id,
                                @ModelAttribute Product product,
                                @RequestParam("imageFile") MultipartFile imageFile,
                                @RequestParam(value = "extraImageFiles", required = false) MultipartFile[] extraImageFiles,
                                @RequestParam("existingImage") String existingImage,
                                RedirectAttributes attributes) {
        try {
            String imagePath = existingImage;
            if (imageFile != null && !imageFile.isEmpty()) {
                imagePath = imageStorageService.store(imageFile);
                imageStorageService.deleteIfManaged(existingImage);
            }
            product.setImage(imagePath);

            // Fetch existing product to manage images if necessary, or just rely on cascade if we are adding new ones.
            // Do NOT overwrite product.images with existing ones here if we want to APPEND.
            // Just populate product.images with NEW files.

            if (extraImageFiles != null && extraImageFiles.length > 0) {
                 for (MultipartFile file : extraImageFiles) {
                     if (file.isEmpty()) continue;
                     String extraImageUrl = imageStorageService.store(file);
                     if (extraImageUrl != null) {
                         com.example.DACKJ2EE.Model.ProductImage productImage = new com.example.DACKJ2EE.Model.ProductImage();
                         productImage.setImageUrl(extraImageUrl);
                         product.addImage(productImage);
                     }
                 }
            }

            // Note: product.images now contains ONLY the NEW images.
            // ProductService.updateProduct will append these to the existing product's images.

            Product updated = productService.updateProduct(id, product);
            if (updated == null) {
                attributes.addFlashAttribute("message", "Khong tim thay san pham de cap nhat!");
            } else {
                attributes.addFlashAttribute("message", "Cap nhat san pham thanh cong!");
            }
        } catch (IOException e) {
            attributes.addFlashAttribute("message", "Upload anh that bai, vui long thu lai!");
            return "redirect:/admin/products/edit/" + id;
        }
        return "redirect:/admin/products";
    }

    @GetMapping("/delete/{id}")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes attributes) {
        productService.getProductById(id).ifPresent(product -> imageStorageService.deleteIfManaged(product.getImage()));
        productService.deleteProduct(id);
        attributes.addFlashAttribute("message", "Xoa san pham thanh cong!");
        return "redirect:/admin/products";
    }

    @PostMapping("/image/delete/{imageId}")
    public String deleteImage(@PathVariable Long imageId, @RequestParam Long productId, RedirectAttributes attributes) {
        productService.deleteProductImage(productId, imageId);
        attributes.addFlashAttribute("message", "Xoa anh phu thanh cong!");
        return "redirect:/admin/products/edit/" + productId;
    }
}
