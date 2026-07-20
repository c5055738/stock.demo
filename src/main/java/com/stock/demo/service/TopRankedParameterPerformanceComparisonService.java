package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterOutOfSampleEvaluation;
import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterOutOfSampleEvaluationResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TopRankedParameterPerformanceComparisonService {

    public ParameterPerformanceComparisonResult compare(
            ParameterOutOfSampleEvaluationResult outOfSampleEvaluationResult) {
        if (outOfSampleEvaluationResult == null) {
            throw new IllegalArgumentException("Parameter Out-of-Sample evaluation result must not be null.");
        }
        if (!outOfSampleEvaluationResult.available()) {
            return new ParameterPerformanceComparisonResult(
                    false,
                    outOfSampleEvaluationResult.unavailableReason(),
                    0,
                    List.of()
            );
        }

        List<FrozenParameterPerformanceComparison> comparisons = new ArrayList<>();
        for (FrozenParameterOutOfSampleEvaluation evaluation : outOfSampleEvaluationResult.evaluations()) {
            ParameterCandidateEvaluation inSampleCandidate = evaluation.inSampleCandidate();
            ParameterCandidateEvaluation outOfSampleCandidate = evaluation.outOfSampleCandidate();
            double inSampleGrossTotalReturn = inSampleCandidate.grossTotalReturn();
            double outOfSampleGrossTotalReturn = outOfSampleCandidate.grossTotalReturn();
            double change = outOfSampleGrossTotalReturn - inSampleGrossTotalReturn;

            if (!Double.isFinite(change)) {
                throw new IllegalArgumentException("Calculated Gross Total Return change must be finite.");
            }

            Double retention = null;
            String retentionUnavailableReason =
                    FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN;
            if (inSampleGrossTotalReturn > 0) {
                retention = outOfSampleGrossTotalReturn / inSampleGrossTotalReturn * 100;
                if (!Double.isFinite(retention)) {
                    throw new IllegalArgumentException("Calculated performance retention must be finite.");
                }
                retentionUnavailableReason = null;
            }

            comparisons.add(new FrozenParameterPerformanceComparison(
                    evaluation.rank(),
                    inSampleCandidate,
                    outOfSampleCandidate,
                    change,
                    retention,
                    retentionUnavailableReason
            ));
        }

        return new ParameterPerformanceComparisonResult(
                true,
                null,
                comparisons.size(),
                comparisons
        );
    }
}
