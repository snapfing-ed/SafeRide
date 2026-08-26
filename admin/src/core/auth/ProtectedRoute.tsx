import { Navigate, Outlet } from 'react-router-dom';
import { useAuthStore } from './authStore';

export function ProtectedRoute() {
    const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
    const user = useAuthStore((s) => s.user);
    
  // Backend already enforces ADMIN on /api/v1/admin/**, but checking here
  // too avoids a flash of dashboard UI for a non-admin token before their
  // first API call 403s.
  if (!isAuthenticated || user?.role !== 'ADMIN') {
    return <Navigate to="/login" replace />;
  }

  return <Outlet />;
}