import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertCircle,
  Calendar,
  CheckCircle2,
  Clock,
  Lock,
  Search,
  Unlock,
  Users,
  Utensils,
} from 'lucide-react';
import { api, formatTimeWib } from '../api.ts';
import type {
  PeriodStatus,
  SelectionPeriod,
  SelectionRecordDetail,
  UnselectedStudent,
} from '../types.ts';

interface PilihanMenuPageProps {
  todayDate: string;
  onNotify: (type: 'success' | 'error', message: string) => void;
  onDataChanged: () => void;
}

export const PilihanMenuPage: React.FC<PilihanMenuPageProps> = ({
  todayDate,
  onNotify,
  onDataChanged,
}) => {
  const [tanggal, setTanggal] = useState(todayDate);
  const [search, setSearch] = useState('');
  const [activeTab, setActiveTab] = useState<'selected' | 'unselected' | 'recap'>('selected');

  const [period, setPeriod] = useState<SelectionPeriod | null>(null);
  const [waktuMulai, setWaktuMulai] = useState('06:00');
  const [waktuSelesai, setWaktuSelesai] = useState('22:00');
  const [periodStatus, setPeriodStatus] = useState<PeriodStatus>('OPEN');

  const [selected, setSelected] = useState<SelectionRecordDetail[]>([]);
  const [unselected, setUnselected] = useState<UnselectedStudent[]>([]);
  const [loading, setLoading] = useState(true);
  const [savingPeriod, setSavingPeriod] = useState(false);

  const loadOverview = async () => {
    setLoading(true);
    try {
      const res = await api.getAdminSelections({ tanggal, search });
      setPeriod(res.period);
      setWaktuMulai(res.period.waktuMulai);
      setWaktuSelesai(res.period.waktuSelesai);
      setPeriodStatus(res.period.status);
      setSelected(res.selected);
      setUnselected(res.unselectedStudents);
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal memuat pilihan mahasiswa.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOverview();
  }, [tanggal, search]);

  const menuRecap = useMemo(() => {
    const map = new Map<number, { menuId: number; namaMenu: string; count: number }>();
    for (const row of selected) {
      const curr = map.get(row.menuId);
      if (curr) curr.count += 1;
      else map.set(row.menuId, { menuId: row.menuId, namaMenu: row.namaMenu, count: 1 });
    }
    return Array.from(map.values()).sort((a, b) => b.count - a.count);
  }, [selected]);

  const handleSavePeriod = async (nextStatus?: PeriodStatus) => {
    const targetStatus = nextStatus ?? periodStatus;
    setSavingPeriod(true);
    try {
      const res = await api.updateSelectionPeriod({
        tanggal,
        waktuMulai,
        waktuSelesai,
        status: targetStatus,
      });
      setPeriod(res.period);
      setPeriodStatus(res.period.status);
      onNotify(
        'success',
        `Periode pemilihan ${tanggal} diperbarui (${res.period.status === 'OPEN' ? 'Dibuka' : 'Ditutup'}).`,
      );
      onDataChanged();
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal menyimpan periode.');
    } finally {
      setSavingPeriod(false);
    }
  };

  return (
    <div className="space-y-5">
      {/* Header + Selection Period Control */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 sm:p-6 space-y-5">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <h1 className="font-display text-2xl font-bold text-slate-900">
              Pilihan Menu Mahasiswa
            </h1>
            <p className="text-sm text-slate-500 mt-1">
              Pantau mahasiswa yang sudah dan belum memilih, serta buka atau tutup periode pemilihan.
            </p>
          </div>

          <div className="flex items-center gap-2.5">
            <Calendar className="w-4 h-4 text-slate-400" />
            <input
              type="date"
              value={tanggal}
              onChange={(e) => setTanggal(e.target.value)}
              aria-label="Filter tanggal pilihan"
              className="px-3.5 py-2 rounded-xl border border-slate-200 text-sm font-mono focus:outline-none focus:border-[#10B981]"
            />
          </div>
        </div>

        {/* Period Control Strip */}
        <div className="rounded-xl bg-slate-50 border border-slate-200/80 p-4 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <div
              className={`w-10 h-10 rounded-xl flex items-center justify-center shrink-0 ${
                period?.status === 'OPEN'
                  ? 'bg-emerald-100 text-[#064E3B]'
                  : 'bg-red-100 text-red-700'
              }`}
            >
              {period?.status === 'OPEN' ? (
                <Unlock className="w-5 h-5" />
              ) : (
                <Lock className="w-5 h-5" />
              )}
            </div>
            <div>
              <p className="text-xs font-semibold text-slate-700">
                Status Periode Pemilihan ({tanggal})
              </p>
              <p className="text-xs text-slate-500 mt-0.5">
                {period?.status === 'OPEN'
                  ? 'Mahasiswa dapat memilih atau mengubah pilihan menu.'
                  : 'Periode ditutup. Mahasiswa tidak dapat menambah atau mengubah pilihan.'}
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <div className="flex items-center gap-2 text-xs">
              <Clock className="w-4 h-4 text-slate-400" />
              <input
                type="time"
                value={waktuMulai}
                onChange={(e) => setWaktuMulai(e.target.value)}
                aria-label="Waktu mulai"
                className="px-2.5 py-1.5 rounded-lg border border-slate-200 bg-white font-mono text-xs"
              />
              <span className="text-slate-400">–</span>
              <input
                type="time"
                value={waktuSelesai}
                onChange={(e) => setWaktuSelesai(e.target.value)}
                aria-label="Waktu selesai"
                className="px-2.5 py-1.5 rounded-lg border border-slate-200 bg-white font-mono text-xs"
              />
            </div>

            <button
              type="button"
              disabled={savingPeriod}
              onClick={() => handleSavePeriod(periodStatus)}
              className="px-3.5 py-2 rounded-xl border border-slate-200 bg-white hover:bg-slate-100 text-xs font-semibold text-slate-700 transition-colors"
            >
              Simpan Jam
            </button>

            <button
              type="button"
              disabled={savingPeriod}
              onClick={() =>
                handleSavePeriod(periodStatus === 'OPEN' ? 'CLOSED' : 'OPEN')
              }
              className={`px-4 py-2 rounded-xl text-xs font-semibold text-white transition-colors whitespace-nowrap shrink-0 ${
                periodStatus === 'OPEN'
                  ? 'bg-red-600 hover:bg-red-700'
                  : 'bg-[#064E3B] hover:bg-[#053f30]'
              }`}
            >
              {periodStatus === 'OPEN' ? 'Tutup Periode' : 'Buka Periode'}
            </button>
          </div>
        </div>
      </div>

      {/* Tabs + Search */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-4 flex flex-col md:flex-row md:items-center justify-between gap-3">
        <div className="flex items-center gap-1 p-1 bg-slate-100 rounded-xl overflow-x-auto">
          <button
            type="button"
            onClick={() => setActiveTab('selected')}
            className={`inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
              activeTab === 'selected'
                ? 'bg-white text-[#064E3B] shadow-sm'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            <CheckCircle2 className="w-3.5 h-3.5" />
            Sudah Memilih ({selected.length})
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('unselected')}
            className={`inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
              activeTab === 'unselected'
                ? 'bg-white text-[#064E3B] shadow-sm'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            <AlertCircle className="w-3.5 h-3.5" />
            Belum Memilih ({unselected.length})
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('recap')}
            className={`inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
              activeTab === 'recap'
                ? 'bg-white text-[#064E3B] shadow-sm'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            <Utensils className="w-3.5 h-3.5" />
            Rekap Per Menu ({menuRecap.length})
          </button>
        </div>

        <div className="relative w-full md:w-72">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Cari nama atau NIM..."
            className="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-200 text-xs focus:outline-none focus:border-[#10B981]"
          />
        </div>
      </div>

      {/* Content */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm overflow-hidden">
        {loading ? (
          <div className="p-8 text-center text-sm text-slate-500">Memuat data...</div>
        ) : activeTab === 'selected' ? (
          selected.length === 0 ? (
            <div className="p-10 text-center text-sm text-slate-500">
              Belum ada mahasiswa yang memilih menu pada tanggal {tanggal}.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="bg-slate-50/70 border-b border-slate-200/80 text-xs font-semibold text-slate-500">
                    <th className="py-3 px-5">Nama Mahasiswa</th>
                    <th className="py-3 px-4">NIM</th>
                    <th className="py-3 px-4">Program Studi</th>
                    <th className="py-3 px-4">Menu Dipilih</th>
                    <th className="py-3 px-4 text-right">Waktu</th>
                    <th className="py-3 px-5 text-right">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 text-sm">
                  {selected.map((row) => (
                    <tr key={row.id} className="hover:bg-slate-50/70">
                      <td className="py-3 px-5 font-medium text-slate-900">{row.studentName}</td>
                      <td className="py-3 px-4 font-mono text-xs text-slate-600 tabular-nums">
                        {row.nim}
                      </td>
                      <td className="py-3 px-4 text-slate-600 text-xs">{row.prodi}</td>
                      <td className="py-3 px-4 font-semibold text-[#064E3B]">{row.namaMenu}</td>
                      <td className="py-3 px-4 text-right font-mono text-xs text-slate-500 tabular-nums">
                        {formatTimeWib(row.updatedAt)} WIB
                      </td>
                      <td className="py-3 px-5 text-right">
                        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-md bg-emerald-50 text-emerald-700 text-xs font-semibold">
                          <CheckCircle2 className="w-3.5 h-3.5" />
                          Terkonfirmasi
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        ) : activeTab === 'unselected' ? (
          unselected.length === 0 ? (
            <div className="p-10 text-center text-sm text-emerald-700 font-medium">
              Seluruh mahasiswa terdaftar sudah memilih menu pada tanggal {tanggal}.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="bg-slate-50/70 border-b border-slate-200/80 text-xs font-semibold text-slate-500">
                    <th className="py-3 px-5">Nama Mahasiswa</th>
                    <th className="py-3 px-4">NIM</th>
                    <th className="py-3 px-4">Program Studi</th>
                    <th className="py-3 px-5 text-right">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 text-sm">
                  {unselected.map((st) => (
                    <tr key={st.id} className="hover:bg-slate-50/70">
                      <td className="py-3 px-5 font-medium text-slate-900">{st.nama}</td>
                      <td className="py-3 px-4 font-mono text-xs text-slate-600 tabular-nums">
                        {st.nim}
                      </td>
                      <td className="py-3 px-4 text-xs text-slate-600">{st.prodi}</td>
                      <td className="py-3 px-5 text-right">
                        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-md bg-amber-50 text-amber-700 text-xs font-semibold">
                          <AlertCircle className="w-3.5 h-3.5" />
                          Belum Memilih
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        ) : menuRecap.length === 0 ? (
          <div className="p-10 text-center text-sm text-slate-500">
            Belum ada rekap pilihan menu untuk tanggal {tanggal}.
          </div>
        ) : (
          <div className="p-5 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {menuRecap.map((item) => (
              <div
                key={item.menuId}
                className="p-4 rounded-xl border border-slate-200/80 bg-slate-50/60 flex items-center justify-between"
              >
                <div>
                  <p className="font-display font-bold text-slate-900">{item.namaMenu}</p>
                  <p className="text-xs text-slate-500 mt-0.5">Total porsi dipesan</p>
                </div>
                <div className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-emerald-100 text-[#064E3B] font-display font-bold text-lg tabular-nums">
                  <Users className="w-4 h-4" />
                  {item.count}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
