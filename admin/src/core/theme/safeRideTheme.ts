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

  background: '#F6F7F1',
  surface: '#FFFFFF',
  surfaceContainerLow: '#EFF4E9',

  onSurface: '#10261E',
  onSurfaceVariant: '#52665A',
  outline: '#718078',
  outlineVariant: '#E1E8DF',

  error: '#BA1A1A',
  warning: '#D97706',

  // Admin navigation shell (kept consistent in both light and dark modes)
  siderBg: '#0D3025',
  siderHoverBg: '#174332',

  // Dark mode surfaces
  darkBgLayout: '#10221B',
  darkBgContainer: '#183329',
  darkBgElevated: '#214334',
  darkBorder: '#315343',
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
      colorBgContainer: isDark ? SAFERIDE_COLORS.darkBgContainer : SAFERIDE_COLORS.surface,
      colorBgElevated: isDark ? SAFERIDE_COLORS.darkBgElevated : '#FFFFFF',
      colorFillAlter: isDark ? SAFERIDE_COLORS.darkBgElevated : SAFERIDE_COLORS.surfaceContainerLow,
      colorText: isDark ? '#F1F6F1' : SAFERIDE_COLORS.onSurface,
      colorTextSecondary: isDark ? '#C3D3C9' : SAFERIDE_COLORS.onSurfaceVariant,
      colorTextTertiary: isDark ? '#91AA9A' : SAFERIDE_COLORS.outline,
      colorBorder: isDark ? SAFERIDE_COLORS.darkBorder : SAFERIDE_COLORS.outlineVariant,
      colorBorderSecondary: isDark ? SAFERIDE_COLORS.darkBorder : '#E1E8DF',

      // Typography (matching Flutter GoogleFonts.inter)
      fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, sans-serif",
      fontSize: 14,
      fontSizeHeading1: 36,
      fontSizeHeading2: 28,
      fontSizeHeading3: 22,
      fontSizeHeading4: 16,
      fontSizeHeading5: 14,

      // Shape
      borderRadius: 10,
      borderRadiusLG: 18,
      borderRadiusSM: 7,
      controlHeight: 40,
    },
    components: {
      Layout: {
        siderBg: SAFERIDE_COLORS.siderBg,
        bodyBg: isDark ? SAFERIDE_COLORS.darkBgLayout : SAFERIDE_COLORS.background,
        headerBg: isDark ? SAFERIDE_COLORS.darkBgContainer : '#FFFFFF',
      },
      Menu: {
        darkItemBg: SAFERIDE_COLORS.siderBg,
        darkItemSelectedBg: 'rgba(200,241,105,0.14)',
        darkItemColor: 'rgba(255,255,255,0.78)',
        darkItemSelectedColor: '#C8F169',
        darkItemHoverBg: SAFERIDE_COLORS.siderHoverBg,
        itemHeight: 44,
        itemBorderRadius: 10,
        itemMarginInline: 8,
      },
      Button: {
        borderRadius: 10,
        controlHeight: 40,
      },
      Input: {
        borderRadius: 10,
        controlHeight: 40,
      },
      Select: {
        borderRadius: 10,
        controlHeight: 40,
      },
      Table: {
        borderRadius: 14,
        headerBg: isDark ? SAFERIDE_COLORS.darkBgElevated : '#F6F7F1',
      },
      Card: {
        borderRadiusLG: 18,
      },
      Tag: {
        borderRadiusSM: 9999,
      },
    },
  };
}
