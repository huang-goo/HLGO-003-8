/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring.fusion;

import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult.FeatureScoreDetail;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreInput;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoringConfig;

import java.io.Serializable;
import java.util.List;

public class HierarchicalFusion implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ScoringConfig config;

    public HierarchicalFusion(ScoringConfig config) {
        this.config = config != null ? config.validate() : ScoringConfig.getDefault().validate();
    }

    public FusionResult fuse(ScoreInput input,
                             double continuousSubScore,
                             double samplingSubScore,
                             List<FeatureScoreDetail> continuousDetails,
                             List<FeatureScoreDetail> samplingDetails) {

        int totalContinuous = input.getContinuousFeatures().size();
        int totalSampling = input.getSamplingFeatures().size();
        int presentContinuous = countPresent(continuousDetails);
        int presentSampling = countPresent(samplingDetails);

        double continuousWeight = config.getContinuousCategoryWeight();
        double samplingWeight = config.getSamplingCategoryWeight();

        AdjustedWeights adjusted = adjustWeightsForMissing(
                continuousWeight, samplingWeight,
                presentContinuous, totalContinuous,
                presentSampling, totalSampling);

        double preDegradationScore = continuousSubScore * adjusted.continuousWeight
                + samplingSubScore * adjusted.samplingWeight;

        double degradationFactor = computeDegradationFactor(
                presentContinuous, totalContinuous,
                presentSampling, totalSampling);

        double finalScore = preDegradationScore * degradationFactor;
        finalScore = clamp(finalScore, 0.0, 1.0);
        finalScore = roundToPrecision(finalScore);

        ConfidenceInterval ci = computeConfidenceInterval(
                finalScore, preDegradationScore,
                continuousDetails, samplingDetails,
                adjusted, degradationFactor);

        FusionResult result = new FusionResult();
        result.setTotalRiskScore(finalScore);
        result.setContinuousSubScore(roundToPrecision(continuousSubScore));
        result.setSamplingSubScore(roundToPrecision(samplingSubScore));
        result.setContinuousWeightApplied(roundToPrecision(adjusted.continuousWeight));
        result.setSamplingWeightApplied(roundToPrecision(adjusted.samplingWeight));
        result.setMissingDegradationFactor(roundToPrecision(degradationFactor));
        result.setConfidenceLowerBound(roundToPrecision(ci.lowerBound));
        result.setConfidenceUpperBound(roundToPrecision(ci.upperBound));
        result.setConfidenceLevel(config.getConfidenceLevel());
        result.setPresentContinuous(presentContinuous);
        result.setTotalContinuous(totalContinuous);
        result.setPresentSampling(presentSampling);
        result.setTotalSampling(totalSampling);
        result.setPreDegradationScore(roundToPrecision(preDegradationScore));

        return result;
    }

    private int countPresent(List<FeatureScoreDetail> details) {
        if (details == null) return 0;
        int count = 0;
        for (FeatureScoreDetail d : details) {
            if (d != null && Boolean.TRUE.equals(d.getPresent())) {
                count++;
            }
        }
        return count;
    }

    private AdjustedWeights adjustWeightsForMissing(
            double continuousWeight, double samplingWeight,
            int presentContinuous, int totalContinuous,
            int presentSampling, int totalSampling) {

        if (totalContinuous == 0 && totalSampling == 0) {
            return new AdjustedWeights(0.5, 0.5);
        }

        if (totalContinuous == 0) {
            return new AdjustedWeights(0.0, 1.0);
        }
        if (totalSampling == 0) {
            return new AdjustedWeights(1.0, 0.0);
        }

        double totalWeight = continuousWeight + samplingWeight;
        if (totalWeight <= 0) {
            double cShare = (double) totalContinuous / (totalContinuous + totalSampling);
            return new AdjustedWeights(cShare, 1.0 - cShare);
        }

        double cRatio = (double) presentContinuous / totalContinuous;
        double sRatio = (double) presentSampling / totalSampling;

        double effectiveC = continuousWeight * cRatio;
        double effectiveS = samplingWeight * sRatio;
        double effectiveTotal = effectiveC + effectiveS;

        double adjustedC, adjustedS;
        if (effectiveTotal > 0) {
            adjustedC = (continuousWeight / totalWeight) * (effectiveC / effectiveTotal);
            adjustedS = (samplingWeight / totalWeight) * (effectiveS / effectiveTotal);
        } else {
            adjustedC = continuousWeight / totalWeight;
            adjustedS = samplingWeight / totalWeight;
        }

        double normSum = adjustedC + adjustedS;
        if (normSum > 0) {
            adjustedC = adjustedC / normSum;
            adjustedS = adjustedS / normSum;
        }

        return new AdjustedWeights(adjustedC, adjustedS);
    }

    private double computeDegradationFactor(
            int presentContinuous, int totalContinuous,
            int presentSampling, int totalSampling) {

        int totalFeatures = totalContinuous + totalSampling;
        int missingFeatures = (totalContinuous - presentContinuous) + (totalSampling - presentSampling);

        if (totalFeatures <= 0) {
            return config.getMinDegradationFactor();
        }

        double base = config.getMissingPenaltyBase();
        double perFeature = config.getMissingPenaltyPerFeature();
        double minFactor = config.getMinDegradationFactor();

        double factor = base - (missingFeatures * perFeature);
        factor = Math.max(minFactor, Math.min(1.0, factor));

        return factor;
    }

    private ConfidenceInterval computeConfidenceInterval(
            double finalScore,
            double preDegradationScore,
            List<FeatureScoreDetail> continuousDetails,
            List<FeatureScoreDetail> samplingDetails,
            AdjustedWeights weights,
            double degradationFactor) {

        double variance = computeScoreVariance(continuousDetails, samplingDetails, weights);

        double stdError = Math.sqrt(Math.max(variance, 0.0));

        double coverageFactor = getZForConfidence(config.getConfidenceLevel());

        double margin = coverageFactor * stdError * degradationFactor;

        double lower = clamp(finalScore - margin, 0.0, 1.0);
        double upper = clamp(finalScore + margin, 0.0, 1.0);

        if (upper < lower) {
            double tmp = lower;
            lower = upper;
            upper = tmp;
        }

        return new ConfidenceInterval(lower, upper);
    }

    private double computeScoreVariance(
            List<FeatureScoreDetail> continuousDetails,
            List<FeatureScoreDetail> samplingDetails,
            AdjustedWeights weights) {

        double cVariance = computeCategoryVariance(continuousDetails);
        double sVariance = computeCategoryVariance(samplingDetails);

        double cWeight = weights.continuousWeight;
        double sWeight = weights.samplingWeight;

        return cWeight * cWeight * cVariance + sWeight * sWeight * sVariance;
    }

    private double computeCategoryVariance(List<FeatureScoreDetail> details) {
        if (details == null || details.isEmpty()) {
            return 0.25;
        }

        double weightedSum = 0.0;
        double weightSum = 0.0;
        double weightedSqSum = 0.0;

        for (FeatureScoreDetail d : details) {
            if (d == null) continue;
            double w = d.getWeight() != null ? Math.max(d.getWeight(), 0.0) : 0.0;
            double s = d.getNormalizedScore() != null ? d.getNormalizedScore() : 0.0;

            if (w <= 0) continue;

            weightSum += w;
            weightedSum += w * s;
            weightedSqSum += w * s * s;
        }

        if (weightSum <= 0) {
            return 0.25;
        }

        double mean = weightedSum / weightSum;
        double secondMoment = weightedSqSum / weightSum;

        return Math.max(0.0, secondMoment - mean * mean);
    }

    private double getZForConfidence(double confidenceLevel) {
        if (confidenceLevel >= 0.99) return 2.576;
        if (confidenceLevel >= 0.98) return 2.326;
        if (confidenceLevel >= 0.95) return 1.960;
        if (confidenceLevel >= 0.90) return 1.645;
        if (confidenceLevel >= 0.85) return 1.440;
        if (confidenceLevel >= 0.80) return 1.282;
        return 1.0;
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

    public static class FusionResult implements Serializable {
        private static final long serialVersionUID = 1L;
        private double totalRiskScore;
        private double continuousSubScore;
        private double samplingSubScore;
        private double continuousWeightApplied;
        private double samplingWeightApplied;
        private double missingDegradationFactor;
        private double confidenceLowerBound;
        private double confidenceUpperBound;
        private double confidenceLevel;
        private int presentContinuous;
        private int totalContinuous;
        private int presentSampling;
        private int totalSampling;
        private double preDegradationScore;

        public double getTotalRiskScore() { return totalRiskScore; }
        public void setTotalRiskScore(double totalRiskScore) { this.totalRiskScore = totalRiskScore; }
        public double getContinuousSubScore() { return continuousSubScore; }
        public void setContinuousSubScore(double continuousSubScore) { this.continuousSubScore = continuousSubScore; }
        public double getSamplingSubScore() { return samplingSubScore; }
        public void setSamplingSubScore(double samplingSubScore) { this.samplingSubScore = samplingSubScore; }
        public double getContinuousWeightApplied() { return continuousWeightApplied; }
        public void setContinuousWeightApplied(double continuousWeightApplied) { this.continuousWeightApplied = continuousWeightApplied; }
        public double getSamplingWeightApplied() { return samplingWeightApplied; }
        public void setSamplingWeightApplied(double samplingWeightApplied) { this.samplingWeightApplied = samplingWeightApplied; }
        public double getMissingDegradationFactor() { return missingDegradationFactor; }
        public void setMissingDegradationFactor(double missingDegradationFactor) { this.missingDegradationFactor = missingDegradationFactor; }
        public double getConfidenceLowerBound() { return confidenceLowerBound; }
        public void setConfidenceLowerBound(double confidenceLowerBound) { this.confidenceLowerBound = confidenceLowerBound; }
        public double getConfidenceUpperBound() { return confidenceUpperBound; }
        public void setConfidenceUpperBound(double confidenceUpperBound) { this.confidenceUpperBound = confidenceUpperBound; }
        public double getConfidenceLevel() { return confidenceLevel; }
        public void setConfidenceLevel(double confidenceLevel) { this.confidenceLevel = confidenceLevel; }
        public int getPresentContinuous() { return presentContinuous; }
        public void setPresentContinuous(int presentContinuous) { this.presentContinuous = presentContinuous; }
        public int getTotalContinuous() { return totalContinuous; }
        public void setTotalContinuous(int totalContinuous) { this.totalContinuous = totalContinuous; }
        public int getPresentSampling() { return presentSampling; }
        public void setPresentSampling(int presentSampling) { this.presentSampling = presentSampling; }
        public int getTotalSampling() { return totalSampling; }
        public void setTotalSampling(int totalSampling) { this.totalSampling = totalSampling; }
        public double getPreDegradationScore() { return preDegradationScore; }
        public void setPreDegradationScore(double preDegradationScore) { this.preDegradationScore = preDegradationScore; }
    }

    private static class AdjustedWeights {
        final double continuousWeight;
        final double samplingWeight;

        AdjustedWeights(double continuousWeight, double samplingWeight) {
            this.continuousWeight = continuousWeight;
            this.samplingWeight = samplingWeight;
        }
    }

    private static class ConfidenceInterval {
        final double lowerBound;
        final double upperBound;

        ConfidenceInterval(double lowerBound, double upperBound) {
            this.lowerBound = lowerBound;
            this.upperBound = upperBound;
        }
    }

    public ScoringConfig getConfig() {
        return config;
    }
}
