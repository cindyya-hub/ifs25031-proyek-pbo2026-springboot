package org.delcom.ifs25031springbootkantincheck.domain.repository;

import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisInput;
import org.delcom.ifs25031springbootkantincheck.domain.entity.AIAnalysisResult;

/**
 * Port integrasi AI. Implementasi nyata berada di layer adapter.
 */
public interface AIAnalyzerPort {

    AIAnalysisResult analyzeMenuTrends(AIAnalysisInput input);
}
