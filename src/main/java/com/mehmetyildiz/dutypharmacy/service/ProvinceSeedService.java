package com.mehmetyildiz.dutypharmacy.service;

import com.mehmetyildiz.dutypharmacy.entity.Province;
import com.mehmetyildiz.dutypharmacy.repository.ProvinceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProvinceSeedService {

    private static final Logger log = LoggerFactory.getLogger(ProvinceSeedService.class);

    private final ProvinceRepository provinceRepository;

    public ProvinceSeedService(ProvinceRepository provinceRepository) {
        this.provinceRepository = provinceRepository;
    }

    @Transactional
    public void synchronizeProvinces() {
        List<ProvinceSeedRecord> seeds = loadSeedRecords();
        Map<Integer, Province> existingById = provinceRepository.findAllByOrderByIdAsc().stream()
                .collect(Collectors.toMap(Province::getId, Function.identity()));
        List<Province> provincesToSave = new ArrayList<>();

        for (ProvinceSeedRecord seed : seeds) {
            Province current = existingById.get(seed.id());
            if (current == null) {
                Province province = new Province();
                province.setId(seed.id());
                province.setName(seed.name());
                province.setSubdomain(seed.subdomain());
                province.setActive(seed.active());
                provincesToSave.add(province);
                continue;
            }

            boolean changed = false;
            if (!seed.name().equals(current.getName())) {
                current.setName(seed.name());
                changed = true;
            }
            if (!seed.subdomain().equals(current.getSubdomain())) {
                current.setSubdomain(seed.subdomain());
                changed = true;
            }
            if (seed.active() != current.isActive()) {
                current.setActive(seed.active());
                changed = true;
            }
            if (changed) {
                provincesToSave.add(current);
            }
        }

        if (!provincesToSave.isEmpty()) {
            provincesToSave.sort(Comparator.comparingInt(Province::getId));
            provinceRepository.saveAll(provincesToSave);
            log.info("Synchronized {} province records", provincesToSave.size());
        }
    }

    private List<ProvinceSeedRecord> loadSeedRecords() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("provinces.csv").getInputStream(),
                StandardCharsets.UTF_8))) {
            List<ProvinceSeedRecord> records = new ArrayList<>();
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                if (firstLine && line.startsWith("id,")) {
                    firstLine = false;
                    continue;
                }

                String[] parts = line.split(",", -1);
                records.add(new ProvinceSeedRecord(
                        Integer.parseInt(parts[0]),
                        parts[1],
                        parts[2],
                        Boolean.parseBoolean(parts[3])));
                firstLine = false;
            }
            return records;
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to load province seed data", exception);
        }
    }

    private record ProvinceSeedRecord(int id, String name, String subdomain, boolean active) {
    }
}
