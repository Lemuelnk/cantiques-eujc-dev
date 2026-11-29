import {createRoot} from 'react-dom/client';
import './index.css';
import {AdminPage} from './features/AdminPage';
import {AdminShell} from './features/admin/AdminShell';
import {AppProvider} from './services/AppContext';
import {RouterProvider} from './ui/router';

createRoot(document.getElementById('admin-root')!).render(
  <RouterProvider>
    <AppProvider>
      <AdminShell>
        <AdminPage />
      </AdminShell>
    </AppProvider>
  </RouterProvider>,
);
