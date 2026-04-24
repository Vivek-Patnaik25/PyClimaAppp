import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:go_router/go_router.dart';

import '../theme/app_theme.dart';

/// Premium animated splash screen with orbital rings, floating particles,
/// pulsing globe, and staggered text reveals.
class SplashScreen extends StatefulWidget {
  const SplashScreen({super.key});

  @override
  State<SplashScreen> createState() => _SplashScreenState();
}

class _SplashScreenState extends State<SplashScreen>
    with TickerProviderStateMixin {
  // ── Master orchestrator ─────────────────────────────────────────────
  late final AnimationController _master;

  // ── Orbital rings rotation ──────────────────────────────────────────
  late final AnimationController _orbitController;

  // ── Particle drift ──────────────────────────────────────────────────
  late final AnimationController _particleController;

  // ── Globe pulse ─────────────────────────────────────────────────────
  late final AnimationController _pulseController;

  // ── Shimmer sweep on title ──────────────────────────────────────────
  late final AnimationController _shimmerController;

  // ── Staggered element animations (driven by _master) ────────────────
  late final Animation<double> _globeScale;
  late final Animation<double> _globeOpacity;
  late final Animation<double> _ring1Opacity;
  late final Animation<double> _ring2Opacity;
  late final Animation<double> _ring3Opacity;
  late final Animation<double> _titleSlide;
  late final Animation<double> _titleOpacity;
  late final Animation<double> _subtitleSlide;
  late final Animation<double> _subtitleOpacity;
  late final Animation<double> _badgesOpacity;
  late final Animation<double> _badgesSlide;
  late final Animation<double> _ctaOpacity;
  late final Animation<double> _ctaScale;
  late final Animation<double> _particlesOpacity;

  // ── Floating particles data ─────────────────────────────────────────
  late final List<_Particle> _particles;

  bool _navigating = false;

  @override
  void initState() {
    super.initState();

    // --- Master timeline: 2.4s staggered reveal ---
    _master = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 2400),
    );

    // --- Infinite loops ---
    _orbitController = AnimationController(
      vsync: this,
      duration: const Duration(seconds: 20),
    )..repeat();

    _particleController = AnimationController(
      vsync: this,
      duration: const Duration(seconds: 14),
    )..repeat();

    _pulseController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 2200),
    )..repeat(reverse: true);

    _shimmerController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 2600),
    )..repeat();

    // --- Staggered intervals ---
    const curve = Curves.easeOutCubic;

    _globeScale = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.0, 0.45, curve: Curves.elasticOut),
    );
    _globeOpacity = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.0, 0.30, curve: curve),
    );
    _ring1Opacity = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.12, 0.40, curve: curve),
    );
    _ring2Opacity = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.20, 0.48, curve: curve),
    );
    _ring3Opacity = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.28, 0.55, curve: curve),
    );
    _titleOpacity = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.30, 0.55, curve: curve),
    );
    _titleSlide = Tween<double>(begin: 40, end: 0).animate(
      CurvedAnimation(
        parent: _master,
        curve: const Interval(0.30, 0.55, curve: curve),
      ),
    );
    _subtitleOpacity = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.42, 0.65, curve: curve),
    );
    _subtitleSlide = Tween<double>(begin: 30, end: 0).animate(
      CurvedAnimation(
        parent: _master,
        curve: const Interval(0.42, 0.65, curve: curve),
      ),
    );
    _badgesOpacity = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.55, 0.78, curve: curve),
    );
    _badgesSlide = Tween<double>(begin: 24, end: 0).animate(
      CurvedAnimation(
        parent: _master,
        curve: const Interval(0.55, 0.78, curve: curve),
      ),
    );
    _particlesOpacity = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.35, 0.60, curve: curve),
    );
    _ctaOpacity = CurvedAnimation(
      parent: _master,
      curve: const Interval(0.72, 0.92, curve: curve),
    );
    _ctaScale = Tween<double>(begin: 0.7, end: 1.0).animate(
      CurvedAnimation(
        parent: _master,
        curve: const Interval(0.72, 0.92, curve: Curves.elasticOut),
      ),
    );

    // --- Generate particles ---
    final rng = math.Random(42);
    _particles = List.generate(28, (_) => _Particle(rng));

    // --- Fire! ---
    _master.forward();
  }

  @override
  void dispose() {
    _master.dispose();
    _orbitController.dispose();
    _particleController.dispose();
    _pulseController.dispose();
    _shimmerController.dispose();
    super.dispose();
  }

  void _goToViewGate() {
    if (_navigating) return;
    _navigating = true;
    context.go('/gate');
  }

  @override
  Widget build(BuildContext context) {
    final screenWidth = MediaQuery.sizeOf(context).width;
    final globeRadius = math.min(screenWidth * 0.28, 130.0);

    return Container(
      decoration: AppTheme.backgroundDecoration,
      child: Scaffold(
        backgroundColor: Colors.transparent,
        body: SafeArea(
          child: LayoutBuilder(
            builder: (context, constraints) {
              final screenSize = Size(constraints.maxWidth, constraints.maxHeight);

              return Stack(
                fit: StackFit.expand,
                children: [
                  // ── Floating particles layer ──
                  Positioned.fill(
                    child: AnimatedBuilder(
                      animation: Listenable.merge([_particleController, _particlesOpacity]),
                      builder: (context, _) {
                        return CustomPaint(
                          size: screenSize,
                          painter: _ParticlePainter(
                            particles: _particles,
                            progress: _particleController.value,
                            opacity: _particlesOpacity.value,
                          ),
                        );
                      },
                    ),
                  ),

                  // ── Main content ──
                  Positioned.fill(
                    child: Center(
                      child: SingleChildScrollView(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 32,
                          vertical: 48,
                        ),
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            // ── Orbital globe ──
                            SizedBox(
                              width: globeRadius * 2.6,
                              height: globeRadius * 2.6,
                              child: AnimatedBuilder(
                                animation: Listenable.merge([
                                  _master,
                                  _orbitController,
                                  _pulseController,
                                ]),
                                builder: (context, _) {
                                  return CustomPaint(
                                    painter: _OrbitalGlobePainter(
                                      globeRadius: globeRadius,
                                      globeScale: _globeScale.value,
                                      globeOpacity: _globeOpacity.value,
                                      ring1Opacity: _ring1Opacity.value,
                                      ring2Opacity: _ring2Opacity.value,
                                      ring3Opacity: _ring3Opacity.value,
                                      orbitProgress: _orbitController.value,
                                      pulseValue: _pulseController.value,
                                    ),
                                  );
                                },
                              ),
                            ),

                            const SizedBox(height: 36),

                            // ── Title with shimmer ──
                            AnimatedBuilder(
                              animation: _master,
                              builder: (context, _) {
                                return Transform.translate(
                                  offset: Offset(0, _titleSlide.value),
                                  child: Opacity(
                                    opacity: _titleOpacity.value,
                                    child: AnimatedBuilder(
                                      animation: _shimmerController,
                                      builder: (context, child) {
                                        return ShaderMask(
                                          shaderCallback: (bounds) {
                                            final shimmerX =
                                                _shimmerController.value * 3 - 1;
                                            return LinearGradient(
                                              begin: Alignment(shimmerX - 0.3, 0),
                                              end: Alignment(shimmerX + 0.3, 0),
                                              colors: const [
                                                AppColors.textPrimary,
                                                AppColors.cyan,
                                                AppColors.textPrimary,
                                              ],
                                              stops: const [0.0, 0.5, 1.0],
                                            ).createShader(bounds);
                                          },
                                          blendMode: BlendMode.srcIn,
                                          child: child,
                                        );
                                      },
                                      child: Text(
                                        'PyClima',
                                        textAlign: TextAlign.center,
                                        style: GoogleFonts.spaceMono(
                                          fontSize: 42,
                                          fontWeight: FontWeight.w700,
                                          letterSpacing: 2,
                                          color: AppColors.textPrimary,
                                        ),
                                      ),
                                    ),
                                  ),
                                );
                              },
                            ),

                            // ── "Explorer+" subtitle ──
                            AnimatedBuilder(
                              animation: _master,
                              builder: (context, _) {
                                return Transform.translate(
                                  offset: Offset(0, _titleSlide.value * 0.6),
                                  child: Opacity(
                                    opacity: _titleOpacity.value,
                                    child: Text(
                                      'Explorer+',
                                      textAlign: TextAlign.center,
                                      style: GoogleFonts.spaceMono(
                                        fontSize: 22,
                                        fontWeight: FontWeight.w700,
                                        letterSpacing: 6,
                                        color: AppColors.electric,
                                      ),
                                    ),
                                  ),
                                );
                              },
                            ),

                            const SizedBox(height: 20),

                            // ── Tagline ──
                            AnimatedBuilder(
                              animation: _master,
                              builder: (context, _) {
                                return Transform.translate(
                                  offset: Offset(0, _subtitleSlide.value),
                                  child: Opacity(
                                    opacity: _subtitleOpacity.value,
                                    child: Text(
                                      'Climate Intelligence, Reimagined',
                                      textAlign: TextAlign.center,
                                      style: GoogleFonts.sora(
                                        fontSize: 16,
                                        fontWeight: FontWeight.w400,
                                        color: AppColors.textMuted,
                                        height: 1.5,
                                        letterSpacing: 0.4,
                                      ),
                                    ),
                                  ),
                                );
                              },
                            ),

                            const SizedBox(height: 28),

                            // ── Badge pills ──
                            AnimatedBuilder(
                              animation: _master,
                              builder: (context, _) {
                                return Transform.translate(
                                  offset: Offset(0, _badgesSlide.value),
                                  child: Opacity(
                                    opacity: _badgesOpacity.value,
                                    child: Wrap(
                                      alignment: WrapAlignment.center,
                                      spacing: 10,
                                      runSpacing: 10,
                                      children: const [
                                        _SplashBadge(
                                          label: 'NetCDF Native',
                                          color: AppColors.badgeBlue,
                                        ),
                                        _SplashBadge(
                                          label: '3D Globe',
                                          color: AppColors.badgeCyan,
                                        ),
                                        _SplashBadge(
                                          label: 'ML Insights',
                                          color: AppColors.badgeGreen,
                                        ),
                                        _SplashBadge(
                                          label: 'Anomaly AI',
                                          color: AppColors.badgeAmber,
                                        ),
                                      ],
                                    ),
                                  ),
                                );
                              },
                            ),

                            const SizedBox(height: 44),

                            // ── CTA button ──
                            AnimatedBuilder(
                              animation: _master,
                              builder: (context, _) {
                                return Opacity(
                                  opacity: _ctaOpacity.value,
                                  child: Transform.scale(
                                    scale: _ctaScale.value,
                                    child: _LaunchButton(onPressed: _goToViewGate),
                                  ),
                                );
                              },
                            ),

                            const SizedBox(height: 48),

                            // ── Team credit ──
                            AnimatedBuilder(
                              animation: _master,
                              builder: (context, _) {
                                return Opacity(
                                  opacity: _ctaOpacity.value,
                                  child: Text(
                                    'Team Algorythms',
                                    textAlign: TextAlign.center,
                                    style: GoogleFonts.spaceMono(
                                      fontSize: 11,
                                      color: AppColors.textMuted.withValues(
                                        alpha: 0.5,
                                      ),
                                      letterSpacing: 2.5,
                                    ),
                                  ),
                                );
                              },
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ],
              );
            },
          ),
        ),
      ),
    );
  }
}

// ═══════════════════════════════════════════════════════════════════════════════
// ORBITAL GLOBE PAINTER
// ═══════════════════════════════════════════════════════════════════════════════

class _OrbitalGlobePainter extends CustomPainter {
  _OrbitalGlobePainter({
    required this.globeRadius,
    required this.globeScale,
    required this.globeOpacity,
    required this.ring1Opacity,
    required this.ring2Opacity,
    required this.ring3Opacity,
    required this.orbitProgress,
    required this.pulseValue,
  });

  final double globeRadius;
  final double globeScale;
  final double globeOpacity;
  final double ring1Opacity;
  final double ring2Opacity;
  final double ring3Opacity;
  final double orbitProgress;
  final double pulseValue;

  @override
  void paint(Canvas canvas, Size size) {
    final cx = size.width / 2;
    final cy = size.height / 2;
    final center = Offset(cx, cy);

    // ── Outer glow ──
    if (globeOpacity > 0) {
      final glowPaint = Paint()
        ..shader = RadialGradient(
          colors: [
            AppColors.electric.withValues(alpha: 0.12 * globeOpacity * (0.7 + 0.3 * pulseValue)),
            AppColors.cyan.withValues(alpha: 0.04 * globeOpacity),
            Colors.transparent,
          ],
          stops: const [0.0, 0.5, 1.0],
        ).createShader(Rect.fromCircle(center: center, radius: globeRadius * 2));
      canvas.drawCircle(center, globeRadius * 2, glowPaint);
    }

    // ── Globe fill ──
    if (globeOpacity > 0) {
      final scaledRadius = globeRadius * globeScale;
      final pulse = 1.0 + 0.04 * pulseValue;
      final r = scaledRadius * pulse;

      // Gradient sphere
      final spherePaint = Paint()
        ..shader = RadialGradient(
          center: const Alignment(-0.35, -0.4),
          radius: 1.1,
          colors: [
            AppColors.electric.withValues(alpha: 0.9 * globeOpacity),
            AppColors.cyan.withValues(alpha: 0.5 * globeOpacity),
            AppColors.bg2.withValues(alpha: 0.95 * globeOpacity),
          ],
          stops: const [0.0, 0.45, 1.0],
        ).createShader(Rect.fromCircle(center: center, radius: r));
      canvas.drawCircle(center, r, spherePaint);

      // Inner highlight ring
      final ringPaint = Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1.2
        ..color = AppColors.electric.withValues(alpha: 0.4 * globeOpacity);
      canvas.drawCircle(center, r * 0.92, ringPaint);

      // Latitude/longitude grid lines on globe
      _drawGlobeGrid(canvas, center, r, globeOpacity);
    }

    // ── Orbital rings ──
    _drawOrbit(canvas, center, globeRadius * 1.5, 0.3, ring1Opacity,
        orbitProgress, AppColors.electric, 2);
    _drawOrbit(canvas, center, globeRadius * 1.85, -0.2, ring2Opacity,
        orbitProgress * 0.7, AppColors.cyan, 3);
    _drawOrbit(canvas, center, globeRadius * 2.2, 0.45, ring3Opacity,
        orbitProgress * 0.45, AppColors.amber, 1);
  }

  void _drawGlobeGrid(Canvas canvas, Offset center, double r, double opacity) {
    final paint = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = 0.6
      ..color = AppColors.textPrimary.withValues(alpha: 0.08 * opacity);

    // Latitude lines
    for (var i = 1; i <= 4; i++) {
      final fraction = i / 5;
      final latR = r * fraction;
      final yOff = r * math.cos(math.asin(fraction));
      canvas.drawOval(
        Rect.fromCenter(
          center: center.translate(0, yOff * 0.3),
          width: latR * 2,
          height: latR * 0.5,
        ),
        paint,
      );
    }

    // Longitude arcs
    for (var i = 0; i < 3; i++) {
      final angle = i * math.pi / 3;
      canvas.save();
      canvas.translate(center.dx, center.dy);
      canvas.rotate(angle);
      canvas.drawOval(
        Rect.fromCenter(
          center: Offset.zero,
          width: r * 0.4,
          height: r * 2,
        ),
        paint,
      );
      canvas.restore();
    }
  }

  void _drawOrbit(
    Canvas canvas,
    Offset center,
    double radius,
    double tiltFactor,
    double opacity,
    double progress,
    Color color,
    int dotCount,
  ) {
    if (opacity <= 0) return;

    canvas.save();
    canvas.translate(center.dx, center.dy);

    // Tilted ellipse
    final ovalRect = Rect.fromCenter(
      center: Offset.zero,
      width: radius * 2,
      height: radius * 2 * (0.35 + 0.15 * tiltFactor.abs()),
    );

    // Ring stroke
    final ringPaint = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.0
      ..color = color.withValues(alpha: 0.18 * opacity);
    canvas.rotate(tiltFactor);
    canvas.drawOval(ovalRect, ringPaint);

    // Orbiting dots
    for (var d = 0; d < dotCount; d++) {
      final angle = (progress + d / dotCount) * 2 * math.pi;
      final dx = radius * math.cos(angle);
      final dy =
          radius * (0.35 + 0.15 * tiltFactor.abs()) * math.sin(angle);

      // Dot glow
      final glowPaint = Paint()
        ..shader = RadialGradient(
          colors: [
            color.withValues(alpha: 0.7 * opacity),
            color.withValues(alpha: 0.0),
          ],
        ).createShader(Rect.fromCircle(center: Offset(dx, dy), radius: 8));
      canvas.drawCircle(Offset(dx, dy), 8, glowPaint);

      // Dot core
      final dotPaint = Paint()..color = color.withValues(alpha: 0.9 * opacity);
      canvas.drawCircle(Offset(dx, dy), 2.5, dotPaint);
    }

    canvas.restore();
  }

  @override
  bool shouldRepaint(covariant _OrbitalGlobePainter oldDelegate) => true;
}

// ═══════════════════════════════════════════════════════════════════════════════
// FLOATING PARTICLE PAINTER
// ═══════════════════════════════════════════════════════════════════════════════

class _Particle {
  _Particle(math.Random rng)
      : x = rng.nextDouble(),
        y = rng.nextDouble(),
        dx = (rng.nextDouble() - 0.5) * 0.15,
        dy = (rng.nextDouble() - 0.5) * 0.1,
        radius = 1.0 + rng.nextDouble() * 2.5,
        color = _particleColors[rng.nextInt(_particleColors.length)],
        phaseOffset = rng.nextDouble() * 2 * math.pi;

  double x, y, dx, dy, radius, phaseOffset;
  Color color;

  static const _particleColors = [
    AppColors.electric,
    AppColors.cyan,
    AppColors.amber,
    AppColors.lime,
    AppColors.badgeBlue,
  ];
}

class _ParticlePainter extends CustomPainter {
  _ParticlePainter({
    required this.particles,
    required this.progress,
    required this.opacity,
  });

  final List<_Particle> particles;
  final double progress;
  final double opacity;

  @override
  void paint(Canvas canvas, Size size) {
    if (opacity <= 0) return;

    for (final p in particles) {
      final time = progress * 2 * math.pi;
      final px =
          ((p.x + p.dx * math.sin(time + p.phaseOffset)) % 1.0) * size.width;
      final py =
          ((p.y + p.dy * math.cos(time + p.phaseOffset * 0.7)) % 1.0) *
              size.height;

      // Twinkle
      final twinkle =
          0.3 + 0.7 * ((math.sin(time * 2 + p.phaseOffset) + 1) / 2);

      // Glow halo
      final glowPaint = Paint()
        ..shader = RadialGradient(
          colors: [
            p.color.withValues(alpha: 0.25 * opacity * twinkle),
            p.color.withValues(alpha: 0.0),
          ],
        ).createShader(
            Rect.fromCircle(center: Offset(px, py), radius: p.radius * 4));
      canvas.drawCircle(Offset(px, py), p.radius * 4, glowPaint);

      // Core
      final corePaint = Paint()
        ..color = p.color.withValues(alpha: 0.6 * opacity * twinkle);
      canvas.drawCircle(Offset(px, py), p.radius, corePaint);
    }
  }

  @override
  bool shouldRepaint(covariant _ParticlePainter oldDelegate) => true;
}

// ═══════════════════════════════════════════════════════════════════════════════
// SPLASH BADGE
// ═══════════════════════════════════════════════════════════════════════════════

class _SplashBadge extends StatelessWidget {
  const _SplashBadge({required this.label, required this.color});

  final String label;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.10),
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: color.withValues(alpha: 0.30)),
      ),
      child: Text(
        label.toUpperCase(),
        style: GoogleFonts.spaceMono(
          fontSize: 10,
          fontWeight: FontWeight.w700,
          letterSpacing: 1.3,
          color: color,
        ),
      ),
    );
  }
}

// ═══════════════════════════════════════════════════════════════════════════════
// ANIMATED CTA BUTTON
// ═══════════════════════════════════════════════════════════════════════════════

class _LaunchButton extends StatefulWidget {
  const _LaunchButton({required this.onPressed});

  final VoidCallback onPressed;

  @override
  State<_LaunchButton> createState() => _LaunchButtonState();
}

class _LaunchButtonState extends State<_LaunchButton>
    with SingleTickerProviderStateMixin {
  late final AnimationController _glow;

  @override
  void initState() {
    super.initState();
    _glow = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 1800),
    )..repeat(reverse: true);
  }

  @override
  void dispose() {
    _glow.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: _glow,
      builder: (context, child) {
        final glowAlpha = 0.15 + 0.20 * _glow.value;
        return Container(
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(16),
            boxShadow: [
              BoxShadow(
                color: AppColors.electric.withValues(alpha: glowAlpha),
                blurRadius: 28,
                spreadRadius: 2,
              ),
              BoxShadow(
                color: AppColors.cyan.withValues(alpha: glowAlpha * 0.5),
                blurRadius: 42,
                spreadRadius: 4,
              ),
            ],
          ),
          child: child,
        );
      },
      child: FilledButton.icon(
        onPressed: widget.onPressed,
        style: FilledButton.styleFrom(
          padding: const EdgeInsets.symmetric(horizontal: 32, vertical: 18),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
          ),
          backgroundColor: AppColors.electric,
          foregroundColor: AppColors.bg0,
          textStyle: GoogleFonts.spaceMono(
            fontSize: 15,
            fontWeight: FontWeight.w700,
            letterSpacing: 1.2,
          ),
        ),
        icon: const Icon(Icons.rocket_launch_rounded, size: 20),
        label: const Text('LAUNCH EXPLORER'),
      ),
    );
  }
}
