package com.example.DACKJ2EE.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@Service
public class FlashSaleService {
    @Value("${app.flash-sale.enabled:true}")
    private boolean flashSaleEnabled;

    @Value("${app.flash-sale.start:20:00}")
    private String flashSaleStart;

    @Value("${app.flash-sale.end:23:00}")
    private String flashSaleEnd;

    @Value("${app.flash-sale.title:Flash Sale Gio Vang}")
    private String flashSaleTitle;

    public FlashSaleView getFlashSaleView() {
        if (!flashSaleEnabled) {
            return FlashSaleView.disabled();
        }

        LocalTime startTime = parseTimeOrDefault(flashSaleStart, LocalTime.of(20, 0));
        LocalTime endTime = parseTimeOrDefault(flashSaleEnd, LocalTime.of(23, 0));

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = LocalDateTime.of(now.toLocalDate(), startTime);
        LocalDateTime end = LocalDateTime.of(now.toLocalDate(), endTime);

        if (!end.isAfter(start)) {
            end = end.plusDays(1);
        }
        if (now.isAfter(end)) {
            start = start.plusDays(1);
            end = end.plusDays(1);
        }

        if (now.isBefore(start)) {
            return new FlashSaleView(true, false, flashSaleTitle, "Bat dau sau", start);
        }
        return new FlashSaleView(true, true, flashSaleTitle, "Ket thuc sau", end);
    }

    private LocalTime parseTimeOrDefault(String value, LocalTime fallback) {
        try {
            return LocalTime.parse(value, DateTimeFormatter.ofPattern("H:mm"));
        } catch (Exception ignored) {
            return fallback;
        }
    }

    public record FlashSaleView(boolean enabled,
                                boolean active,
                                String title,
                                String countdownPrefix,
                                LocalDateTime targetTime) {
        public static FlashSaleView disabled() {
            return new FlashSaleView(false, false, "", "", null);
        }

        public String targetIso() {
            return targetTime == null ? "" : targetTime.toString();
        }
    }
}
