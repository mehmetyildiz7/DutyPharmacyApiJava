package com.mehmetyildiz.dutypharmacy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "provinces")
public class Province {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "name", nullable = false, length = 20)
    private String name;

    @Column(name = "subdomain", length = 20)
    private String subdomain;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @OneToMany(mappedBy = "province")
    private List<DutyPharmacy> dutyPharmacies = new ArrayList<>();

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSubdomain() {
        return subdomain;
    }

    public void setSubdomain(String subdomain) {
        this.subdomain = subdomain;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<DutyPharmacy> getDutyPharmacies() {
        return dutyPharmacies;
    }

    public void setDutyPharmacies(List<DutyPharmacy> dutyPharmacies) {
        this.dutyPharmacies = dutyPharmacies;
    }
}
