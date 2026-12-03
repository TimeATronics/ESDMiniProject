package com.iiitb.cse513b.project.common;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.iiitb.cse513b.project.entity.Admin;
import com.iiitb.cse513b.project.repository.AdminRepository;
import com.iiitb.cse513b.project.entity.Bill;
import com.iiitb.cse513b.project.repository.BillRepository;
import com.iiitb.cse513b.project.entity.Role;
import com.iiitb.cse513b.project.entity.User;
import com.iiitb.cse513b.project.repository.UserRepository;

/**
 * Bootstraps a fresh database with the first admin account and a few demo bills.
 * Once an admin exists, accounts are managed entirely from the portal.
 */
@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final BillRepository billRepository;
    private final String adminEmail;

    public DataSeeder(
        UserRepository userRepository,
        AdminRepository adminRepository,
        BillRepository billRepository,
        @Value("${app.bootstrap.admin-email:}") String adminEmail
    ) {
        this.userRepository = userRepository;
        this.adminRepository = adminRepository;
        this.billRepository = billRepository;
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0 && StringUtils.hasText(adminEmail)) {
            User adminUser = new User(adminEmail, "Portal", "Admin", Role.ADMIN);
            adminUser.addAdminProfile();
            userRepository.save(adminUser);
            log.info("Seeded the first admin account: {}", adminEmail);
        }

        if (billRepository.count() == 0) {
            Admin admin = adminRepository.findAll().stream().findFirst().orElse(null);
            if (admin == null) return;
            LocalDate today = LocalDate.now();
            billRepository.save(new Bill(
                "Semester 1 Tuition Fee",
                new BigDecimal("75000.00"),
                today.minusDays(20),
                today.plusDays(20),
                admin
            ));
            billRepository.save(new Bill(
                "Hostel Fee - Term 1",
                new BigDecimal("30000.00"),
                today.minusDays(20),
                today.plusDays(20),
                admin
            ));
            log.info("Seeded demo bills.");
        }
    }
}
