package com.mehmetyildiz.dutypharmacy.service;

import com.mehmetyildiz.dutypharmacy.dto.ProvinceResponse;
import com.mehmetyildiz.dutypharmacy.entity.Province;
import com.mehmetyildiz.dutypharmacy.repository.ProvinceRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProvinceService {

    private final ProvinceRepository provinceRepository;

    public ProvinceService(ProvinceRepository provinceRepository) {
        this.provinceRepository = provinceRepository;
    }

    public List<ProvinceResponse> getProvinces() {
        return provinceRepository.findAllByOrderByIdAsc().stream()
                .map(province -> new ProvinceResponse(
                        province.getId(),
                        province.getName(),
                        province.isActive()))
                .toList();
    }

    public List<Province> findActiveProvincesInRange(int provinceStart, int provinceEnd) {
        return provinceRepository.findByActiveTrueAndIdBetweenOrderByIdAsc(provinceStart, provinceEnd);
    }
}
