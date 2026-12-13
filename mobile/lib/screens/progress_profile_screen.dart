import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../core/api_client.dart';
import '../core/theme.dart';
import '../providers/auth_provider.dart';
import 'academics_attendance_screen.dart';
import 'library_goals_screens.dart';

class ProgressProfileScreen extends StatefulWidget {
  const ProgressProfileScreen({super.key});
  @override
  State<ProgressProfileScreen> createState() => _ProgressProfileScreenState();
}

class _ProgressProfileScreenState extends State<ProgressProfileScreen> {
  final _api = ApiClient();
  Map<String, dynamic>? _perf;
  List _leaderboard = [];
  List _goals = [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    try {
      final results = await Future.wait([
        _api.dio.get('/analytics/performance'),
        _api.dio.get('/users/leaderboard'),
        _api.dio.get('/goals'),
      ]);
      if (!mounted) return;
      setState(() {
        _perf = Map<String, dynamic>.from(results[0].data);
        _leaderboard = results[1].data;
        _goals = results[2].data;
      });
    } catch (_) {}
  }

  void _openEditProfile(AuthProvider auth) {
    final user = auth.user;
    final nameCtrl = TextEditingController(text: user?['fullName'] ?? '');
    final instCtrl = TextEditingController(text: user?['institution'] ?? '');
    final gradeCtrl = TextEditingController(text: user?['gradeOrSemester'] ?? '');
    final examCtrl = TextEditingController(text: user?['targetExam'] ?? '');
    final goalCtrl = TextEditingController(text: (user?['dailyStudyGoalMinutes'] ?? 120).toString());
    final bioCtrl = TextEditingController(text: user?['bio'] ?? '');
    bool saving = false;

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheet) => Padding(
          padding: EdgeInsets.fromLTRB(20, 20, 20, MediaQuery.of(ctx).viewInsets.bottom + 20),
          child: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                const Text('Edit Profile', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
                const SizedBox(height: 12),
                TextField(controller: nameCtrl, decoration: const InputDecoration(labelText: 'Full Name')),
                const SizedBox(height: 10),
                TextField(controller: instCtrl, decoration: const InputDecoration(labelText: 'Institution')),
                const SizedBox(height: 10),
                TextField(controller: gradeCtrl, decoration: const InputDecoration(labelText: 'Grade / Semester')),
                const SizedBox(height: 10),
                TextField(controller: examCtrl, decoration: const InputDecoration(labelText: 'Target Exam')),
                const SizedBox(height: 10),
                TextField(controller: goalCtrl, keyboardType: TextInputType.number, decoration: const InputDecoration(labelText: 'Daily Study Goal (minutes)')),
                const SizedBox(height: 10),
                TextField(controller: bioCtrl, maxLines: 2, decoration: const InputDecoration(labelText: 'Bio')),
                const SizedBox(height: 16),
                ElevatedButton(
                  onPressed: saving
                      ? null
                      : () async {
                          setSheet(() => saving = true);
                          try {
                            await _api.dio.put('/users/me', data: {
                              'fullName': nameCtrl.text.trim(),
                              'institution': instCtrl.text.trim(),
                              'gradeOrSemester': gradeCtrl.text.trim(),
                              'targetExam': examCtrl.text.trim(),
                              'dailyStudyGoalMinutes': int.tryParse(goalCtrl.text.trim()) ?? 120,
                              'bio': bioCtrl.text.trim(),
                            });
                            await auth.refreshProfile();
                            if (ctx.mounted) Navigator.pop(ctx);
                          } finally {
                            if (ctx.mounted) setSheet(() => saving = false);
                          }
                        },
                  child: Text(saving ? 'Saving...' : 'Save Changes'),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthProvider>();
    final user = auth.user;

    return Scaffold(
      appBar: AppBar(
        title: const Text('Progress & Profile'),
        actions: [
          IconButton(
            icon: Icon(auth.themeMode == ThemeMode.dark ? Icons.light_mode : Icons.dark_mode),
            onPressed: () => auth.toggleTheme(),
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            // Profile Card
            Card(
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Row(
                  children: [
                    CircleAvatar(
                      radius: 28,
                      backgroundColor: AppTheme.primary,
                      child: Text(
                        (user?['fullName'] ?? 'S').toString().substring(0, 1).toUpperCase(),
                        style: const TextStyle(color: Colors.white, fontSize: 22, fontWeight: FontWeight.bold),
                      ),
                    ),
                    const SizedBox(width: 14),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(user?['fullName'] ?? 'Student', style: const TextStyle(fontSize: 17, fontWeight: FontWeight.bold)),
                          Text(user?['email'] ?? '', style: const TextStyle(color: Colors.grey, fontSize: 12)),
                          const SizedBox(height: 4),
                          Text('Level ${user?['level'] ?? 1} • ${user?['xpPoints'] ?? 0} XP • ${user?['currentStreak'] ?? 0}d Streak',
                              style: const TextStyle(color: AppTheme.primary, fontSize: 12, fontWeight: FontWeight.w600)),
                        ],
                      ),
                    ),
                    IconButton(
                      icon: const Icon(Icons.edit_outlined, color: AppTheme.primary),
                      tooltip: 'Edit Profile',
                      onPressed: () => _openEditProfile(auth),
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 16),

            // Analytics Summary
            Card(
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceAround,
                  children: [
                    Column(children: [Text('${_perf?['totalStudyHours'] ?? 0}h', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)), const Text('Study Hours', style: TextStyle(fontSize: 12))]),
                    Column(children: [Text('${_perf?['averageQuizScore'] ?? 0}%', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)), const Text('Avg Quiz', style: TextStyle(fontSize: 12))]),
                    Column(children: [Text('${_goals.length}', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)), const Text('Goals', style: TextStyle(fontSize: 12))]),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 16),

            // Attendance & Academic Marks
            Card(
              margin: const EdgeInsets.only(bottom: 8),
              child: ListTile(
                leading: const Icon(Icons.fact_check_outlined, color: AppTheme.primary),
                title: const Text('Attendance Tracker', style: TextStyle(fontWeight: FontWeight.w600)),
                subtitle: const Text('Mark attendance & view subject percentages'),
                trailing: const Icon(Icons.chevron_right),
                onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const AttendanceTrackerScreen())),
              ),
            ),
            Card(
              margin: const EdgeInsets.only(bottom: 8),
              child: ListTile(
                leading: const Icon(Icons.grade_outlined, color: AppTheme.primary),
                title: const Text('Academic Marks Tracker', style: TextStyle(fontWeight: FontWeight.w600)),
                subtitle: const Text('Track exam, quiz & assignment scores'),
                trailing: const Icon(Icons.chevron_right),
                onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const AcademicMarksScreen())),
              ),
            ),
            Card(
              margin: const EdgeInsets.only(bottom: 8),
              child: ListTile(
                leading: const Icon(Icons.flag_outlined, color: AppTheme.primary),
                title: const Text('Study Goals', style: TextStyle(fontWeight: FontWeight.w600)),
                subtitle: const Text('Create daily/weekly/monthly goals & track progress'),
                trailing: const Icon(Icons.chevron_right),
                onTap: () async {
                  await Navigator.push(context, MaterialPageRoute(builder: (_) => const GoalsScreen()));
                  _load();
                },
              ),
            ),
            Card(
              margin: const EdgeInsets.only(bottom: 16),
              child: ListTile(
                leading: const Icon(Icons.emoji_events_outlined, color: AppTheme.warning),
                title: const Text('Achievement Badges', style: TextStyle(fontWeight: FontWeight.w600)),
                subtitle: const Text('View unlocked badges & XP rewards'),
                trailing: const Icon(Icons.chevron_right),
                onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const AchievementsScreen())),
              ),
            ),

            // Language Switcher
            Card(
              child: ListTile(
                leading: const Icon(Icons.language),
                title: const Text('Language'),
                trailing: DropdownButton<String>(
                  value: auth.language,
                  underline: const SizedBox(),
                  items: const [
                    DropdownMenuItem(value: 'en', child: Text('English')),
                    DropdownMenuItem(value: 'te', child: Text('తెలుగు')),
                    DropdownMenuItem(value: 'hi', child: Text('हिंदी')),
                  ],
                  onChanged: (v) {
                    if (v != null) auth.setLanguage(v);
                  },
                ),
              ),
            ),
            const SizedBox(height: 16),

            // Leaderboard
            const Text('Leaderboard', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
            const SizedBox(height: 8),
            ..._leaderboard.take(5).map((u) => Card(
                  margin: const EdgeInsets.only(bottom: 6),
                  child: ListTile(
                    leading: Text('#${u['rank']}', style: const TextStyle(fontWeight: FontWeight.bold)),
                    title: Text(u['fullName']),
                    trailing: Text('${u['xpPoints']} XP', style: const TextStyle(color: AppTheme.primary, fontWeight: FontWeight.w600)),
                  ),
                )),
            const SizedBox(height: 20),

            OutlinedButton.icon(
              onPressed: () async {
                await auth.logout();
                if (!mounted) return;
                Navigator.pushNamedAndRemoveUntil(context, '/login', (_) => false);
              },
              icon: const Icon(Icons.logout, color: AppTheme.error),
              label: const Text('Logout', style: TextStyle(color: AppTheme.error)),
            ),
          ],
        ),
      ),
    );
  }
}
