/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring.interpretability;

import com.amazonaws.services.kinesisanalytics.scoring.fusion.HierarchicalFusion.FusionResult;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult.FeatureScoreDetail;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InterpretabilityGenerator implements Serializable {

    private static final long serialVersionUID = 1L;

    private static final int TOP_K_CONTRIBUTORS = 3;

    public Map<String, String> generate(
            ScoreResult result,
            FusionResult fusionResult,
            List<FeatureScoreDetail> continuousDetails,
            List<FeatureScoreDetail> samplingDetails) {

        Map<String, String> interp = new HashMap<>();

        interp.put("risk_level", result.getRiskLevel());
        interp.put("total_risk_score", formatDouble(result.getTotalRiskScore()));
        interp.put("confidence_interval",
                "[" + formatDouble(result.getConfidenceLowerBound()) + ", "
                        + formatDouble(result.getConfidenceUpperBound()) + "]");
        interp.put("confidence_level", formatDouble(fusionResult.getConfidenceLevel()));

        interp.put("continuous_sub_score", formatDouble(fusionResult.getContinuousSubScore()));
        interp.put("sampling_sub_score", formatDouble(fusionResult.getSamplingSubScore()));
        interp.put("continuous_weight_applied", formatDouble(fusionResult.getContinuousWeightApplied()));
        interp.put("sampling_weight_applied", formatDouble(fusionResult.getSamplingWeightApplied()));

        interp.put("missing_degradation_factor", formatDouble(fusionResult.getMissingDegradationFactor()));
        interp.put("pre_degradation_score", formatDouble(fusionResult.getPreDegradationScore()));

        String coverage = String.format("%d/%d continuous, %d/%d sampling features present",
                fusionResult.getPresentContinuous(), fusionResult.getTotalContinuous(),
                fusionResult.getPresentSampling(), fusionResult.getTotalSampling());
        interp.put("feature_coverage", coverage);

        List<FeatureScoreDetail> allDetails = new ArrayList<>();
        if (continuousDetails != null) allDetails.addAll(continuousDetails);
        if (samplingDetails != null) allDetails.addAll(samplingDetails);

        List<TopContributor> topAnomaly = getTopAnomalyContributors(allDetails, TOP_K_CONTRIBUTORS);
        interp.put("top_anomaly_contributors", formatTopContributors(topAnomaly, "anomaly"));

        List<String> missingFeatures = getMissingFeatures(allDetails);
        if (!missingFeatures.isEmpty()) {
            interp.put("missing_features", String.join(", ", missingFeatures));
            interp.put("degradation_reason_summary",
                    "Score degraded by " + formatDouble(1.0 - fusionResult.getMissingDegradationFactor())
                            + " due to " + missingFeatures.size() + " missing feature(s)");
        } else {
            interp.put("missing_features", "none");
            interp.put("degradation_reason_summary", "no missing features");
        }

        interp.put("scoring_summary", generateSummary(result, fusionResult, topAnomaly, missingFeatures));

        return interp;
    }

    private List<TopContributor> getTopAnomalyContributors(List<FeatureScoreDetail> details, int k) {
        List<TopContributor> contributors = new ArrayList<>();
        if (details == null) return contributors;

        for (FeatureScoreDetail d : details) {
            if (d == null || !Boolean.TRUE.equals(d.getPresent())) continue;
            double score = d.getNormalizedScore() != null ? d.getNormalizedScore() : 0.0;
            if (score > 0.01) {
                contributors.add(new TopContributor(
                        d.getFeatureName(),
                        score,
                        d.getWeightedContribution() != null ? d.getWeightedContribution() : 0.0,
                        d.getRawScore() != null ? d.getRawScore() : 0.0));
            }
        }

        contributors.sort(Comparator.comparingDouble((TopContributor c) -> c.weightedContribution).reversed());

        return contributors.size() > k ? contributors.subList(0, k) : contributors;
    }

    private List<String> getMissingFeatures(List<FeatureScoreDetail> details) {
        List<String> missing = new ArrayList<>();
        if (details == null) return missing;
        for (FeatureScoreDetail d : details) {
            if (d == null) continue;
            if (!Boolean.TRUE.equals(d.getPresent())) {
                String name = d.getFeatureName() != null ? d.getFeatureName() : "unknown";
                if (d.getDegradationReason() != null) {
                    name += "(" + d.getDegradationReason() + ")";
                }
                missing.add(name);
            }
        }
        return missing;
    }

    private String formatTopContributors(List<TopContributor> contributors, String type) {
        if (contributors == null || contributors.isEmpty()) {
            return "none";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < contributors.size(); i++) {
            TopContributor c = contributors.get(i);
            if (i > 0) sb.append("; ");
            sb.append(String.format("#%d %s(norm=%.4f, weighted=%.4f, raw=%.4f)",
                    i + 1, c.name, c.normalizedScore, c.weightedContribution, c.rawScore));
        }
        return sb.toString();
    }

    private String generateSummary(ScoreResult result, FusionResult fusion,
                                   List<TopContributor> topAnomaly, List<String> missingFeatures) {
        StringBuilder sb = new StringBuilder();

        sb.append(String.format("Risk Level: %s (score=%.4f, CI=[%.4f, %.4f] at %.0f%% confidence). ",
                result.getRiskLevel(),
                result.getTotalRiskScore(),
                fusion.getConfidenceLowerBound(),
                fusion.getConfidenceUpperBound(),
                fusion.getConfidenceLevel() * 100));

        sb.append(String.format("Continuous sub-score=%.4f (weight=%.3f), Sampling sub-score=%.4f (weight=%.3f). ",
                fusion.getContinuousSubScore(), fusion.getContinuousWeightApplied(),
                fusion.getSamplingSubScore(), fusion.getSamplingWeightApplied()));

        if (fusion.getMissingDegradationFactor() < 1.0) {
            sb.append(String.format("Degradation factor=%.3f (reduced from %.4f to %.4f). ",
                    fusion.getMissingDegradationFactor(),
                    fusion.getPreDegradationScore(),
                    result.getTotalRiskScore()));
        }

        if (!topAnomaly.isEmpty()) {
            sb.append("Top anomaly contributors: ");
            for (int i = 0; i < topAnomaly.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(topAnomaly.get(i).name);
            }
            sb.append(".");
        } else {
            sb.append("No significant anomaly contributors detected.");
        }

        return sb.toString();
    }

    private String formatDouble(Double value) {
        if (value == null) return "N/A";
        return String.format("%.6f", value);
    }

    private static class TopContributor {
        final String name;
        final double normalizedScore;
        final double weightedContribution;
        final double rawScore;

        TopContributor(String name, double normalizedScore, double weightedContribution, double rawScore) {
            this.name = name;
            this.normalizedScore = normalizedScore;
            this.weightedContribution = weightedContribution;
            this.rawScore = rawScore;
        }
    }
}
