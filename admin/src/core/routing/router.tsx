import { createBrowserRouter, RouterProvider, Navigate } from 'react-router-dom';
import { ProtectedRoute } from '../auth/ProtectedRoute';
import { LoginPage } from '../../features/auth/LoginPage';
import { AppShell } from '../../layout/AppShell';
import { DashboardHome } from '../../features/dashboard/DashboardHome';
import { PendingRidersPage } from '../../features/riders/PendingRidersPage';
import { AllRidersPage } from '../../features/riders/AllRidersPage';
import { ActiveRidesPage } from '../../features/rides/ActiveRidesPage';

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
          { path: '/riders', element: <AllRidersPage /> },
          { path: '/rides/active', element: <ActiveRidesPage /> },
        ],
      },
    ],
  },
  { path: '*', element: <Navigate to="/" replace /> },
]);

export function AppRouter() {
  return <RouterProvider router={router} />;
}