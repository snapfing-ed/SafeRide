import { createBrowserRouter, RouterProvider, Navigate } from 'react-router-dom';
import { ProtectedRoute } from '../auth/ProtectedRoute';
import { LoginPage } from '../../features/auth/LoginPage';
import { AppShell } from '../../layout/AppShell';
import { DashboardHome } from '../../features/dashboard/DashboardHome';
import { PendingRidersPage } from '../../features/riders/PendingRidersPage';
import { RiderManagementPage } from '../../features/riders/RiderManagementPage';
import { ActiveRidesPage } from '../../features/rides/ActiveRidesPage';
import { ComingSoonPage } from '../../features/shared/ComingSoonPage';

const router = createBrowserRouter([
  { path: '/login', element: <LoginPage /> },
  {
    element: <ProtectedRoute />,
    children: [
      {
        element: <AppShell />,
        children: [
          { path: '/', element: <DashboardHome /> },
          { path: '/riders/pending', element: <PendingRidersPage /> },
          { path: '/riders', element: <RiderManagementPage /> },
          { path: '/rides/active', element: <ActiveRidesPage /> },
          { path: '/analytics', element: <ComingSoonPage title="Analytics" /> },
          { path: '/reports', element: <ComingSoonPage title="Reports" /> },
          { path: '/incidents', element: <ComingSoonPage title="Incident Management" /> },
        ],
      },
    ],
  },
  { path: '*', element: <Navigate to="/" replace /> },
]);

export function AppRouter() {
  return <RouterProvider router={router} />;
}
