package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Order;
import com.example.DACKJ2EE.Model.OrderDetail;
import com.example.DACKJ2EE.Model.Review;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.text.NumberFormat;
import java.util.Locale;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    private String formatCurrency(double amount) {
        Locale vietnam = new Locale("vi", "VN");
        NumberFormat currencyFormatter = NumberFormat.getCurrencyInstance(vietnam);
        return currencyFormatter.format(amount);
    }

    @Async
    public void sendWelcomeEmail(String toEmail, String username) {
        String subject = "Chào mừng bạn đến với Cửa hàng thời trang!";
        String content = "<h3>Xin chào " + username + "!</h3>"
                + "<p>Cảm ơn bạn đã đăng ký tài khoản tại website của chúng tôi.</p>"
                + "<p>Chúc bạn có những trải nghiệm mua sắm tuyệt vời!</p>";
        sendEmail(toEmail, subject, content);
    }

    @Async
    public void sendOrderConfirmation(String toEmail, Order order) {
        String subject = "Xác nhận đơn hàng #" + order.getId();
        StringBuilder content = new StringBuilder();
        content.append("<h3>Cảm ơn bạn đã đặt hàng!</h3>");
        content.append("<p>Mã đơn hàng: <strong>#").append(order.getId()).append("</strong></p>");
        content.append("<p>Ngày đặt: ").append(order.getCreatedAt()).append("</p>");
        content.append("<table border='1' cellpadding='5' cellspacing='0' style='border-collapse: collapse; width: 100%;'>");
        content.append("<thead><tr><th>Sản phẩm</th><th>Số lượng</th><th>Đơn giá</th><th>Thành tiền</th></tr></thead>");
        content.append("<tbody>");

        for (OrderDetail detail : order.getOrderDetails()) {
            content.append("<tr>");
            content.append("<td>").append(detail.getProduct().getName()).append(" (Size: ").append(detail.getSize()).append(")</td>");
            content.append("<td style='text-align: center;'>").append(detail.getQuantity()).append("</td>");
            content.append("<td style='text-align: right;'>").append(formatCurrency(detail.getPrice())).append("</td>");
            content.append("<td style='text-align: right;'>").append(formatCurrency(detail.getPrice() * detail.getQuantity())).append("</td>");
            content.append("</tr>");
        }

        content.append("</tbody></table>");
        content.append("<h4 style='text-align: right; margin-top: 10px;'>Tổng tiền: ").append(formatCurrency(order.getTotal())).append("</h4>");
        content.append("<p>Chúng tôi sẽ sớm liên hệ để giao hàng cho bạn.</p>");

        sendEmail(toEmail, subject, content.toString());
    }

    @Async
    public void sendOrderStatusUpdate(String toEmail, Order order) {
        String subject = "Cập nhật trạng thái đơn hàng #" + order.getId();
        String content = "<h3>Đơn hàng #" + order.getId() + " của bạn đã thay đổi trạng thái</h3>"
                + "<p>Trạng thái mới: <strong style='color: blue;'>" + order.getStatus() + "</strong></p>"
                + "<p>Cảm ơn bạn đã mua hàng!</p>";
        sendEmail(toEmail, subject, content);
    }

    @Async
    public void sendResetPasswordEmail(String toEmail, String resetLink) {
        String subject = "Yêu cầu đặt lại mật khẩu";
        String content = "<h3>Đặt lại mật khẩu</h3>"
                + "<p>Bạn vừa yêu cầu đặt lại mật khẩu cho tài khoản của mình.</p>"
                + "<p>Vui lòng nhấn vào liên kết bên dưới để đặt lại mật khẩu:</p>"
                + "<p><a href=\"" + resetLink + "\">Đặt lại mật khẩu ngay</a></p>"
                + "<p>Liên kết này sẽ hết hạn sau 24 giờ.</p>"
                + "<p>Nếu bạn không yêu cầu, vui lòng bỏ qua email này.</p>";
        
        sendEmail(toEmail, subject, content);
    }

    @Async
    public void sendReviewApprovedEmail(String toEmail, Review review) {
        String productName = review.getProduct() != null ? review.getProduct().getName() : "san pham";
        String subject = "Danh gia cua ban da duoc duyet";
        String content = "<h3>Danh gia da duoc duyet!</h3>"
                + "<p>Danh gia cua ban cho san pham <strong>" + productName + "</strong> da duoc admin duyet va hien thi cong khai.</p>"
                + "<p>Cam on ban da chia se trai nghiem mua sam.</p>";
        sendEmail(toEmail, subject, content);
    }

    private void sendEmail(String to, String subject, String content) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom("levu11012004@gmail.com");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            e.printStackTrace();
        }
    }
}

