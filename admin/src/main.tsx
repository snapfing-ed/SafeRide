import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { ConfigProvider } from 'antd';
import App from './App';
import { useThemeStore } from './core/theme/ThemeStore';
import { getSafeRideTheme } from './core/theme/safeRideTheme';

function Root() {
  const isDark = useThemeStore((s) => s.isDark);

  return (
    <ConfigProvider theme={getSafeRideTheme(isDark)}>
      <App />
    </ConfigProvider>
  );
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <Root />
  </StrictMode>
);
