import { GoogleGenAI, Type } from '@google/genai';
import type { AIAnalysisInput, AIAnalysisResult } from '../domain/entities.ts';
import type { IAIAnalyzerPort } from '../domain/repositories.ts';

export class GeminiAIAdapter implements IAIAnalyzerPort {
  private readonly modelName = 'gemini-4-hydrogen';

  async analyzeMenuTrends(input: AIAnalysisInput): Promise<AIAnalysisResult> {
    const apiKey = (process.env['GEMINI_API_KEY'] ?? '').trim();
    if (!apiKey || apiKey === 'MY_GEMINI_API_KEY') {
      return this.buildStatisticalFallback(
        input,
        'Kunci API Gemini belum dikonfigurasi pada server; menampilkan ringkasan statistik lokal dari database.',
      );
    }

    try {
      const ai = new GoogleGenAI({
        apiKey,
        httpOptions: {
          headers: {
            'User-Agent': 'aistudio-build',
          },
        },
      });

      const prompt = `Kamu adalah analis operasional kantin kampus Institut Teknologi Del (KantinCheck).
Analisis data pilihan menu mahasiswa berikut (dalam Bahasa Indonesia yang ringkas, akurat, dan operasional):
${JSON.stringify(input, null, 2)}

Berikan:
1. ringkasanEksekutif (2-3 kalimat padat berbasis angka nyata)
2. menuPalingDiminati (1 kalimat menyebut menu terlaris hari ini & 7 hari terakhir)
3. perbandinganPopularitas (3 poin perbandingan konkret antar menu)
4. polaPerubahanMinat (3 poin tren harian selama 7 hari terakhir)
5. rekomendasiMenu (3 rekomendasi operasional kantin dengan judul, alasan, dan prioritas 'Tinggi' atau 'Sedang').`;

      const response = await ai.models.generateContent({
        model: this.modelName,
        contents: prompt,
        config: {
          systemInstruction:
            'Jawab hanya dengan JSON terstruktur berbahasa Indonesia yang sesuai schema. Gunakan angka nyata dari input.',
          responseMimeType: 'application/json',
          responseSchema: {
            type: Type.OBJECT,
            properties: {
              ringkasanEksekutif: { type: Type.STRING },
              menuPalingDiminati: { type: Type.STRING },
              perbandinganPopularitas: {
                type: Type.ARRAY,
                items: { type: Type.STRING },
              },
              polaPerubahanMinat: {
                type: Type.ARRAY,
                items: { type: Type.STRING },
              },
              rekomendasiMenu: {
                type: Type.ARRAY,
                items: {
                  type: Type.OBJECT,
                  properties: {
                    judul: { type: Type.STRING },
                    alasan: { type: Type.STRING },
                    prioritas: { type: Type.STRING },
                  },
                },
              },
            },
          },
        },
      });

      const rawText = (response.text ?? '').trim();
      const parsed = JSON.parse(rawText) as {
        ringkasanEksekutif?: string;
        menuPalingDiminati?: string;
        perbandinganPopularitas?: string[];
        polaPerubahanMinat?: string[];
        rekomendasiMenu?: Array<{ judul?: string; alasan?: string; prioritas?: string }>;
      };

      return {
        source: 'gemini',
        model: this.modelName,
        generatedAt: new Date().toISOString(),
        ringkasanEksekutif:
          parsed.ringkasanEksekutif || 'Analisis menu harian berhasil dibuat oleh Gemini.',
        menuPalingDiminati: parsed.menuPalingDiminati || 'Data menu terpopuler tersedia.',
        perbandinganPopularitas: parsed.perbandinganPopularitas ?? [],
        polaPerubahanMinat: parsed.polaPerubahanMinat ?? [],
        rekomendasiMenu: (parsed.rekomendasiMenu ?? []).map((r) => ({
          judul: r.judul || 'Optimasi Porsi Harian',
          alasan: r.alasan || 'Berdasarkan data pilihan minggu terakhir.',
          prioritas: r.prioritas === 'Tinggi' ? 'Tinggi' : 'Sedang',
        })),
      };
    } catch (error) {
      console.error('Gemini AI analysis failed, using statistical fallback:', error);
      return this.buildStatisticalFallback(
        input,
        'Layanan Gemini AI sedang tidak tersedia; menampilkan ringkasan statistik deterministik dari database.',
      );
    }
  }

  private buildStatisticalFallback(
    input: AIAnalysisInput,
    warning: string,
  ): AIAnalysisResult {
    const sorted7d = input.menus
      .slice()
      .sort((a, b) => b.sevenDayCount - a.sevenDayCount);
    const sortedToday = input.menus
      .slice()
      .sort((a, b) => b.todayCount - a.todayCount);
    const top7d = sorted7d[0];
    const topToday = sortedToday[0];
    const secondToday = sortedToday[1];
    const participationRate =
      input.totalStudents > 0
        ? Math.round((input.todaySelections / input.totalStudents) * 100)
        : 0;

    const peakDay = input.weeklyTrend
      .slice()
      .sort((a, b) => b.count - a.count)[0];
    const lowDay = input.weeklyTrend
      .slice()
      .sort((a, b) => a.count - b.count)[0];

    return {
      source: 'statistical-fallback',
      model: 'local-statistics',
      generatedAt: new Date().toISOString(),
      warning,
      ringkasanEksekutif: `Dari ${input.totalStudents} mahasiswa terdaftar, ${input.todaySelections} mahasiswa (${participationRate}%) telah memilih menu hari ini. Total akumulasi pilihan 7 hari terakhir mencapai ${input.weeklyTrend.reduce((s, d) => s + d.count, 0)} porsi.`,
      menuPalingDiminati: topToday
        ? `${topToday.namaMenu} memimpin hari ini dengan ${topToday.todayCount} pilihan, sementara secara mingguan ${top7d?.namaMenu ?? topToday.namaMenu} mencatat ${top7d?.sevenDayCount ?? topToday.sevenDayCount} pilihan.`
        : 'Belum ada data pilihan menu untuk dianalisis.',
      perbandinganPopularitas: [
        topToday && secondToday
          ? `${topToday.namaMenu} (${topToday.todayCount} porsi) unggul ${topToday.todayCount - secondToday.todayCount} porsi di atas ${secondToday.namaMenu} (${secondToday.todayCount} porsi) hari ini.`
          : 'Data perbandingan menunggu pilihan tambahan.',
        ...sorted7d.slice(0, 2).map(
          (m) =>
            `${m.namaMenu} (Rp${m.harga.toLocaleString('id-ID')}) mencatat ${m.sevenDayCount} porsi dalam 7 hari terakhir.`,
        ),
      ],
      polaPerubahanMinat: [
        peakDay
          ? `Puncak partisipasi minggu ini terjadi pada hari ${peakDay.hari} (${peakDay.tanggal}) sebanyak ${peakDay.count} pilihan.`
          : 'Tren puncak belum tersedia.',
        lowDay
          ? `Volume terendah tercatat pada hari ${lowDay.hari} (${lowDay.tanggal}) sebanyak ${lowDay.count} pilihan.`
          : 'Tren terendah belum tersedia.',
        `Saat ini tersisa ${Math.max(0, input.totalStudents - input.todaySelections)} mahasiswa yang belum menentukan pilihan hari ini.`,
      ],
      rekomendasiMenu: [
        {
          judul: `Prioritaskan Stok ${top7d?.namaMenu ?? 'Menu Utama'}`,
          alasan: `Menjadi menu paling konsisten selama 7 hari dengan total ${top7d?.sevenDayCount ?? 0} pilihan mahasiswa.`,
          prioritas: 'Tinggi',
        },
        {
          judul: 'Pengingat Mahasiswa Sebelum Batas Waktu',
          alasan: `Masih terdapat ${Math.max(0, input.totalStudents - input.todaySelections)} mahasiswa yang belum memilih menu hari ini.`,
          prioritas: 'Tinggi',
        },
        {
          judul: 'Variasi Menu Pendamping untuk Kategori Minat Rendah',
          alasan: `Menu peringkat bawah (${sorted7d[sorted7d.length - 1]?.namaMenu ?? '-'}) dapat dirotasi atau dipasangkan dengan promo paket.`,
          prioritas: 'Sedang',
        },
      ],
    };
  }
}
