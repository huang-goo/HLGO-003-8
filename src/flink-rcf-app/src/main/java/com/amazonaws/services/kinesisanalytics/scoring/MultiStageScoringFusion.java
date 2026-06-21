/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring;

import com.amazonaws.services.kinesisanalytics.scoring.fusion.HierarchicalFusion;
import com.amazonaws.services.kinesisanalytics.scoring.fusion.HierarchicalFusion.FusionResult;
import com.amazonaws.services.kinesisanalytics.scoring.interpretability.InterpretabilityGenerator;
import com.amazonaws.services.kinesisanalytics.scoring.model.ContinuousFeature;
import com.amazonaws.services.kinesisanalytics.scoring.model.SamplingFeature;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreInput;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult.FeatureScoreDetail;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoringConfig;
import com.amazonaws.services.kinesisanalytics.scoring.scorer.ContinuousScorer;
import com.amazonaws.services.kinesisanalytics.scoring.scorer.SamplingScorer;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

public class MultiStageScoringFusion implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ScoringConfig config;
    private final ContinuousScorer continuousScorer;
    private final SamplingScorer samplingScorer;
    private final HierarchicalFusion fusion;
    private final InterpretabilityGenerator interpretabilityGenerator;

    public MultiStageScoringFusion() {
        this(ScoringConfig.getDefault());
    }

    public MultiStageScoringFusion(ScoringConfig config) {
        this.config = config != null ? config.validate() : ScoringConfig.getDefault().validate();
        this.continuousScorer = new ContinuousScorer(this.config);
        this.samplingScorer = new SamplingScorer(this.config);
        this.fusion = new HierarchicalFusion(this.config);
        this.interpretabilityGenerator = new InterpretabilityGenerator();
    }

    public ScoreResult score(ScoreInput input) {
        if (input == null) {
            return buildEmptyResult(null, null);
        }

        String messageId = input.getMessageId();
        Long timestamp = input.getTimestamp();

        List<ContinuousFeature> continuousFeatures = input.getContinuousFeatures();
        List<SamplingFeature> samplingFeatures = input.getSamplingFeatures();

        List<FeatureScoreDetail> continuousDetails = continuousScorer.scoreAll(continuousFeatures);
        List<FeatureScoreDetail> samplingDetails = samplingScorer.scoreAll(samplingFeatures);

        double continuousSubScore = continuousScorer.computeSubScore(continuousDetails);
        double samplingSubScore = samplingScorer.computeSubScore(samplingDetails);

        FusionResult fusionResult = fusion.fuse(
                input,
                continuousSubScore,
                samplingSubScore,
                continuousDetails,
                samplingDetails);

        ScoreResult result = new ScoreResult();
        result.setMessageId(messageId);
        result.setTimestamp(timestamp);
        result.setTotalRiskScore(fusionResult.getTotalRiskScore());
        result.setContinuousSubScore(fusionResult.getContinuousSubScore());
        result.setSamplingSubScore(fusionResult.getSamplingSubScore());
        result.setContinuousWeightApplied(fusionResult.getContinuousWeightApplied());
        result.setSamplingWeightApplied(fusionResult.getSamplingWeightApplied());
        result.setMissingDegradationFactor(fusionResult.getMissingDegradationFactor());
        result.setConfidenceLowerBound(fusionResult.getConfidenceLowerBound());
        result.setConfidenceUpperBound(fusionResult.getConfidenceUpperBound());
        result.setConfidenceLevel(fusionResult.getConfidenceLevel());
        result.setContinuousScoreDetails(continuousDetails);
        result.setSamplingScoreDetails(samplingDetails);
        result.setDeterministic(true);

        Map<String, String> interpretability = interpretabilityGenerator.generate(
                result, fusionResult, continuousDetails, samplingDetails);
        result.setInterpretability(interpretability);

        return result;
    }

    private ScoreResult buildEmptyResult(String messageId, Long timestamp) {
        ScoreResult result = new ScoreResult();
        result.setMessageId(messageId);
        result.setTimestamp(timestamp);
        result.setTotalRiskScore(0.0);
        result.setContinuousSubScore(0.0);
        result.setSamplingSubScore(0.0);
        result.setContinuousWeightApplied(0.0);
        result.setSamplingWeightApplied(0.0);
        result.setMissingDegradationFactor(config.getMinDegradationFactor());
        result.setConfidenceLowerBound(0.0);
        result.setConfidenceUpperBound(1.0);
        result.setConfidenceLevel(config.getConfidenceLevel());
        result.addInterpretability("risk_level", "UNKNOWN");
        result.addInterpretability("scoring_summary", "Empty or null input");
        result.setDeterministic(true);
        return result;
    }

    public ScoringConfig getConfig() {
        return config;
    }

    public ContinuousScorer getContinuousScorer() {
        return continuousScorer;
    }

    public SamplingScorer getSamplingScorer() {
        return samplingScorer;
    }

    public HierarchicalFusion getFusion() {
        return fusion;
    }

    public InterpretabilityGenerator getInterpretabilityGenerator() {
        return interpretabilityGenerator;
    }
}
