import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { ConfigProvider } from 'antd';
import './index.css';
import App from './App';
import { useThemeStore } from './core/theme/ThemeStore';
import { getSafeRideTheme } from './core/theme/safeRideTheme';

function Root() {
  const isDark = useThemeStore((s) => s.isDark);

  return (
    <ConfigProvider theme={getSafeRideTheme(isDark)}>
      <div className={`admin-theme${isDark ? ' admin-theme--dark' : ''}`}>
        <App />
      </div>
    </ConfigProvider>
  );
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <Root />
  </StrictMode>
);
