package com.devcamp.realestate.service;

import com.devcamp.realestate.dto.OrderRequest;
import com.devcamp.realestate.entity.Order;
import com.devcamp.realestate.entity.RealEstate;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.OrderRepository;
import com.devcamp.realestate.repository.RealEstateRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final int VISIT = 0;
    private static final int BUY = 1;
    private static final int RENT = 2;
    private static final int CANCELLED = 3;
    /** Đơn mới hoặc đã liên hệ, tức là chưa xử lý xong. */
    private static final List<Integer> OPEN = List.of(0, 1);
    /** Nhu cầu "Cần bán" của tin. */
    private static final int SALE = 0;

    private final OrderRepository orders;
    private final RealEstateRepository realEstates;

    public OrderService(OrderRepository orders, RealEstateRepository realEstates) {
        this.orders = orders;
        this.realEstates = realEstates;
    }

    /** @param customerId null nếu khách chưa đăng nhập */
    public Order place(OrderRequest req, Integer customerId) {
        Order o = new Order();
        o.setRealestateId(req.realestateId());
        o.setCustomerId(customerId);
        apply(o, req);
        // shortcut: hai yêu cầu gửi cùng lúc vẫn có thể lọt, cần khoá dòng tin nếu lượng đơn lớn
        if (orders.existsByRealestateIdAndPhoneAndOrderTypeAndStatusIn(
                o.getRealestateId(), o.getPhone(), o.getOrderType(), OPEN)) {
            throw ApiException.conflict("Bạn đã gửi yêu cầu cho tin này, vui lòng chờ nhân viên liên hệ");
        }
        return orders.save(o);
    }

    @Transactional
    public void edit(Integer id, Integer customerId, OrderRequest req) {
        Order o = editable(id, customerId);
        if (req.realestateId() != null && !req.realestateId().equals(o.getRealestateId())) {
            throw ApiException.badRequest("Không thể đổi tin bất động sản của đơn");
        }
        apply(o, req);
    }

    private void apply(Order o, OrderRequest req) {
        RealEstate r = realEstates.findByIdAndStatus(o.getRealestateId(), ListingService.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("Tin này không tồn tại hoặc đã ngừng hiển thị"));
        if (req.orderType() == VISIT && req.visitDate() == null) {
            throw ApiException.badRequest("Vui lòng chọn ngày hẹn xem");
        }
        if (req.orderType() == BUY && (r.getRequest() == null || r.getRequest() != SALE)) {
            throw ApiException.badRequest("Tin này không phải tin bán, không đặt mua được");
        }
        if (req.orderType() == RENT && (r.getPriceRent() == null || r.getPriceRent() <= 0)) {
            throw ApiException.badRequest("Tin này chỉ bán, không đặt thuê được");
        }
        o.setFullName(req.fullName().trim());
        o.setPhone(req.phone());
        o.setEmail(req.email() == null || req.email().isBlank() ? null : req.email().trim());
        o.setOrderType(req.orderType());
        o.setVisitDate(req.orderType() == VISIT ? req.visitDate() : null);
        o.setMessage(req.message());
    }

    public List<Order> mine(Integer customerId) {
        return orders.findByCustomerIdOrderByIdDesc(customerId);
    }

    private Order editable(Integer id, Integer customerId) {
        Order o = orders.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn của bạn"));
        if (!Integer.valueOf(0).equals(o.getStatus())) {
            throw ApiException.conflict("Đơn đã được xử lý, không thể sửa hoặc huỷ");
        }
        return o;
    }

    @Transactional
    public Order cancel(Integer id, Integer customerId) {
        Order o = editable(id, customerId);
        o.setStatus(CANCELLED);
        return orders.save(o);
    }
}
