/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring.scorer;

import com.amazonaws.services.kinesisanalytics.scoring.model.SamplingFeature;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoringConfig;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult.FeatureScoreDetail;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class SamplingScorer implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ScoringConfig config;

    public SamplingScorer(ScoringConfig config) {
        this.config = config != null ? config : ScoringConfig.getDefault();
    }

    public List<FeatureScoreDetail> scoreAll(List<SamplingFeature> features) {
        List<FeatureScoreDetail> details = new ArrayList<>();
        if (features == null || features.isEmpty()) {
            return details;
        }
        for (SamplingFeature feature : features) {
            details.add(scoreSingle(feature));
        }
        return details;
    }

    public FeatureScoreDetail scoreSingle(SamplingFeature feature) {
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
        double configuredWeight = config.getSamplingFeatureWeight(feature.getName(), unitWeight);
        detail.setWeight(configuredWeight);

        if (feature.isMissing()) {
            detail.setRawScore(0.0);
            detail.setNormalizedScore(0.0);
            detail.setWeightedContribution(0.0);
            detail.setDegradationReason("FEATURE_MISSING");
            return detail;
        }

        List<Double> samples = feature.getSamples();
        int sampleSize = samples.size();

        if (sampleSize == 1) {
            detail.setDegradationReason("INSUFFICIENT_SAMPLES_" + sampleSize);
        }

        double rawScore = computeRawScore(feature);
        double normalizedScore = normalizeScore(rawScore, sampleSize);

        detail.setRawScore(roundToPrecision(rawScore));
        detail.setNormalizedScore(roundToPrecision(normalizedScore));
        detail.setWeightedContribution(roundToPrecision(normalizedScore * configuredWeight));

        return detail;
    }

    private double computeRawScore(SamplingFeature feature) {
        List<Double> samples = feature.getSamples();
        if (samples == null || samples.isEmpty()) {
            return 0.0;
        }

        Double expectedMean = feature.getExpectedMean();
        Double expectedStd = feature.getExpectedStd();

        if (expectedStd == null || expectedStd <= 0) {
            expectedStd = config.getDefaultSamplingExpectedStd();
        }

        Double sampleMean = feature.computeSampleMean();
        if (sampleMean == null) {
            return 0.0;
        }

        double anomalyRate = computeAnomalyRate(samples, expectedMean, expectedStd);

        Double sampleStd = feature.computeSampleStd();
        double meanDeviation;
        if (expectedMean != null) {
            meanDeviation = Math.abs(sampleMean - expectedMean) / expectedStd;
        } else {
            meanDeviation = 0.0;
        }

        double stdDeviation;
        if (sampleStd != null && expectedStd > 0) {
            stdDeviation = Math.abs(sampleStd - expectedStd) / expectedStd;
        } else {
            stdDeviation = 0.0;
        }

        double combined = 0.5 * anomalyRate + 0.35 * Math.min(meanDeviation / 2.0, 1.0) + 0.15 * Math.min(stdDeviation, 1.0);
        return clamp(combined, 0.0, 1.0);
    }

    private double computeAnomalyRate(List<Double> samples, Double expectedMean, Double expectedStd) {
        if (samples == null || samples.isEmpty()) {
            return 0.0;
        }

        double threshold = config.getSamplingAnomalyZScoreThreshold();
        if (threshold <= 0) threshold = 2.0;

        Double mean = expectedMean;
        if (mean == null) {
            double sum = 0.0;
            int count = 0;
            for (Double s : samples) {
                if (s != null) {
                    sum += s;
                    count++;
                }
            }
            if (count > 0) mean = sum / count;
        }
        if (mean == null) return 0.0;

        double std = expectedStd != null ? expectedStd : config.getDefaultSamplingExpectedStd();

        int anomalyCount = 0;
        int validCount = 0;
        for (Double s : samples) {
            if (s != null) {
                validCount++;
                double z = Math.abs(s - mean) / std;
                if (z > threshold) {
                    anomalyCount++;
                }
            }
        }

        if (validCount == 0) return 0.0;
        return (double) anomalyCount / validCount;
    }

    private double normalizeScore(double rawScore, int sampleSize) {
        double sizePenalty = computeSampleSizePenalty(sampleSize);
        double adjusted = rawScore * sizePenalty;
        return clamp(adjusted, 0.0, 1.0);
    }

    private double computeSampleSizePenalty(int sampleSize) {
        if (sampleSize >= 30) {
            return 1.0;
        } else if (sampleSize >= 10) {
            return 0.9;
        } else if (sampleSize >= 5) {
            return 0.75;
        } else if (sampleSize >= 3) {
            return 0.5;
        } else if (sampleSize >= 2) {
            return 0.3;
        } else if (sampleSize == 1) {
            return 0.15;
        }
        return 0.0;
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
