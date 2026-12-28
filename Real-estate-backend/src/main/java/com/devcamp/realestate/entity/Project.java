package com.devcamp.realestate.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/** Dự án (bảng project). */
@Entity
@Table(name = "project")
public class Project implements BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Size(max = 200, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "_name", length = 200)
    private String name;

    @Column(name = "_province_id")
    private Integer provinceId;

    @Column(name = "_district_id")
    private Integer districtId;

    @Column(name = "_ward_id")
    private Integer wardId;

    @Column(name = "_street_id")
    private Integer streetId;

    @Size(max = 1000, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "address", length = 1000)
    private String address;

    @Column(name = "slogan", columnDefinition = "mediumtext")
    private String slogan;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "acreage")
    private BigDecimal acreage;

    @Column(name = "construct_area")
    private BigDecimal constructArea;

    @Min(value = 0, message = "Số block không được âm")
    @Column(name = "num_block")
    private Integer numBlock;

    @Size(max = 500, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "num_floors", length = 500)
    private String numFloors;

    @NotNull(message = "Vui lòng nhập số căn hộ")
    @Min(value = 0, message = "Số căn hộ không được âm")
    @Column(name = "num_apartment")
    private Integer numApartment = 0;

    @Size(max = 500, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "apartmentt_area", length = 500)
    private String apartmentArea;

    @NotNull(message = "Vui lòng chọn chủ đầu tư")
    @Column(name = "investor")
    private Integer investor = 0;

    @Column(name = "construction_contractor")
    private Integer constructionContractor;

    @Column(name = "`design unit`")
    private Integer designUnit;

    @Size(max = 1000, message = "Chỉ được nhập tối đa {max} ký tự")
    @NotNull(message = "Vui lòng nhập tiện ích")
    @Column(name = "utilities", length = 1000)
    private String utilities = "";

    @Size(max = 1000, message = "Chỉ được nhập tối đa {max} ký tự")
    @NotNull(message = "Vui lòng nhập liên kết vùng")
    @Column(name = "region_link", length = 1000)
    private String regionLink = "";

    @Size(max = 5000, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "photo", length = 5000)
    private String photo;

    @Column(name = "_lat")
    private Double lat;

    @Column(name = "_lng")
    private Double lng;

    @JsonIgnore
    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY)
    private List<RealEstate> realEstates;

    public List<RealEstate> getRealEstates() {
        return realEstates;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public Integer getWardId() {
        return wardId;
    }

    public void setWardId(Integer wardId) {
        this.wardId = wardId;
    }

    public Integer getStreetId() {
        return streetId;
    }

    public void setStreetId(Integer streetId) {
        this.streetId = streetId;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getSlogan() {
        return slogan;
    }

    public void setSlogan(String slogan) {
        this.slogan = slogan;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getAcreage() {
        return acreage;
    }

    public void setAcreage(BigDecimal acreage) {
        this.acreage = acreage;
    }

    public BigDecimal getConstructArea() {
        return constructArea;
    }

    public void setConstructArea(BigDecimal constructArea) {
        this.constructArea = constructArea;
    }

    public Integer getNumBlock() {
        return numBlock;
    }

    public void setNumBlock(Integer numBlock) {
        this.numBlock = numBlock;
    }

    public String getNumFloors() {
        return numFloors;
    }

    public void setNumFloors(String numFloors) {
        this.numFloors = numFloors;
    }

    public Integer getNumApartment() {
        return numApartment;
    }

    public void setNumApartment(Integer numApartment) {
        this.numApartment = numApartment;
    }

    public String getApartmentArea() {
        return apartmentArea;
    }

    public void setApartmentArea(String apartmentArea) {
        this.apartmentArea = apartmentArea;
    }

    public Integer getInvestor() {
        return investor;
    }

    public void setInvestor(Integer investor) {
        this.investor = investor;
    }

    public Integer getConstructionContractor() {
        return constructionContractor;
    }

    public void setConstructionContractor(Integer constructionContractor) {
        this.constructionContractor = constructionContractor;
    }

    public Integer getDesignUnit() {
        return designUnit;
    }

    public void setDesignUnit(Integer designUnit) {
        this.designUnit = designUnit;
    }

    public String getUtilities() {
        return utilities;
    }

    public void setUtilities(String utilities) {
        this.utilities = utilities;
    }

    public String getRegionLink() {
        return regionLink;
    }

    public void setRegionLink(String regionLink) {
        this.regionLink = regionLink;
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
}
