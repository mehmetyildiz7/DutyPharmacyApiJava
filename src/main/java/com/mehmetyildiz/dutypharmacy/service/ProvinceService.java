package com.mehmetyildiz.dutypharmacy.service;

import com.mehmetyildiz.dutypharmacy.dto.ProvinceResponse;
import com.mehmetyildiz.dutypharmacy.entity.Province;
import com.mehmetyildiz.dutypharmacy.repository.ProvinceRepository;
import com.mehmetyildiz.dutypharmacy.util.TurkishTextNormalizer;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProvinceService {

    private static final List<Integer> PROVINCE_PRIORITY = List.of(
            34, 6, 35, 16, 7, 1, 41, 42, 33, 27, 63, 31, 21, 38, 10, 54, 55, 26, 52, 20);

    private final ProvinceRepository provinceRepository;

    public ProvinceService(ProvinceRepository provinceRepository) {
        this.provinceRepository = provinceRepository;
    }

    public List<ProvinceResponse> getProvinces() {
        return provinceRepository.findAllByOrderByIdAsc().stream()
                .map(province -> new ProvinceResponse(
                        province.getId(),
                        TurkishTextNormalizer.normalize(province.getName()),
                        province.isActive()))
                .toList();
    }

    public List<Province> findActiveProvincesInRange(int provinceStart, int provinceEnd) {
        return provinceRepository.findByActiveTrueAndIdBetweenOrderByIdAsc(provinceStart, provinceEnd).stream()
                .sorted((left, right) -> {
                    int leftPriority = priorityIndex(left.getId());
                    int rightPriority = priorityIndex(right.getId());
                    if (leftPriority != rightPriority) {
                        return Integer.compare(leftPriority, rightPriority);
                    }

                    return Integer.compare(left.getId(), right.getId());
                })
                .toList();
    }

    private int priorityIndex(Integer provinceId) {
        int index = PROVINCE_PRIORITY.indexOf(provinceId);
        return index >= 0 ? index : Integer.MAX_VALUE;
    }
}
