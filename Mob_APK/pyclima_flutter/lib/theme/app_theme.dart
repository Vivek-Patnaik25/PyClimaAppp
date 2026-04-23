import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

class AppColors {
  static const bg0 = Color(0xFF050814);
  static const bg1 = Color(0xFF0B1021);
  static const bg2 = Color(0xFF121A31);
  static const glass = Color(0xB30D1324);
  static const glassStrong = Color(0xCC121B33);
  static const line = Color(0x3D749FFF);
  static const lineStrong = Color(0x7374D4FF);
  static const textPrimary = Color(0xFFE9F2FF);
  static const textMuted = Color(0xFF8FA4C7);
  static const electric = Color(0xFF55A6FF);
  static const cyan = Color(0xFF2DD4BF);
  static const amber = Color(0xFFF59E0B);
  static const lime = Color(0xFF22C55E);
  static const rose = Color(0xFFF43F5E);
  static const badgeBlue = Color(0xFF9FCBFF);
  static const badgeCyan = Color(0xFF82F5FF);
  static const badgeGreen = Color(0xFF8CF6BD);
  static const badgeAmber = Color(0xFFFFD782);
  static const badgeRed = Color(0xFFFFB0BA);
}

class AppTheme {
  static ThemeData get theme {
    final baseTextTheme = GoogleFonts.soraTextTheme(
      ThemeData.dark(useMaterial3: true).textTheme,
    ).apply(
      bodyColor: AppColors.textPrimary,
      displayColor: AppColors.textPrimary,
    );

    return ThemeData(
      useMaterial3: true,
      brightness: Brightness.dark,
      scaffoldBackgroundColor: Colors.transparent,
      colorScheme: const ColorScheme.dark(
        surface: AppColors.bg1,
        primary: AppColors.electric,
        secondary: AppColors.cyan,
        tertiary: AppColors.amber,
      ),
      textTheme: baseTextTheme.copyWith(
        headlineLarge: GoogleFonts.spaceMono(
          color: AppColors.textPrimary,
          fontWeight: FontWeight.w700,
          letterSpacing: 0.2,
        ),
        headlineMedium: GoogleFonts.spaceMono(
          color: AppColors.textPrimary,
          fontWeight: FontWeight.w700,
        ),
        titleMedium: GoogleFonts.spaceMono(
          color: AppColors.textPrimary,
          fontWeight: FontWeight.w700,
        ),
      ),
      cardTheme: CardThemeData(
        color: AppColors.glass,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(18),
          side: const BorderSide(color: AppColors.line),
        ),
      ),
      dividerTheme: const DividerThemeData(color: AppColors.line),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: AppColors.glassStrong,
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: const BorderSide(color: AppColors.line),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: const BorderSide(color: AppColors.line),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: const BorderSide(color: AppColors.lineStrong),
        ),
      ),
      sliderTheme: SliderThemeData(
        activeTrackColor: AppColors.electric,
        inactiveTrackColor: AppColors.line,
        thumbColor: AppColors.cyan,
        overlayColor: AppColors.cyan.withValues(alpha: 0.16),
        valueIndicatorColor: AppColors.bg2,
      ),
      navigationBarTheme: const NavigationBarThemeData(
        backgroundColor: AppColors.glassStrong,
        indicatorColor: AppColors.line,
        labelTextStyle: WidgetStatePropertyAll(
          TextStyle(color: AppColors.textPrimary),
        ),
      ),
      navigationRailTheme: const NavigationRailThemeData(
        backgroundColor: Colors.transparent,
        selectedIconTheme: IconThemeData(color: AppColors.electric),
        selectedLabelTextStyle: TextStyle(color: AppColors.textPrimary),
        unselectedIconTheme: IconThemeData(color: AppColors.textMuted),
        unselectedLabelTextStyle: TextStyle(color: AppColors.textMuted),
      ),
    );
  }

  static BoxDecoration get backgroundDecoration => BoxDecoration(
    gradient: LinearGradient(
      begin: Alignment.topLeft,
      end: Alignment.bottomRight,
      colors: const [AppColors.bg0, AppColors.bg1, Color(0xFF0C1429)],
      stops: const [0.0, 0.46, 1.0],
      transform: GradientRotation(160 * math.pi / 180),
    ),
  );
}
