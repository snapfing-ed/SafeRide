import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { ConfigProvider, theme as antdTheme } from 'antd';
import App from './App';
import { useThemeStore } from './core/theme/ThemeStore';

function Root() {
  const isDark = useThemeStore((s) => s.isDark);

  return (
    <ConfigProvider
      theme={{
        algorithm: isDark ? antdTheme.darkAlgorithm : antdTheme.defaultAlgorithm,
        token: {
          // Brand colors â€“ same in both modes
          colorPrimary: '#0D7C4B',
          colorSuccess: '#0D7C4B',
          colorInfo: '#0D7C4B',
          colorWarning: '#D97706',
          colorError: '#BA1A1A',

          // Typography
          fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, sans-serif",
          fontSize: 14,
          fontSizeHeading1: 30,
          fontSizeHeading2: 24,
          fontSizeHeading3: 20,
          fontSizeHeading4: 16,
          fontSizeHeading5: 14,

          // Shape
          borderRadius: 8,
          borderRadiusLG: 16,
          borderRadiusSM: 4,
        },
        components: {
          Layout: {
            siderBg: '#1E293B',                // navy stays in both modes
            bodyBg: isDark ? '#141414' : '#f7f9fb',
            headerBg: isDark ? '#1f1f1f' : '#ffffff',
          },
          Menu: {
            darkItemBg: '#1E293B',
            darkItemSelectedBg: '#0D7C4B',
            darkItemColor: 'rgba(255,255,255,0.75)',
            darkItemSelectedColor: '#ffffff',
            darkItemHoverBg: '#273449',
            itemHeight: 40,
            itemBorderRadius: 8,
          },
          Button: {
            borderRadius: 8,
            controlHeight: 36,
          },
          Input: {
            borderRadius: 8,
            controlHeight: 36,
          },
          Table: {
            borderRadius: 12,
          },
          Card: {
            borderRadiusLG: 16,
          },
          Tag: {
            borderRadiusSM: 9999,
          },
        },
      }}
    >
      <App />
    </ConfigProvider>
  );
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <Root />
  </StrictMode>
);


