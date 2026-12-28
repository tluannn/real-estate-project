package com.devcamp.realestate.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

/** Nhân viên (bảng employees). */
@Entity
@Table(name = "employees")
public class Employee implements BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EmployeeID")
    private Integer id;

    @Size(max = 20, message = "Chỉ được nhập tối đa {max} ký tự")
    @NotBlank(message = "Vui lòng nhập họ")
    @Column(name = "LastName", length = 20)
    private String lastName;

    @Size(max = 10, message = "Chỉ được nhập tối đa {max} ký tự")
    @NotBlank(message = "Vui lòng nhập tên")
    @Column(name = "FirstName", length = 10)
    private String firstName;

    @Size(max = 30, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "Title", length = 30)
    private String title;

    @Size(max = 25, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "TitleOfCourtesy", length = 25)
    private String titleOfCourtesy;

    @Column(name = "BirthDate")
    private LocalDateTime birthDate;

    @Column(name = "HireDate")
    private LocalDateTime hireDate;

    @Size(max = 60, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "Address", length = 60)
    private String address;

    @Size(max = 15, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "City", length = 15)
    private String city;

    @Size(max = 15, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "Region", length = 15)
    private String region;

    @Size(max = 10, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "PostalCode", length = 10)
    private String postalCode;

    @Size(max = 15, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "Country", length = 15)
    private String country;

    @Size(max = 24, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "HomePhone", length = 24)
    private String homePhone;

    @Size(max = 4, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "Extension", length = 4)
    private String extension;

    @Size(max = 50, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "Photo", length = 50)
    private String photo;

    @Column(name = "Notes", columnDefinition = "longtext")
    private String notes;

    @Column(name = "ReportsTo")
    private Integer reportsTo;

    @Size(max = 50, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "Username", length = 50)
    private String username;

    @Size(max = 255, message = "Chỉ được nhập tối đa {max} ký tự")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(name = "Password", length = 255)
    private String password;

    @jakarta.validation.constraints.Email(message = "Email không đúng định dạng")
    @Size(max = 255, message = "Chỉ được nhập tối đa {max} ký tự")
    @Column(name = "Email", length = 255)
    private String email;

    @Pattern(regexp = "[YN]", message = "Trạng thái kích hoạt phải là Y hoặc N")
    @Column(name = "Activated", columnDefinition = "varchar(1)")
    private String activated = "Y";

    @JsonIgnore
    @Column(name = "Profile", columnDefinition = "longtext")
    private String profile;

    @Column(name = "UserLevel")
    private Integer userLevel = 0;

    @JsonIgnore
    @OneToMany(mappedBy = "handler", fetch = FetchType.LAZY)
    private List<Order> handledOrders;

    public List<Order> getHandledOrders() {
        return handledOrders;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTitleOfCourtesy() {
        return titleOfCourtesy;
    }

    public void setTitleOfCourtesy(String titleOfCourtesy) {
        this.titleOfCourtesy = titleOfCourtesy;
    }

    public LocalDateTime getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDateTime birthDate) {
        this.birthDate = birthDate;
    }

    public LocalDateTime getHireDate() {
        return hireDate;
    }

    public void setHireDate(LocalDateTime hireDate) {
        this.hireDate = hireDate;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getHomePhone() {
        return homePhone;
    }

    public void setHomePhone(String homePhone) {
        this.homePhone = homePhone;
    }

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Integer getReportsTo() {
        return reportsTo;
    }

    public void setReportsTo(Integer reportsTo) {
        this.reportsTo = reportsTo;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getActivated() {
        return activated;
    }

    public void setActivated(String activated) {
        this.activated = activated;
    }

    public String getProfile() {
        return profile;
    }

    public void setProfile(String profile) {
        this.profile = profile;
    }

    public Integer getUserLevel() {
        return userLevel;
    }

    public void setUserLevel(Integer userLevel) {
        this.userLevel = userLevel;
    }
}
