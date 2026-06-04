package com.mehmetyildiz.dutypharmacy.config;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.util.ArrayList;
import java.util.List;

public class CollectorWorkerDefinition {

    @JsonAlias("ProvinceStart")
    private int provinceStart;
    @JsonAlias("ProvinceEnd")
    private int provinceEnd;
    @JsonAlias("ScraperApiTokenList")
    private List<String> scraperApiTokenList = new ArrayList<>();
    @JsonAlias("IsActive")
    private boolean active;

    public int getProvinceStart() {
        return provinceStart;
    }

    public void setProvinceStart(int provinceStart) {
        this.provinceStart = provinceStart;
    }

    public int getProvinceEnd() {
        return provinceEnd;
    }

    public void setProvinceEnd(int provinceEnd) {
        this.provinceEnd = provinceEnd;
    }

    public List<String> getScraperApiTokenList() {
        return scraperApiTokenList;
    }

    public void setScraperApiTokenList(List<String> scraperApiTokenList) {
        this.scraperApiTokenList = scraperApiTokenList;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
