package com.mehmetyildiz.dutypharmacy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "collector-api-configuration")
public class CollectorApiConfigurationProperties {

    private String authToken = "";
    private String workersJsonFile = "";
    private String workersJson = "[]";
    private int workerCount;
    private int workerMaxCount = 8;
    private int workerAutoCpuMultiplier = 2;
    private int workerMinTokensPerWorker = 3;
    private int workerProvinceStart = 1;
    private int workerProvinceEnd = 81;

    public String getAuthToken() {
        return authToken;
    }

    public void setAuthToken(String authToken) {
        this.authToken = authToken;
    }

    public String getWorkersJsonFile() {
        return workersJsonFile;
    }

    public void setWorkersJsonFile(String workersJsonFile) {
        this.workersJsonFile = workersJsonFile;
    }

    public String getWorkersJson() {
        return workersJson;
    }

    public void setWorkersJson(String workersJson) {
        this.workersJson = workersJson;
    }

    public int getWorkerCount() {
        return workerCount;
    }

    public void setWorkerCount(int workerCount) {
        this.workerCount = workerCount;
    }

    public int getWorkerMaxCount() {
        return workerMaxCount;
    }

    public void setWorkerMaxCount(int workerMaxCount) {
        this.workerMaxCount = workerMaxCount;
    }

    public int getWorkerAutoCpuMultiplier() {
        return workerAutoCpuMultiplier;
    }

    public void setWorkerAutoCpuMultiplier(int workerAutoCpuMultiplier) {
        this.workerAutoCpuMultiplier = workerAutoCpuMultiplier;
    }

    public int getWorkerMinTokensPerWorker() {
        return workerMinTokensPerWorker;
    }

    public void setWorkerMinTokensPerWorker(int workerMinTokensPerWorker) {
        this.workerMinTokensPerWorker = workerMinTokensPerWorker;
    }

    public int getWorkerProvinceStart() {
        return workerProvinceStart;
    }

    public void setWorkerProvinceStart(int workerProvinceStart) {
        this.workerProvinceStart = workerProvinceStart;
    }

    public int getWorkerProvinceEnd() {
        return workerProvinceEnd;
    }

    public void setWorkerProvinceEnd(int workerProvinceEnd) {
        this.workerProvinceEnd = workerProvinceEnd;
    }
}
