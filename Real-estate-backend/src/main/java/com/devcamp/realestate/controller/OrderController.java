package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.Order;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.EmployeeRepository;
import com.devcamp.realestate.repository.OrderRepository;
import com.devcamp.realestate.security.CurrentUser;
import com.devcamp.realestate.security.Role;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Đơn đặt hàng")
public class OrderController extends CrudController<Order> {

    public OrderController(OrderRepository repository, EmployeeRepository employees, CrudSupport support) {
        super(new CrudService<>(Order.class, repository, support) {
            private CurrentUser currentUser() {
                return (CurrentUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            }

            @Override
            public Order create(JsonNode body) {
                if (body != null && body.hasNonNull("handledBy")) {
                    validateHandler(body.get("handledBy").asInt());
                }
                return super.create(body);
            }

            @Override
            public Order update(Integer id, JsonNode body) {
                Order current = get(id);
                int prevStatus = current.getStatus() == null ? 0 : current.getStatus();
                Integer prevHandler = current.getHandledBy();
                if (body != null && body.has("status") && !body.get("status").isNull()) {
                    int nextStatus = body.get("status").asInt(-1);
                    if ((prevStatus == 2 || prevStatus == 3) && nextStatus != prevStatus) {
                        throw ApiException.badRequest("Không thể thay đổi trạng thái đơn đã hoàn thành hoặc đã huỷ");
                    }
                    if (prevStatus == 1 && nextStatus == 0) {
                        throw ApiException.badRequest("Không thể chuyển ngược trạng thái đơn về Mới");
                    }
                }
                if (body != null && body.hasNonNull("handledBy")) {
                    int nextHandler = body.get("handledBy").asInt();
                    CurrentUser user = currentUser();
                    if (user.role() != Role.ADMIN && !user.id().equals(nextHandler)) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "Nhân viên không được gán đơn cho người khác");
                    }
                    if (user.role() != Role.ADMIN && prevHandler != null && !prevHandler.equals(user.id())) {
                        throw new ApiException(HttpStatus.FORBIDDEN, "Đơn này đang do nhân viên khác phụ trách");
                    }
                    validateHandler(nextHandler);
                }
                return super.update(id, body);
            }

            private void validateHandler(int handlerId) {
                CurrentUser user = currentUser();
                if (user.role() != Role.ADMIN && !user.id().equals(handlerId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Nhân viên không được gán đơn cho người khác");
                }
                if (!employees.existsById(handlerId)) {
                    throw ApiException.badRequest("Nhân viên xử lý không tồn tại");
                }
            }
        });
    }
}
