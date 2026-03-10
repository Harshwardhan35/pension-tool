package com.pension.pension_Tool.service.impl;

import com.pension.pension_Tool.entity.Statement;
import com.pension.pension_Tool.repository.StatementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StatementServiceImplTest {

    @Mock
    private StatementRepository statementRepository;

    @InjectMocks
    private StatementServiceImpl service;

    //Saves a new Statement with correct fields and a timestamp close to "now"
    @Test
    void saveStatement_savesCorrectEntity_withRecentTimestamp() {
        // given
        String email = "user@example.com";
        String msg   = "Pension deducted";
        double amt   = 200.00;

        long before = System.currentTimeMillis();

        // when
        service.saveStatement(email, msg, amt);

        // then
        ArgumentCaptor<Statement> cap = ArgumentCaptor.forClass(Statement.class);
        verify(statementRepository, times(1)).save(cap.capture());

        Statement saved = cap.getValue();
        assertThat(saved.getUserEmail()).isEqualTo(email);
        assertThat(saved.getMessage()).isEqualTo(msg);
        assertThat(saved.getAmount()).isEqualTo(amt);
        assertThat(saved.getTimestamp()).isNotNull();

        long after = System.currentTimeMillis();
        // timestamp should be "now" (within ~5 seconds just to be safe on slow machines)
        assertThat(saved.getTimestamp().getTime())
                .isBetween(before - 5000, after + 5000);
    }

    //Delegates existence check to repository and returns its boolean result
    @Test
    void exists_delegatesToRepository_andReturnsResult() {
        String email = "user@example.com";
        String msg   = "Employer contribution (match)";
        double amt   = 120.00;
        Date from    = new Date(System.currentTimeMillis() - 86_400_000L); // -1 day
        Date to      = new Date();

        when(statementRepository.existsByUserEmailAndMessageAndAmountAndTimestampBetween(
                email, msg, amt, from, to)).thenReturn(true);

        boolean exists = service.exists(email, msg, amt, from, to);

        assertThat(exists).isTrue();
        verify(statementRepository).existsByUserEmailAndMessageAndAmountAndTimestampBetween(
                email, msg, amt, from, to);
    }

    //Returns the exact list from repository (no copying) when fetching user statements
    @Test
    void getStatementsByUserEmail_returnsRepoResult() {
        String email = "user@example.com";
        Statement s1 = new Statement();
        s1.setUserEmail(email);
        s1.setMessage("A");
        s1.setAmount(10);
        s1.setTimestamp(new Date());

        Statement s2 = new Statement();
        s2.setUserEmail(email);
        s2.setMessage("B");
        s2.setAmount(20);
        s2.setTimestamp(new Date());

        List<Statement> repoList = Arrays.asList(s1, s2);
        when(statementRepository.findByUserEmailOrderByTimestampDesc(email))
                .thenReturn(repoList);

        List<Statement> result = service.getStatementsByUserEmail(email);

        // same list returned (no extra copying in service)
        assertThat(result).isSameAs(repoList);
        assertThat(result).hasSize(2);
        verify(statementRepository).findByUserEmailOrderByTimestampDesc(email);
    }

    //Sums all statement amounts for a user and returns the total
    @Test
    void getTotalContribution_sumsAllAmounts() {
        String email = "sum@example.com";
        Statement a = new Statement(); a.setAmount(100.00);
        Statement b = new Statement(); b.setAmount(50.25);
        when(statementRepository.findByUserEmail(email))
                .thenReturn(Arrays.asList(a, b));

        double total = service.getTotalContribution(email);

        assertThat(total).isCloseTo(150.25, within(1e-9));
        verify(statementRepository).findByUserEmail(email);
    }

    //Returns zero when there are no statements for the user
    @Test
    void getTotalContribution_returnsZero_whenNoStatements() {
        when(statementRepository.findByUserEmail("empty@example.com"))
                .thenReturn(Collections.emptyList());

        double total = service.getTotalContribution("empty@example.com");

        assertThat(total).isZero();
    }
}
