/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring.model;

import java.io.Serializable;
import java.util.Objects;

public class ContinuousFeature implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;

    private Double value;

    private Double baselineMean;

    private Double baselineStd;

    private Double lowerBound;

    private Double upperBound;

    private Double unitWeight;

    private Boolean present;

    public ContinuousFeature() {
        this.present = true;
        this.unitWeight = 1.0;
    }

    public ContinuousFeature(String name, Double value) {
        this();
        this.name = name;
        this.value = value;
        this.present = (value != null);
    }

    public ContinuousFeature(String name, Double value, Double baselineMean, Double baselineStd) {
        this(name, value);
        this.baselineMean = baselineMean;
        this.baselineStd = baselineStd;
    }

    public ContinuousFeature(String name, Double value, Double baselineMean, Double baselineStd,
                             Double lowerBound, Double upperBound, Double unitWeight) {
        this(name, value, baselineMean, baselineStd);
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.unitWeight = unitWeight;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Double getValue() {
        return value;
    }

    public void setValue(Double value) {
        this.value = value;
        this.present = (value != null);
    }

    public Double getBaselineMean() {
        return baselineMean;
    }

    public void setBaselineMean(Double baselineMean) {
        this.baselineMean = baselineMean;
    }

    public Double getBaselineStd() {
        return baselineStd;
    }

    public void setBaselineStd(Double baselineStd) {
        this.baselineStd = baselineStd;
    }

    public Double getLowerBound() {
        return lowerBound;
    }

    public void setLowerBound(Double lowerBound) {
        this.lowerBound = lowerBound;
    }

    public Double getUpperBound() {
        return upperBound;
    }

    public void setUpperBound(Double upperBound) {
        this.upperBound = upperBound;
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
        return present == null || !present || value == null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ContinuousFeature that = (ContinuousFeature) o;
        return Objects.equals(name, that.name) &&
                Objects.equals(value, that.value) &&
                Objects.equals(baselineMean, that.baselineMean) &&
                Objects.equals(baselineStd, that.baselineStd) &&
                Objects.equals(lowerBound, that.lowerBound) &&
                Objects.equals(upperBound, that.upperBound) &&
                Objects.equals(unitWeight, that.unitWeight);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, value, baselineMean, baselineStd, lowerBound, upperBound, unitWeight);
    }

    @Override
    public String toString() {
        return "ContinuousFeature{" +
                "name='" + name + '\'' +
                ", value=" + value +
                ", baselineMean=" + baselineMean +
                ", baselineStd=" + baselineStd +
                ", lowerBound=" + lowerBound +
                ", upperBound=" + upperBound +
                ", unitWeight=" + unitWeight +
                ", present=" + present +
                '}';
    }
}
