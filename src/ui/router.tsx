import React, {createContext, useCallback, useContext, useEffect, useState} from 'react';

export interface RouteState {
  pathname: string;
  search: string;
  params: URLSearchParams;
}

interface RouterContextValue extends RouteState {
  navigate: (to: string, options?: {replace?: boolean}) => void;
  goBack: (fallback?: string) => void;
}

const RouterContext = createContext<RouterContextValue | null>(null);

function normalizePathAndSearch(rawHref: string): RouteState {
  const url = new URL(rawHref, typeof window !== 'undefined' ? window.location.origin : 'https://local.app');
  let pathname = url.pathname.replace(/\/+$/, '') || '/';
  const params = new URLSearchParams(url.search);

  // Legacy URL compatibility mapping
  if (pathname === '/index.html') pathname = '/';
  if (pathname === '/recherche.html') pathname = '/recherche';
  if (pathname === '/lessons.html') {
    pathname = '/bibliotheque';
    if (!params.has('domain')) params.set('domain', 'lessons');
  }
  if (pathname === '/dimanche.html') {
    pathname = '/bibliotheque';
    if (!params.has('domain')) params.set('domain', 'sunday');
  }
  if (pathname === '/priere.html') {
    pathname = '/bibliotheque';
    if (!params.has('domain')) params.set('domain', 'prayer');
  }
  if (pathname === '/a-classer.html') {
    pathname = '/bibliotheque';
    if (!params.has('domain')) params.set('domain', 'a-classer');
  }
  if (pathname === '/categories.html') pathname = '/bibliotheque';
  if (pathname === '/favoris.html') pathname = '/favoris';
  if (pathname === '/historique.html') pathname = '/historique';
  if (pathname === '/parametres.html') pathname = '/parametres';
  if (pathname === '/plus.html') pathname = '/plus';
  if (pathname === '/apropos.html') pathname = '/apropos';
  if (pathname === '/contribuer.html') pathname = '/contribuer';
  if (pathname === '/signaler.html') pathname = '/signaler';
  if (pathname === '/cantiques.html' || pathname === '/categorie') {
    const cat = params.get('category') || params.get('cat');
    if (cat) pathname = `/categorie/${encodeURIComponent(cat)}`;
    else pathname = '/bibliotheque';
  }
  if (pathname === '/cantique.html' || pathname === '/cantique') {
    const hymn = params.get('hymn') || params.get('n');
    const cat = params.get('category') || params.get('cat');
    if (hymn && cat) {
      pathname = `/cantique/${encodeURIComponent(cat)}/${encodeURIComponent(hymn)}`;
    }
  }

  return {
    pathname,
    search: params.toString() ? `?${params.toString()}` : '',
    params,
  };
}

export function RouterProvider({children}: {children: React.ReactNode}) {
  const [route, setRoute] = useState<RouteState>(() =>
    normalizePathAndSearch(typeof window !== 'undefined' ? window.location.href : '/'),
  );

  useEffect(() => {
    const onPopState = () => {
      setRoute(normalizePathAndSearch(window.location.href));
    };
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const navigate = useCallback((to: string, options?: {replace?: boolean}) => {
    const next = normalizePathAndSearch(to);
    const targetUrl = `${next.pathname}${next.search}`;
    if (options?.replace) {
      window.history.replaceState({}, '', targetUrl);
    } else {
      window.history.pushState({}, '', targetUrl);
    }
    setRoute(next);
    if (!options?.replace) {
      window.scrollTo({top: 0, behavior: 'auto'});
    }
  }, []);

  const goBack = useCallback(
    (fallback = '/') => {
      if (window.history.length > 1) {
        window.history.back();
      } else {
        navigate(fallback);
      }
    },
    [navigate],
  );

  return (
    <RouterContext.Provider value={{...route, navigate, goBack}}>
      {children}
    </RouterContext.Provider>
  );
}

export function useRouter(): RouterContextValue {
  const ctx = useContext(RouterContext);
  if (!ctx) {
    throw new Error('useRouter must be used inside RouterProvider');
  }
  return ctx;
}

export function Link({
  to,
  className,
  children,
  onClick,
  ...rest
}: React.AnchorHTMLAttributes<HTMLAnchorElement> & {to: string}) {
  const {navigate} = useRouter();
  return (
    <a
      href={to}
      className={className}
      onClick={(e) => {
        onClick?.(e);
        if (e.defaultPrevented) return;
        if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || e.button !== 0) return;
        e.preventDefault();
        navigate(to);
      }}
      {...rest}
    >
      {children}
    </a>
  );
}
