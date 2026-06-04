package com.mehmetyildiz.dutypharmacy.controller;

import com.mehmetyildiz.dutypharmacy.dto.DutyPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.NearestDutyPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.OutdatedPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.ProvinceResponse;
import com.mehmetyildiz.dutypharmacy.projection.ProvinceBorder;
import com.mehmetyildiz.dutypharmacy.service.DutyPharmacyService;
import com.mehmetyildiz.dutypharmacy.service.ProvinceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/province", "/Province"})
public class ProvinceController {

    private final ProvinceService provinceService;
    private final DutyPharmacyService dutyPharmacyService;

    private volatile List<ProvinceBorder> provinceBorders = List.of();

    public ProvinceController(ProvinceService provinceService,
                              DutyPharmacyService dutyPharmacyService) {
        this.provinceService = provinceService;
        this.dutyPharmacyService = dutyPharmacyService;
    }

    @RequestMapping(
            path = {"/CheckHealth", "/checkhealth"},
            method = {RequestMethod.GET, RequestMethod.HEAD}
    )
    public ResponseEntity<Void> checkHealth() {
        return ResponseEntity.ok().build();
    }

    @GetMapping({"/GetProvinces", "/getprovinces"})
    public ResponseEntity<List<ProvinceResponse>> getProvinces() {
        try {
            return ResponseEntity.ok(provinceService.getProvinces());
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/GetNearestDutyPharmacies", "/getnearestdutypharmacies"})
    public ResponseEntity<NearestDutyPharmacyResponse> getNearestDutyPharmacies(
            @RequestParam double latitude,
            @RequestParam double longitude) {
        try {
            return ResponseEntity.ok(dutyPharmacyService.findNearestDutyPharmacy(latitude, longitude));
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/GetOutdatedPharmacies", "/getoutdatedpharmacies"})
    public ResponseEntity<List<OutdatedPharmacyResponse>> getOutdatedPharmacies(
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude) {
        try {
            return ResponseEntity.ok(dutyPharmacyService.getOutdatedPharmacies());
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/SetDutyPharmacyBorders", "/setdutypharmacyborders"})
    public ResponseEntity<Void> setDutyPharmacyBorders() {
        try {
            provinceBorders = dutyPharmacyService.getProvinceMinMaxCoordinates();
            return ResponseEntity.ok().build();
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/GetDutyPharmacies", "/getdutypharmacies"})
    public ResponseEntity<List<DutyPharmacyResponse>> getDutyPharmacies(@RequestParam Integer provinceId) {
        try {
            return ResponseEntity.ok(dutyPharmacyService.getDutyPharmacies(provinceId));
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
