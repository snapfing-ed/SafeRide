import 'package:flutter/material.dart';
import '../../data/models/auth_response.dart';
import '../../presentation/screens/home/home_screen.dart';
import '../../presentation/screens/customer/customer_shell_screen.dart';

class RoleRouter {
  RoleRouter._();

  static Widget homeFor(UserInfo user) {
    switch (user.role.toUpperCase()) {
      case 'RIDER':
        return const HomeScreen();
      case 'CUSTOMER':
        return const CustomerShellScreen();
      case 'ADMIN':
        return const _UnsupportedRoleScreen(role: 'ADMIN');
      default:
        return _UnsupportedRoleScreen(role: user.role);
    }
  }
}

class _UnsupportedRoleScreen extends StatelessWidget {
  final String role;
  const _UnsupportedRoleScreen({required this.role});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: Center(child: Text('No screen configured for role: $role')),
    );
  }
}
