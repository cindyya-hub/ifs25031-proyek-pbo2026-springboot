import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  Award,
  BarChart2,
  Lightbulb,
  RefreshCw,
  TrendingUp,
} from 'lucide-react';
import { api } from '../api.ts';
import type { AIAnalysisResult } from '../types.ts';

interface AIInsightsPageProps {
  onNotify: (type: 'success' | 'error', message: string) => void;
}

export const AIInsightsPage: React.FC<AIInsightsPageProps> = ({ onNotify }) => {
  const [insights, setInsights] = useState<AIAnalysisResult | null>(null);
  const [loading, setLoading] = useState(false);

  const runAnalysis = async () => {
    setLoading(true);
    try {
      const res = await api.generateAIInsights();
      setInsights(res.insights);
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal menjalankan analisis.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    runAnalysis();
  }, []);

  return (
    <div className="space-y-5">
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 sm:p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">
            Analisis Cerdas Menu Kantin
          </h1>
          <p className="text-sm text-slate-500 mt-1">
            Ringkasan tren popularitas, pola minat 7 hari, dan rekomendasi menu berbasis data PostgreSQL.
          </p>
        </div>

        <button
          type="button"
          disabled={loading}
          onClick={runAnalysis}
          className="inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-[#064E3B] hover:bg-[#053f30] disabled:opacity-60 text-white text-sm font-semibold transition-colors whitespace-nowrap shrink-0"
        >
          <RefreshCw className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
          {loading ? 'Menganalisis...' : 'Perbarui Analisis'}
        </button>
      </div>

      {insights?.warning && (
        <div className="p-4 rounded-2xl bg-amber-50 border border-amber-200 text-amber-800 text-xs sm:text-sm flex items-start gap-3">
          <AlertTriangle className="w-5 h-5 shrink-0 mt-0.5 text-amber-600" />
          <div>
            <p className="font-semibold">Mode Ringkasan Statistik Lokal</p>
            <p className="mt-0.5">{insights.warning}</p>
          </div>
        </div>
      )}

      {loading && !insights ? (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-5 animate-pulse">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-48 rounded-2xl bg-white border border-slate-200/70" />
          ))}
        </div>
      ) : insights ? (
        <div className="space-y-5">
          {/* Executive Summary + Most Popular */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            <div className="lg:col-span-7 bg-white rounded-2xl border border-slate-200/80 shadow-sm p-6">
              <div className="flex items-center justify-between gap-2 mb-3">
                <h2 className="font-display text-lg font-bold text-slate-900">
                  Ringkasan Statistik Mahasiswa
                </h2>
                <span className="text-[11px] font-medium text-slate-500">
                  Sumber: {insights.source === 'gemini' ? 'Gemini AI' : 'Statistik Lokal'}
                </span>
              </div>
              <p className="text-sm text-slate-700 leading-relaxed">
                {insights.ringkasanEksekutif}
              </p>
            </div>

            <div className="lg:col-span-5 rounded-2xl bg-gradient-to-br from-[#064E3B] to-[#043D2E] text-white p-6 flex flex-col justify-between">
              <div className="flex items-center gap-2.5 text-emerald-300 text-xs font-semibold">
                <Award className="w-4 h-4" />
                Menu Paling Diminati
              </div>
              <p className="text-sm sm:text-base font-medium leading-relaxed mt-3 text-white">
                {insights.menuPalingDiminati}
              </p>
            </div>
          </div>

          {/* Popularity Comparison + Weekly Trend Patterns */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
            <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-6">
              <div className="flex items-center gap-2 mb-4">
                <BarChart2 className="w-5 h-5 text-[#064E3B]" />
                <h2 className="font-display text-lg font-bold text-slate-900">
                  Perbandingan Popularitas Menu
                </h2>
              </div>
              <ul className="space-y-3">
                {insights.perbandinganPopularitas.map((point, idx) => (
                  <li
                    key={idx}
                    className="flex items-start gap-3 text-sm text-slate-700 leading-relaxed"
                  >
                    <span className="w-6 h-6 rounded-lg bg-emerald-50 text-[#064E3B] font-mono text-xs font-bold flex items-center justify-center shrink-0 mt-0.5">
                      {idx + 1}
                    </span>
                    <span>{point}</span>
                  </li>
                ))}
              </ul>
            </div>

            <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-6">
              <div className="flex items-center gap-2 mb-4">
                <TrendingUp className="w-5 h-5 text-blue-600" />
                <h2 className="font-display text-lg font-bold text-slate-900">
                  Pola Perubahan Minat (7 Hari)
                </h2>
              </div>
              <ul className="space-y-3">
                {insights.polaPerubahanMinat.map((point, idx) => (
                  <li
                    key={idx}
                    className="flex items-start gap-3 text-sm text-slate-700 leading-relaxed"
                  >
                    <span className="w-6 h-6 rounded-lg bg-blue-50 text-blue-700 font-mono text-xs font-bold flex items-center justify-center shrink-0 mt-0.5">
                      {idx + 1}
                    </span>
                    <span>{point}</span>
                  </li>
                ))}
              </ul>
            </div>
          </div>

          {/* Recommendations */}
          <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-6">
            <div className="flex items-center gap-2 mb-4">
              <Lightbulb className="w-5 h-5 text-amber-500" />
              <h2 className="font-display text-lg font-bold text-slate-900">
                Rekomendasi Operasional &amp; Menu
              </h2>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {insights.rekomendasiMenu.map((rec, idx) => (
                <div
                  key={idx}
                  className="p-4 rounded-xl border border-slate-200/80 bg-slate-50/70 flex flex-col justify-between gap-3"
                >
                  <div>
                    <span
                      className={`inline-block px-2 py-0.5 rounded-md text-[11px] font-semibold mb-2 ${
                        rec.prioritas === 'Tinggi'
                          ? 'bg-emerald-100 text-[#064E3B]'
                          : 'bg-blue-100 text-blue-700'
                      }`}
                    >
                      Prioritas {rec.prioritas}
                    </span>
                    <h3 className="font-display font-bold text-sm text-slate-900">
                      {rec.judul}
                    </h3>
                    <p className="text-xs text-slate-600 mt-1.5 leading-relaxed">
                      {rec.alasan}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
};
