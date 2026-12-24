package com.devcamp.realestate.service;

import com.devcamp.realestate.dto.OrderRequest;
import com.devcamp.realestate.entity.Order;
import com.devcamp.realestate.entity.RealEstate;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.OrderRepository;
import com.devcamp.realestate.repository.RealEstateRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class OrderService {

    private static final int VISIT = 0;
    private static final int BUY = 1;
    private static final int RENT = 2;
    private static final int CANCELLED = 3;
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
        RealEstate r = realEstates.findByIdAndStatus(req.realestateId(), ListingService.PUBLISHED)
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
        Order o = new Order();
        o.setRealestateId(r.getId());
        o.setCustomerId(customerId);
        o.setFullName(req.fullName().trim());
        o.setPhone(req.phone());
        o.setEmail(req.email() == null || req.email().isBlank() ? null : req.email().trim());
        o.setOrderType(req.orderType());
        o.setVisitDate(req.visitDate());
        o.setMessage(req.message());
        return orders.save(o);
    }

    public List<Order> mine(Integer customerId) {
        return orders.findByCustomerIdOrderByIdDesc(customerId);
    }

    public Order cancel(Integer id, Integer customerId) {
        Order o = orders.findById(id).filter(x -> customerId.equals(x.getCustomerId()))
                .orElseThrow(() -> ApiException.notFound("Không tìm thấy đơn của bạn"));
        if (o.getStatus() != 0) {
            throw ApiException.conflict("Đơn đã được xử lý, vui lòng gọi nhân viên để huỷ");
        }
        o.setStatus(CANCELLED);
        return orders.save(o);
    }
}
