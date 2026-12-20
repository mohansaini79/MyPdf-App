import 'package:flutter/material.dart';

class AppTheme {
  // Primary Warm Coral, Rose & Deep Plum Accent Palette (Reference Showcase)
  static const Color coralPrimary = Color(0xFFF47768);
  static const Color roseSecondary = Color(0xFFE95C83);
  static const Color plumDeep = Color(0xFF71358F);
  static const Color warmIvory = Color(0xFFFFF9F5);
  static const Color softPeach = Color(0xFFFFE9DF);
  static const Color surfaceWhite = Color(0xFFFFFFFF);
  static const Color surfaceMuted = Color(0xFFFBF3EE);
  static const Color borderSubtle = Color(0xFFF0E4DD);
  static const Color textCharcoal = Color(0xFF202033);
  static const Color textSlate = Color(0xFF77727C);
  static const Color textMuted = Color(0xFF9A949E);
  static const Color successGreen = Color(0xFF1E9B70);
  static const Color warningAmber = Color(0xFFD97706);
  static const Color errorRed = Color(0xFFD9383A);

  // Semantic aliases so existing Flutter screens automatically inherit the Coral/Plum palette
  static const Color backgroundOffWhite = warmIvory;
  static const Color indigoPrimary = coralPrimary;
  static const Color indigoLight = softPeach;
  static const Color violetAccent = plumDeep;

  static const LinearGradient coralPlumGradient = LinearGradient(
    colors: [coralPrimary, Color(0xFFD6567B), plumDeep],
    begin: Alignment.centerLeft,
    end: Alignment.centerRight,
  );

  static ThemeData get lightTheme {
    final colorScheme = ColorScheme.light(
      primary: coralPrimary,
      onPrimary: Colors.white,
      primaryContainer: softPeach,
      onPrimaryContainer: const Color(0xFF4A2574),
      secondary: plumDeep,
      onSecondary: Colors.white,
      tertiary: roseSecondary,
      surface: surfaceWhite,
      onSurface: textCharcoal,
      error: errorRed,
      onError: Colors.white,
      outline: borderSubtle,
    );

    return ThemeData(
      useMaterial3: true,
      colorScheme: colorScheme,
      scaffoldBackgroundColor: warmIvory,
      appBarTheme: const AppBarTheme(
        backgroundColor: surfaceWhite,
        foregroundColor: textCharcoal,
        elevation: 0,
        scrolledUnderElevation: 1,
        centerTitle: false,
      ),
      cardTheme: CardTheme(
        color: surfaceWhite,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(18),
          side: const BorderSide(color: borderSubtle, width: 1),
        ),
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: coralPrimary,
          foregroundColor: Colors.white,
          minimumSize: const Size.fromHeight(52),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
          ),
          textStyle: const TextStyle(
            fontSize: 16,
            fontWeight: FontWeight.w600,
          ),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          foregroundColor: textCharcoal,
          minimumSize: const Size.fromHeight(48),
          side: const BorderSide(color: borderSubtle),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
          ),
        ),
      ),
    );
  }
}
