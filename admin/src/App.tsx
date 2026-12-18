import { RouterProvider } from 'react-router-dom';
import { router } from './core/routing/router';

export default function App() {
  return <RouterProvider router={router} />;
}

