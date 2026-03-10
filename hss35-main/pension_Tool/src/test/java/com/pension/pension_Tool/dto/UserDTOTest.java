package com.pension.pension_Tool.dto;

import com.pension.pension_Tool.entity.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserDTOTest {

    //Verifies constructor copies fields from User entity but excludes the password
    @Test
    void ctor_fromUser_copiesExpectedFields_andDoesNotCopyPassword() {
        // given a domain user
        User u = new User();
        u.setFullName("Alice Example");
        u.setEmail("alice@example.com");
        u.setWorkStartDate("2020-01-01");
        u.setRetirementDate("2060-12-31");
        u.setPensionSchemeType("Workplace Pension");
        u.setSalary(50_000.0);
        u.setPersonalPensionRate(7.5);
        u.setEmployerId("emp123");
        u.setPassword("SHOULD_NOT_LEAK");

        // when
        UserDTO dto = new UserDTO(u);

        // then: all mapped fields
        assertThat(dto.getFullName()).isEqualTo("Alice Example");
        assertThat(dto.getEmail()).isEqualTo("alice@example.com");
        assertThat(dto.getWorkStartDate()).isEqualTo("2020-01-01");
        assertThat(dto.getRetirementDate()).isEqualTo("2060-12-31");
        assertThat(dto.getPensionSchemeType()).isEqualTo("Workplace Pension");
        assertThat(dto.getSalary()).isEqualTo(50_000.0);
        assertThat(dto.getPersonalPensionRate()).isEqualTo(7.5);
        assertThat(dto.getEmployerId()).isEqualTo("emp123");

        // and password is intentionally NOT copied by the ctor
        assertThat(dto.getPassword()).isNull();
    }

    //Ensures constructor handles null fields gracefully without throwing errors
    @Test
    void ctor_handlesNullables_gracefully() {
        User u = new User();
        u.setEmail("nulls@example.com");
        u.setPersonalPensionRate(null); // nullable
        u.setEmployerId(null);
        u.setPensionSchemeType(null);

        UserDTO dto = new UserDTO(u);

        assertThat(dto.getEmail()).isEqualTo("nulls@example.com");
        assertThat(dto.getPersonalPensionRate()).isNull();
        assertThat(dto.getEmployerId()).isNull();
        assertThat(dto.getPensionSchemeType()).isNull();
    }

    //Confirms getters and setters correctly store and retrieve values
    @Test
    void settersAndGetters_roundTripValues() {
        UserDTO dto = new UserDTO();

        dto.setFullName("Bob Person");
        dto.setEmail("bob@example.com");
        dto.setWorkStartDate("2019-05-01");
        dto.setRetirementDate("2059-05-01");
        dto.setPensionSchemeType("Personal Pension");
        dto.setPassword("plainOrHashed");
        dto.setSalary(42_500.0);
        dto.setPersonalPensionRate(10.0);
        dto.setEmployerId("emp999");

        assertThat(dto.getFullName()).isEqualTo("Bob Person");
        assertThat(dto.getEmail()).isEqualTo("bob@example.com");
        assertThat(dto.getWorkStartDate()).isEqualTo("2019-05-01");
        assertThat(dto.getRetirementDate()).isEqualTo("2059-05-01");
        assertThat(dto.getPensionSchemeType()).isEqualTo("Personal Pension");
        assertThat(dto.getPassword()).isEqualTo("plainOrHashed");
        assertThat(dto.getSalary()).isEqualTo(42_500.0);
        assertThat(dto.getPersonalPensionRate()).isEqualTo(10.0);
        assertThat(dto.getEmployerId()).isEqualTo("emp999");
    }
}
