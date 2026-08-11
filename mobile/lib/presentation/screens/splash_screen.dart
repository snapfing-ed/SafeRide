import 'package:flutter/material.dart';
import '../../core/theme/app_theme.dart';
import '../../core/routing/role_router.dart';
import '../../data/services/auth_service.dart';
import 'auth/login_screen.dart';

class SplashScreen extends StatefulWidget {
  const SplashScreen({super.key});

  @override
  State<SplashScreen> createState() => _SplashScreenState();
}

class _SplashScreenState extends State<SplashScreen>
    with SingleTickerProviderStateMixin {
  late final AnimationController _pulseController;
  final AuthService _authService = AuthService();

  @override
  void initState() {
    super.initState();
    _pulseController = AnimationController(
      vsync: this,
      duration: const Duration(seconds: 3),
    )..repeat(reverse: true);

    _resolveSessionAndNavigate();
  }

  Future<void> _resolveSessionAndNavigate() async {
    await Future.delayed(Duration.zero);
    if (!mounted) return;

    final stopwatch = Stopwatch()..start();

    // The ONLY place session validity is decided. Checks token expiry
    // locally and silently refreshes via the refresh token if needed —
    // a stored token string alone is never treated as "logged in."
    bool isValid = false;
    try {
      isValid = await _authService.hasValidSession().timeout(const Duration(seconds: 5));
    } catch (_) {
      isValid = false;
    }

    // Role-aware routing needs the cached user (saved at login/register
    // time) — a valid session alone doesn't tell us RIDER vs CUSTOMER.
    // If somehow no cached user exists despite a valid session (e.g. an
    // old install from before this cache existed), fall back to Login
    // rather than guessing a role.
    Widget destination = const LoginScreen();
    if (isValid) {
      final cachedUser = await _authService.getCachedUserInfo();
      if (cachedUser != null) {
        destination = RoleRouter.homeFor(cachedUser);
      }
    }

    final elapsed = stopwatch.elapsed;
    const minimumDisplayTime = Duration(milliseconds: 2000);
    if (elapsed < minimumDisplayTime) {
      await Future.delayed(minimumDisplayTime - elapsed);
    }

    if (!mounted) return;
    Navigator.of(context).pushReplacement(
      MaterialPageRoute(builder: (_) => destination),
    );
  }

  @override
  void dispose() {
    _pulseController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final Animation<double> pulseAnimation = Tween(begin: 1.0, end: 1.08).animate(
      CurvedAnimation(parent: _pulseController, curve: Curves.easeInOut),
    );
    final Animation<double> opacityAnimation = Tween(begin: 0.8, end: 1.0).animate(
      CurvedAnimation(parent: _pulseController, curve: Curves.easeInOut),
    );

    return Scaffold(
      body: Container(
        width: double.infinity,
        height: double.infinity,
        decoration: const BoxDecoration(gradient: AppColors.splashGradient),
        child: Stack(
          children: [
            Center(
              child: FadeTransition(
                opacity: opacityAnimation,
                child: ScaleTransition(
                  scale: pulseAnimation,
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Stack(
                        alignment: Alignment.center,
                        children: [
                          Container(
                            width: 160,
                            height: 160,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              border: Border.all(color: Colors.white.withValues(alpha: 0.1)),
                            ),
                          ),
                          Container(
                            width: 128,
                            height: 128,
                            decoration: BoxDecoration(
                              shape: BoxShape.circle,
                              border: Border.all(color: Colors.white.withValues(alpha: 0.2)),
                            ),
                          ),
                          const Icon(Icons.motorcycle, size: 100, color: Colors.white),
                          Positioned(
                            bottom: 0,
                            right: 0,
                            child: Container(
                              padding: const EdgeInsets.all(4),
                              decoration: const BoxDecoration(
                                color: AppColors.primaryContainer,
                                shape: BoxShape.circle,
                              ),
                              child: const Icon(Icons.verified_user, size: 24, color: Colors.white),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 24),
                      const Text(
                        'SafeRide',
                        style: TextStyle(
                          fontSize: 42,
                          fontWeight: FontWeight.w800,
                          color: Colors.white,
                          letterSpacing: -0.5,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ),
            Positioned(
              bottom: 64,
              left: 0,
              right: 0,
              child: Column(
                children: [
                  Text(
                    'Your Safety, Our Priority',
                    style: TextStyle(color: Colors.white.withValues(alpha: 0.7), fontSize: 16, letterSpacing: 0.5),
                  ),
                  const SizedBox(height: 24),
                  SizedBox(
                    width: 128,
                    height: 4,
                    child: ClipRRect(
                      borderRadius: BorderRadius.circular(2),
                      child: LinearProgressIndicator(
                        backgroundColor: Colors.white.withValues(alpha: 0.2),
                        valueColor: const AlwaysStoppedAnimation(Colors.white),
                      ),
                    ),
                  ),
                  const SizedBox(height: 16),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Icon(Icons.location_on, size: 18, color: Colors.white.withValues(alpha: 0.6)),
                      const SizedBox(width: 4),
                      Text(
                        'Africa',
                        style: TextStyle(
                          color: Colors.white.withValues(alpha: 0.6),
                          fontSize: 12,
                          fontWeight: FontWeight.w500,
                          letterSpacing: 1.5,
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}