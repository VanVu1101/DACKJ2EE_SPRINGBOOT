package com.example.DACKJ2EE.Controller;

import com.example.DACKJ2EE.Model.Voucher;
import com.example.DACKJ2EE.Repository.VoucherRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/admin/vouchers")
public class AdminVoucherController {

    private final VoucherRepository voucherRepository;

    public AdminVoucherController(VoucherRepository voucherRepository) {
        this.voucherRepository = voucherRepository;
    }

    @GetMapping
    public String listVouchers(Model model) {
        model.addAttribute("vouchers", voucherRepository.findAll());
        return "admin/vouchers/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("voucher", new Voucher());
        return "admin/vouchers/form";
    }

    @PostMapping("/save")
    public String saveVoucher(@ModelAttribute Voucher voucher, RedirectAttributes attributes) {
        if (voucher.getId() == null) {
            // Check if code exists on create
            if (voucherRepository.findByCode(voucher.getCode()).isPresent()) {
                attributes.addFlashAttribute("error", "Mã giảm giá đã tồn tại.");
                return "redirect:/admin/vouchers/create";
            }
        }

        voucherRepository.save(voucher);
        attributes.addFlashAttribute("message", "Lưu mã giảm giá thành công.");
        return "redirect:/admin/vouchers";
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id, Model model, RedirectAttributes attributes) {
        Optional<Voucher> voucher = voucherRepository.findById(id);
        if (voucher.isPresent()) {
            model.addAttribute("voucher", voucher.get());
            return "admin/vouchers/form";
        }
        attributes.addFlashAttribute("error", "Không tìm thấy mã giảm giá.");
        return "redirect:/admin/vouchers";
    }

    @GetMapping("/delete/{id}")
    public String deleteVoucher(@PathVariable Long id, RedirectAttributes attributes) {
        if (voucherRepository.existsById(id)) {
            voucherRepository.deleteById(id);
            attributes.addFlashAttribute("message", "Xóa mã giảm giá thành công.");
        } else {
            attributes.addFlashAttribute("error", "Không tìm thấy mã giảm giá.");
        }
        return "redirect:/admin/vouchers";
    }
}

