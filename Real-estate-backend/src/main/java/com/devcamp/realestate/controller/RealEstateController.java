package com.devcamp.realestate.controller;

import com.devcamp.realestate.entity.RealEstate;
import com.devcamp.realestate.exception.ApiException;
import com.devcamp.realestate.repository.RealEstateRepository;
import com.devcamp.realestate.security.CurrentUser;
import com.devcamp.realestate.security.Role;
import com.devcamp.realestate.service.CrudService;
import com.devcamp.realestate.service.CrudSupport;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/realestates")
@Tag(name = "Tin bất động sản")
public class RealEstateController extends CrudController<RealEstate> {

    public RealEstateController(RealEstateRepository repository, CrudSupport support) {
        super(new CrudService<>(RealEstate.class, repository, support) {
            private CurrentUser currentUser() {
                return (CurrentUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            }

            @Override
            protected void beforeSave(RealEstate listing, String oldPassword) {
                if (listing.getId() == null) {
                    listing.setCreateBy(currentUser().id());
                }
            }

            @Override
            protected void beforeDelete(RealEstate listing) {
                CurrentUser user = currentUser();
                boolean ownedByStaff = listing.getCustomerId() == null && user.id().equals(listing.getCreateBy());
                if (user.role() != Role.ADMIN && !ownedByStaff) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "Bạn chỉ được xoá tin do chính mình tạo");
                }
            }
        });
    }
}
