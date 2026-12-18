package com.yumorus.wbh.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumorus.wbh.entity.Order;
import com.yumorus.wbh.websocket.NotificationWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gui thong bao realtime (WebSocket) toi trinh duyet cua user dang online.
 * Module Checkout goi notifyNewOrder(order) sau khi tao don thanh cong.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationWebSocketHandler handler;
    private final ObjectMapper objectMapper;

    public void sendToUser(Long userId, String type, String title, String message, String link) {
        if (userId == null) return;
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("type", type);
            payload.put("title", title);
            payload.put("message", message);
            payload.put("link", link);
            payload.put("time", LocalDateTime.now().toString());
            handler.sendToUser(userId, objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.warn("Không gửi được thông báo tới user {}: {}", userId, e.getMessage());
        }
    }

    /** Bao cho chu shop khi co don hang moi. */
    public void notifyNewOrder(Order order) {
        if (order.getShop() == null) return;
        sendToUser(order.getShop().getOwner().getId(), "NEW_ORDER",
                "Đơn hàng mới #" + order.getId(),
                "Khách " + order.getLastName() + " " + order.getFirstName() + " vừa đặt đơn hàng.",
                "/vendor/orders/" + order.getId());
    }
}
