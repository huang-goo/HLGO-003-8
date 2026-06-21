/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class SamplingFeature implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;

    private List<Double> samples;

    private Double expectedMean;

    private Double expectedStd;

    private Double anomalyRateThreshold;

    private Double unitWeight;

    private Boolean present;

    public SamplingFeature() {
        this.present = true;
        this.unitWeight = 1.0;
        this.samples = new ArrayList<>();
    }

    public SamplingFeature(String name, List<Double> samples) {
        this();
        this.name = name;        this.samples = samples != null ? samples : new ArrayList<>();
        this.present = (samples != null && !samples.isEmpty());
    }

    public SamplingFeature(String name, List<Double> samples, Double expectedMean, Double expectedStd) {
        this(name, samples);
        this.expectedMean = expectedMean;
        this.expectedStd = expectedStd;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Double> getSamples() {
        return samples == null ? Collections.emptyList() : samples;
    }

    public void setSamples(List<Double> samples) {
        this.samples = samples != null ? samples : new ArrayList<>();
        this.present = (!this.samples.isEmpty());
    }

    public Double getExpectedMean() {
        return expectedMean;
    }

    public void setExpectedMean(Double expectedMean) {
        this.expectedMean = expectedMean;
    }

    public Double getExpectedStd() {
        return expectedStd;
    }

    public void setExpectedStd(Double expectedStd) {
        this.expectedStd = expectedStd;
    }

    public Double getAnomalyRateThreshold() {
        return anomalyRateThreshold;
    }

    public void setAnomalyRateThreshold(Double anomalyRateThreshold) {
        this.anomalyRateThreshold = anomalyRateThreshold;
    }

    public Double getUnitWeight() {
        return unitWeight;
    }

    public void setUnitWeight(Double unitWeight) {
        this.unitWeight = unitWeight;
    }

    public Boolean getPresent() {
        return present;
    }

    public void setPresent(Boolean present) {
        this.present = present;
    }

    public boolean isMissing() {
        return present == null || !present || samples == null || samples.isEmpty();
    }

    public int getSampleSize() {
        return samples == null ? 0 : samples.size();
    }

    public Double computeSampleMean() {
        if (samples == null || samples.isEmpty()) {
            return null;
        }
        double sum = 0.0;
        for (Double s : samples) {
            if (s != null) {
                sum += s;
            }
        }
        return sum / samples.size();
    }

    public Double computeSampleStd() {
        if (samples == null || samples.size() < 2) {
            return null;
        }
        Double mean = computeSampleMean();
        if (mean == null) {
            return null;
        }
        double sumSq = 0.0;
        int count = 0;
        for (Double s : samples) {
            if (s != null) {
                sumSq += (s - mean) * (s - mean);
                count++;
            }
        }
        if (count < 2) {
            return null;
        }
        return Math.sqrt(sumSq / (count - 1));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SamplingFeature that = (SamplingFeature) o;
        return Objects.equals(name, that.name) &&
                Objects.equals(samples, that.samples) &&
                Objects.equals(expectedMean, that.expectedMean) &&
                Objects.equals(expectedStd, that.expectedStd) &&
                Objects.equals(anomalyRateThreshold, that.anomalyRateThreshold) &&
                Objects.equals(unitWeight, that.unitWeight);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, samples, expectedMean, expectedStd, anomalyRateThreshold, unitWeight);
    }

    @Override
    public String toString() {
        return "SamplingFeature{" +
                "name='" + name + '\'' +
                ", sampleSize=" + getSampleSize() +
                ", expectedMean=" + expectedMean +
                ", expectedStd=" + expectedStd +
                ", anomalyRateThreshold=" + anomalyRateThreshold +
                ", unitWeight=" + unitWeight +
                ", present=" + present +
                '}';
    }
}
