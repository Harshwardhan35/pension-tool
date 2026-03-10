/*UserSimilarityService.java

 * Given the "current user", we find the K most similar users.
 * How do we measure "similar"? We look at two numbers for every user:
 *   1) salary
 *   2) projectedSavingsAtRetirement  (we compute this from approved contributions)
 *
 * We then compute a simple Euclidean distance between the current user and each other user
 * using those two numbers as a 2D point (x = salary, y = savings).
 * The smaller the distance, the more similar they are.
 *
 * Flow:
 * Controller (GET /api/user/similar?k=K) this service (findNearestUsers)
 *  - Fetch all users
 *  - Remove current user and admins
 *  - Compute monthlyContribution and projectedSavings for each user
 *  - Sort everyone by "distance to current user"
 *  - Return the top K closest matches
 */

package com.pension.pension_Tool.service;

import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.entity.ContributionRequest;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.repository.ContributionRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserSimilarityService {

    @Autowired
    private UserRepository userRepository; // Talk to Mongo to get users

    @Autowired
    private ContributionRequestRepository contributionRepo; // To total up approved contributions

    /**
     * Find the top-K users most similar to the current user.
     *
     * Steps:
     *  1) Grab everyone from DB, then remove the current user and any admins.
     *  2) Make sure both "monthlyContribution" and "projectedSavingsAtRetirement" are filled
     *     for all users (including the current user) so distances are fair.
     *  3) For each user, compute how "far" they are from the current user (Euclidean distance).
     *  4) Sort by that distance and return the first K.
     */
    public List<User> findNearestUsers(User currentUser, int k) {
        List<User> allUsers = userRepository.findAll();

    //Remove self and admins. we only want regular, comparable users
        allUsers.removeIf(u ->
            u.getId().equals(currentUser.getId()) ||
            "ADMIN".equalsIgnoreCase(safeString(u.getRole()))
        );

    //Compute derived fields before comparing (so we're comparing apples to apples)
        allUsers.forEach(this::populateMonthlyContributionAndSavings);
        populateMonthlyContributionAndSavings(currentUser);

    //Sort by closeness (smaller distance = more similar)
        return allUsers.stream()
                .sorted(Comparator.comparingDouble(u -> calculateDistance(currentUser, u)))
                .limit(k)
                .collect(Collectors.toList());
    }

    /**
     * Fill in "monthlyContribution" and "projectedSavingsAtRetirement" so the UI can show them
     * and our distance function has the numbers it needs.
     */
    private void populateMonthlyContributionAndSavings(User user) {
        double monthlyContribution = calculateMonthlyContribution(user);
        user.setMonthlyContribution(monthlyContribution);

        double totalSavings = calculateTotalSavings(user.getEmail());
        user.setProjectedSavingsAtRetirement(totalSavings);
    }

    /**
     * How we estimate monthly contribution (very simple rules):
     *  - Workplace Pension: fixed 5% of annual salary, then divide by 12 for monthly.
     *  - Personal Pension: use the user’s chosen rate (%) of salary annually, then / 12.
     *  - Anything else (e.g., State): treat as 0 here.
     */
    private double calculateMonthlyContribution(User user) {
        double salary = safeDouble(user.getSalary());
        String scheme = safeString(user.getPensionSchemeType());

        if (scheme.equalsIgnoreCase("Workplace Pension")) {
            return salary * 0.05 / 12.0; // 5% per month
        } else if (scheme.equalsIgnoreCase("Personal Pension")) {
            Double rate = user.getPersonalPensionRate();
            if (rate == null) return 0;
            return salary * (rate / 100.0) / 12.0; // user rate% per month
        }
        return 0;
    }

    /**
     * Total savings = sum of all APPROVED contribution deductions we have on record for the user.
     * We read ContributionRequest records that are "Approved" and add their deductedAmount values.
     */
    private double calculateTotalSavings(String email) {
        List<ContributionRequest> contributions =
            contributionRepo.findByUserEmailAndStatus(email, "Approved");

        return contributions.stream()
                .mapToDouble(c -> safeDouble(parseDouble(c.getDeductedAmount())))
                .sum();
    }

    /**
     * The distance function (Euclidean in 2D):
     *
     * Imagine each user is a point:
     *   Point A (current user) = (salary_A, savings_A)
     *   Point B (another user) = (salary_B, savings_B)
     *
     * distance(A, B) = sqrt( (salary_A - salary_B)^2 + (savings_A - savings_B)^2 )
     *
     * Worked Example (so it feels real):
     *   - Current user:
     *       salary_A  = 40,000
     *       savings_A = 12,000
     *   - Candidate user:
     *       salary_B  = 45,000
     *       savings_B = 10,000
     *
     *   Steps:
     *     salaryDiff  = 40,000 - 45,000 = -5,000
     *     savingsDiff = 12,000 - 10,000 =  2,000
     *     square them = (-5,000)^2 = 25,000,000  and  (2,000)^2 = 4,000,000
     *     add them    = 25,000,000 + 4,000,000 = 29,000,000
     *     sqrt        = sqrt(29,000,000) ≈ 5,385.16
     *
     *   Interpretation:
     *     - If another candidate’s distance is, say, 3,000 (smaller), that candidate
     *       is *more similar* than this one (5,385.16).
     *     - We sort ascending by this number and take the first K.
     *
     */
    private double calculateDistance(User u1, User u2) {
        double salaryDiff  = safeDouble(u1.getSalary()) - safeDouble(u2.getSalary());
        double savingsDiff = safeDouble(u1.getProjectedSavingsAtRetirement())
                           - safeDouble(u2.getProjectedSavingsAtRetirement());
        return Math.sqrt(salaryDiff * salaryDiff + savingsDiff * savingsDiff);
    }

    //tiny safety helpers

    private double parseDouble(Object obj) {
        if (obj == null) return 0;
        try {
            return Double.parseDouble(String.valueOf(obj));
        } catch (NumberFormatException e) {
            return 0; // if we can't parse it, treat as 0 to keep things robust
        }
        }

    private double safeDouble(Double val) {
        return val == null ? 0 : val; //avoid NPEs(NullPointerException) 
    }

    private String safeString(String val) {
        return val == null ? "" : val; // avoid NPEs
    }
}
