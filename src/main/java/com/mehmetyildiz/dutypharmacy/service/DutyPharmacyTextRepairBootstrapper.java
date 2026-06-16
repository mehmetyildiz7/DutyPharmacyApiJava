package com.mehmetyildiz.dutypharmacy.service;

import com.mehmetyildiz.dutypharmacy.entity.DutyPharmacy;
import com.mehmetyildiz.dutypharmacy.entity.Province;
import com.mehmetyildiz.dutypharmacy.repository.DutyPharmacyRepository;
import com.mehmetyildiz.dutypharmacy.repository.ProvinceRepository;
import com.mehmetyildiz.dutypharmacy.util.TurkishTextNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Component
public class DutyPharmacyTextRepairBootstrapper {

    private static final Logger log = LoggerFactory.getLogger(DutyPharmacyTextRepairBootstrapper.class);

    private final DutyPharmacyRepository dutyPharmacyRepository;
    private final ProvinceRepository provinceRepository;

    public DutyPharmacyTextRepairBootstrapper(DutyPharmacyRepository dutyPharmacyRepository,
                                              ProvinceRepository provinceRepository) {
        this.dutyPharmacyRepository = dutyPharmacyRepository;
        this.provinceRepository = provinceRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void repairStoredTextOnStartup() {
        int provinceUpdates = repairProvinces();
        int pharmacyUpdates = repairDutyPharmacies();

        if (provinceUpdates > 0 || pharmacyUpdates > 0) {
            log.info("Repaired {} province record(s) and {} duty pharmacy record(s) with normalized Turkish text",
                    provinceUpdates,
                    pharmacyUpdates);
        } else {
            log.info("Turkish text repair found no corrupted records");
        }
    }

    private int repairProvinces() {
        List<Province> provinces = provinceRepository.findAll();
        List<Province> dirty = new ArrayList<>();

        for (Province province : provinces) {
            String repairedName = TurkishTextNormalizer.normalize(province.getName());
            String repairedSubdomain = TurkishTextNormalizer.normalize(province.getSubdomain());
            boolean changed = !repairedName.equals(province.getName()) || !repairedSubdomain.equals(province.getSubdomain());

            if (changed) {
                province.setName(repairedName);
                province.setSubdomain(repairedSubdomain);
                dirty.add(province);
            }
        }

        if (!dirty.isEmpty()) {
            provinceRepository.saveAll(dirty);
        }

        return dirty.size();
    }

    private int repairDutyPharmacies() {
        List<DutyPharmacy> dutyPharmacies = dutyPharmacyRepository.findAll();
        List<DutyPharmacy> dirty = new ArrayList<>();

        for (DutyPharmacy dutyPharmacy : dutyPharmacies) {
            String repairedName = TurkishTextNormalizer.normalize(dutyPharmacy.getName());
            String repairedPhone = TurkishTextNormalizer.normalize(dutyPharmacy.getPhone());
            String repairedAddress = TurkishTextNormalizer.normalize(dutyPharmacy.getAddress());
            String repairedDistrict = TurkishTextNormalizer.normalize(dutyPharmacy.getDistrictName());

            boolean changed = !repairedName.equals(dutyPharmacy.getName())
                    || !repairedPhone.equals(dutyPharmacy.getPhone())
                    || !repairedAddress.equals(dutyPharmacy.getAddress())
                    || !repairedDistrict.equals(dutyPharmacy.getDistrictName());

            if (changed) {
                dutyPharmacy.setName(repairedName);
                dutyPharmacy.setPhone(repairedPhone);
                dutyPharmacy.setAddress(repairedAddress);
                dutyPharmacy.setDistrictName(repairedDistrict);
                dirty.add(dutyPharmacy);
            }
        }

        if (!dirty.isEmpty()) {
            dutyPharmacyRepository.saveAll(dirty);
        }

        return dirty.size();
    }
}
