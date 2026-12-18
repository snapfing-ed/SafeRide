import { theme as antdTheme, type ThemeConfig } from 'antd';

/**
 * SafeRide design tokens extracted directly from
 * mobile/lib/core/theme/app_theme.dart (AppColors & AppTheme).
 */
export const SAFERIDE_COLORS = {
  primary: '#006139',
  onPrimary: '#FFFFFF',
  primaryContainer: '#0D7C4B',
  onPrimaryContainer: '#B6FFCE',

  background: '#F8F9FF',
  surface: '#F8F9FF',
  surfaceContainerLow: '#EFF4FF',

  onSurface: '#0B1C30',
  onSurfaceVariant: '#3F4941',
  outline: '#6E7A70',
  outlineVariant: '#BECABE',

  error: '#BA1A1A',
  warning: '#D97706',

  // Admin navigation shell (kept consistent in both light and dark modes)
  siderBg: '#1E293B',
  siderHoverBg: '#273449',

  // Dark mode surfaces
  darkBgLayout: '#0F172A',
  darkBgContainer: '#1E293B',
  darkBgElevated: '#273449',
  darkBorder: '#334155',
} as const;

export function getSafeRideTheme(isDark: boolean): ThemeConfig {
  return {
    algorithm: isDark ? antdTheme.darkAlgorithm : antdTheme.defaultAlgorithm,
    token: {
      // Brand
      colorPrimary: SAFERIDE_COLORS.primary,
      colorPrimaryHover: SAFERIDE_COLORS.primaryContainer,
      colorSuccess: SAFERIDE_COLORS.primaryContainer,
      colorInfo: SAFERIDE_COLORS.primaryContainer,
      colorWarning: SAFERIDE_COLORS.warning,
      colorError: SAFERIDE_COLORS.error,

      // Surfaces & neutrals
      colorBgLayout: isDark ? SAFERIDE_COLORS.darkBgLayout : SAFERIDE_COLORS.background,
      colorBgContainer: isDark ? SAFERIDE_COLORS.darkBgContainer : '#FFFFFF',
      colorBgElevated: isDark ? SAFERIDE_COLORS.darkBgElevated : '#FFFFFF',
      colorFillAlter: isDark ? SAFERIDE_COLORS.darkBgElevated : SAFERIDE_COLORS.surfaceContainerLow,
      colorText: isDark ? '#F1F5F9' : SAFERIDE_COLORS.onSurface,
      colorTextSecondary: isDark ? '#CBD5E1' : SAFERIDE_COLORS.onSurfaceVariant,
      colorTextTertiary: isDark ? '#94A3B8' : SAFERIDE_COLORS.outline,
      colorBorder: isDark ? SAFERIDE_COLORS.darkBorder : SAFERIDE_COLORS.outlineVariant,
      colorBorderSecondary: isDark ? '#273449' : '#E2E8F0',

      // Typography (matching Flutter GoogleFonts.inter)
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
        siderBg: SAFERIDE_COLORS.siderBg,
        bodyBg: isDark ? SAFERIDE_COLORS.darkBgLayout : SAFERIDE_COLORS.background,
        headerBg: isDark ? SAFERIDE_COLORS.darkBgContainer : '#FFFFFF',
      },
      Menu: {
        darkItemBg: SAFERIDE_COLORS.siderBg,
        darkItemSelectedBg: SAFERIDE_COLORS.primaryContainer,
        darkItemColor: 'rgba(255,255,255,0.78)',
        darkItemSelectedColor: SAFERIDE_COLORS.onPrimary,
        darkItemHoverBg: SAFERIDE_COLORS.siderHoverBg,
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
      Select: {
        borderRadius: 8,
        controlHeight: 36,
      },
      Table: {
        borderRadius: 12,
        headerBg: isDark ? SAFERIDE_COLORS.darkBgElevated : SAFERIDE_COLORS.surfaceContainerLow,
      },
      Card: {
        borderRadiusLG: 16,
      },
      Tag: {
        borderRadiusSM: 9999,
      },
    },
  };
}
