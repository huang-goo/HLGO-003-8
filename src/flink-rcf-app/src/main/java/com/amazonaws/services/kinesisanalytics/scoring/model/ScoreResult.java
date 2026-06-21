/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ScoreResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private String messageId;

    private Long timestamp;

    private Double totalRiskScore;

    private Double confidenceLowerBound;

    private Double confidenceUpperBound;

    private Double confidenceLevel;

    private Double continuousSubScore;

    private Double samplingSubScore;

    private Double continuousWeightApplied;

    private Double samplingWeightApplied;

    private Double missingDegradationFactor;

    private List<FeatureScoreDetail> continuousScoreDetails;

    private List<FeatureScoreDetail> samplingScoreDetails;

    private Map<String, String> interpretability;

    private Boolean deterministic;

    public ScoreResult() {
        this.continuousScoreDetails = new ArrayList<>();
        this.samplingScoreDetails = new ArrayList<>();
        this.interpretability = new HashMap<>();
        this.deterministic = true;
    }

    public static class FeatureScoreDetail implements Serializable {

        private static final long serialVersionUID = 1L;

        private String featureName;

        private Double rawScore;

        private Double normalizedScore;

        private Double weight;

        private Double weightedContribution;

        private Boolean present;

        private String degradationReason;

        public FeatureScoreDetail() {
        }

        public FeatureScoreDetail(String featureName, Double rawScore, Double normalizedScore,
                                  Double weight, Double weightedContribution, Boolean present) {
            this.featureName = featureName;
            this.rawScore = rawScore;
            this.normalizedScore = normalizedScore;
            this.weight = weight;
            this.weightedContribution = weightedContribution;
            this.present = present;
        }

        public String getFeatureName() {
            return featureName;
        }

        public void setFeatureName(String featureName) {
            this.featureName = featureName;
        }

        public Double getRawScore() {
            return rawScore;
        }

        public void setRawScore(Double rawScore) {
            this.rawScore = rawScore;
        }

        public Double getNormalizedScore() {
            return normalizedScore;
        }

        public void setNormalizedScore(Double normalizedScore) {
            this.normalizedScore = normalizedScore;
        }

        public Double getWeight() {
            return weight;
        }

        public void setWeight(Double weight) {
            this.weight = weight;
        }

        public Double getWeightedContribution() {
            return weightedContribution;
        }

        public void setWeightedContribution(Double weightedContribution) {
            this.weightedContribution = weightedContribution;
        }

        public Boolean getPresent() {
            return present;
        }

        public void setPresent(Boolean present) {
            this.present = present;
        }

        public String getDegradationReason() {
            return degradationReason;
        }

        public void setDegradationReason(String degradationReason) {
            this.degradationReason = degradationReason;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            FeatureScoreDetail that = (FeatureScoreDetail) o;
            return Objects.equals(featureName, that.featureName) &&
                    Objects.equals(rawScore, that.rawScore) &&
                    Objects.equals(normalizedScore, that.normalizedScore) &&
                    Objects.equals(weight, that.weight) &&
                    Objects.equals(weightedContribution, that.weightedContribution) &&
                    Objects.equals(present, that.present);
        }

        @Override
        public int hashCode() {
            return Objects.hash(featureName, rawScore, normalizedScore, weight, weightedContribution, present);
        }

        @Override
        public String toString() {
            return "FeatureScoreDetail{" +
                    "featureName='" + featureName + '\'' +
                    ", rawScore=" + rawScore +
                    ", normalizedScore=" + normalizedScore +
                    ", weight=" + weight +
                    ", weightedContribution=" + weightedContribution +
                    ", present=" + present +
                    ", degradationReason='" + degradationReason + '\'' +
                    '}';
        }
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    public Double getTotalRiskScore() {
        return totalRiskScore;
    }

    public void setTotalRiskScore(Double totalRiskScore) {
        this.totalRiskScore = totalRiskScore;
    }

    public Double getConfidenceLowerBound() {
        return confidenceLowerBound;
    }

    public void setConfidenceLowerBound(Double confidenceLowerBound) {
        this.confidenceLowerBound = confidenceLowerBound;
    }

    public Double getConfidenceUpperBound() {
        return confidenceUpperBound;
    }

    public void setConfidenceUpperBound(Double confidenceUpperBound) {
        this.confidenceUpperBound = confidenceUpperBound;
    }

    public Double getConfidenceLevel() {
        return confidenceLevel;
    }

    public void setConfidenceLevel(Double confidenceLevel) {
        this.confidenceLevel = confidenceLevel;
    }

    public Double getContinuousSubScore() {
        return continuousSubScore;
    }

    public void setContinuousSubScore(Double continuousSubScore) {
        this.continuousSubScore = continuousSubScore;
    }

    public Double getSamplingSubScore() {
        return samplingSubScore;
    }

    public void setSamplingSubScore(Double samplingSubScore) {
        this.samplingSubScore = samplingSubScore;
    }

    public Double getContinuousWeightApplied() {
        return continuousWeightApplied;
    }

    public void setContinuousWeightApplied(Double continuousWeightApplied) {
        this.continuousWeightApplied = continuousWeightApplied;
    }

    public Double getSamplingWeightApplied() {
        return samplingWeightApplied;
    }

    public void setSamplingWeightApplied(Double samplingWeightApplied) {
        this.samplingWeightApplied = samplingWeightApplied;
    }

    public Double getMissingDegradationFactor() {
        return missingDegradationFactor;
    }

    public void setMissingDegradationFactor(Double missingDegradationFactor) {
        this.missingDegradationFactor = missingDegradationFactor;
    }

    public List<FeatureScoreDetail> getContinuousScoreDetails() {
        return continuousScoreDetails == null ? new ArrayList<>() : continuousScoreDetails;
    }

    public void setContinuousScoreDetails(List<FeatureScoreDetail> continuousScoreDetails) {
        this.continuousScoreDetails = continuousScoreDetails != null ? continuousScoreDetails : new ArrayList<>();
    }

    public void addContinuousScoreDetail(FeatureScoreDetail detail) {
        if (this.continuousScoreDetails == null) {
            this.continuousScoreDetails = new ArrayList<>();
        }
        if (detail != null) {
            this.continuousScoreDetails.add(detail);
        }
    }

    public List<FeatureScoreDetail> getSamplingScoreDetails() {
        return samplingScoreDetails == null ? new ArrayList<>() : samplingScoreDetails;
    }

    public void setSamplingScoreDetails(List<FeatureScoreDetail> samplingScoreDetails) {
        this.samplingScoreDetails = samplingScoreDetails != null ? samplingScoreDetails : new ArrayList<>();
    }

    public void addSamplingScoreDetail(FeatureScoreDetail detail) {
        if (this.samplingScoreDetails == null) {
            this.samplingScoreDetails = new ArrayList<>();
        }
        if (detail != null) {
            this.samplingScoreDetails.add(detail);
        }
    }

    public Map<String, String> getInterpretability() {
        return interpretability == null ? new HashMap<>() : interpretability;
    }

    public void setInterpretability(Map<String, String> interpretability) {
        this.interpretability = interpretability != null ? interpretability : new HashMap<>();
    }

    public void addInterpretability(String key, String value) {
        if (this.interpretability == null) {
            this.interpretability = new HashMap<>();
        }
        if (key != null && value != null) {
            this.interpretability.put(key, value);
        }
    }

    public Boolean getDeterministic() {
        return deterministic;
    }

    public void setDeterministic(Boolean deterministic) {
        this.deterministic = deterministic;
    }

    public String getRiskLevel() {
        if (totalRiskScore == null) return "UNKNOWN";
        if (totalRiskScore >= 0.8) return "CRITICAL";
        if (totalRiskScore >= 0.6) return "HIGH";
        if (totalRiskScore >= 0.4) return "MEDIUM";
        if (totalRiskScore >= 0.2) return "LOW";
        return "NORMAL";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ScoreResult that = (ScoreResult) o;
        return Objects.equals(messageId, that.messageId) &&
                Objects.equals(timestamp, that.timestamp) &&
                Objects.equals(totalRiskScore, that.totalRiskScore);
    }

    @Override
    public int hashCode() {
        return Objects.hash(messageId, timestamp, totalRiskScore);
    }

    @Override
    public String toString() {
        return "ScoreResult{" +
                "messageId='" + messageId + '\'' +
                ", totalRiskScore=" + totalRiskScore +
                ", riskLevel=" + getRiskLevel() +
                ", confidence=[" + confidenceLowerBound + ", " + confidenceUpperBound + "]" +
                ", continuousSubScore=" + continuousSubScore +
                ", samplingSubScore=" + samplingSubScore +
                ", missingDegradationFactor=" + missingDegradationFactor +
                '}';
    }
}
