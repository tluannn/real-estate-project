package com.devcamp.realestate.controller;

import com.devcamp.realestate.dto.ListingCard;
import com.devcamp.realestate.dto.ListingRequest;
import com.devcamp.realestate.dto.OrderRequest;
import com.devcamp.realestate.entity.Order;
import com.devcamp.realestate.security.CurrentUser;
import com.devcamp.realestate.service.ListingMapper;
import com.devcamp.realestate.service.ListingService;
import com.devcamp.realestate.service.OrderService;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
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

    @GetMapping("/listings/{id}")
    @Operation(summary = "Chi tiết tin của tôi")
    public ListingCard myListing(@PathVariable Integer id, @AuthenticationPrincipal CurrentUser user) {
        return listings.myListing(id, user.id());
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

    public record CustomerOrder(@JsonUnwrapped Order order, String listingTitle) {}

    @GetMapping("/orders")
    @Operation(summary = "Đơn đặt của tôi")
    public List<CustomerOrder> myOrders(@AuthenticationPrincipal CurrentUser user) {
        return orders.mine(user.id()).stream().map(o -> {
            o.setNote(null);
            o.setHandledBy(null);
            var listing = o.getRealEstate();
            return new CustomerOrder(o, listing == null ? null : ListingMapper.titleOf(listing, listing.getProject()));
        }).toList();
    }

    @PutMapping("/orders/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Sửa đơn mới của tôi")
    public void editOrder(@PathVariable Integer id, @Valid @RequestBody OrderRequest req,
                          @AuthenticationPrincipal CurrentUser user) {
        orders.edit(id, user.id(), req);
    }

    @PutMapping("/orders/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Huỷ đơn khi chưa được xử lý")
    public void cancel(@PathVariable Integer id, @AuthenticationPrincipal CurrentUser user) {
        orders.cancel(id, user.id());
    }
}
