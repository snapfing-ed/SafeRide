import "package:flutter/material.dart";
import "package:firebase_core/firebase_core.dart";
import "core/theme/app_theme.dart";
import "presentation/screens/splash_screen.dart";
import "data/services/background_location_service.dart";
import "data/services/push_notification_service.dart";

final GlobalKey<NavigatorState> navigatorKey = GlobalKey<NavigatorState>();

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await Firebase.initializeApp();
  await BackgroundLocationService.initialize();
  await PushNotificationService.instance.initialize(navigatorKey);
  runApp(const SafeRideApp());
}

class SafeRideApp extends StatelessWidget {
  const SafeRideApp({super.key});
  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      navigatorKey: navigatorKey,
      title: "SafeRide",
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,
      home: const SplashScreen(),
    );
  }
}
