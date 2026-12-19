import Login from './pages/Login';
import RiderDashboard from './pages/RiderDashboard';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout';
import Home from './pages/Home';
import BecomeRider from './pages/BecomeRider';
import Support from './pages/Support';
import Terms from './pages/Terms';
import Privacy from './pages/Privacy';
import NotFound from './pages/NotFound';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
          {/* Set heroImage to a public asset path for the rider login backdrop. */}
          <Route path="/login" element={<Login heroImage="/images/ride-hero.mp4" heroImageAlt="SafeRide rider on the road" />} />
          
          <Route element={<Layout />}>
          
          <Route path="/rider/dashboard" element={<RiderDashboard />} />
          
          <Route index element={<Home />} />
          {/* Set heroImage to a public asset path, for example /images/ride-hero.jpg. */}
          
          {/* Set heroImage to a public asset path when you have a registration hero photo. */}
          
          <Route path="become-a-rider" element={<BecomeRider heroImage="/images/ride-hero.mp4" heroImageAlt="SafeRide rider on the road" />} />
          
          <Route path="support" element={<Support />} />
          
          <Route path="terms" element={<Terms />} />
          
          <Route path="privacy" element={<Privacy />} />
          
          <Route path="*" element={<NotFound />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
