package com.devcamp.realestate.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** Đơn đặt hàng (bảng orders). */
@Entity(name = "PropertyOrder") // "Order" là từ khoá trong JPQL
@Table(name = "orders")
public class Order implements BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @NotNull(message = "Vui lòng chọn tin")
    @Column(name = "realestate_id")
    private Integer realestateId;

    @Column(name = "customer_id")
    private Integer customerId;

    @Size(max = 255, message = "Chỉ được nhập tối đa {max} ký tự")
    @NotBlank(message = "Vui lòng nhập họ tên")
    @Column(name = "full_name", length = 255)
    private String fullName;

    @Size(max = 20, message = "Chỉ được nhập tối đa {max} ký tự")
    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại gồm 10 số, bắt đầu bằng 0")
    @Column(name = "phone", length = 20)
    private String phone;

    @Email(message = "Địa chỉ thư điện tử chưa đúng định dạng")
    @Size(max = 150, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "email", length = 150)
    private String email;

    @Min(value = 0, message = "Loại yêu cầu không hợp lệ")
    @Max(value = 2, message = "Loại yêu cầu không hợp lệ")
    @Column(name = "order_type")
    private Integer orderType = 0;

    @Column(name = "visit_date")
    private LocalDate visitDate;

    @Size(max = 1000, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "message", length = 1000)
    private String message;

    @Min(value = 0, message = "Trạng thái đơn không hợp lệ")
    @Max(value = 3, message = "Trạng thái đơn không hợp lệ")
    @Column(name = "status")
    private Integer status = 0;

    @Size(max = 1000, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "note", length = 1000)
    private String note;

    @Column(name = "handled_by")
    private Integer handledBy;

    @CreationTimestamp
    @Column(name = "create_date", updatable = false)
    private LocalDateTime createDate;

    @UpdateTimestamp
    @Column(name = "update_date")
    private LocalDateTime updateDate;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", insertable = false, updatable = false)
    private Customer customer;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "realestate_id", insertable = false, updatable = false)
    private RealEstate realEstate;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handled_by", insertable = false, updatable = false)
    private Employee handler;

    public Customer getCustomer() {
        return customer;
    }

    public RealEstate getRealEstate() {
        return realEstate;
    }

    public Employee getHandler() {
        return handler;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getRealestateId() {
        return realestateId;
    }

    public void setRealestateId(Integer realestateId) {
        this.realestateId = realestateId;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Integer getOrderType() {
        return orderType;
    }

    public void setOrderType(Integer orderType) {
        this.orderType = orderType;
    }

    public LocalDate getVisitDate() {
        return visitDate;
    }

    public void setVisitDate(LocalDate visitDate) {
        this.visitDate = visitDate;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Integer getHandledBy() {
        return handledBy;
    }

    public void setHandledBy(Integer handledBy) {
        this.handledBy = handledBy;
    }

    public LocalDateTime getCreateDate() {
        return createDate;
    }

    public void setCreateDate(LocalDateTime createDate) {
        this.createDate = createDate;
    }

    public LocalDateTime getUpdateDate() {
        return updateDate;
    }

    public void setUpdateDate(LocalDateTime updateDate) {
        this.updateDate = updateDate;
    }
}
