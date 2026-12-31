package com.devcamp.realestate.repository;

import com.devcamp.realestate.entity.RealEstate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface RealEstateRepository extends BaseRepository<RealEstate> {

    Optional<RealEstate> findByIdAndStatus(Integer id, Integer status);

    @Query("select r.customerId, count(r) from RealEstate r where r.customerId in :ids group by r.customerId")
    List<Object[]> countByCustomers(List<Integer> ids);

    List<RealEstate> findByCustomerIdOrderByIdDesc(Integer customerId);

    /** Tăng lượt xem ngay trong SQL để hai lượt xem cùng lúc không ghi đè nhau. */
    @Transactional
    @Modifying
    @Query("update RealEstate r set r.viewNum = coalesce(r.viewNum, 0) + 1 where r.id = :id")
    void increaseView(Integer id);

    @Query("select r from RealEstate r where r.status = 1 and r.id <> :id and r.request = :request "
            + "and (r.projectId = :projectId or r.districtId = :districtId) "
            + "order by case when r.projectId = :projectId then 0 else 1 end, r.id desc")
    List<RealEstate> findSimilar(Integer id, Integer request, Integer projectId, Integer districtId, Pageable pageable);

    @Query("select r.status, count(r) from RealEstate r group by r.status")
    List<Object[]> countByStatus();

    @Query("select r.request, count(r) from RealEstate r where r.status = 1 group by r.request")
    List<Object[]> countByRequest();

    @Query("select distinct r.bath from RealEstate r where r.status = 1 and r.bath > 0 order by r.bath")
    List<Integer> publishedBaths();

    @Query("select distinct r.legalDoc from RealEstate r where r.status = 1 and r.legalDoc > 0 order by r.legalDoc")
    List<Integer> publishedLegalCodes();

    @Query("select r.projectId, count(r) from RealEstate r where r.status = 1 and r.projectId is not null "
            + "group by r.projectId order by count(r) desc")
    List<Object[]> countByProject(Pageable pageable);

    @Query("select r.districtId, count(r) from RealEstate r where r.status = 1 and r.districtId is not null "
            + "group by r.districtId order by count(r) desc")
    List<Object[]> countByDistrict(Pageable pageable);

    @Query("select year(r.dateCreate), month(r.dateCreate), count(r) from RealEstate r "
            + "group by year(r.dateCreate), month(r.dateCreate) "
            + "order by year(r.dateCreate) desc, month(r.dateCreate) desc")
    List<Object[]> countByMonth(Pageable pageable);

    @Query("select r.price, r.priceRent, r.acreage from RealEstate r "
            + "where r.status = 1 and r.request = :request and r.projectId = :projectId")
    List<Object[]> marketPricesByProject(Integer projectId, Integer request);

    @Query("select r.price, r.priceRent, r.acreage from RealEstate r "
            + "where r.status = 1 and r.request = :request and r.districtId = :districtId")
    List<Object[]> marketPricesByDistrict(Integer districtId, Integer request);
}
