package com.stock.demo.service;

import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterCandidateRankingResult;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.RankedParameterCandidate;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParameterCandidateRankingServiceTest {

    private static final LocalDate START = LocalDate.of(2020, 1, 2);

    private final ParameterCandidateRankingService service = new ParameterCandidateRankingService();

    @Test
    void rejectsNullGridSearchResult() {
        assertThrows(IllegalArgumentException.class, () -> service.rank(null));
    }

    @Test
    void propagatesUnavailableSourceReason() {
        ParameterCandidateRankingResult result = service.rank(unavailableGrid("SOURCE_UNAVAILABLE"));

        assertFalse(result.available());
        assertEquals("SOURCE_UNAVAILABLE", result.unavailableReason());
        assertEquals(0, result.testedCombinations());
        assertEquals(0, result.eligibleCombinations());
        assertEquals(0, result.excludedCombinations());
        assertEquals(null, result.topRankedCandidate());
    }

    @Test
    void excludesCandidateWithFiveCompletedTrades() {
        ParameterCandidateEvaluation excluded = candidate(5, 20, 5, 100.0, -1.0, 1.0);
        ParameterCandidateEvaluation eligible = candidate(6, 20, 6, 1.0, -10.0, 10.0);

        ParameterCandidateRankingResult result = service.rank(availableGrid(List.of(excluded, eligible)));

        assertEquals(1, result.eligibleCombinations());
        assertEquals(1, result.excludedCombinations());
        assertEquals(eligible, result.topRankedCandidate().candidate());
    }

    @Test
    void includesCandidateWithExactlySixCompletedTrades() {
        ParameterCandidateEvaluation candidate = candidate(5, 20, 6, 1.0, -10.0, 10.0);

        ParameterCandidateRankingResult result = service.rank(availableGrid(List.of(candidate)));

        assertTrue(result.available());
        assertEquals(6, result.minimumCompletedTrades());
        assertEquals(candidate, result.topRankedCandidate().candidate());
    }

    @Test
    void returnsNoEligibleReasonWhenAllCandidatesAreExcluded() {
        ParameterCandidateRankingResult result = service.rank(availableGrid(List.of(
                candidate(5, 20, 0, 10.0, -5.0, 5.0),
                candidate(6, 20, 5, 20.0, -4.0, 4.0)
        )));

        assertFalse(result.available());
        assertEquals(ParameterCandidateRankingService.NO_ELIGIBLE_PARAMETER_COMBINATIONS,
                result.unavailableReason());
        assertEquals(0, result.eligibleCombinations());
        assertEquals(2, result.excludedCombinations());
        assertEquals(null, result.topRankedCandidate());
    }

    @Test
    void reportsTestedEligibleAndExcludedCounts() {
        ParameterCandidateRankingResult result = service.rank(availableGrid(List.of(
                candidate(5, 20, 6, 1.0, -5.0, 5.0),
                candidate(6, 20, 8, 2.0, -5.0, 5.0),
                candidate(7, 20, 5, 3.0, -5.0, 5.0)
        )));

        assertEquals(3, result.testedCombinations());
        assertEquals(2, result.eligibleCombinations());
        assertEquals(1, result.excludedCombinations());
    }

    @Test
    void returnsOnlyTheTopRankedEligibleCandidate() {
        List<ParameterCandidateEvaluation> candidates = new ArrayList<>();
        for (int shortPeriod = 5; shortPeriod <= 11; shortPeriod++) {
            candidates.add(candidate(shortPeriod, 20, 6, shortPeriod, -5.0, 5.0));
        }

        ParameterCandidateRankingResult result = service.rank(availableGrid(candidates));

        assertEquals(11, result.topRankedCandidate().candidate().shortPeriod());
    }

    @Test
    void assignsRankOneToTheTopCandidate() {
        ParameterCandidateRankingResult result = service.rank(availableGrid(List.of(
                candidate(5, 20, 6, 3.0, -5.0, 5.0),
                candidate(6, 20, 6, 2.0, -5.0, 5.0),
                candidate(7, 20, 6, 1.0, -5.0, 5.0)
        )));

        assertEquals(1, result.topRankedCandidate().rank());
    }

    @Test
    void ranksGrossTotalReturnDescendingFirst() {
        ParameterCandidateEvaluation lower = candidate(5, 20, 6, 1.0, -5.0, 5.0);
        ParameterCandidateEvaluation higher = candidate(6, 20, 6, 2.0, -20.0, 20.0);

        assertEquals(higher, rank(lower, higher).candidate());
    }

    @Test
    void breaksGrossReturnTieByLessSevereMaximumDrawdown() {
        ParameterCandidateEvaluation severe = candidate(5, 20, 6, 2.0, -20.0, 5.0);
        ParameterCandidateEvaluation mild = candidate(6, 20, 6, 2.0, -10.0, 20.0);

        assertEquals(mild, rank(severe, mild).candidate());
    }

    @Test
    void breaksDrawdownTieByLowerVolatility() {
        ParameterCandidateEvaluation volatileCandidate = candidate(5, 20, 6, 2.0, -10.0, 20.0);
        ParameterCandidateEvaluation stableCandidate = candidate(6, 20, 6, 2.0, -10.0, 8.0);

        assertEquals(stableCandidate, rank(volatileCandidate, stableCandidate).candidate());
    }

    @Test
    void breaksVolatilityTieByMoreCompletedTrades() {
        ParameterCandidateEvaluation fewerTrades = candidate(5, 20, 6, 2.0, -10.0, 8.0);
        ParameterCandidateEvaluation moreTrades = candidate(6, 20, 8, 2.0, -10.0, 8.0);

        assertEquals(moreTrades, rank(fewerTrades, moreTrades).candidate());
    }

    @Test
    void breaksTradeCountTieByLowerShortPeriod() {
        ParameterCandidateEvaluation higherShort = candidate(6, 30, 6, 2.0, -10.0, 8.0);
        ParameterCandidateEvaluation lowerShort = candidate(5, 30, 6, 2.0, -10.0, 8.0);

        assertEquals(lowerShort, rank(higherShort, lowerShort).candidate());
    }

    @Test
    void breaksShortPeriodTieByLowerLongPeriod() {
        ParameterCandidateEvaluation higherLong = candidate(5, 21, 6, 2.0, -10.0, 8.0);
        ParameterCandidateEvaluation lowerLong = candidate(5, 20, 6, 2.0, -10.0, 8.0);

        assertEquals(lowerLong, rank(higherLong, lowerLong).candidate());
    }

    @Test
    void comparesUnroundedGrossReturnWithoutArtificialTie() {
        ParameterCandidateEvaluation lower = candidate(5, 20, 6, 12.341, -10.0, 8.0);
        ParameterCandidateEvaluation higher = candidate(6, 20, 6, 12.344, -20.0, 20.0);

        assertEquals(higher, rank(lower, higher).candidate());
    }

    @Test
    void doesNotUseWinRateForRanking() {
        ParameterCandidateEvaluation lowerShortWithLowWinRate =
                candidate(5, 30, 6, 2.0, -10.0, 8.0, 0.0, -50.0);
        ParameterCandidateEvaluation higherShortWithHighWinRate =
                candidate(6, 30, 6, 2.0, -10.0, 8.0, 100.0, -50.0);

        assertEquals(lowerShortWithLowWinRate,
                rank(higherShortWithHighWinRate, lowerShortWithLowWinRate).candidate());
    }

    @Test
    void doesNotUseAverageReturnForRanking() {
        ParameterCandidateEvaluation lowerShortWithLowAverage =
                candidate(5, 30, 6, 2.0, -10.0, 8.0, 50.0, -100.0);
        ParameterCandidateEvaluation higherShortWithHighAverage =
                candidate(6, 30, 6, 2.0, -10.0, 8.0, 50.0, 100.0);

        assertEquals(lowerShortWithLowAverage,
                rank(higherShortWithHighAverage, lowerShortWithLowAverage).candidate());
    }

    @Test
    void negativeReturnCandidateRemainsEligible() {
        ParameterCandidateEvaluation negativeReturn = candidate(5, 20, 6, -12.5, -20.0, 9.0);

        ParameterCandidateRankingResult result = service.rank(availableGrid(List.of(negativeReturn)));

        assertTrue(result.available());
        assertEquals(1, result.eligibleCombinations());
        assertEquals(negativeReturn, result.topRankedCandidate().candidate());
    }

    @Test
    void doesNotMutateSourceCandidateList() {
        List<ParameterCandidateEvaluation> source = new ArrayList<>(List.of(
                candidate(5, 20, 6, 1.0, -5.0, 5.0),
                candidate(6, 20, 6, 3.0, -5.0, 5.0),
                candidate(7, 20, 6, 2.0, -5.0, 5.0)
        ));
        List<ParameterCandidateEvaluation> originalOrder = List.copyOf(source);
        ParameterGridSearchResult grid = availableGrid(source);

        service.rank(grid);

        assertEquals(originalOrder, source);
        assertEquals(originalOrder, grid.candidates());
    }

    @Test
    void sameInputProducesEqualRankingResults() {
        ParameterGridSearchResult input = availableGrid(List.of(
                candidate(5, 20, 6, 1.1234, -5.0, 5.0),
                candidate(6, 20, 8, 1.1234, -5.0, 5.0)
        ));

        assertEquals(service.rank(input), service.rank(input));
    }

    @Test
    void rankingResultDoesNotExposeRankTwoThroughFive() {
        ParameterCandidateRankingResult result = service.rank(availableGrid(List.of(
                candidate(5, 20, 6, 1.0, -5.0, 5.0)
        )));

        assertEquals(1, result.topRankedCandidate().rank());
        assertEquals(1, ParameterCandidateRankingResult.class.getRecordComponents().length - 6);
    }

    @Test
    void rankedCandidateRejectsNullCandidate() {
        assertThrows(IllegalArgumentException.class, () -> new RankedParameterCandidate(1, null));
    }

    @Test
    void rankingResultRejectsInconsistentCounts() {
        assertThrows(IllegalArgumentException.class, () -> new ParameterCandidateRankingResult(
                false,
                "UNAVAILABLE",
                2,
                6,
                0,
                1,
                null
        ));
    }

    @Test
    void ranksFullSevenThousandEightHundredThirtyCandidateInputDeterministically() {
        List<ParameterCandidateEvaluation> candidates = new ArrayList<>(7_830);
        int expectedEligible = 0;
        for (int shortPeriod = 5; shortPeriod <= 50; shortPeriod++) {
            for (int longPeriod = 20; longPeriod <= 200; longPeriod++) {
                if (shortPeriod < longPeriod) {
                    int completedTrades = (shortPeriod + longPeriod) % 7 == 0 ? 5 : 6;
                    if (completedTrades >= 6) {
                        expectedEligible++;
                    }
                    candidates.add(candidate(
                            shortPeriod,
                            longPeriod,
                            completedTrades,
                            shortPeriod * 1_000.0 + longPeriod,
                            -longPeriod,
                            shortPeriod
                    ));
                }
            }
        }
        Set<String> sourcePairs = new HashSet<>();
        candidates.forEach(candidate -> sourcePairs.add(candidate.shortPeriod() + "/" + candidate.longPeriod()));
        ParameterGridSearchResult grid = availableGrid(candidates);

        ParameterCandidateRankingResult firstRun = service.rank(grid);
        ParameterCandidateRankingResult secondRun = service.rank(grid);

        assertEquals(7_830, candidates.size());
        assertEquals(7_830, sourcePairs.size());
        assertEquals(7_830, firstRun.testedCombinations());
        assertTrue(firstRun.available());
        assertEquals(expectedEligible, firstRun.eligibleCombinations());
        assertEquals(7_830 - expectedEligible, firstRun.excludedCombinations());
        assertEquals(1, firstRun.topRankedCandidate().rank());
        assertEquals(firstRun, secondRun);
    }

    private RankedParameterCandidate rank(ParameterCandidateEvaluation... candidates) {
        return service.rank(availableGrid(List.of(candidates))).topRankedCandidate();
    }

    private ParameterGridSearchResult availableGrid(List<ParameterCandidateEvaluation> candidates) {
        return new ParameterGridSearchResult(
                true,
                null,
                candidates.size(),
                300,
                210,
                90,
                200,
                10,
                START,
                START.plusDays(200),
                START.plusDays(209),
                START.plusDays(210),
                START.plusDays(299),
                candidates
        );
    }

    private ParameterGridSearchResult unavailableGrid(String reason) {
        return new ParameterGridSearchResult(
                false,
                reason,
                0,
                0,
                0,
                0,
                0,
                0,
                null,
                null,
                null,
                null,
                null,
                List.of()
        );
    }

    private ParameterCandidateEvaluation candidate(int shortPeriod,
                                                   int longPeriod,
                                                   int numberOfTrades,
                                                   double grossTotalReturn,
                                                   double maxDrawdown,
                                                   double volatility) {
        return candidate(
                shortPeriod,
                longPeriod,
                numberOfTrades,
                grossTotalReturn,
                maxDrawdown,
                volatility,
                50.0,
                1.0
        );
    }

    private ParameterCandidateEvaluation candidate(int shortPeriod,
                                                   int longPeriod,
                                                   int numberOfTrades,
                                                   double grossTotalReturn,
                                                   double maxDrawdown,
                                                   double volatility,
                                                   double winRate,
                                                   double averageReturn) {
        return new ParameterCandidateEvaluation(
                shortPeriod,
                longPeriod,
                numberOfTrades,
                winRate,
                averageReturn,
                grossTotalReturn,
                volatility,
                maxDrawdown
        );
    }
}
