/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring.scorer;

import com.amazonaws.services.kinesisanalytics.scoring.model.ContinuousFeature;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoringConfig;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult.FeatureScoreDetail;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class ContinuousScorer implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ScoringConfig config;

    public ContinuousScorer(ScoringConfig config) {
        this.config = config != null ? config : ScoringConfig.getDefault();
    }

    public List<FeatureScoreDetail> scoreAll(List<ContinuousFeature> features) {
        List<FeatureScoreDetail> details = new ArrayList<>();
        if (features == null || features.isEmpty()) {
            return details;
        }
        for (ContinuousFeature feature : features) {
            details.add(scoreSingle(feature));
        }
        return details;
    }

    public FeatureScoreDetail scoreSingle(ContinuousFeature feature) {
        FeatureScoreDetail detail = new FeatureScoreDetail();

        if (feature == null) {
            detail.setFeatureName("unknown");
            detail.setPresent(false);
            detail.setRawScore(0.0);
            detail.setNormalizedScore(0.0);
            detail.setWeight(0.0);
            detail.setWeightedContribution(0.0);
            detail.setDegradationReason("FEATURE_NULL");
            return detail;
        }

        detail.setFeatureName(feature.getName());
        detail.setPresent(!feature.isMissing());

        double unitWeight = feature.getUnitWeight() != null ? feature.getUnitWeight() : 1.0;
        double configuredWeight = config.getContinuousFeatureWeight(feature.getName(), unitWeight);
        detail.setWeight(configuredWeight);

        if (feature.isMissing()) {
            detail.setRawScore(0.0);
            detail.setNormalizedScore(0.0);
            detail.setWeightedContribution(0.0);
            detail.setDegradationReason("FEATURE_MISSING");
            return detail;
        }

        double value = feature.getValue();
        double rawScore = computeRawScore(feature, value);
        double normalizedScore = normalizeScore(rawScore);

        detail.setRawScore(roundToPrecision(rawScore));
        detail.setNormalizedScore(roundToPrecision(normalizedScore));
        detail.setWeightedContribution(roundToPrecision(normalizedScore * configuredWeight));

        if (isOutOfBounds(feature, value)) {
            detail.setDegradationReason("OUT_OF_BOUNDS");
        }

        return detail;
    }

    private double computeRawScore(ContinuousFeature feature, double value) {
        Double mean = feature.getBaselineMean();
        Double std = feature.getBaselineStd();

        if (std == null || std <= 0) {
            std = config.getDefaultContinuousBaselineStd();
        }

        double zScore;
        if (mean != null) {
            zScore = Math.abs(value - mean) / std;
        } else {
            zScore = Math.abs(value) / std;
        }

        return zScore;
    }

    private double normalizeScore(double rawZScore) {
        double threshold = config.getContinuousZScoreThreshold();
        if (threshold <= 0) {
            threshold = 3.0;
        }

        double normalized;
        if (rawZScore <= 0) {
            normalized = 0.0;
        } else if (rawZScore >= threshold) {
            normalized = 1.0;
        } else {
            double ratio = rawZScore / threshold;
            normalized = 1.0 - Math.exp(-3.0 * ratio * ratio);
        }

        return clamp(normalized, 0.0, 1.0);
    }

    private boolean isOutOfBounds(ContinuousFeature feature, double value) {
        boolean outOfBounds = false;
        if (feature.getLowerBound() != null && value < feature.getLowerBound()) {
            outOfBounds = true;
        }
        if (feature.getUpperBound() != null && value > feature.getUpperBound()) {
            outOfBounds = true;
        }
        return outOfBounds;
    }

    public double computeSubScore(List<FeatureScoreDetail> details) {
        if (details == null || details.isEmpty()) {
            return 0.0;
        }

        double totalWeight = 0.0;
        double weightedSum = 0.0;

        for (FeatureScoreDetail detail : details) {
            Double w = detail.getWeight();
            Double nc = detail.getNormalizedScore();

            if (w == null || w <= 0) continue;
            if (nc == null) nc = 0.0;

            totalWeight += w;
            weightedSum += nc * w;
        }

        if (totalWeight <= 0) {
            return 0.0;
        }

        return roundToPrecision(weightedSum / totalWeight);
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private double roundToPrecision(double value) {
        double epsilon = config.getScoreEpsilon();
        if (epsilon <= 0) return value;
        long factor = Math.round(1.0 / epsilon);
        return Math.round(value * factor) / (double) factor;
    }

    public ScoringConfig getConfig() {
        return config;
    }
}
