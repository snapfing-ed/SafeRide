import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

class AppColors {
  static const primary = Color(0xFF006139);
  static const onPrimary = Color(0xFFFFFFFF);
  static const primaryContainer = Color(0xFF0D7C4B);
  static const onPrimaryContainer = Color(0xFFB6FFCE);

  static const background = Color(0xFFF8F9FF);
  static const surface = Color(0xFFF8F9FF);
  static const surfaceContainerLow = Color(0xFFEFF4FF);

  static const onSurface = Color(0xFF0B1C30);
  static const onSurfaceVariant = Color(0xFF3F4941);
  static const outline = Color(0xFF6E7A70);
  static const outlineVariant = Color(0xFFBECABE);

  static const error = Color(0xFFBA1A1A);

  // Splash-screen gradient: #0D7C4B -> #006139, top to bottom
  static const splashGradient = LinearGradient(
    begin: Alignment.topCenter,
    end: Alignment.bottomCenter,
    colors: [primaryContainer, primary],
  );
}

class AppTheme {
  static ThemeData get light {
    return ThemeData(
      useMaterial3: true,
      scaffoldBackgroundColor: AppColors.background,
      colorScheme: ColorScheme.light(
        primary: AppColors.primary,
        onPrimary: AppColors.onPrimary,
        primaryContainer: AppColors.primaryContainer,
        onPrimaryContainer: AppColors.onPrimaryContainer,
        surface: AppColors.surface,
        onSurface: AppColors.onSurface,
        error: AppColors.error,
      ),
      fontFamily: GoogleFonts.inter().fontFamily,
      textTheme: GoogleFonts.interTextTheme(const TextTheme(
        headlineMedium: TextStyle(
          fontSize: 24,
          fontWeight: FontWeight.bold,
          height: 32 / 24,
        ),
        bodyLarge: TextStyle(fontSize: 16, height: 24 / 16),
        bodyMedium: TextStyle(fontSize: 14, height: 20 / 14),
        labelMedium: TextStyle(
          fontSize: 12,
          fontWeight: FontWeight.w500,
          letterSpacing: 0.6,
        ),
      )),
    );
  }
}