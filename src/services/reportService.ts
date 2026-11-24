import type {ReportMode, ReportScope, ReportType} from '../core/types';

export const REPORT_API_ENDPOINT = 'https://lnk-studio.com/api/cantiques-reports';
export const TURNSTILE_SITE_KEY = '0x4AAAAAAEQr5WmuslOhzvrn';
export const APP_VERSION = '2.0.0';

export interface ReportPayload {
  scope: ReportScope;
  mode: ReportMode;
  type: ReportType;
  cantiqueId?: string;
  cantiqueTitle?: string;
  cantiqueNumber?: string;
  categoryId?: string;
  categoryLabel?: string;
  domainId?: string;
  scopeContext?: string;
  languageCode?: string;
  versionId?: string;
  targetIndex?: number;
  blockId?: string;
  blockType?: string;
  currentText?: string;
  proposedText?: string;
  proposedTitle?: string;
  proposedNumber?: string;
  expectedLanguage?: string;
  expectedBlockType?: string;
  insertPosition?: string;
  splitConfig?: {
    firstType: string;
    secondType: string;
  };
  targetCategory?: string;
  targetDomain?: string;
  targetHymnId?: string;
  targetHymnTitle?: string;
  duplicateReason?: string;
  newOrder?: string;
  message?: string;
  reporterName?: string;
  reporterContact?: string;
  appVersion: string;
  platform: 'pwa';
  'cf-turnstile-response': string | null;
}

export async function submitReport(payload: ReportPayload): Promise<{ok: boolean; error?: string}> {
  const res = await fetch(REPORT_API_ENDPOINT, {
    method: 'POST',
    headers: {'Content-Type': 'application/json'},
    body: JSON.stringify(payload),
  });

  if (!res.ok) {
    let errorMsg = `Erreur serveur (${res.status})`;
    try {
      const data = (await res.json()) as {error?: string; message?: string};
      errorMsg = data.error || data.message || errorMsg;
    } catch {
      // Ignore parse failure
    }
    return {ok: false, error: errorMsg};
  }

  return {ok: true};
}
