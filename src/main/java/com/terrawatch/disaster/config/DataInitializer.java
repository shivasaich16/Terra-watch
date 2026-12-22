package com.terrawatch.disaster.config;

import com.terrawatch.disaster.entity.RegisteredVillage;
import com.terrawatch.disaster.entity.RescueTeam;
import com.terrawatch.disaster.entity.Role;
import com.terrawatch.disaster.entity.User;
import com.terrawatch.disaster.repository.RegisteredVillageRepository;
import com.terrawatch.disaster.repository.RescueTeamRepository;
import com.terrawatch.disaster.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * Seeds baseline registered villages and rescue units when starting against
 * an empty MySQL database, and optionally creates a bootstrap admin from env vars.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final RegisteredVillageRepository villageRepo;
    private final RescueTeamRepository teamRepo;
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    public DataInitializer(RegisteredVillageRepository villageRepo,
                           RescueTeamRepository teamRepo,
                           UserRepository userRepo,
                           PasswordEncoder passwordEncoder,
                           AppProperties props) {
        this.villageRepo = villageRepo;
        this.teamRepo = teamRepo;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    public void run(String... args) {
        if (villageRepo.count() == 0) {
            villageRepo.saveAll(List.of(
                    village("CEN-101", "Dehra Central", "North Valley", "30.3165000", "78.0322000", "3.50", 14200),
                    village("CEN-102", "Rishikesh Crossing", "East Basin", "30.0869000", "78.2676000", "3.00", 11800),
                    village("CEN-103", "Mussoorie Ridge", "Upper Hills", "30.4598000", "78.0644000", "2.50", 8400)
            ));
        }

        if (teamRepo.count() == 0) {
            teamRepo.saveAll(List.of(
                    team("R1-MED", "Alpha Medical Unit", RescueTeam.Specialty.MEDICAL, "30.3200000", "78.0400000", 10, "Dr. A. Mehta", "CH-01"),
                    team("R2-SAR", "Bravo Search & Rescue", RescueTeam.Specialty.SEARCH_RESCUE, "30.3700000", "78.0900000", 14, "Cmdr. K. Nair", "CH-02"),
                    team("R3-EVAC", "Charlie Evacuation Fleet", RescueTeam.Specialty.EVACUATION, "30.2900000", "78.0600000", 24, "Capt. R. Verma", "CH-03"),
                    team("R4-AIR", "Delta Aerial Support", RescueTeam.Specialty.AERIAL_SUPPORT, "30.4100000", "78.0200000", 6, "Lt. S. Kapoor", "CH-04")
            ));
        }

        String bootEmail = props.getSecurity().getBootstrapAdminEmail();
        String bootPass = props.getSecurity().getBootstrapAdminPassword();
        if (bootEmail != null && !bootEmail.isBlank()
                && bootPass != null && bootPass.length() >= 8
                && userRepo.countByRole(Role.ROLE_ADMIN) < 2) {
            String normalized = bootEmail.trim().toLowerCase(Locale.ROOT);
            if (userRepo.findByEmail(normalized).isEmpty()) {
                User admin = new User();
                admin.setEmail(normalized);
                admin.setFullName("Operations Commander");
                admin.setDepartment("Disaster Response Command");
                admin.setRadioCallsign("CMD-01");
                admin.setAssignedRegion("All Sectors");
                admin.setRole(Role.ROLE_ADMIN);
                admin.setPasswordHash(passwordEncoder.encode(bootPass));
                admin.setActive(true);
                userRepo.save(admin);
            }
        }
    }

    private RegisteredVillage village(String code, String name, String district,
                                      String lat, String lng, String radiusKm, int pop) {
        RegisteredVillage v = new RegisteredVillage();
        v.setCensusCode(code);
        v.setName(name);
        v.setDistrict(district);
        v.setLatitude(new BigDecimal(lat));
        v.setLongitude(new BigDecimal(lng));
        v.setBoundaryRadiusKm(new BigDecimal(radiusKm));
        v.setEstimatedPopulation(pop);
        return v;
    }

    private RescueTeam team(String callsign, String name, RescueTeam.Specialty spec,
                            String lat, String lng, int cap, String cmdr, String ch) {
        RescueTeam t = new RescueTeam();
        t.setCallsign(callsign);
        t.setTeamName(name);
        t.setSpecialty(spec);
        t.setBaseLatitude(new BigDecimal(lat));
        t.setBaseLongitude(new BigDecimal(lng));
        t.setCapacity(cap);
        t.setStatus(RescueTeam.Status.AVAILABLE);
        t.setCommanderName(cmdr);
        t.setRadioChannel(ch);
        return t;
    }
}
