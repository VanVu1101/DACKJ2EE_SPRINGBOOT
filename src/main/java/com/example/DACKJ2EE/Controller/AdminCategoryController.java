package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Category;
import com.example.DACKJ2EE.Service.CategoryService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/categories")
public class AdminCategoryController {

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping({"", "/"})
    public String listCategories(Model model) {
        model.addAttribute("categories", categoryService.getAllCategories());
        return "admin/categories/list";
    }

    @GetMapping("/add")
    public String showAddForm(Model model) {
        model.addAttribute("category", new Category());
        return "admin/categories/form";
    }

    @PostMapping("/save")
    public String saveCategory(@ModelAttribute Category category, RedirectAttributes attributes) {
        categoryService.createCategory(category);
        attributes.addFlashAttribute("message", "Them danh muc thanh cong!");
        return "redirect:/admin/categories";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model, RedirectAttributes attributes) {
        return categoryService.getCategoryById(id)
                .map(category -> {
                    model.addAttribute("category", category);
                    return "admin/categories/form";
                })
                .orElseGet(() -> {
                    attributes.addFlashAttribute("message", "Khong tim thay danh muc can sua!");
                    return "redirect:/admin/categories";
                });
    }

    @PostMapping("/update/{id}")
    public String updateCategory(@PathVariable Long id,
                                 @ModelAttribute Category category,
                                 RedirectAttributes attributes) {
        Category updated = categoryService.updateCategory(id, category);
        if (updated == null) {
            attributes.addFlashAttribute("message", "Khong tim thay danh muc de cap nhat!");
        } else {
            attributes.addFlashAttribute("message", "Cap nhat danh muc thanh cong!");
        }
        return "redirect:/admin/categories";
    }

    @GetMapping("/delete/{id}")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            categoryService.deleteCategory(id);
            attributes.addFlashAttribute("message", "Xoa danh muc thanh cong!");
        } catch (DataIntegrityViolationException ex) {
            attributes.addFlashAttribute("message", "Khong the xoa danh muc dang duoc su dung boi san pham!");
        }
        return "redirect:/admin/categories";
    }
}

