import { useState } from 'react';
import { CheckCircle2, X, XCircle } from 'lucide-react';
import { clearClientSession } from './client/api.ts';
import { AdminShell } from './client/components/AdminShell.tsx';
import { LoginView } from './client/components/LoginView.tsx';
import type { AuthSessionUser } from './client/types.ts';

interface ToastState {
  type: 'success' | 'error';
  message: string;
}

export default function App() {
  const [user, setUser] = useState<AuthSessionUser | null>(null);
  const [toast, setToast] = useState<ToastState | null>(null);

  const notify = (type: 'success' | 'error', message: string) => {
    setToast({ type, message });
    window.setTimeout(() => {
      setToast((curr) => (curr?.message === message ? null : curr));
    }, 4500);
  };

  const handleLogout = () => {
    clearClientSession();
    setUser(null);
  };

  return (
    <>
      {!user ? (
        <LoginView onAuthenticated={(authUser) => setUser(authUser)} />
      ) : (
        <AdminShell
          user={user}
          onUserUpdated={setUser}
          onLogout={handleLogout}
          onNotify={notify}
        />
      )}

      {/* Toast Notification */}
      {toast && (
        <div className="fixed bottom-5 right-5 z-[60] max-w-sm">
          <div
            role="status"
            className={`rounded-xl shadow-lg border px-4 py-3 flex items-start gap-3 text-xs sm:text-sm ${
              toast.type === 'success'
                ? 'bg-white border-emerald-200 text-slate-900'
                : 'bg-red-50 border-red-200 text-red-800'
            }`}
          >
            {toast.type === 'success' ? (
              <CheckCircle2 className="w-5 h-5 text-[#10B981] shrink-0 mt-0.5" />
            ) : (
              <XCircle className="w-5 h-5 text-red-600 shrink-0 mt-0.5" />
            )}
            <span className="flex-1 font-medium">{toast.message}</span>
            <button
              type="button"
              onClick={() => setToast(null)}
              aria-label="Tutup notifikasi"
              className="text-slate-400 hover:text-slate-600"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}
    </>
  );
}
