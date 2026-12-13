import React, { useEffect, useState } from 'react';
import {
  CheckCircle2,
  Download,
  Eye,
  Filter,
  Search,
  X,
} from 'lucide-react';
import { api, formatDateIdShort, formatRupiah, formatTimeWib } from '../api.ts';
import type { MenuItem, SelectionRecordDetail } from '../types.ts';
import { FoodImage } from './FoodImage.tsx';

interface RiwayatPageProps {
  onNotify: (type: 'success' | 'error', message: string) => void;
}

export const RiwayatPage: React.FC<RiwayatPageProps> = ({ onNotify }) => {
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [menuId, setMenuId] = useState('');
  const [search, setSearch] = useState('');
  const [menus, setMenus] = useState<MenuItem[]>([]);
  const [records, setRecords] = useState<SelectionRecordDetail[]>([]);
  const [loading, setLoading] = useState(true);
  const [detailRow, setDetailRow] = useState<SelectionRecordDetail | null>(null);

  useEffect(() => {
    api
      .listMenus()
      .then((res) => setMenus(res.menus))
      .catch(() => {});
  }, []);

  const loadHistory = async () => {
    setLoading(true);
    try {
      const res = await api.getHistory({
        startDate: startDate || undefined,
        endDate: endDate || undefined,
        menuId: menuId ? Number(menuId) : undefined,
        search: search || undefined,
      });
      setRecords(res.records);
    } catch (err) {
      onNotify('error', err instanceof Error ? err.message : 'Gagal memuat riwayat.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadHistory();
  }, [startDate, endDate, menuId, search]);

  const handleExportCsv = () => {
    if (records.length === 0) {
      onNotify('error', 'Tidak ada data riwayat untuk diekspor.');
      return;
    }
    const headers = ['Tanggal', 'Nama Mahasiswa', 'NIM', 'Program Studi', 'Menu', 'Harga', 'Waktu WIB', 'Status'];
    const escapeCsv = (val: string | number) => `"${String(val).replace(/"/g, '""')}"`;
    const rows = records.map((r) =>
      [
        r.tanggal,
        r.studentName,
        r.nim,
        r.prodi,
        r.namaMenu,
        r.harga,
        formatTimeWib(r.updatedAt),
        r.status,
      ]
        .map(escapeCsv)
        .join(','),
    );
    const csvContent = `\uFEFF${headers.join(',')}\n${rows.join('\n')}`;
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `kantincheck-riwayat-${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
    onNotify('success', 'Laporan riwayat berhasil diunduh dalam format CSV.');
  };

  return (
    <div className="space-y-5">
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-5 sm:p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold text-slate-900">
            Riwayat Pilihan Menu
          </h1>
          <p className="text-sm text-slate-500 mt-1">
            Telusuri seluruh catatan pilihan menu mahasiswa, filter rentang tanggal, dan ekspor laporan.
          </p>
        </div>

        <button
          type="button"
          onClick={handleExportCsv}
          className="inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-[#064E3B] hover:bg-[#053f30] text-white text-sm font-semibold transition-colors whitespace-nowrap shrink-0"
        >
          <Download className="w-4 h-4" />
          Ekspor CSV
        </button>
      </div>

      {/* Filter Bar */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm p-4 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <div className="relative">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Cari mahasiswa, NIM, menu..."
            className="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-200 text-xs focus:outline-none focus:border-[#10B981]"
          />
        </div>

        <div className="flex items-center gap-2">
          <span className="text-xs text-slate-500 shrink-0">Dari:</span>
          <input
            type="date"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
            className="w-full px-3 py-2 rounded-xl border border-slate-200 text-xs font-mono focus:outline-none focus:border-[#10B981]"
          />
        </div>

        <div className="flex items-center gap-2">
          <span className="text-xs text-slate-500 shrink-0">Sampai:</span>
          <input
            type="date"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
            className="w-full px-3 py-2 rounded-xl border border-slate-200 text-xs font-mono focus:outline-none focus:border-[#10B981]"
          />
        </div>

        <div className="flex items-center gap-2">
          <Filter className="w-4 h-4 text-slate-400 shrink-0" />
          <select
            value={menuId}
            onChange={(e) => setMenuId(e.target.value)}
            className="w-full px-3 py-2 rounded-xl border border-slate-200 text-xs bg-white focus:outline-none focus:border-[#10B981]"
          >
            <option value="">Semua Menu</option>
            {menus.map((m) => (
              <option key={m.id} value={String(m.id)}>
                {m.namaMenu}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Table */}
      <div className="bg-white rounded-2xl border border-slate-200/80 shadow-sm overflow-hidden">
        {loading ? (
          <div className="p-10 text-center text-sm text-slate-500">Memuat riwayat...</div>
        ) : records.length === 0 ? (
          <div className="p-10 text-center text-sm text-slate-500">
            Tidak ada riwayat ditemukan untuk filter yang dipilih.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse">
              <thead>
                <tr className="bg-slate-50/70 border-b border-slate-200/80 text-xs font-semibold text-slate-500">
                  <th className="py-3 px-5">Tanggal</th>
                  <th className="py-3 px-4">Mahasiswa</th>
                  <th className="py-3 px-4">NIM</th>
                  <th className="py-3 px-4">Menu Dipilih</th>
                  <th className="py-3 px-4 text-right">Harga</th>
                  <th className="py-3 px-4 text-right">Waktu</th>
                  <th className="py-3 px-4">Status</th>
                  <th className="py-3 px-5 text-right">Aksi</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 text-sm">
                {records.map((row) => (
                  <tr key={row.id} className="hover:bg-slate-50/70">
                    <td className="py-3 px-5 font-mono text-xs text-slate-600 tabular-nums whitespace-nowrap">
                      {formatDateIdShort(row.tanggal)}
                    </td>
                    <td className="py-3 px-4 font-medium text-slate-900 whitespace-nowrap">
                      {row.studentName}
                    </td>
                    <td className="py-3 px-4 font-mono text-xs text-slate-500 tabular-nums whitespace-nowrap">
                      {row.nim}
                    </td>
                    <td className="py-3 px-4 font-semibold text-[#064E3B] whitespace-nowrap">
                      {row.namaMenu}
                    </td>
                    <td className="py-3 px-4 text-right font-mono text-xs text-slate-700 tabular-nums whitespace-nowrap">
                      {formatRupiah(row.harga)}
                    </td>
                    <td className="py-3 px-4 text-right font-mono text-xs text-slate-500 tabular-nums whitespace-nowrap">
                      {formatTimeWib(row.updatedAt)}
                    </td>
                    <td className="py-3 px-4 whitespace-nowrap">
                      <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-emerald-50 text-emerald-700 text-xs font-semibold">
                        <CheckCircle2 className="w-3 h-3" />
                        {row.status}
                      </span>
                    </td>
                    <td className="py-3 px-5 text-right whitespace-nowrap">
                      <button
                        type="button"
                        onClick={() => setDetailRow(row)}
                        className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg border border-slate-200 text-xs font-semibold text-slate-600 hover:text-[#064E3B] hover:border-emerald-300"
                      >
                        <Eye className="w-3.5 h-3.5" />
                        Detail
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Detail Modal */}
      {detailRow && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/50 backdrop-blur-[2px]"
          role="dialog"
          aria-modal="true"
        >
          <div className="bg-white w-full max-w-md rounded-2xl border border-slate-200 shadow-xl overflow-hidden">
            <div className="flex items-center justify-between px-5 py-4 border-b border-slate-100">
              <h3 className="font-display font-bold text-slate-900">Detail Pilihan Menu</h3>
              <button
                type="button"
                onClick={() => setDetailRow(null)}
                className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <div className="p-5 space-y-4">
              <div className="flex items-center gap-4">
                <FoodImage
                  src={detailRow.foto}
                  alt={detailRow.namaMenu}
                  className="w-20 h-16 rounded-xl border border-slate-200 shrink-0"
                />
                <div>
                  <h4 className="font-display font-bold text-slate-900">
                    {detailRow.namaMenu}
                  </h4>
                  <p className="text-sm font-semibold text-emerald-700 tabular-nums">
                    {formatRupiah(detailRow.harga)}
                  </p>
                </div>
              </div>

              <dl className="grid grid-cols-2 gap-3 text-xs border-t border-slate-100 pt-4">
                <div>
                  <dt className="text-slate-400">Mahasiswa</dt>
                  <dd className="font-semibold text-slate-900 mt-0.5">{detailRow.studentName}</dd>
                </div>
                <div>
                  <dt className="text-slate-400">NIM</dt>
                  <dd className="font-mono font-semibold text-slate-900 mt-0.5 tabular-nums">
                    {detailRow.nim}
                  </dd>
                </div>
                <div>
                  <dt className="text-slate-400">Program Studi</dt>
                  <dd className="font-medium text-slate-700 mt-0.5">{detailRow.prodi}</dd>
                </div>
                <div>
                  <dt className="text-slate-400">Tanggal &amp; Jam</dt>
                  <dd className="font-mono font-medium text-slate-700 mt-0.5 tabular-nums">
                    {detailRow.tanggal} · {formatTimeWib(detailRow.updatedAt)} WIB
                  </dd>
                </div>
              </dl>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
