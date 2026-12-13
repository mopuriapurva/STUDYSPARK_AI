import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../core/api_client.dart';
import '../core/confirm_dialog.dart';
import '../core/theme.dart';
import '../providers/auth_provider.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});
  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  final _api = ApiClient();
  Map<String, dynamic>? _dashboard;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final res = await _api.dio.get('/analytics/dashboard');
      setState(() => _dashboard = Map<String, dynamic>.from(res.data));
    } catch (_) {} finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final user = context.watch<AuthProvider>().user;
    final firstName = (user?['fullName'] ?? 'Student').toString().split(' ').first;

    return Scaffold(
      appBar: AppBar(
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('Hi, $firstName', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
            const Text('Plan Smart. Study Better.', style: TextStyle(fontSize: 12, color: Colors.grey)),
          ],
        ),
        actions: [
          IconButton(
            icon: const Icon(Icons.search),
            onPressed: () => showSearch(context: context, delegate: _GlobalSearchDelegate(_api)),
          ),
          IconButton(
            icon: const Icon(Icons.notifications_outlined),
            onPressed: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const NotificationsScreen())),
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: _load,
        child: _loading
            ? const Center(child: CircularProgressIndicator())
            : ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  // Metrics Grid
                  GridView.count(
                    crossAxisCount: 2,
                    shrinkWrap: true,
                    physics: const NeverScrollableScrollPhysics(),
                    crossAxisSpacing: 12,
                    mainAxisSpacing: 12,
                    childAspectRatio: 1.5,
                    children: [
                      _MetricCard('Productivity', '${_dashboard?['productivityScore'] ?? 0}%', Icons.emoji_events_outlined, AppTheme.primary),
                      _MetricCard('Daily Goal', '${_dashboard?['todayStudyMinutes'] ?? 0}/${_dashboard?['dailyGoalMinutes'] ?? 120}m', Icons.timer_outlined, AppTheme.success),
                      _MetricCard('Study Streak', '${_dashboard?['currentStreak'] ?? 0} Days', Icons.local_fire_department_outlined, AppTheme.warning),
                      _MetricCard('Tasks Done', '${_dashboard?['completedTasks'] ?? 0}/${_dashboard?['totalTasks'] ?? 0}', Icons.check_circle_outline, Colors.indigo),
                    ],
                  ),
                  const SizedBox(height: 16),

                  // Quick Actions
                  Row(
                    children: [
                      Expanded(
                        child: OutlinedButton.icon(
                          onPressed: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const CalendarExamsScreen())),
                          icon: const Icon(Icons.calendar_month),
                          label: const Text('Calendar & Exams'),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 20),

                  const Text("Today's Tasks", style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  if ((_dashboard?['todayTasks'] as List?)?.isEmpty ?? true)
                    const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('No pending tasks for today!')))
                  else
                    ...(_dashboard!['todayTasks'] as List).map((t) => Card(
                          margin: const EdgeInsets.only(bottom: 8),
                          child: ListTile(
                            title: Text(t['title']),
                            subtitle: Text('${t['category']} • ${t['priority']}'),
                            trailing: Chip(label: Text(t['status'], style: const TextStyle(fontSize: 11))),
                          ),
                        )),

                  const SizedBox(height: 16),
                  const Text("Today's Classes", style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  if ((_dashboard?['todayClasses'] as List?)?.isEmpty ?? true)
                    const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('No classes scheduled today.')))
                  else
                    ...(_dashboard!['todayClasses'] as List).map((c) => Card(
                          margin: const EdgeInsets.only(bottom: 8),
                          child: ListTile(
                            title: Text(c['title']),
                            subtitle: Text('${c['startTime']} - ${c['endTime']} ${c['room'] ?? ''}'),
                          ),
                        )),

                  const SizedBox(height: 16),
                  const Text("Upcoming Exams", style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  if ((_dashboard?['upcomingExams'] as List?)?.isEmpty ?? true)
                    const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('No upcoming exams added.')))
                  else
                    ...(_dashboard!['upcomingExams'] as List).map((ex) => Card(
                          margin: const EdgeInsets.only(bottom: 8),
                          child: ListTile(
                            title: Text(ex['title']),
                            subtitle: Text(ex['examDate']),
                            trailing: Text('${ex['readinessPercent']}% ready',
                                style: const TextStyle(color: AppTheme.primary, fontWeight: FontWeight.w600)),
                          ),
                        )),
                ],
              ),
      ),
    );
  }
}

class _MetricCard extends StatelessWidget {
  final String label;
  final String value;
  final IconData icon;
  final Color color;
  const _MetricCard(this.label, this.value, this.icon, this.color);

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(label, style: const TextStyle(fontSize: 12, color: Colors.grey)),
                Icon(icon, size: 18, color: color),
              ],
            ),
            Text(value, style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold)),
          ],
        ),
      ),
    );
  }
}

class NotificationsScreen extends StatefulWidget {
  const NotificationsScreen({super.key});
  @override
  State<NotificationsScreen> createState() => _NotificationsScreenState();
}

class _NotificationsScreenState extends State<NotificationsScreen> {
  final _api = ApiClient();
  List _items = [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await _api.dio.get('/notifications');
    setState(() => _items = res.data);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Notifications'),
        actions: [
          TextButton(
            onPressed: () async {
              await _api.dio.post('/notifications/read-all');
              _load();
            },
            child: const Text('Read All'),
          ),
        ],
      ),
      body: ListView.builder(
        padding: const EdgeInsets.all(16),
        itemCount: _items.length,
        itemBuilder: (_, i) {
          final n = _items[i];
          return Card(
            margin: const EdgeInsets.only(bottom: 8),
            child: ListTile(
              title: Text(n['title'], style: const TextStyle(fontWeight: FontWeight.w600)),
              subtitle: Text(n['message']),
              trailing: n['isRead'] == 0 ? const Icon(Icons.circle, size: 10, color: AppTheme.primary) : null,
            ),
          );
        },
      ),
    );
  }
}

class CalendarExamsScreen extends StatefulWidget {
  const CalendarExamsScreen({super.key});
  @override
  State<CalendarExamsScreen> createState() => _CalendarExamsScreenState();
}

class _CalendarExamsScreenState extends State<CalendarExamsScreen> {
  final _api = ApiClient();
  List _exams = [];
  final _titleCtrl = TextEditingController();
  final _dateCtrl = TextEditingController(text: DateTime.now().add(const Duration(days: 7)).toIso8601String().substring(0, 10));

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await _api.dio.get('/academics/exams');
    if (mounted) setState(() => _exams = res.data);
  }

  Future<void> _pickDate() async {
    final initial = DateTime.tryParse(_dateCtrl.text.trim()) ?? DateTime.now().add(const Duration(days: 7));
    final picked = await showDatePicker(
      context: context,
      initialDate: initial,
      firstDate: DateTime(2020),
      lastDate: DateTime(2035),
    );
    if (picked != null) {
      setState(() {
        _dateCtrl.text = picked.toIso8601String().substring(0, 10);
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Calendar & Exam Planner')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Card(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Column(
                children: [
                  TextField(controller: _titleCtrl, decoration: const InputDecoration(labelText: 'Exam Title')),
                  const SizedBox(height: 10),
                  TextField(
                    controller: _dateCtrl,
                    decoration: InputDecoration(
                      labelText: 'Exam Date (YYYY-MM-DD)',
                      suffixIcon: IconButton(
                        icon: const Icon(Icons.calendar_today),
                        tooltip: 'Pick Date',
                        onPressed: _pickDate,
                      ),
                    ),
                  ),
                  const SizedBox(height: 10),
                  ElevatedButton(
                    onPressed: () async {
                      if (_titleCtrl.text.trim().isEmpty) return;
                      await _api.dio.post('/academics/exams', data: {
                        'title': _titleCtrl.text.trim(),
                        'examDate': _dateCtrl.text.trim(),
                        'readinessPercent': 50,
                      });
                      _titleCtrl.clear();
                      _load();
                    },
                    child: const Text('Add Exam'),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 16),
          ..._exams.map((ex) => Card(
                margin: const EdgeInsets.only(bottom: 8),
                child: ListTile(
                  title: Text(ex['title']),
                  subtitle: Text('${ex['examDate']} • ${ex['readinessPercent']}% ready'),
                  trailing: IconButton(
                    icon: const Icon(Icons.delete_outline, color: Colors.red),
                    onPressed: () async {
                      if (!await confirmDelete(context, 'exam')) return;
                      await _api.dio.delete('/academics/exams/${ex['id']}');
                      _load();
                    },
                  ),
                ),
              )),
        ],
      ),
    );
  }
}

class _GlobalSearchDelegate extends SearchDelegate {
  final ApiClient api;
  _GlobalSearchDelegate(this.api);

  @override
  List<Widget>? buildActions(BuildContext context) => [IconButton(icon: const Icon(Icons.clear), onPressed: () => query = '')];

  @override
  Widget? buildLeading(BuildContext context) => IconButton(icon: const Icon(Icons.arrow_back), onPressed: () => close(context, null));

  @override
  Widget buildResults(BuildContext context) {
    if (query.trim().isEmpty) return const Center(child: Text('Enter a search term'));
    return FutureBuilder(
      future: api.dio.get('/analytics/search', queryParameters: {'q': query.trim()}),
      builder: (context, snapshot) {
        if (!snapshot.hasData) return const Center(child: CircularProgressIndicator());
        final data = snapshot.data!.data as Map;
        final tasks = data['tasks'] as List;
        final notes = data['notes'] as List;
        final subjects = data['subjects'] as List;
        return ListView(
          padding: const EdgeInsets.all(16),
          children: [
            Text('Tasks (${tasks.length})', style: const TextStyle(fontWeight: FontWeight.bold)),
            ...tasks.map((t) => ListTile(title: Text(t['title']))),
            Text('Notes (${notes.length})', style: const TextStyle(fontWeight: FontWeight.bold)),
            ...notes.map((n) => ListTile(title: Text(n['title']))),
            Text('Subjects (${subjects.length})', style: const TextStyle(fontWeight: FontWeight.bold)),
            ...subjects.map((s) => ListTile(title: Text(s['name']))),
          ],
        );
      },
    );
  }

  @override
  Widget buildSuggestions(BuildContext context) => const Center(child: Text('Search tasks, notes, and subjects'));
}
