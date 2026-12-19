import Login from './pages/Login';
import RiderDashboard from './pages/RiderDashboard';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout';
import Home from './pages/Home';
import RideWithSafeRide from './pages/RideWithSafeRide';
import BecomeRider from './pages/BecomeRider';
import Support from './pages/Support';
import Terms from './pages/Terms';
import Privacy from './pages/Privacy';
import NotFound from './pages/NotFound';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/rider/dashboard" element={<RiderDashboard />} />
          <Route element={<Layout />}>
          <Route index element={<Home />} />
          <Route path="ride" element={<RideWithSafeRide />} />
          <Route path="become-a-rider" element={<BecomeRider />} />
          <Route path="support" element={<Support />} />
          <Route path="terms" element={<Terms />} />
          <Route path="privacy" element={<Privacy />} />
          <Route path="*" element={<NotFound />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}