package com.pension.pension_Tool.entity;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UserTest {

    //Verifies default values of a new User instance are correctly initialized
    @Test
    void defaults_areCorrect() {
        User u = new User();

        // primitives / simple fields
        assertThat(u.getId()).isNull();
        assertThat(u.getFullName()).isNull();
        assertThat(u.getEmail()).isNull();
        assertThat(u.getPassword()).isNull();
        assertThat(u.getPensionSchemeType()).isNull();
        assertThat(u.getWorkStartDate()).isNull();
        assertThat(u.getRetirementDate()).isNull();
        assertThat(u.getSalary()).isEqualTo(0.0);

        // nullable numbers default to null
        assertThat(u.getPersonalPensionRate()).isNull();
        assertThat(u.getMonthlyContribution()).isNull();
        assertThat(u.getProjectedSavingsAtRetirement()).isNull();

        // role / flags
        assertThat(u.getRole()).isEqualTo("USER");
        assertThat(u.isEmailVerified()).isFalse();
        assertThat(u.getContributionStatus()).isNull();

        // collections
        assertThat(u.getSalaryHistory()).isNotNull().isEmpty();
        assertThat(u.getEmployers()).isNotNull().isEmpty();

        // employer mapping
        assertThat(u.getEmployerId()).isNull();
    }

    //Ensures getters and setters work properly by storing and retrieving values
    @Test
    void settersAndGetters_roundTripValues() {
        User u = new User();

        u.setId("id-1");
        u.setFullName("Alice Example");
        u.setWorkStartDate("2020-01-01");
        u.setRetirementDate("2060-12-31");
        u.setEmail("alice@example.com");
        u.setPensionSchemeType("Workplace Pension");
        u.setPassword("hashed");
        u.setSalary(50_000.0);
        u.setPersonalPensionRate(7.5);
        u.setMonthlyContribution(312.50);
        u.setProjectedSavingsAtRetirement(123_456.0);
        u.setRole("ADMIN");
        u.setEmailVerified(true);
        u.setContributionStatus("ACTIVE");
        u.setEmployerId("emp123");

        assertThat(u.getId()).isEqualTo("id-1");
        assertThat(u.getFullName()).isEqualTo("Alice Example");
        assertThat(u.getWorkStartDate()).isEqualTo("2020-01-01");
        assertThat(u.getRetirementDate()).isEqualTo("2060-12-31");
        assertThat(u.getEmail()).isEqualTo("alice@example.com");
        assertThat(u.getPensionSchemeType()).isEqualTo("Workplace Pension");
        assertThat(u.getPassword()).isEqualTo("hashed");
        assertThat(u.getSalary()).isEqualTo(50_000.0);
        assertThat(u.getPersonalPensionRate()).isEqualTo(7.5);
        assertThat(u.getMonthlyContribution()).isEqualTo(312.50);
        assertThat(u.getProjectedSavingsAtRetirement()).isEqualTo(123_456.0);
        assertThat(u.getRole()).isEqualTo("ADMIN");
        assertThat(u.isEmailVerified()).isTrue();
        assertThat(u.getContributionStatus()).isEqualTo("ACTIVE");
        assertThat(u.getEmployerId()).isEqualTo("emp123");
    }

    //Confirms salary history list works correctly and supports adding and updating entries
    @Test
    void salaryHistory_addEntries_keepsValues() {
        User u = new User();

        Date d1 = new Date(1672531200000L); // 2023-01-01
        Date d2 = new Date(1688169600000L); // 2023-07-01

        User.SalaryEntry e1 = new User.SalaryEntry(40_000.0, d1);
        User.SalaryEntry e2 = new User.SalaryEntry(45_000.0, d2);

        // add and assert
        u.getSalaryHistory().add(e1);
        u.getSalaryHistory().add(e2);

        assertThat(u.getSalaryHistory()).hasSize(2);
        assertThat(u.getSalaryHistory().get(0).getAmount()).isEqualTo(40_000.0);
        assertThat(u.getSalaryHistory().get(0).getUpdatedAt()).isEqualTo(d1);
        assertThat(u.getSalaryHistory().get(1).getAmount()).isEqualTo(45_000.0);
        assertThat(u.getSalaryHistory().get(1).getUpdatedAt()).isEqualTo(d2);

        // exercise setters on inner class
        u.getSalaryHistory().get(1).setAmount(46_000.0);
        assertThat(u.getSalaryHistory().get(1).getAmount()).isEqualTo(46_000.0);
    }

    //Ensures employers list is initialized non-null and can be replaced if needed
    @Test
    void employersList_isReplaceableAndNonNull() {
        User u = new User();

        // default non-null
        assertThat(u.getEmployers()).isNotNull().isEmpty();

        // you can replace the list if needed
        List<Employer> customList = new ArrayList<>();
        u.setEmployers(customList);
        assertThat(u.getEmployers()).isSameAs(customList);
    }
}
