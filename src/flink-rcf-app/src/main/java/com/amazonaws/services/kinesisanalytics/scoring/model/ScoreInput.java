/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ScoreInput implements Serializable {

    private static final long serialVersionUID = 1L;

    private String messageId;

    private Long timestamp;

    private List<ContinuousFeature> continuousFeatures;

    private List<SamplingFeature> samplingFeatures;

    public ScoreInput() {
        this.continuousFeatures = new ArrayList<>();
        this.samplingFeatures = new ArrayList<>();
    }

    public ScoreInput(String messageId, Long timestamp) {
        this();
        this.messageId = messageId;
        this.timestamp = timestamp;
    }

    public ScoreInput(String messageId, Long timestamp,
                      List<ContinuousFeature> continuousFeatures,
                      List<SamplingFeature> samplingFeatures) {
        this.messageId = messageId;
        this.timestamp = timestamp;
        this.continuousFeatures = continuousFeatures != null ? continuousFeatures : new ArrayList<>();
        this.samplingFeatures = samplingFeatures != null ? samplingFeatures : new ArrayList<>();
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

    public List<ContinuousFeature> getContinuousFeatures() {
        return continuousFeatures == null ? new ArrayList<>() : continuousFeatures;
    }

    public void setContinuousFeatures(List<ContinuousFeature> continuousFeatures) {
        this.continuousFeatures = continuousFeatures != null ? continuousFeatures : new ArrayList<>();
    }

    public ScoreInput addContinuousFeature(ContinuousFeature feature) {
        if (this.continuousFeatures == null) {
            this.continuousFeatures = new ArrayList<>();
        }
        if (feature != null) {
            this.continuousFeatures.add(feature);
        }
        return this;
    }

    public List<SamplingFeature> getSamplingFeatures() {
        return samplingFeatures == null ? new ArrayList<>() : samplingFeatures;
    }

    public void setSamplingFeatures(List<SamplingFeature> samplingFeatures) {
        this.samplingFeatures = samplingFeatures != null ? samplingFeatures : new ArrayList<>();
    }

    public ScoreInput addSamplingFeature(SamplingFeature feature) {
        if (this.samplingFeatures == null) {
            this.samplingFeatures = new ArrayList<>();
        }
        if (feature != null) {
            this.samplingFeatures.add(feature);
        }
        return this;
    }

    public int getTotalFeatureCount() {
        return getContinuousFeatures().size() + getSamplingFeatures().size();
    }

    public int getPresentContinuousCount() {
        int count = 0;
        for (ContinuousFeature f : getContinuousFeatures()) {
            if (!f.isMissing()) count++;
        }
        return count;
    }

    public int getPresentSamplingCount() {
        int count = 0;
        for (SamplingFeature f : getSamplingFeatures()) {
            if (!f.isMissing()) count++;
        }
        return count;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ScoreInput that = (ScoreInput) o;
        return Objects.equals(messageId, that.messageId) &&
                Objects.equals(timestamp, that.timestamp) &&
                Objects.equals(continuousFeatures, that.continuousFeatures) &&
                Objects.equals(samplingFeatures, that.samplingFeatures);
    }

    @Override
    public int hashCode() {
        return Objects.hash(messageId, timestamp, continuousFeatures, samplingFeatures);
    }

    @Override
    public String toString() {
        return "ScoreInput{" +
                "messageId='" + messageId + '\'' +
                ", timestamp=" + timestamp +
                ", continuousFeatures=" + continuousFeatures.size() +
                ", samplingFeatures=" + samplingFeatures.size() +
                '}';
    }
}
