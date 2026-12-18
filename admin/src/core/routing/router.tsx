import { createBrowserRouter, RouterProvider, Navigate } from 'react-router-dom';
import { ProtectedRoute } from '../auth/ProtectedRoute';
import { LoginPage } from '../../features/auth/LoginPage';
import { AppShell } from '../../layout/AppShell';
import { DashboardHome } from '../../features/dashboard/DashboardHome';
import { PendingRidersPage } from '../../features/riders/PendingRidersPage';
import { RiderManagementPage } from '../../features/riders/RiderManagementPage';
import { ActiveRidesPage } from '../../features/rides/ActiveRidesPage';
import { AnalyticsPage } from '../../features/analytics/AnalyticsPage';
import { ReportsPage } from '../../features/reports/ReportsPage';
import { IncidentManagementPage } from '../../features/incidents/IncidentManagementPage';

export const router = createBrowserRouter([
  { path: '/login', element: <LoginPage /> },
  {
    element: (
      <ProtectedRoute>
        <AppShell />
      </ProtectedRoute>
    ),
    children: [
      { path: '/', element: <DashboardHome /> },
      { path: '/riders/pending', element: <PendingRidersPage /> },
      { path: '/riders', element: <RiderManagementPage /> },
      { path: '/rides/active', element: <ActiveRidesPage /> },
      { path: '/analytics', element: <AnalyticsPage /> },
      { path: '/reports', element: <ReportsPage /> },
      { path: '/incidents', element: <IncidentManagementPage /> },
    ],
  },
  { path: '*', element: <Navigate to="/" replace /> },
]);

export function AppRouter() {
  return <RouterProvider router={router} />;
}
