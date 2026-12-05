import {createRoot} from 'react-dom/client';
import './index.css';
import {AdminPage} from './features/AdminPage';
import {AdminShell} from './features/admin/AdminShell';
import {AppProvider} from './services/AppContext';
import {ErrorBoundary} from './ui/ErrorBoundary';
import {RouterProvider} from './ui/router';

createRoot(document.getElementById('admin-root')!).render(
  <ErrorBoundary scope="admin">
    <RouterProvider>
      <AppProvider>
        <AdminShell>
          <ErrorBoundary scope="admin">
            <AdminPage />
          </ErrorBoundary>
        </AdminShell>
      </AppProvider>
    </RouterProvider>
  </ErrorBoundary>,
);
