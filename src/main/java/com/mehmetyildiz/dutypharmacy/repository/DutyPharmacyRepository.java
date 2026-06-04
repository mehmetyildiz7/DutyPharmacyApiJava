package com.mehmetyildiz.dutypharmacy.repository;

import com.mehmetyildiz.dutypharmacy.entity.DutyPharmacy;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface DutyPharmacyRepository extends JpaRepository<DutyPharmacy, Integer> {

    @EntityGraph(attributePaths = "province")
    List<DutyPharmacy> findByProvinceIdOrderByNameAsc(Integer provinceId);

    @EntityGraph(attributePaths = "province")
    @Query("select d from DutyPharmacy d where d.latitude is not null and d.longitude is not null")
    List<DutyPharmacy> findAllWithCoordinates();

    List<DutyPharmacy> findByCreationDateBefore(LocalDateTime cutoff);

    long deleteByProvinceId(Integer provinceId);
}
