package com.mehmetyildiz.dutypharmacy.repository;

import com.mehmetyildiz.dutypharmacy.entity.CollectorScraperApiToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CollectorScraperApiTokenRepository extends JpaRepository<CollectorScraperApiToken, Integer> {

    List<CollectorScraperApiToken> findByActiveTrueOrderByIdAsc();

    Optional<CollectorScraperApiToken> findByTokenValue(String tokenValue);

    long countByActiveTrue();
}
