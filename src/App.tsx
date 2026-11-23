/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

export default function App() {
  return (
    <main className="min-h-screen bg-stone-50 text-stone-900 flex items-center justify-center p-6">
      <div className="max-w-xl w-full bg-white border border-stone-200 rounded-2xl p-8 shadow-sm space-y-6">
        <div className="space-y-2">
          <p className="text-xs font-semibold uppercase tracking-widest text-amber-700">
            Socle Multiplateforme
          </p>
          <h1 className="text-3xl font-serif font-semibold tracking-tight text-stone-900">
            Cantiques EUJC
          </h1>
          <p className="text-sm leading-relaxed text-stone-600">
            Structure du repository préparée pour accueillir la PWA existante dans{' '}
            <code className="px-1.5 py-0.5 rounded bg-stone-100 text-stone-800 font-mono text-xs">
              legacy-pwa/
            </code>{' '}
            en vue de l&apos;audit, de la refonte et de l&apos;harmonisation multiplateforme.
          </p>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 pt-2 border-t border-stone-100 text-sm">
          <div className="p-3 rounded-xl bg-stone-50 border border-stone-200/70">
            <div className="font-medium text-stone-900">Web / PWA</div>
            <div className="text-xs text-stone-500 mt-0.5">Socle racine (src/)</div>
          </div>
          <div className="p-3 rounded-xl bg-stone-50 border border-stone-200/70">
            <div className="font-medium text-stone-900">Android</div>
            <div className="text-xs text-stone-500 mt-0.5">Kotlin (platforms/android)</div>
          </div>
          <div className="p-3 rounded-xl bg-stone-50 border border-stone-200/70">
            <div className="font-medium text-stone-900">iOS</div>
            <div className="text-xs text-stone-500 mt-0.5">Swift (platforms/ios)</div>
          </div>
        </div>
      </div>
    </main>
  );
}

