package com.devcamp.realestate.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.hibernate.annotations.CreationTimestamp;

/** Tin bất động sản (bảng realestate). */
@Entity
@Table(name = "realestate")
public class RealEstate implements BaseEntity {

    /** Ảnh chỉ là tên file trong thư mục uploads, không nhận đường dẫn cha hay liên kết ngoài. */
    public static final String PHOTO_PATTERN = "(?is)(?!.*(\\.\\.|https?://)).*";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Size(max = 2000, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "title", length = 2000)
    private String title;

    @Column(name = "type")
    private Integer type;

    @Min(value = 0, message = "Nhu cầu không hợp lệ")
    @Max(value = 4, message = "Nhu cầu không hợp lệ")
    @Column(name = "request")
    private Integer request;

    @Column(name = "province_id")
    private Integer provinceId;

    @Column(name = "district_id")
    private Integer districtId;

    @Column(name = "wards_id")
    private Integer wardsId;

    @Column(name = "street_id")
    private Integer streetId;

    @Column(name = "project_id")
    private Integer projectId;

    @Size(max = 2000, message = "Chỉ được nhập tối đa {max} ký tự")
    @NotBlank(message = "Vui lòng nhập địa chỉ")
    @Column(name = "address", length = 2000)
    private String address;

    @Column(name = "customer_id")
    private Integer customerId;

    @PositiveOrZero(message = "Giá không được âm")
    @Column(name = "price")
    private Long price;

    @PositiveOrZero(message = "Giá tối thiểu không được âm")
    @Column(name = "price_min")
    private Long priceMin;

    @Column(name = "price_time")
    private Integer priceTime;

    @CreationTimestamp
    @Column(name = "date_create", updatable = false)
    private LocalDateTime dateCreate;

    @PositiveOrZero(message = "Diện tích không được âm")
    @Column(name = "acreage")
    private BigDecimal acreage;

    @Min(value = 0, message = "Hướng không hợp lệ")
    @Max(value = 7, message = "Hướng không hợp lệ")
    @Column(name = "direction")
    private Integer direction;

    @Column(name = "total_floors")
    private Integer totalFloors;

    @Column(name = "number_floors")
    private Integer numberFloors;

    @PositiveOrZero(message = "Số phòng vệ sinh không được âm")
    @Column(name = "bath")
    private Integer bath;

    @Size(max = 10, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "apart_code", length = 10)
    private String apartCode;

    @Column(name = "wall_area")
    private BigDecimal wallArea;

    @PositiveOrZero(message = "Số phòng ngủ không được âm")
    @Column(name = "bedroom")
    private Integer bedroom;

    @Column(name = "balcony")
    private Integer balcony;

    @Size(max = 255, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "landscape_view", length = 255)
    private String landscapeView;

    @Column(name = "apart_loca")
    private Integer apartLoca;

    @Column(name = "apart_type")
    private Integer apartType;

    @Min(value = 0, message = "Nội thất không hợp lệ")
    @Max(value = 3, message = "Nội thất không hợp lệ")
    @Column(name = "furniture_type")
    private Integer furnitureType;

    @PositiveOrZero(message = "Giá thuê không được âm")
    @Column(name = "price_rent")
    private Long priceRent;

    @Column(name = "return_rate")
    private Double returnRate;

    @Column(name = "legal_doc")
    private Integer legalDoc;

    @Size(max = 2000, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "description", length = 2000)
    private String description;

    @Column(name = "width_y")
    private Integer widthY;

    @Column(name = "long_x")
    private Integer longX;

    @Column(name = "street_house")
    private Integer streetHouse;

    @Column(name = "FSBO")
    private Integer fsbo;

    @Column(name = "view_num")
    private Integer viewNum = 0;

    @Column(name = "create_by")
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer createBy;

    @Column(name = "update_by")
    private Integer updateBy;

    @Size(max = 200, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "shape", length = 200)
    private String shape;

    @Column(name = "distance2facade")
    private Integer distance2facade;

    @Column(name = "adjacent_facade_num")
    private Integer adjacentFacadeNum;

    @Size(max = 200, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "adjacent_road", length = 200)
    private String adjacentRoad;

    @Column(name = "alley_min_width")
    private Integer alleyMinWidth;

    @Column(name = "adjacent_alley_min_width")
    private Integer adjacentAlleyMinWidth;

    @Column(name = "factor")
    private Integer factor;

    @Size(max = 2000, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "structure", length = 2000)
    private String structure;

    @PositiveOrZero(message = "Diện tích sàn không được âm")
    @Column(name = "DTSXD")
    private Integer dtsxd;

    @Min(value = 0, message = "Chất lượng còn lại phải từ 0 đến 100")
    @Max(value = 100, message = "Chất lượng còn lại phải từ 0 đến 100")
    @Column(name = "CLCL")
    private Integer clcl;

    @Column(name = "CTXD_price")
    private Integer ctxdPrice;

    @Column(name = "CTXD_value")
    private Integer ctxdValue;

    @Size(max = 2000, message = "Chỉ được nhập tối đa {max} ký tự")
    @Pattern(regexp = PHOTO_PATTERN, message = "Tên ảnh không hợp lệ")
    @Column(name = "photo", length = 2000)
    private String photo = "";

    @Column(name = "_lat")
    private Double lat;

    @Column(name = "_lng")
    private Double lng;

    @Min(value = 0, message = "Trạng thái không hợp lệ")
    @Max(value = 4, message = "Trạng thái không hợp lệ")
    @Column(name = "status")
    private Integer status = 1;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", insertable = false, updatable = false)
    private Project project;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", insertable = false, updatable = false)
    private Customer customer;

    @JsonIgnore
    @OneToMany(mappedBy = "realEstate", fetch = FetchType.LAZY)
    private List<Order> orders;

    public Project getProject() {
        return project;
    }

    public Customer getCustomer() {
        return customer;
    }

    public List<Order> getOrders() {
        return orders;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }

    public Integer getRequest() {
        return request;
    }

    public void setRequest(Integer request) {
        this.request = request;
    }

    public Integer getProvinceId() {
        return provinceId;
    }

    public void setProvinceId(Integer provinceId) {
        this.provinceId = provinceId;
    }

    public Integer getDistrictId() {
        return districtId;
    }

    public void setDistrictId(Integer districtId) {
        this.districtId = districtId;
    }

    public Integer getWardsId() {
        return wardsId;
    }

    public void setWardsId(Integer wardsId) {
        this.wardsId = wardsId;
    }

    public Integer getStreetId() {
        return streetId;
    }

    public void setStreetId(Integer streetId) {
        this.streetId = streetId;
    }

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Integer customerId) {
        this.customerId = customerId;
    }

    public Long getPrice() {
        return price;
    }

    public void setPrice(Long price) {
        this.price = price;
    }

    public Long getPriceMin() {
        return priceMin;
    }

    public void setPriceMin(Long priceMin) {
        this.priceMin = priceMin;
    }

    public Integer getPriceTime() {
        return priceTime;
    }

    public void setPriceTime(Integer priceTime) {
        this.priceTime = priceTime;
    }

    public LocalDateTime getDateCreate() {
        return dateCreate;
    }

    public void setDateCreate(LocalDateTime dateCreate) {
        this.dateCreate = dateCreate;
    }

    public BigDecimal getAcreage() {
        return acreage;
    }

    public void setAcreage(BigDecimal acreage) {
        this.acreage = acreage;
    }

    public Integer getDirection() {
        return direction;
    }

    public void setDirection(Integer direction) {
        this.direction = direction;
    }

    public Integer getTotalFloors() {
        return totalFloors;
    }

    public void setTotalFloors(Integer totalFloors) {
        this.totalFloors = totalFloors;
    }

    public Integer getNumberFloors() {
        return numberFloors;
    }

    public void setNumberFloors(Integer numberFloors) {
        this.numberFloors = numberFloors;
    }

    public Integer getBath() {
        return bath;
    }

    public void setBath(Integer bath) {
        this.bath = bath;
    }

    public String getApartCode() {
        return apartCode;
    }

    public void setApartCode(String apartCode) {
        this.apartCode = apartCode;
    }

    public BigDecimal getWallArea() {
        return wallArea;
    }

    public void setWallArea(BigDecimal wallArea) {
        this.wallArea = wallArea;
    }

    public Integer getBedroom() {
        return bedroom;
    }

    public void setBedroom(Integer bedroom) {
        this.bedroom = bedroom;
    }

    public Integer getBalcony() {
        return balcony;
    }

    public void setBalcony(Integer balcony) {
        this.balcony = balcony;
    }

    public String getLandscapeView() {
        return landscapeView;
    }

    public void setLandscapeView(String landscapeView) {
        this.landscapeView = landscapeView;
    }

    public Integer getApartLoca() {
        return apartLoca;
    }

    public void setApartLoca(Integer apartLoca) {
        this.apartLoca = apartLoca;
    }

    public Integer getApartType() {
        return apartType;
    }

    public void setApartType(Integer apartType) {
        this.apartType = apartType;
    }

    public Integer getFurnitureType() {
        return furnitureType;
    }

    public void setFurnitureType(Integer furnitureType) {
        this.furnitureType = furnitureType;
    }

    public Long getPriceRent() {
        return priceRent;
    }

    public void setPriceRent(Long priceRent) {
        this.priceRent = priceRent;
    }

    public Double getReturnRate() {
        return returnRate;
    }

    public void setReturnRate(Double returnRate) {
        this.returnRate = returnRate;
    }

    public Integer getLegalDoc() {
        return legalDoc;
    }

    public void setLegalDoc(Integer legalDoc) {
        this.legalDoc = legalDoc;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getWidthY() {
        return widthY;
    }

    public void setWidthY(Integer widthY) {
        this.widthY = widthY;
    }

    public Integer getLongX() {
        return longX;
    }

    public void setLongX(Integer longX) {
        this.longX = longX;
    }

    public Integer getStreetHouse() {
        return streetHouse;
    }

    public void setStreetHouse(Integer streetHouse) {
        this.streetHouse = streetHouse;
    }

    public Integer getFsbo() {
        return fsbo;
    }

    public void setFsbo(Integer fsbo) {
        this.fsbo = fsbo;
    }

    public Integer getViewNum() {
        return viewNum;
    }

    public void setViewNum(Integer viewNum) {
        this.viewNum = viewNum;
    }

    public Integer getCreateBy() {
        return createBy;
    }

    public void setCreateBy(Integer createBy) {
        this.createBy = createBy;
    }

    public Integer getUpdateBy() {
        return updateBy;
    }

    public void setUpdateBy(Integer updateBy) {
        this.updateBy = updateBy;
    }

    public String getShape() {
        return shape;
    }

    public void setShape(String shape) {
        this.shape = shape;
    }

    public Integer getDistance2facade() {
        return distance2facade;
    }

    public void setDistance2facade(Integer distance2facade) {
        this.distance2facade = distance2facade;
    }

    public Integer getAdjacentFacadeNum() {
        return adjacentFacadeNum;
    }

    public void setAdjacentFacadeNum(Integer adjacentFacadeNum) {
        this.adjacentFacadeNum = adjacentFacadeNum;
    }

    public String getAdjacentRoad() {
        return adjacentRoad;
    }

    public void setAdjacentRoad(String adjacentRoad) {
        this.adjacentRoad = adjacentRoad;
    }

    public Integer getAlleyMinWidth() {
        return alleyMinWidth;
    }

    public void setAlleyMinWidth(Integer alleyMinWidth) {
        this.alleyMinWidth = alleyMinWidth;
    }

    public Integer getAdjacentAlleyMinWidth() {
        return adjacentAlleyMinWidth;
    }

    public void setAdjacentAlleyMinWidth(Integer adjacentAlleyMinWidth) {
        this.adjacentAlleyMinWidth = adjacentAlleyMinWidth;
    }

    public Integer getFactor() {
        return factor;
    }

    public void setFactor(Integer factor) {
        this.factor = factor;
    }

    public String getStructure() {
        return structure;
    }

    public void setStructure(String structure) {
        this.structure = structure;
    }

    public Integer getDtsxd() {
        return dtsxd;
    }

    public void setDtsxd(Integer dtsxd) {
        this.dtsxd = dtsxd;
    }

    public Integer getClcl() {
        return clcl;
    }

    public void setClcl(Integer clcl) {
        this.clcl = clcl;
    }

    public Integer getCtxdPrice() {
        return ctxdPrice;
    }

    public void setCtxdPrice(Integer ctxdPrice) {
        this.ctxdPrice = ctxdPrice;
    }

    public Integer getCtxdValue() {
        return ctxdValue;
    }

    public void setCtxdValue(Integer ctxdValue) {
        this.ctxdValue = ctxdValue;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public Double getLat() {
        return lat;
    }

    public void setLat(Double lat) {
        this.lat = lat;
    }

    public Double getLng() {
        return lng;
    }

    public void setLng(Double lng) {
        this.lng = lng;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
