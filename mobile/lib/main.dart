import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'core/i18n.dart';
import 'core/theme.dart';
import 'providers/auth_provider.dart';
import 'screens/auth_screens.dart';
import 'screens/focus_screen.dart';
import 'screens/home_screen.dart';
import 'screens/progress_profile_screen.dart';
import 'screens/study_screen.dart';
import 'screens/tasks_screen.dart';

void main() {
  runApp(
    ChangeNotifierProvider(
      create: (_) => AuthProvider(),
      child: const StudySparkApp(),
    ),
  );
}

class StudySparkApp extends StatelessWidget {
  const StudySparkApp({super.key});

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthProvider>();
    return MaterialApp(
      title: 'StudySpark',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.lightTheme,
      darkTheme: AppTheme.darkTheme,
      themeMode: auth.themeMode,
      initialRoute: '/',
      routes: {
        '/': (_) => const SplashScreen(),
        '/onboarding': (_) => const OnboardingScreen(),
        '/login': (_) => const LoginScreen(),
        '/signup': (_) => const SignupScreen(),
        '/forgot-password': (_) => const ForgotPasswordScreen(),
        '/main': (_) => const MainShell(),
      },
    );
  }
}

class MainShell extends StatefulWidget {
  const MainShell({super.key});
  @override
  State<MainShell> createState() => _MainShellState();
}

class _MainShellState extends State<MainShell> {
  int _index = 0;

  final List<Widget> _pages = const [
    HomeScreen(),
    TasksScreen(),
    StudyScreen(),
    FocusScreen(),
    ProgressProfileScreen(),
  ];

  @override
  Widget build(BuildContext context) {
    final lang = context.watch<AuthProvider>().language;
    return Scaffold(
      body: IndexedStack(index: _index, children: _pages),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _index,
        onDestinationSelected: (i) => setState(() => _index = i),
        destinations: [
          NavigationDestination(icon: const Icon(Icons.home_outlined), selectedIcon: const Icon(Icons.home), label: AppStrings.t(lang, 'home')),
          NavigationDestination(icon: const Icon(Icons.check_box_outlined), selectedIcon: const Icon(Icons.check_box), label: AppStrings.t(lang, 'tasks')),
          NavigationDestination(icon: const Icon(Icons.menu_book_outlined), selectedIcon: const Icon(Icons.menu_book), label: AppStrings.t(lang, 'study')),
          NavigationDestination(icon: const Icon(Icons.timer_outlined), selectedIcon: const Icon(Icons.timer), label: AppStrings.t(lang, 'focus')),
          NavigationDestination(icon: const Icon(Icons.bar_chart_outlined), selectedIcon: const Icon(Icons.bar_chart), label: AppStrings.t(lang, 'progress')),
        ],
      ),
    );
  }
}
