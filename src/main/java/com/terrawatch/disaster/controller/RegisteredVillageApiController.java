
package com.terrawatch.disaster.controller;

import com.terrawatch.disaster.entity.RegisteredVillage;
import com.terrawatch.disaster.repository.RegisteredVillageRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/registered-villages")
public class RegisteredVillageApiController {

    private final RegisteredVillageRepository villageRepo;

    public RegisteredVillageApiController(
            RegisteredVillageRepository villageRepo) {
        this.villageRepo = villageRepo;
    }

    @GetMapping
    public List<RegisteredVillage> getAllRegisteredVillages() {
        return villageRepo.findAll();
    }

    @GetMapping("/{id}")
    public org.springframework.http.ResponseEntity<RegisteredVillage>
            getRegisteredVillage(@PathVariable Long id) {

        return villageRepo.findById(id)
                .map(org.springframework.http.ResponseEntity::ok)
                .orElseGet(() ->
                    org.springframework.http.ResponseEntity.notFound().build()
                );
    }

    @GetMapping("/count")
    public long getRegisteredVillageCount() {
        return villageRepo.count();
    }
}
