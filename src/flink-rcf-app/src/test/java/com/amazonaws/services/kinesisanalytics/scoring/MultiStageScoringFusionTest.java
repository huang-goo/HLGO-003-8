/*Copyright Amazon.com, Inc. or its affiliates. All Rights Reserved.
SPDX-License-Identifier: MIT-0 */

package com.amazonaws.services.kinesisanalytics.scoring;

import com.amazonaws.services.kinesisanalytics.scoring.model.ContinuousFeature;
import com.amazonaws.services.kinesisanalytics.scoring.model.SamplingFeature;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreInput;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoreResult.FeatureScoreDetail;
import com.amazonaws.services.kinesisanalytics.scoring.model.ScoringConfig;
import com.amazonaws.services.kinesisanalytics.scoring.scorer.ContinuousScorer;
import com.amazonaws.services.kinesisanalytics.scoring.scorer.SamplingScorer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MultiStageScoringFusionTest {

    private MultiStageScoringFusion fusion;
    private ScoringConfig defaultConfig;

    @BeforeEach
    void setUp() {
        defaultConfig = ScoringConfig.getDefault();
        fusion = new MultiStageScoringFusion(defaultConfig);
    }

    @Nested
    @DisplayName("Deterministic Output Tests")
    class DeterministicTests {

        @Test
        @DisplayName("Same input should produce identical output across multiple calls")
        void testDeterministicOutput() {
            ScoreInput input = createNormalInput();

            ScoreResult result1 = fusion.score(input);
            ScoreResult result2 = fusion.score(input);
            ScoreResult result3 = fusion.score(input);

            assertNotNull(result1.getTotalRiskScore());
            assertEquals(result1.getTotalRiskScore(), result2.getTotalRiskScore());
            assertEquals(result2.getTotalRiskScore(), result3.getTotalRiskScore());

            assertEquals(result1.getConfidenceLowerBound(), result2.getConfidenceLowerBound());
            assertEquals(result1.getConfidenceUpperBound(), result2.getConfidenceUpperBound());

            assertEquals(result1.getContinuousSubScore(), result2.getContinuousSubScore());
            assertEquals(result1.getSamplingSubScore(), result2.getSamplingSubScore());

            assertTrue(Boolean.TRUE.equals(result1.getDeterministic()));
            assertTrue(Boolean.TRUE.equals(result2.getDeterministic()));
        }

        @Test
        @DisplayName("Null input should always return 0 score deterministically")
        void testNullInputDeterministic() {
            ScoreResult r1 = fusion.score(null);
            ScoreResult r2 = fusion.score(null);

            assertEquals(0.0, r1.getTotalRiskScore());
            assertEquals(0.0, r2.getTotalRiskScore());
            assertEquals(r1.getTotalRiskScore(), r2.getTotalRiskScore());
        }

        @Test
        @DisplayName("Same input with different instance should produce same result")
        void testEquivalentInputsProduceSameResult() {
            ScoreInput input1 = createNormalInput();
            ScoreInput input2 = createNormalInput();

            ScoreResult r1 = fusion.score(input1);
            ScoreResult r2 = fusion.score(input2);

            assertEquals(r1.getTotalRiskScore(), r2.getTotalRiskScore());
            assertEquals(r1.getContinuousSubScore(), r2.getContinuousSubScore());
            assertEquals(r1.getSamplingSubScore(), r2.getSamplingSubScore());
        }
    }

    @Nested
    @DisplayName("Continuous Scorer Tests")
    class ContinuousScorerTests {

        private ContinuousScorer scorer;

        @BeforeEach
        void setUp() {
            scorer = new ContinuousScorer(defaultConfig);
        }

        @Test
        @DisplayName("Value at baseline mean should produce near-zero score")
        void testValueAtMean() {
            ContinuousFeature f = new ContinuousFeature("temp", 25.0, 25.0, 2.0);
            FeatureScoreDetail detail = scorer.scoreSingle(f);

            assertTrue(Boolean.TRUE.equals(detail.getPresent()));
            assertNotNull(detail.getRawScore());
            assertEquals(0.0, detail.getRawScore(), 0.001);
            assertEquals(0.0, detail.getNormalizedScore(), 0.001);
        }

        @Test
        @DisplayName("Value far from mean should produce high score")
        void testValueFarFromMean() {
            ContinuousFeature f = new ContinuousFeature("temp", 35.0, 25.0, 2.0);
            FeatureScoreDetail detail = scorer.scoreSingle(f);

            assertTrue(detail.getRawScore() > 3.0);
            assertTrue(detail.getNormalizedScore() > 0.9);
        }

        @Test
        @DisplayName("Missing continuous feature should produce zero score with degradation")
        void testMissingContinuousFeature() {
            ContinuousFeature f = new ContinuousFeature("temp", null, 25.0, 2.0);
            FeatureScoreDetail detail = scorer.scoreSingle(f);

            assertFalse(Boolean.TRUE.equals(detail.getPresent()));
            assertEquals(0.0, detail.getRawScore());
            assertEquals(0.0, detail.getNormalizedScore());
            assertEquals("FEATURE_MISSING", detail.getDegradationReason());
        }

        @Test
        @DisplayName("Out of bounds value should set degradation reason")
        void testOutOfBoundsValue() {
            ContinuousFeature f = new ContinuousFeature("temp", 100.0, 25.0, 2.0, 0.0, 50.0, 1.0);
            FeatureScoreDetail detail = scorer.scoreSingle(f);

            assertEquals("OUT_OF_BOUNDS", detail.getDegradationReason());
        }

        @Test
        @DisplayName("Sub-score should be weighted average of normalized scores")
        void testSubScoreWeightedAverage() {
            ContinuousFeature f1 = new ContinuousFeature("a", 25.0, 25.0, 2.0);
            ContinuousFeature f2 = new ContinuousFeature("b", 35.0, 25.0, 2.0);
            f1.setUnitWeight(1.0);
            f2.setUnitWeight(2.0);

            List<FeatureScoreDetail> details = scorer.scoreAll(Arrays.asList(f1, f2));
            double subScore = scorer.computeSubScore(details);

            assertTrue(subScore > 0.0);
            assertTrue(subScore <= 1.0);
        }
    }

    @Nested
    @DisplayName("Sampling Scorer Tests")
    class SamplingScorerTests {

        private SamplingScorer scorer;

        @BeforeEach
        void setUp() {
            scorer = new SamplingScorer(defaultConfig);
        }

        @Test
        @DisplayName("Normal samples around mean should produce low score")
        void testNormalSamples() {
            List<Double> samples = new ArrayList<>();
            for (int i = 0; i < 30; i++) {
                samples.add(25.0 + (i % 3 - 1) * 0.5);
            }
            SamplingFeature f = new SamplingFeature("vibration", samples, 25.0, 2.0);

            FeatureScoreDetail detail = scorer.scoreSingle(f);
            assertTrue(Boolean.TRUE.equals(detail.getPresent()));
            assertTrue(detail.getNormalizedScore() < 0.3);
        }

        @Test
        @DisplayName("Samples with many anomalies should produce high score")
        void testAnomalousSamples() {
            List<Double> samples = new ArrayList<>();
            for (int i = 0; i < 15; i++) {
                samples.add(25.0);
            }
            for (int i = 0; i < 15; i++) {
                samples.add(50.0);
            }
            SamplingFeature f = new SamplingFeature("vibration", samples, 25.0, 2.0);

            FeatureScoreDetail detail = scorer.scoreSingle(f);
            assertTrue(detail.getNormalizedScore() > 0.5);
        }

        @Test
        @DisplayName("Missing sampling feature should produce zero score")
        void testMissingSamplingFeature() {
            SamplingFeature f = new SamplingFeature("vibration", null, 25.0, 2.0);
            FeatureScoreDetail detail = scorer.scoreSingle(f);

            assertFalse(Boolean.TRUE.equals(detail.getPresent()));
            assertEquals(0.0, detail.getRawScore());
            assertEquals("FEATURE_MISSING", detail.getDegradationReason());
        }

        @Test
        @DisplayName("Small sample size should degrade score")
        void testSmallSampleSizeDegradation() {
            List<Double> singleSample = Arrays.asList(25.0);
            SamplingFeature f1 = new SamplingFeature("vibration", singleSample, 25.0, 2.0);

            List<Double> manySamples = new ArrayList<>();
            for (int i = 0; i < 30; i++) {
                manySamples.add(25.0);
            }
            SamplingFeature f2 = new SamplingFeature("vibration", manySamples, 25.0, 2.0);

            FeatureScoreDetail d1 = scorer.scoreSingle(f1);
            FeatureScoreDetail d2 = scorer.scoreSingle(f2);

            assertNotNull(d1.getDegradationReason());
            assertTrue(d1.getDegradationReason().startsWith("INSUFFICIENT_SAMPLES"));
        }
    }

    @Nested
    @DisplayName("Hierarchical Fusion Tests")
    class FusionTests {

        @Test
        @DisplayName("All features present should have degradation factor = 1.0")
        void testNoMissingNoDegradation() {
            ScoreInput input = createNormalInput();
            ScoreResult result = fusion.score(input);

            assertEquals(1.0, result.getMissingDegradationFactor(), 0.001);
        }

        @Test
        @DisplayName("Missing features should reduce degradation factor")
        void testMissingFeaturesDegradation() {
            ScoreInput input = createInputWithMissingFeatures();
            ScoreResult result = fusion.score(input);

            assertTrue(result.getMissingDegradationFactor() < 1.0);
            assertTrue(result.getMissingDegradationFactor() >= defaultConfig.getMinDegradationFactor());
        }

        @Test
        @DisplayName("Category weights should be applied")
        void testCategoryWeightsApplied() {
            ScoringConfig config = new ScoringConfig();
            config.setContinuousCategoryWeight(0.8);
            config.setSamplingCategoryWeight(0.2);
            MultiStageScoringFusion customFusion = new MultiStageScoringFusion(config);

            ScoreInput input = createNormalInput();
            ScoreResult result = customFusion.score(input);

            assertTrue(result.getContinuousWeightApplied() > result.getSamplingWeightApplied());
        }

        @Test
        @DisplayName("Continuous-only input should apply 100% continuous weight")
        void testContinuousOnlyInput() {
            ScoreInput input = new ScoreInput("msg-1", System.currentTimeMillis());
            input.addContinuousFeature(new ContinuousFeature("temp", 35.0, 25.0, 2.0));

            ScoreResult result = fusion.score(input);

            assertEquals(1.0, result.getContinuousWeightApplied(), 0.001);
            assertEquals(0.0, result.getSamplingWeightApplied(), 0.001);
            assertNotNull(result.getTotalRiskScore());
        }

        @Test
        @DisplayName("Sampling-only input should apply 100% sampling weight")
        void testSamplingOnlyInput() {
            ScoreInput input = new ScoreInput("msg-1", System.currentTimeMillis());
            List<Double> samples = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                samples.add(25.0 + i * 0.5);
            }
            input.addSamplingFeature(new SamplingFeature("vib", samples, 25.0, 2.0));

            ScoreResult result = fusion.score(input);

            assertEquals(0.0, result.getContinuousWeightApplied(), 0.001);
            assertEquals(1.0, result.getSamplingWeightApplied(), 0.001);
        }
    }

    @Nested
    @DisplayName("Confidence Interval Tests")
    class ConfidenceIntervalTests {

        @Test
        @DisplayName("Confidence interval should be within [0, 1]")
        void testConfidenceIntervalBounds() {
            ScoreInput input = createNormalInput();
            ScoreResult result = fusion.score(input);

            assertNotNull(result.getConfidenceLowerBound());
            assertNotNull(result.getConfidenceUpperBound());
            assertTrue(result.getConfidenceLowerBound() >= 0.0);
            assertTrue(result.getConfidenceUpperBound() <= 1.0);
            assertTrue(result.getConfidenceLowerBound() <= result.getConfidenceUpperBound());
        }

        @Test
        @DisplayName("Total risk score should be within confidence interval")
        void testScoreWithinConfidenceInterval() {
            for (int i = 0; i < 10; i++) {
                ScoreInput input = createRandomInput(i);
                ScoreResult result = fusion.score(input);

                double score = result.getTotalRiskScore();
                assertTrue(score >= result.getConfidenceLowerBound() - 0.001,
                        "Score " + score + " below lower bound " + result.getConfidenceLowerBound());
                assertTrue(score <= result.getConfidenceUpperBound() + 0.001,
                        "Score " + score + " above upper bound " + result.getConfidenceUpperBound());
            }
        }

        @Test
        @DisplayName("Confidence level should match config")
        void testConfidenceLevelMatchesConfig() {
            ScoringConfig config = new ScoringConfig();
            config.setConfidenceLevel(0.90);
            MultiStageScoringFusion customFusion = new MultiStageScoringFusion(config);

            ScoreInput input = createNormalInput();
            ScoreResult result = customFusion.score(input);

            assertEquals(0.90, result.getConfidenceLevel(), 0.001);
        }
    }

    @Nested
    @DisplayName("Interpretability Tests")
    class InterpretabilityTests {

        @Test
        @DisplayName("Interpretability map should contain required fields")
        void testRequiredInterpretabilityFields() {
            ScoreInput input = createNormalInput();
            ScoreResult result = fusion.score(input);

            Map<String, String> interp = result.getInterpretability();
            assertNotNull(interp);
            assertTrue(interp.containsKey("risk_level"));
            assertTrue(interp.containsKey("total_risk_score"));
            assertTrue(interp.containsKey("confidence_interval"));
            assertTrue(interp.containsKey("scoring_summary"));
            assertTrue(interp.containsKey("feature_coverage"));
            assertTrue(interp.containsKey("top_anomaly_contributors"));
        }

        @Test
        @DisplayName("Risk level should match score")
        void testRiskLevelMatchesScore() {
            ScoreResult normal = new ScoreResult();
            normal.setTotalRiskScore(0.1);
            assertEquals("NORMAL", normal.getRiskLevel());

            ScoreResult low = new ScoreResult();
            low.setTotalRiskScore(0.25);
            assertEquals("LOW", low.getRiskLevel());

            ScoreResult medium = new ScoreResult();
            medium.setTotalRiskScore(0.5);
            assertEquals("MEDIUM", medium.getRiskLevel());

            ScoreResult high = new ScoreResult();
            high.setTotalRiskScore(0.7);
            assertEquals("HIGH", high.getRiskLevel());

            ScoreResult critical = new ScoreResult();
            critical.setTotalRiskScore(0.9);
            assertEquals("CRITICAL", critical.getRiskLevel());
        }

        @Test
        @DisplayName("Missing features should be listed in interpretability")
        void testMissingFeaturesListed() {
            ScoreInput input = createInputWithMissingFeatures();
            ScoreResult result = fusion.score(input);

            Map<String, String> interp = result.getInterpretability();
            String missing = interp.get("missing_features");
            assertNotNull(missing);
            assertNotEquals("none", missing);
            assertTrue(interp.containsKey("degradation_reason_summary"));
        }
    }

    @Nested
    @DisplayName("Score Range Tests")
    class ScoreRangeTests {

        @Test
        @DisplayName("All scores should be within [0, 1]")
        void testAllScoresInRange() {
            for (int i = 0; i < 20; i++) {
                ScoreInput input = createRandomInput(i);
                ScoreResult result = fusion.score(input);

                assertTrue(result.getTotalRiskScore() >= 0.0 && result.getTotalRiskScore() <= 1.0,
                        "Total risk score out of range: " + result.getTotalRiskScore());
                assertTrue(result.getContinuousSubScore() >= 0.0 && result.getContinuousSubScore() <= 1.0,
                        "Continuous sub-score out of range: " + result.getContinuousSubScore());
                assertTrue(result.getSamplingSubScore() >= 0.0 && result.getSamplingSubScore() <= 1.0,
                        "Sampling sub-score out of range: " + result.getSamplingSubScore());
                assertTrue(result.getMissingDegradationFactor() >= 0.0 && result.getMissingDegradationFactor() <= 1.0,
                        "Degradation factor out of range: " + result.getMissingDegradationFactor());
            }
        }

        @Test
        @DisplayName("Normal input should produce low risk score")
        void testNormalInputLowScore() {
            ScoreInput input = createNormalInput();
            ScoreResult result = fusion.score(input);

            assertTrue(result.getTotalRiskScore() < 0.5,
                    "Expected low risk for normal input, got: " + result.getTotalRiskScore());
        }

        @Test
        @DisplayName("Highly anomalous input should produce high risk score")
        void testAnomalousInputHighScore() {
            ScoreInput input = createHighlyAnomalousInput();
            ScoreResult result = fusion.score(input);

            assertTrue(result.getTotalRiskScore() > 0.5,
                    "Expected high risk for anomalous input, got: " + result.getTotalRiskScore());
        }
    }

    @Nested
    @DisplayName("Configurable Weights Tests")
    class ConfigurableWeightsTests {

        @Test
        @DisplayName("Custom feature weights should affect scoring")
        void testCustomFeatureWeights() {
            ScoringConfig config = new ScoringConfig();
            Map<String, Double> cWeights = new java.util.HashMap<>();
            cWeights.put("important_feature", 10.0);
            cWeights.put("unimportant_feature", 0.1);
            config.setContinuousFeatureWeights(cWeights);

            MultiStageScoringFusion weightedFusion = new MultiStageScoringFusion(config);

            ScoreInput input = new ScoreInput("msg-1", System.currentTimeMillis());
            ContinuousFeature important = new ContinuousFeature("important_feature", 35.0, 25.0, 2.0);
            ContinuousFeature unimportant = new ContinuousFeature("unimportant_feature", 35.0, 25.0, 2.0);
            input.addContinuousFeature(important);
            input.addContinuousFeature(unimportant);

            ScoreResult result = weightedFusion.score(input);

            assertTrue(result.getTotalRiskScore() > 0.0);
            assertNotNull(result.getInterpretability().get("scoring_summary"));
        }

        @Test
        @DisplayName("Custom missing penalty should affect degradation")
        void testCustomMissingPenalty() {
            ScoringConfig config1 = new ScoringConfig();
            config1.setMissingPenaltyPerFeature(0.01);
            ScoringConfig config2 = new ScoringConfig();
            config2.setMissingPenaltyPerFeature(0.2);

            MultiStageScoringFusion f1 = new MultiStageScoringFusion(config1);
            MultiStageScoringFusion f2 = new MultiStageScoringFusion(config2);

            ScoreInput input = createInputWithMissingFeatures();

            ScoreResult r1 = f1.score(input);
            ScoreResult r2 = f2.score(input);

            assertTrue(r1.getMissingDegradationFactor() > r2.getMissingDegradationFactor(),
                    "Lower penalty should result in higher degradation factor");
        }
    }

    private ScoreInput createNormalInput() {
        ScoreInput input = new ScoreInput("msg-normal", 1718976000000L);

        input.addContinuousFeature(new ContinuousFeature("temperature", 25.0, 25.0, 2.0, 10.0, 40.0, 1.0));
        input.addContinuousFeature(new ContinuousFeature("pressure", 101.3, 101.3, 1.0, 95.0, 110.0, 1.5));
        input.addContinuousFeature(new ContinuousFeature("humidity", 50.0, 50.0, 5.0, 0.0, 100.0, 0.8));

        List<Double> vibSamples = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            vibSamples.add(2.5 + (i % 5 - 2) * 0.1);
        }
        input.addSamplingFeature(new SamplingFeature("vibration_x", vibSamples, 2.5, 0.5));

        List<Double> soundSamples = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            soundSamples.add(60.0 + (i % 3 - 1) * 0.3);
        }
        input.addSamplingFeature(new SamplingFeature("sound_level", soundSamples, 60.0, 3.0));

        return input;
    }

    private ScoreInput createHighlyAnomalousInput() {
        ScoreInput input = new ScoreInput("msg-anomaly", 1718976000000L);

        input.addContinuousFeature(new ContinuousFeature("temperature", 50.0, 25.0, 2.0, 10.0, 40.0, 1.0));
        input.addContinuousFeature(new ContinuousFeature("pressure", 120.0, 101.3, 1.0, 95.0, 110.0, 1.5));
        input.addContinuousFeature(new ContinuousFeature("humidity", 10.0, 50.0, 5.0, 0.0, 100.0, 0.8));

        List<Double> vibSamples = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            vibSamples.add(2.5);
        }
        for (int i = 0; i < 15; i++) {
            vibSamples.add(25.0);
        }
        input.addSamplingFeature(new SamplingFeature("vibration_x", vibSamples, 2.5, 0.5));

        List<Double> soundSamples = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            soundSamples.add(120.0);
        }
        input.addSamplingFeature(new SamplingFeature("sound_level", soundSamples, 60.0, 3.0));

        return input;
    }

    private ScoreInput createInputWithMissingFeatures() {
        ScoreInput input = new ScoreInput("msg-missing", 1718976000000L);

        input.addContinuousFeature(new ContinuousFeature("temperature", 25.0, 25.0, 2.0));
        input.addContinuousFeature(new ContinuousFeature("pressure", null, 101.3, 1.0));
        input.addContinuousFeature(new ContinuousFeature("humidity", null, 50.0, 5.0));

        List<Double> samples = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            samples.add(2.5);
        }
        input.addSamplingFeature(new SamplingFeature("vibration_x", samples, 2.5, 0.5));
        input.addSamplingFeature(new SamplingFeature("sound_level", null, 60.0, 3.0));

        return input;
    }

    private ScoreInput createRandomInput(int seed) {
        ScoreInput input = new ScoreInput("msg-" + seed, 1718976000000L + seed * 1000);

        double temp = 25.0 + (seed % 10 - 5) * 2.0;
        double pressure = 101.3 + (seed % 7 - 3) * 3.0;
        input.addContinuousFeature(new ContinuousFeature("temperature", temp, 25.0, 2.0));
        input.addContinuousFeature(new ContinuousFeature("pressure", pressure, 101.3, 1.0));

        List<Double> samples = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            samples.add(2.5 + (i % (seed + 1) - seed / 2.0) * 0.5);
        }
        input.addSamplingFeature(new SamplingFeature("vibration", samples, 2.5, 0.5));

        return input;
    }
}
