import {
  ArrowRight,
  Clock,
  Code2,
  ExternalLink,
  Flag,
  Globe,
  Handshake,
  Heart,
  Info,
  Languages,
  Mail,
  Mic,
  Music,
  Settings,
  ShieldCheck,
  Users,
} from 'lucide-react';
import {useApp} from '../services/AppContext';
import {Link} from '../ui/router';

export function MorePage() {
  const {favorites, recents} = useApp();

  const items = [
    {
      to: '/favoris',
      icon: Heart,
      title: 'Favoris',
      subtitle: `${favorites.length} cantique${favorites.length > 1 ? 's' : ''} enregistré${favorites.length > 1 ? 's' : ''}`,
    },
    {
      to: '/historique',
      icon: Clock,
      title: 'Historique récent',
      subtitle: `${recents.length} dernier${recents.length > 1 ? 's' : ''} consulté${recents.length > 1 ? 's' : ''}`,
    },
    {
      to: '/parametres',
      icon: Settings,
      title: 'Paramètres',
      subtitle: 'Thème, police, taille du texte, mode hors ligne',
    },
    {
      to: '/signaler?scope=global',
      icon: Flag,
      title: 'Signaler un problème',
      subtitle: 'Coquille, traduction manquante ou anomalie',
    },
    {
      to: '/contribuer',
      icon: Users,
      title: 'Contribuer au projet',
      subtitle: 'Paroles, traduction, code, audio, modération',
    },
    {
      to: '/apropos',
      icon: Info,
      title: 'À propos de Cantiques EUJC',
      subtitle: 'Mission, statistiques du recueil et crédits',
    },
  ];

  return (
    <div className="mx-auto max-w-3xl px-4 py-6 sm:px-6 space-y-6">
      <div>
        <h1 className="font-display text-2xl font-bold text-[var(--text-primary)] sm:text-3xl">
          Plus
        </h1>
        <p className="mt-1 text-sm text-[var(--text-secondary)]">
          Espace personnel, réglages et contribution communautaire
        </p>
      </div>

      <div className="divide-y divide-[var(--border-soft)] overflow-hidden rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] shadow-[var(--shadow-soft)]">
        {items.map((item) => {
          const Icon = item.icon;
          return (
            <Link
              key={item.to}
              to={item.to}
              className="flex min-h-[68px] items-center justify-between gap-4 px-5 py-4 transition hover:bg-[var(--bg-page-alt)]"
            >
              <div className="flex items-center gap-4 min-w-0">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]">
                  <Icon className="h-5 w-5" />
                </div>
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-[var(--text-primary)]">{item.title}</p>
                  <p className="truncate text-xs text-[var(--text-secondary)]">{item.subtitle}</p>
                </div>
              </div>
              <ArrowRight className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
            </Link>
          );
        })}
      </div>
    </div>
  );
}

export function AboutPage() {
  const {stats, effectiveTheme} = useApp();

  return (
    <div className="mx-auto max-w-3xl px-4 py-6 sm:px-6 space-y-8">
      <div className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-8 text-center shadow-[var(--shadow-card)] space-y-4">
        <img
          src={
            effectiveTheme === 'dark'
              ? '/assets/logo/logo-cantiques-eujc-dark.svg'
              : '/assets/logo/logo-cantiques-eujc.svg'
          }
          alt="Emblème EUJC"
          className="mx-auto h-20 w-20 rounded-full object-contain"
        />
        <div className="space-y-1">
          <h1 className="font-display text-2xl font-bold text-[var(--text-primary)] sm:text-3xl">
            Cantiques EUJC
          </h1>
          <p className="text-sm font-medium text-[var(--accent-primary)]">
            Le recueil dans votre poche · Version 2.0
          </p>
        </div>
        <p className="mx-auto max-w-xl text-sm leading-relaxed text-[var(--text-secondary)]">
          Cette application rassemble les cantiques de l’Église Universelle de Jésus-Christ en
          plusieurs langues : Tshiluba, Swahili, Lingala et Français. Pensée pour le culte, la
          prière et l’étude des leçons, partout et hors ligne.
        </p>
      </div>

      {stats && (
        <div className="grid grid-cols-3 gap-2 sm:gap-3">
          <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-3 text-center sm:p-5">
            <p className="font-display text-xl font-bold tabular-nums text-[var(--accent-primary)] sm:text-2xl">
              {stats.uniqueHymns.toLocaleString('fr-FR')}
            </p>
            <p className="mt-1 text-[11px] font-medium text-[var(--text-secondary)] sm:text-xs">Cantiques</p>
          </div>
          <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-3 text-center sm:p-5">
            <p className="font-display text-xl font-bold tabular-nums text-[var(--accent-primary)] sm:text-2xl">
              {stats.activeCategories}
            </p>
            <p className="mt-1 text-[11px] font-medium text-[var(--text-secondary)] sm:text-xs">Recueils actifs</p>
          </div>
          <div className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-3 text-center sm:p-5">
            <p className="font-display text-xl font-bold tabular-nums text-[var(--accent-primary)] sm:text-2xl">
              {stats.knownLanguagesCount}
            </p>
            <p className="mt-1 text-[11px] font-medium text-[var(--text-secondary)] sm:text-xs">Langues</p>
          </div>
        </div>
      )}

      {stats && (
        <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-6 space-y-3">
          <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
            Répartition par langue
          </h2>
          <div className="divide-y divide-[var(--border-soft)]">
            {stats.languages.map((lang) => (
              <div key={lang.code} className="flex items-center justify-between py-2.5 text-sm">
                <span className="font-medium text-[var(--text-primary)]">{lang.label}</span>
                <span className="tabular-nums text-[var(--text-secondary)]">
                  {lang.count.toLocaleString('fr-FR')} versions
                </span>
              </div>
            ))}
          </div>
        </section>
      )}

      <section className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-6 space-y-3">
        <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
          Édition &amp; Développement
        </h2>
        <p className="text-sm leading-relaxed text-[var(--text-secondary)]">
          Application communautaire open source pour l’Église Universelle de Jésus-Christ.
          Développé par <strong className="font-semibold text-[var(--text-primary)]">LNK Studio</strong>.
        </p>
      </section>

      <div className="divide-y divide-[var(--border-soft)] overflow-hidden rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)]">
        <a
          href="https://cantiques-eujc.lnk-studio.com"
          target="_blank"
          rel="noopener noreferrer"
          className="flex min-h-[56px] items-center justify-between gap-3 px-5 py-3 text-sm font-semibold text-[var(--text-primary)] hover:bg-[var(--bg-page-alt)]"
        >
          <span className="flex min-w-0 items-center gap-3">
            <Globe className="h-4 w-4 shrink-0 text-[var(--accent-primary)]" />
            <span className="truncate">Application en ligne (cantiques-eujc.lnk-studio.com)</span>
          </span>
          <ExternalLink className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
        </a>
        <a
          href="https://lnk-studio.com"
          target="_blank"
          rel="noopener noreferrer"
          className="flex min-h-[56px] items-center justify-between gap-3 px-5 py-3 text-sm font-semibold text-[var(--text-primary)] hover:bg-[var(--bg-page-alt)]"
        >
          <span className="flex min-w-0 items-center gap-3">
            <Code2 className="h-4 w-4 shrink-0 text-[var(--accent-primary)]" />
            <span className="truncate">Développé par LNK Studio (lnk-studio.com)</span>
          </span>
          <ExternalLink className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
        </a>
        <a
          href="mailto:contact@lnk-studio.com"
          className="flex min-h-[56px] items-center justify-between gap-3 px-5 py-3 text-sm font-semibold text-[var(--text-primary)] hover:bg-[var(--bg-page-alt)]"
        >
          <span className="flex min-w-0 items-center gap-3">
            <Mail className="h-4 w-4 shrink-0 text-[var(--accent-primary)]" />
            <span className="truncate">Contact : contact@lnk-studio.com</span>
          </span>
          <ArrowRight className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
        </a>
        <Link
          to="/signaler?scope=global"
          className="flex min-h-[56px] items-center justify-between gap-3 px-5 py-3 text-sm font-semibold text-[var(--text-primary)] hover:bg-[var(--bg-page-alt)]"
        >
          <span className="flex min-w-0 items-center gap-3">
            <Flag className="h-4 w-4 shrink-0 text-[var(--accent-primary)]" />
            <span>Signaler un problème</span>
          </span>
          <ArrowRight className="h-4 w-4 shrink-0 text-[var(--text-tertiary)]" />
        </Link>
      </div>

      <p className="text-center text-xs leading-relaxed text-[var(--text-tertiary)]">
        Développé par LNK Studio · Église Universelle de Jésus-Christ · Licence MIT
      </p>
    </div>
  );
}

export function ContributePage() {
  const tracks = [
    {
      icon: Code2,
      title: 'Développement',
      desc: 'Web/PWA, Android Kotlin, iOS Swift, scripts de validation',
    },
    {
      icon: Music,
      title: 'Contenu & Paroles',
      desc: 'Ajouter des cantiques manquants, vérifier et corriger les couplets',
    },
    {
      icon: Languages,
      title: 'Traduction',
      desc: 'Swahili, Tshiluba, Lingala, Français, Anglais',
    },
    {
      icon: Mic,
      title: 'Audio',
      desc: 'Enregistrer des mélodies de référence ou fournir des liens audio',
    },
    {
      icon: ShieldCheck,
      title: 'Modération',
      desc: 'Relire et valider les signalements de la communauté',
    },
    {
      icon: Handshake,
      title: 'Soutien',
      desc: 'Partager le projet ou soutenir l’infrastructure technique',
    },
  ];

  return (
    <div className="mx-auto max-w-4xl px-4 py-6 sm:px-6 space-y-8">
      <div className="space-y-2">
        <h1 className="font-display text-2xl font-bold text-[var(--text-primary)] sm:text-3xl">
          Contribuer à Cantiques EUJC
        </h1>
        <p className="text-sm leading-relaxed text-[var(--text-secondary)]">
          Cantiques EUJC est un projet communautaire ouvert. Chacun peut aider à enrichir et
          fiabiliser le recueil multiplateforme.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {tracks.map((t) => {
          const Icon = t.icon;
          return (
            <div
              key={t.title}
              className="rounded-2xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-5 space-y-2.5"
            >
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[var(--accent-primary-soft)] text-[var(--accent-primary)]">
                <Icon className="h-5 w-5" />
              </div>
              <h2 className="font-display text-base font-semibold text-[var(--text-primary)]">
                {t.title}
              </h2>
              <p className="text-xs leading-relaxed text-[var(--text-secondary)]">{t.desc}</p>
            </div>
          );
        })}
      </div>

      <div className="rounded-3xl border border-[var(--border-soft)] bg-[var(--bg-elevated)] p-6 space-y-4">
        <h2 className="font-display text-lg font-semibold text-[var(--text-primary)]">
          Actions rapides
        </h2>
        <div className="flex flex-wrap gap-3">
          <Link
            to="/signaler?scope=global&type=nouveau_cantique"
            className="inline-flex min-h-[44px] items-center gap-2 rounded-xl bg-[var(--accent-primary)] px-4 text-sm font-semibold text-[var(--text-inverse)]"
          >
            <Music className="h-4 w-4" />
            <span>Proposer un cantique</span>
          </Link>
          <Link
            to="/signaler?scope=global"
            className="inline-flex min-h-[44px] items-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 text-sm font-semibold text-[var(--text-primary)]"
          >
            <Flag className="h-4 w-4" />
            <span>Signaler ou corriger</span>
          </Link>
          <a
            href="https://github.com/Lemuelnk/cantiques-eujc"
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex min-h-[44px] items-center gap-2 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-page-alt)] px-4 text-sm font-semibold text-[var(--text-primary)]"
          >
            <span>Dépôt GitHub</span>
            <ExternalLink className="h-4 w-4" />
          </a>
        </div>
      </div>
    </div>
  );
}
