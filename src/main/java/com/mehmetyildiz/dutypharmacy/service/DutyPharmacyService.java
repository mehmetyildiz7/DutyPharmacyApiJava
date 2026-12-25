package com.mehmetyildiz.dutypharmacy.service;

import com.mehmetyildiz.dutypharmacy.dto.DutyPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.NearestDutyPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.OutdatedPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.entity.DutyPharmacy;
import com.mehmetyildiz.dutypharmacy.projection.ProvinceBorder;
import com.mehmetyildiz.dutypharmacy.repository.DutyPharmacyRepository;
import com.mehmetyildiz.dutypharmacy.util.TurkishTextNormalizer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DutyPharmacyService {

    private static final ZoneId TURKEY_ZONE = ZoneId.of("Europe/Istanbul");

    private final DutyPharmacyRepository dutyPharmacyRepository;
    private final Clock clock;
    private final LocalTime dutyPeriodRollover;

    @Autowired
    public DutyPharmacyService(DutyPharmacyRepository dutyPharmacyRepository,
                               @Value("${duty-pharmacy.duty-period-rollover:08:30}") String rollover) {
        this(dutyPharmacyRepository, Clock.system(TURKEY_ZONE), LocalTime.parse(rollover));
    }

    DutyPharmacyService(DutyPharmacyRepository dutyPharmacyRepository,
                        Clock clock,
                        LocalTime dutyPeriodRollover) {
        this.dutyPharmacyRepository = dutyPharmacyRepository;
        this.clock = clock;
        this.dutyPeriodRollover = dutyPeriodRollover;
    }

    public List<DutyPharmacyResponse> getDutyPharmacies(Integer provinceId) {
        List<DutyPharmacy> provincePharmacies = dutyPharmacyRepository.findByProvinceIdOrderByNameAsc(provinceId);

        return provincePharmacies.stream()
                .map(pharmacy -> new DutyPharmacyResponse(
                        TurkishTextNormalizer.normalize(pharmacy.getName()),
                        TurkishTextNormalizer.normalize(pharmacy.getPhone()),
                        TurkishTextNormalizer.normalize(pharmacy.getAddress()),
                        TurkishTextNormalizer.normalize(pharmacy.getDistrictName()),
                        TurkishTextNormalizer.normalize(pharmacy.getProvince().getName()),
                        pharmacy.getLatitude(),
                        pharmacy.getLongitude(),
                        pharmacy.getCreationDate(),
                        pharmacy.getDutyDate()))
                .toList();
    }

    public NearestDutyPharmacyResponse findNearestDutyPharmacy(double latitude, double longitude) {
        List<DutyPharmacy> pharmacies = dutyPharmacyRepository.findAllWithCoordinates();
        List<DutyPharmacy> current = currentProvinceBatches(pharmacies);
        List<DutyPharmacy> candidates = current.isEmpty()
                ? pharmacies
                : current;

        return candidates.stream()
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
                        pharmacy.getCreationDate(),
                        pharmacy.getDutyDate()))
                .orElseThrow(() -> new IllegalStateException("No duty pharmacies with coordinates found"));
    }

    public List<OutdatedPharmacyResponse> getOutdatedPharmacies() {
        Map<Integer, Long> counts = dutyPharmacyRepository.findByCreationDateBefore(currentDutyPeriodStart()).stream()
                .collect(Collectors.groupingBy(DutyPharmacy::getProvinceId, Collectors.counting()));

        return counts.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByKey().reversed())
                .map(entry -> new OutdatedPharmacyResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    public List<ProvinceBorder> getProvinceMinMaxCoordinates() {
        return currentProvinceBatches(dutyPharmacyRepository.findAllWithCoordinates()).stream()
                .collect(Collectors.groupingBy(DutyPharmacy::getProvinceId))
                .entrySet()
                .stream()
                .map(entry -> {
                    List<DutyPharmacy> group = entry.getValue();
                    return new ProvinceBorder(
                            entry.getKey(),
                            group.stream().mapToDouble(DutyPharmacy::getLatitude).min().orElse(0),
                            group.stream().mapToDouble(DutyPharmacy::getLatitude).max().orElse(0),
                            group.stream().mapToDouble(DutyPharmacy::getLongitude).min().orElse(0),
                            group.stream().mapToDouble(DutyPharmacy::getLongitude).max().orElse(0));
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
        double radius = 6371.0;
        double latitudeDiff = Math.toRadians(targetLatitude - sourceLatitude);
        double longitudeDiff = Math.toRadians(targetLongitude - sourceLongitude);
        double sourceLatitudeRad = Math.toRadians(sourceLatitude);
        double targetLatitudeRad = Math.toRadians(targetLatitude);

        double a = Math.sin(latitudeDiff / 2) * Math.sin(latitudeDiff / 2)
                + Math.cos(sourceLatitudeRad) * Math.cos(targetLatitudeRad)
                * Math.sin(longitudeDiff / 2) * Math.sin(longitudeDiff / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return radius * c;
    }

    LocalDateTime currentDutyPeriodStart() {
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), TURKEY_ZONE);
        LocalDate day = now.toLocalTime().isBefore(dutyPeriodRollover)
                ? now.toLocalDate().minusDays(1)
                : now.toLocalDate();
        return day.atTime(dutyPeriodRollover);
    }

    private List<DutyPharmacy> currentProvinceBatches(List<DutyPharmacy> pharmacies) {
        LocalDateTime cutoff = currentDutyPeriodStart();
        Set<Integer> currentProvinces = pharmacies.stream()
                .filter(p -> p.getCreationDate() != null && !p.getCreationDate().isBefore(cutoff))
                .map(DutyPharmacy::getProvinceId)
                .collect(Collectors.toSet());

        return pharmacies.stream()
                .filter(p -> currentProvinces.contains(p.getProvinceId()))
                .toList();
    }
}
