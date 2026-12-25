package com.mehmetyildiz.dutypharmacy.repository;

import com.mehmetyildiz.dutypharmacy.entity.Province;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProvinceRepository extends JpaRepository<Province, Integer> {

    List<Province> findAllByOrderByIdAsc();

    List<Province> findByActiveTrueAndIdBetweenOrderByIdAsc(Integer provinceStart, Integer provinceEnd);

    long countByActiveTrue();
}
