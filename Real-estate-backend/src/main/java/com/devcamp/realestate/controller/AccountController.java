package com.devcamp.realestate.controller;

import com.devcamp.realestate.dto.ListingCard;
import com.devcamp.realestate.dto.ListingRequest;
import com.devcamp.realestate.entity.Order;
import com.devcamp.realestate.security.CurrentUser;
import com.devcamp.realestate.service.ListingService;
import com.devcamp.realestate.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
@Tag(name = "Tài khoản khách hàng")
public class AccountController {

    private final ListingService listings;
    private final OrderService orders;

    public AccountController(ListingService listings, OrderService orders) {
        this.listings = listings;
        this.orders = orders;
    }

    @GetMapping("/listings")
    @Operation(summary = "Tin tôi đã đăng")
    public List<ListingCard> myListings(@AuthenticationPrincipal CurrentUser user) {
        return listings.mine(user.id());
    }

    @PostMapping("/listings")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Đăng tin, chờ quản trị duyệt")
    public ListingCard create(@Valid @RequestBody ListingRequest req, @AuthenticationPrincipal CurrentUser user) {
        return listings.create(req, user.id());
    }

    @PutMapping("/listings/{id}")
    @Operation(summary = "Sửa tin của tôi, tin quay lại trạng thái chờ duyệt")
    public ListingCard update(@PathVariable Integer id, @Valid @RequestBody ListingRequest req,
                              @AuthenticationPrincipal CurrentUser user) {
        return listings.update(id, req, user.id());
    }

    @PutMapping("/listings/{id}/hide")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Ẩn tin của tôi")
    public void hide(@PathVariable Integer id, @AuthenticationPrincipal CurrentUser user) {
        listings.hide(id, user.id());
    }

    @GetMapping("/orders")
    @Operation(summary = "Đơn đặt của tôi")
    public List<Order> myOrders(@AuthenticationPrincipal CurrentUser user) {
        // Ghi chú nội bộ của nhân viên không gửi cho khách
        List<Order> list = orders.mine(user.id());
        list.forEach(o -> o.setNote(null));
        return list;
    }

    @PutMapping("/orders/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Huỷ đơn khi chưa được xử lý")
    public void cancel(@PathVariable Integer id, @AuthenticationPrincipal CurrentUser user) {
        orders.cancel(id, user.id());
    }
}
