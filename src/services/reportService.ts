import type {ReportMode, ReportScope, ReportType} from '../core/types';

export const APP_VERSION = '2.0.0';

export function resolveReportApiEndpoint(): string {
  const configured = (import.meta.env.VITE_REPORT_API_ENDPOINT as string | undefined)?.trim();
  if (configured) {
    return configured;
  }

  if (typeof window !== 'undefined') {
    const host = window.location.hostname.toLowerCase();
    const isDevHost =
      host === 'dev-cantiques-eujc.lnk-studio.com' ||
      host === 'cantiques-eujc-refonte.pages.dev' ||
      host.endsWith('.cantiques-eujc-refonte.pages.dev') ||
      host.startsWith('cantiques-eujc-dev.') ||
      host === 'localhost' ||
      host.startsWith('127.') ||
      host.endsWith('.run.app');
    if (isDevHost) {
      return 'https://dev.lnk-studio.com/api/cantiques-reports';
    }
  }

  return 'https://lnk-studio.com/api/cantiques-reports';
}

export const REPORT_API_ENDPOINT = resolveReportApiEndpoint();
export const TURNSTILE_SITE_KEY =
  (import.meta.env.VITE_TURNSTILE_SITE_KEY as string | undefined)?.trim() ||
  '';

export interface TargetBlockRef {
  index: number;
  blockId?: string;
  blockType?: string;
  currentText?: string;
}

export interface MissingBlockProposal {
  expectedBlockType: string;
  insertPosition: string;
  proposedText?: string;
}

export interface SplitBlockPart {
  blockType: string;
  text?: string;
}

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
  targetBlocks?: TargetBlockRef[];
  proposedText?: string;
  proposedTitle?: string;
  proposedNumber?: string;
  expectedLanguage?: string;
  expectedBlockType?: string;
  insertPosition?: string;
  missingBlocks?: MissingBlockProposal[];
  splitConfig?: {
    firstType: string;
    secondType: string;
    parts?: SplitBlockPart[];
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

export interface SubmitReportResult {
  ok: boolean;
  reportId?: string;
  status?: string;
  error?: string;
}

export async function submitReport(payload: ReportPayload): Promise<SubmitReportResult> {
  const endpoint = resolveReportApiEndpoint();
  const res = await fetch(endpoint, {
    method: 'POST',
    headers: {'Content-Type': 'application/json'},
    body: JSON.stringify(payload),
  });

  if (!res.ok) {
    let errorMsg = `Erreur serveur (${res.status})`;
    try {
      const data = (await res.json()) as {
        error?: string;
        message?: string;
        validationErrors?: Array<{field: string; message: string}>;
      };
      if (data.validationErrors && data.validationErrors.length > 0) {
        errorMsg = data.validationErrors.map((e) => e.message).join(' · ');
      } else {
        errorMsg = data.error || data.message || errorMsg;
      }
    } catch {
      // Ignore parse failure
    }
    return {ok: false, error: errorMsg};
  }

  try {
    const data = (await res.json()) as {
      ok?: boolean;
      reportId?: string;
      status?: string;
    };
    return {
      ok: data.ok !== false,
      reportId: data.reportId,
      status: data.status,
    };
  } catch {
    return {ok: true};
  }
}
