import React, { useEffect, useState } from 'react';
import { ImagePlus, X } from 'lucide-react';
import type { AvailabilityStatus, MenuItem } from '../types.ts';
import { FoodImage } from './FoodImage.tsx';

export const PRESET_MENU_IMAGES = [
  {
    label: 'Nasi Ayam Bakar',
    url: '/src/assets/images/menu_ayam_bakar_1797083555054.jpg',
  },
  {
    label: 'Nasi Goreng Spesial',
    url: '/src/assets/images/menu_nasi_goreng_1797083555929.jpg',
  },
  {
    label: 'Soto Ayam',
    url: '/src/assets/images/menu_soto_ayam_1797083556153.jpg',
  },
  {
    label: 'Mie Ayam',
    url: '/src/assets/images/menu_mie_ayam_1797083555092.jpg',
  },
  {
    label: 'Nasi Rendang Sapi',
    url: '/src/assets/images/menu_rendang_sapi_1797083556587.jpg',
  },
];

interface MenuFormModalProps {
  open: boolean;
  initialMenu?: Partial<MenuItem> | null;
  onClose: () => void;
  onSave: (payload: {
    id?: number;
    namaMenu: string;
    deskripsi: string;
    kategori: string;
    harga: number;
    foto: string;
    statusKetersediaan: AvailabilityStatus;
  }) => Promise<void>;
}

export const MenuFormModal: React.FC<MenuFormModalProps> = ({
  open,
  initialMenu,
  onClose,
  onSave,
}) => {
  const [namaMenu, setNamaMenu] = useState('');
  const [deskripsi, setDeskripsi] = useState('');
  const [kategori, setKategori] = useState('Makanan Utama');
  const [harga, setHarga] = useState('15000');
  const [foto, setFoto] = useState(PRESET_MENU_IMAGES[0].url);
  const [statusKetersediaan, setStatusKetersediaan] = useState<AvailabilityStatus>('TERSEDIA');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!open) return;
    setError(null);
    if (initialMenu && initialMenu.id) {
      setNamaMenu(initialMenu.namaMenu ?? '');
      setDeskripsi(initialMenu.deskripsi ?? '');
      setKategori(initialMenu.kategori ?? 'Makanan Utama');
      setHarga(String(initialMenu.harga ?? 15000));
      setFoto(initialMenu.foto ?? PRESET_MENU_IMAGES[0].url);
      setStatusKetersediaan(initialMenu.statusKetersediaan ?? 'TERSEDIA');
    } else {
      setNamaMenu('');
      setDeskripsi('');
      setKategori('Makanan Utama');
      setHarga('15000');
      setFoto(PRESET_MENU_IMAGES[0].url);
      setStatusKetersediaan('TERSEDIA');
    }
  }, [open, initialMenu]);

  if (!open) return null;

  const handleFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type)) {
      setError('Hanya mendukung format gambar PNG, JPG, atau WEBP.');
      return;
    }
    if (file.size > 2.5 * 1024 * 1024) {
      setError('Ukuran gambar maksimal 2.5 MB.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setFoto(reader.result);
        setError(null);
      }
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSaving(true);
    try {
      await onSave({
        id: initialMenu?.id,
        namaMenu,
        deskripsi,
        kategori,
        harga: Number(harga),
        foto,
        statusKetersediaan,
      });
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Gagal menyimpan menu.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/50 backdrop-blur-[2px]"
      role="dialog"
      aria-modal="true"
      aria-labelledby="menu-modal-title"
    >
      <div className="bg-white w-full max-w-lg rounded-2xl border border-slate-200 shadow-xl overflow-hidden max-h-[90vh] flex flex-col">
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-100">
          <h3 id="menu-modal-title" className="font-display text-lg font-bold text-slate-900">
            {initialMenu?.id ? 'Edit Menu Kantin' : 'Tambah Menu Baru'}
          </h3>
          <button
            type="button"
            onClick={onClose}
            aria-label="Tutup modal"
            className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4 overflow-y-auto">
          {error && (
            <div className="p-3 rounded-xl bg-red-50 border border-red-200 text-xs text-red-700">
              {error}
            </div>
          )}

          <div className="flex items-center gap-4">
            <FoodImage
              src={foto}
              alt={namaMenu || 'Pratinjau Menu'}
              className="w-24 h-20 rounded-xl border border-slate-200 shrink-0"
            />
            <div className="flex-1 space-y-2">
              <label className="inline-flex items-center gap-2 px-3 py-2 rounded-xl border border-slate-200 bg-slate-50 hover:bg-slate-100 text-xs font-semibold text-slate-700 cursor-pointer transition-colors">
                <ImagePlus className="w-4 h-4 text-[#064E3B]" />
                Unggah Foto Makanan
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/webp"
                  onChange={handleFileUpload}
                  className="hidden"
                />
              </label>
              <div className="flex flex-wrap gap-1.5">
                {PRESET_MENU_IMAGES.map((preset) => (
                  <button
                    key={preset.url}
                    type="button"
                    onClick={() => setFoto(preset.url)}
                    className={`px-2 py-1 rounded-lg text-[11px] font-medium border transition-colors ${
                      foto === preset.url
                        ? 'bg-emerald-50 border-emerald-500 text-[#064E3B]'
                        : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    {preset.label.split(' ').slice(0, 2).join(' ')}
                  </button>
                ))}
              </div>
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Nama Makanan
            </label>
            <input
              type="text"
              required
              value={namaMenu}
              onChange={(e) => setNamaMenu(e.target.value)}
              placeholder="Contoh: Nasi Ayam Bakar"
              className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Harga (Rp)
              </label>
              <input
                type="number"
                required
                min={1000}
                step={500}
                value={harga}
                onChange={(e) => setHarga(e.target.value)}
                className="w-full px-3 py-2.5 rounded-xl border border-slate-200 text-sm font-mono tabular-nums focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Kategori
              </label>
              <select
                value={kategori}
                onChange={(e) => setKategori(e.target.value)}
                className="w-full px-3 py-2.5 rounded-xl border border-slate-200 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
              >
                <option value="Makanan Utama">Makanan Utama</option>
                <option value="Kuah & Hangat">Kuah &amp; Hangat</option>
                <option value="Mie & Bakmi">Mie &amp; Bakmi</option>
                <option value="Menu Spesial">Menu Spesial</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">
                Ketersediaan
              </label>
              <select
                value={statusKetersediaan}
                onChange={(e) =>
                  setStatusKetersediaan(e.target.value === 'HABIS' ? 'HABIS' : 'TERSEDIA')
                }
                className="w-full px-3 py-2.5 rounded-xl border border-slate-200 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
              >
                <option value="TERSEDIA">Tersedia</option>
                <option value="HABIS">Habis</option>
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">
              Deskripsi Singkat
            </label>
            <textarea
              rows={2}
              value={deskripsi}
              onChange={(e) => setDeskripsi(e.target.value)}
              placeholder="Deskripsi bahan atau pelengkap hidangan..."
              className="w-full px-3.5 py-2 rounded-xl border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500/30 focus:border-[#10B981]"
            />
          </div>

          <div className="flex items-center justify-end gap-3 pt-2 border-t border-slate-100">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 rounded-xl border border-slate-200 text-sm font-semibold text-slate-600 hover:bg-slate-50 transition-colors"
            >
              Batal
            </button>
            <button
              type="submit"
              disabled={saving}
              className="px-5 py-2 rounded-xl bg-[#064E3B] hover:bg-[#053f30] disabled:opacity-60 text-white text-sm font-semibold transition-colors"
            >
              {saving ? 'Menyimpan...' : initialMenu?.id ? 'Simpan Perubahan' : 'Tambah Menu'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
