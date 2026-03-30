package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Category;
import com.example.DACKJ2EE.Service.CategoryService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    // Hiển thị danh sách danh mục
    @GetMapping
    public String listCategories(Model model) {
        model.addAttribute("categories", categoryService.getAllCategories());
        return "categories/list";
    }

    // Hiển thị form thêm danh mục
    @GetMapping("/add")
    public String showAddForm(Model model) {
        model.addAttribute("category", new Category());
        return "categories/form";
    }

    // Lưu danh mục mới
    @PostMapping("/save")
    public String saveCategory(@ModelAttribute Category category, RedirectAttributes attributes) {
        categoryService.createCategory(category);
        attributes.addFlashAttribute("message", "Thêm danh mục thành công!");
        return "redirect:/categories";
    }

    // Hiển thị form sửa danh mục
    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        categoryService.getCategoryById(id).ifPresent(category ->
            model.addAttribute("category", category)
        );
        return "categories/form";
    }

    // Cập nhật danh mục
    @PostMapping("/update/{id}")
    public String updateCategory(@PathVariable Long id, @ModelAttribute Category category, RedirectAttributes attributes) {
        categoryService.updateCategory(id, category);
        attributes.addFlashAttribute("message", "Cập nhật danh mục thành công!");
        return "redirect:/categories";
    }

    // Xóa danh mục
    @GetMapping("/delete/{id}")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes attributes) {
        categoryService.deleteCategory(id);
        attributes.addFlashAttribute("message", "Xóa danh mục thành công!");
        return "redirect:/categories";
    }
}

