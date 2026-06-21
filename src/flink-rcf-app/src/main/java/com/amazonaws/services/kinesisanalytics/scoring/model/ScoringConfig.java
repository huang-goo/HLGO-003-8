/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring.model;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ScoringConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    private Double continuousCategoryWeight;

    private Double samplingCategoryWeight;

    private Map<String, Double> continuousFeatureWeights;

    private Map<String, Double> samplingFeatureWeights;

    private Double missingPenaltyBase;

    private Double missingPenaltyPerFeature;

    private Double minDegradationFactor;

    private Double confidenceLevel;

    private Double continuousZScoreThreshold;

    private Double samplingAnomalyZScoreThreshold;

    private Double defaultContinuousBaselineStd;

    private Double defaultSamplingExpectedStd;

    private Double scoreEpsilon;

    public ScoringConfig() {
        this.continuousCategoryWeight = 0.6;
        this.samplingCategoryWeight = 0.4;
        this.continuousFeatureWeights = new HashMap<>();
        this.samplingFeatureWeights = new HashMap<>();
        this.missingPenaltyBase = 1.0;
        this.missingPenaltyPerFeature = 0.05;
        this.minDegradationFactor = 0.3;
        this.confidenceLevel = 0.95;
        this.continuousZScoreThreshold = 3.0;
        this.samplingAnomalyZScoreThreshold = 2.0;
        this.defaultContinuousBaselineStd = 1.0;
        this.defaultSamplingExpectedStd = 1.0;
        this.scoreEpsilon = 1e-9;
    }

    public static ScoringConfig getDefault() {
        return new ScoringConfig();
    }

    public ScoringConfig validate() {
        double totalCategoryWeight = continuousCategoryWeight + samplingCategoryWeight;
        if (totalCategoryWeight <= 0) {
            throw new IllegalArgumentException("Category weights must sum to a positive value");
        }
        if (confidenceLevel <= 0 || confidenceLevel >= 1) {
            throw new IllegalArgumentException("Confidence level must be in (0, 1)");
        }
        if (minDegradationFactor < 0 || minDegradationFactor > 1) {
            throw new IllegalArgumentException("Min degradation factor must be in [0, 1]");
        }
        if (scoreEpsilon <= 0) {
            throw new IllegalArgumentException("Score epsilon must be positive");
        }
        return this;
    }

    public double getContinuousFeatureWeight(String featureName, double defaultValue) {
        if (continuousFeatureWeights != null && continuousFeatureWeights.containsKey(featureName)) {
            return continuousFeatureWeights.get(featureName);
        }
        return defaultValue;
    }

    public double getSamplingFeatureWeight(String featureName, double defaultValue) {
        if (samplingFeatureWeights != null && samplingFeatureWeights.containsKey(featureName)) {
            return samplingFeatureWeights.get(featureName);
        }
        return defaultValue;
    }

    public Double getContinuousCategoryWeight() {
        return continuousCategoryWeight;
    }

    public void setContinuousCategoryWeight(Double continuousCategoryWeight) {
        this.continuousCategoryWeight = continuousCategoryWeight;
    }

    public Double getSamplingCategoryWeight() {
        return samplingCategoryWeight;
    }

    public void setSamplingCategoryWeight(Double samplingCategoryWeight) {
        this.samplingCategoryWeight = samplingCategoryWeight;
    }

    public Map<String, Double> getContinuousFeatureWeights() {
        return continuousFeatureWeights;
    }

    public void setContinuousFeatureWeights(Map<String, Double> continuousFeatureWeights) {
        this.continuousFeatureWeights = continuousFeatureWeights;
    }

    public Map<String, Double> getSamplingFeatureWeights() {
        return samplingFeatureWeights;
    }

    public void setSamplingFeatureWeights(Map<String, Double> samplingFeatureWeights) {
        this.samplingFeatureWeights = samplingFeatureWeights;
    }

    public Double getMissingPenaltyBase() {
        return missingPenaltyBase;
    }

    public void setMissingPenaltyBase(Double missingPenaltyBase) {
        this.missingPenaltyBase = missingPenaltyBase;
    }

    public Double getMissingPenaltyPerFeature() {
        return missingPenaltyPerFeature;
    }

    public void setMissingPenaltyPerFeature(Double missingPenaltyPerFeature) {
        this.missingPenaltyPerFeature = missingPenaltyPerFeature;
    }

    public Double getMinDegradationFactor() {
        return minDegradationFactor;
    }

    public void setMinDegradationFactor(Double minDegradationFactor) {
        this.minDegradationFactor = minDegradationFactor;
    }

    public Double getConfidenceLevel() {
        return confidenceLevel;
    }

    public void setConfidenceLevel(Double confidenceLevel) {
        this.confidenceLevel = confidenceLevel;
    }

    public Double getContinuousZScoreThreshold() {
        return continuousZScoreThreshold;
    }

    public void setContinuousZScoreThreshold(Double continuousZScoreThreshold) {
        this.continuousZScoreThreshold = continuousZScoreThreshold;
    }

    public Double getSamplingAnomalyZScoreThreshold() {
        return samplingAnomalyZScoreThreshold;
    }

    public void setSamplingAnomalyZScoreThreshold(Double samplingAnomalyZScoreThreshold) {
        this.samplingAnomalyZScoreThreshold = samplingAnomalyZScoreThreshold;
    }

    public Double getDefaultContinuousBaselineStd() {
        return defaultContinuousBaselineStd;
    }

    public void setDefaultContinuousBaselineStd(Double defaultContinuousBaselineStd) {
        this.defaultContinuousBaselineStd = defaultContinuousBaselineStd;
    }

    public Double getDefaultSamplingExpectedStd() {
        return defaultSamplingExpectedStd;
    }

    public void setDefaultSamplingExpectedStd(Double defaultSamplingExpectedStd) {
        this.defaultSamplingExpectedStd = defaultSamplingExpectedStd;
    }

    public Double getScoreEpsilon() {
        return scoreEpsilon;
    }

    public void setScoreEpsilon(Double scoreEpsilon) {
        this.scoreEpsilon = scoreEpsilon;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ScoringConfig that = (ScoringConfig) o;
        return Objects.equals(continuousCategoryWeight, that.continuousCategoryWeight) &&
                Objects.equals(samplingCategoryWeight, that.samplingCategoryWeight) &&
                Objects.equals(confidenceLevel, that.confidenceLevel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(continuousCategoryWeight, samplingCategoryWeight, confidenceLevel);
    }

    @Override
    public String toString() {
        return "ScoringConfig{" +
                "continuousCategoryWeight=" + continuousCategoryWeight +
                ", samplingCategoryWeight=" + samplingCategoryWeight +
                ", confidenceLevel=" + confidenceLevel +
                ", missingPenaltyBase=" + missingPenaltyBase +
                ", missingPenaltyPerFeature=" + missingPenaltyPerFeature +
                ", minDegradationFactor=" + minDegradationFactor +
                '}';
    }
}
