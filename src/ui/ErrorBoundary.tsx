import {AlertTriangle, RotateCcw} from 'lucide-react';
import React from 'react';

interface ErrorBoundaryProps {
  children: React.ReactNode;
  scope?: 'app' | 'admin';
}

interface ErrorBoundaryState {
  hasError: boolean;
  errorMessage: string | null;
}

export class ErrorBoundary extends React.Component<ErrorBoundaryProps, ErrorBoundaryState> {
  constructor(props: ErrorBoundaryProps) {
    super(props);
    this.state = {hasError: false, errorMessage: null};
  }

  static getDerivedStateFromError(error: unknown): ErrorBoundaryState {
    const msg =
      error instanceof Error && error.message
        ? error.message.slice(0, 180)
        : 'Une erreur inattendue est survenue.';
    return {hasError: true, errorMessage: msg};
  }

  override componentDidCatch(error: unknown, info: React.ErrorInfo): void {
    console.error('[ErrorBoundary]', error, info.componentStack);
  }

  private handleReset = () => {
    this.setState({hasError: false, errorMessage: null});
  };

  private handleReload = () => {
    window.location.reload();
  };

  override render() {
    if (!this.state.hasError) {
      return this.props.children;
    }

    const isAdmin = this.props.scope === 'admin';

    return (
      <div
        role="alert"
        className="flex min-h-[60dvh] items-center justify-center bg-[var(--bg-page)] px-4 py-12 text-[var(--text-primary)]"
      >
        <div className="w-full max-w-md space-y-5 rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-6 text-center shadow-[var(--shadow-card)] sm:p-8">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-[var(--accent-brass-soft)] text-[var(--accent-brass)]">
            <AlertTriangle className="h-6 w-6" />
          </div>
          <div className="space-y-2">
            <h1 className="font-display text-xl font-bold text-[var(--text-primary)]">
              {isAdmin ? 'Erreur dans l’espace Admin' : 'Un affichage a rencontré une erreur'}
            </h1>
            <p className="text-sm leading-relaxed text-[var(--text-secondary)]">
              Vos données locales et favoris restent intacts. Vous pouvez réessayer ou recharger la
              page.
            </p>
            {this.state.errorMessage && (
              <p className="rounded-xl border border-[var(--border-soft)] bg-[var(--bg-page)] px-3 py-2 text-xs text-[var(--text-tertiary)]">
                {this.state.errorMessage}
              </p>
            )}
          </div>
          <div className="flex flex-col gap-2.5 sm:flex-row sm:justify-center">
            <button
              type="button"
              onClick={this.handleReset}
              className="inline-flex min-h-[44px] items-center justify-center rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 text-sm font-semibold text-[var(--text-primary)] transition hover:border-[var(--accent-primary)]"
            >
              Réessayer
            </button>
            <button
              type="button"
              onClick={this.handleReload}
              className="inline-flex min-h-[44px] items-center justify-center gap-2 rounded-xl bg-[var(--accent-primary)] px-4 text-sm font-semibold text-[var(--text-inverse)] transition hover:bg-[var(--accent-primary-hover)]"
            >
              <RotateCcw className="h-4 w-4" />
              <span>Recharger la page</span>
            </button>
          </div>
        </div>
      </div>
    );
  }
}
