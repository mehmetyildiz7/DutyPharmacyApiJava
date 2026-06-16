package com.mehmetyildiz.dutypharmacy.service;

import com.mehmetyildiz.dutypharmacy.dto.DutyPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.NearestDutyPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.OutdatedPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.entity.DutyPharmacy;
import com.mehmetyildiz.dutypharmacy.projection.ProvinceBorder;
import com.mehmetyildiz.dutypharmacy.repository.DutyPharmacyRepository;
import com.mehmetyildiz.dutypharmacy.util.TurkishTextNormalizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DutyPharmacyService {

    private static final ZoneId TURKEY_ZONE = ZoneId.of("Europe/Istanbul");

    private final DutyPharmacyRepository dutyPharmacyRepository;

    public DutyPharmacyService(DutyPharmacyRepository dutyPharmacyRepository) {
        this.dutyPharmacyRepository = dutyPharmacyRepository;
    }

    public List<DutyPharmacyResponse> getDutyPharmacies(Integer provinceId) {
        List<DutyPharmacy> provincePharmacies = dutyPharmacyRepository.findByProvinceIdOrderByNameAsc(provinceId);
        List<DutyPharmacy> currentDutyPharmacies = provincePharmacies.stream()
                .filter(this::isCurrentDutyPharmacy)
                .toList();
        List<DutyPharmacy> pharmaciesToServe = currentDutyPharmacies.isEmpty()
                ? provincePharmacies
                : currentDutyPharmacies;

        return pharmaciesToServe.stream()
                .map(dutyPharmacy -> new DutyPharmacyResponse(
                        TurkishTextNormalizer.normalize(dutyPharmacy.getName()),
                        TurkishTextNormalizer.normalize(dutyPharmacy.getPhone()),
                        TurkishTextNormalizer.normalize(dutyPharmacy.getAddress()),
                        TurkishTextNormalizer.normalize(dutyPharmacy.getDistrictName()),
                        TurkishTextNormalizer.normalize(dutyPharmacy.getProvince().getName()),
                        dutyPharmacy.getLatitude(),
                        dutyPharmacy.getLongitude(),
                        dutyPharmacy.getCreationDate()))
                .toList();
    }

    public NearestDutyPharmacyResponse findNearestDutyPharmacy(double latitude, double longitude) {
        List<DutyPharmacy> pharmaciesWithCoordinates = dutyPharmacyRepository.findAllWithCoordinates();
        List<DutyPharmacy> currentDutyPharmacies = pharmaciesWithCoordinates.stream()
                .filter(this::isCurrentDutyPharmacy)
                .toList();
        List<DutyPharmacy> pharmaciesToSearch = currentDutyPharmacies.isEmpty()
                ? pharmaciesWithCoordinates
                : currentDutyPharmacies;

        return pharmaciesToSearch.stream()
                .min(Comparator.comparingDouble(pharmacy -> distanceInKilometers(
                        latitude,
                        longitude,
                        pharmacy.getLatitude(),
                        pharmacy.getLongitude())))
                .map(pharmacy -> new NearestDutyPharmacyResponse(
                        pharmacy.getProvinceId(),
                        TurkishTextNormalizer.normalize(pharmacy.getName()),
                        TurkishTextNormalizer.normalize(pharmacy.getPhone()),
                        TurkishTextNormalizer.normalize(pharmacy.getAddress()),
                        TurkishTextNormalizer.normalize(pharmacy.getDistrictName()),
                        pharmacy.getLatitude(),
                        pharmacy.getLongitude(),
                        distanceInKilometers(
                                latitude,
                                longitude,
                                pharmacy.getLatitude(),
                                pharmacy.getLongitude()),
                        pharmacy.getCreationDate()))
                .orElseThrow(() -> new IllegalStateException("No duty pharmacies with coordinates found"));
    }

    public List<OutdatedPharmacyResponse> getOutdatedPharmacies() {
        LocalDateTime todayAtMidnight = LocalDate.now(TURKEY_ZONE).atStartOfDay();

        Map<Integer, Long> counts = dutyPharmacyRepository.findByCreationDateBefore(todayAtMidnight).stream()
                .collect(Collectors.groupingBy(DutyPharmacy::getProvinceId, Collectors.counting()));

        return counts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByKey().reversed())
                .map(entry -> new OutdatedPharmacyResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    public List<ProvinceBorder> getProvinceMinMaxCoordinates() {
        return dutyPharmacyRepository.findAllWithCoordinates().stream()
                .filter(this::isCurrentDutyPharmacy)
                .collect(Collectors.groupingBy(DutyPharmacy::getProvinceId))
                .entrySet()
                .stream()
                .map(entry -> {
                    List<DutyPharmacy> pharmacies = entry.getValue();
                    return new ProvinceBorder(
                            entry.getKey(),
                            pharmacies.stream().mapToDouble(DutyPharmacy::getLatitude).min().orElse(0),
                            pharmacies.stream().mapToDouble(DutyPharmacy::getLatitude).max().orElse(0),
                            pharmacies.stream().mapToDouble(DutyPharmacy::getLongitude).min().orElse(0),
                            pharmacies.stream().mapToDouble(DutyPharmacy::getLongitude).max().orElse(0));
                })
                .toList();
    }

    @Transactional
    public void replaceRange(int provinceId, List<DutyPharmacy> dutyPharmacies) {
        dutyPharmacyRepository.deleteByProvinceId(provinceId);
        dutyPharmacyRepository.flush();
        dutyPharmacyRepository.saveAll(dutyPharmacies);
    }

    private double distanceInKilometers(double sourceLatitude,
                                        double sourceLongitude,
                                        double targetLatitude,
                                        double targetLongitude) {
        double earthRadiusKm = 6371.0;
        double latitudeDiff = Math.toRadians(targetLatitude - sourceLatitude);
        double longitudeDiff = Math.toRadians(targetLongitude - sourceLongitude);
        double sourceLatitudeRad = Math.toRadians(sourceLatitude);
        double targetLatitudeRad = Math.toRadians(targetLatitude);

        double a = Math.sin(latitudeDiff / 2) * Math.sin(latitudeDiff / 2)
                + Math.cos(sourceLatitudeRad) * Math.cos(targetLatitudeRad)
                * Math.sin(longitudeDiff / 2) * Math.sin(longitudeDiff / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusKm * c;
    }

    private boolean isCurrentDutyPharmacy(DutyPharmacy dutyPharmacy) {
        LocalDateTime creationDate = dutyPharmacy.getCreationDate();
        if (creationDate == null) {
            return false;
        }

        return !creationDate.isBefore(LocalDate.now(TURKEY_ZONE).atStartOfDay());
    }
}
