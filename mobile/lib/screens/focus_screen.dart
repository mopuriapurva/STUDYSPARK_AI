import 'dart:async';
import 'package:flutter/material.dart';
import '../core/api_client.dart';
import '../core/theme.dart';

class FocusScreen extends StatefulWidget {
  const FocusScreen({super.key});
  @override
  State<FocusScreen> createState() => _FocusScreenState();
}

class _FocusScreenState extends State<FocusScreen> {
  final _api = ApiClient();
  String _mode = 'POMODORO';
  int _plannedMinutes = 25;
  int _secondsLeft = 25 * 60;
  bool _running = false;
  bool _focusMode = false;
  int _distractions = 0;
  int? _activeSessionId;
  String _treeType = 'OAK';
  Timer? _timer;
  Map<String, dynamic>? _garden;

  @override
  void initState() {
    super.initState();
    _loadGarden();
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  Future<void> _loadGarden() async {
    try {
      final res = await _api.dio.get('/focus/garden');
      if (mounted) setState(() => _garden = Map<String, dynamic>.from(res.data));
    } catch (_) {}
  }

  void _switchMode(String next) {
    _pause();
    setState(() {
      _mode = next;
      final mins = next == 'POMODORO' ? _plannedMinutes : (next == 'SHORT_BREAK' ? 5 : 15);
      _secondsLeft = mins * 60;
    });
  }

  Future<void> _start() async {
    if (_activeSessionId == null && _mode == 'POMODORO') {
      final res = await _api.dio.post('/focus/start', data: {
        'sessionType': _mode,
        'plannedMinutes': _plannedMinutes,
        'treeType': _treeType,
      });
      _activeSessionId = res.data['id'];
    }
    setState(() => _running = true);
    _timer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (_secondsLeft <= 1) {
        _timer?.cancel();
        _complete(true);
      } else {
        setState(() => _secondsLeft--);
      }
    });
  }

  void _pause() {
    _timer?.cancel();
    setState(() => _running = false);
  }

  Future<void> _complete(bool completed) async {
    _timer?.cancel();
    setState(() => _running = false);
    if (_activeSessionId != null) {
      await _api.dio.post('/focus/$_activeSessionId/complete', data: {
        'actualMinutes': _plannedMinutes,
        'distractionsCount': _distractions,
        'completed': completed,
      });
      _activeSessionId = null;
      _distractions = 0;
      await _loadGarden();
    }
    final mins = _mode == 'POMODORO' ? _plannedMinutes : (_mode == 'SHORT_BREAK' ? 5 : 15);
    setState(() => _secondsLeft = mins * 60);
  }

  String get _treeStage {
    if (_mode != 'POMODORO') return 'Break Time';
    final progress = 1 - (_secondsLeft / (_plannedMinutes * 60));
    if (progress >= 0.9) return 'Mature Tree';
    if (progress >= 0.5) return 'Sapling';
    if (progress > 0.1) return 'Sprout';
    return 'Seed';
  }

  @override
  Widget build(BuildContext context) {
    final mm = (_secondsLeft ~/ 60).toString().padLeft(2, '0');
    final ss = (_secondsLeft % 60).toString().padLeft(2, '0');
    final unlocked = (_garden?['unlockedTreeTypes'] as List?)?.cast<String>() ?? ['OAK', 'PINE'];
    final sessions = (_garden?['sessions'] as List?) ?? [];

    if (_focusMode) {
      return Scaffold(
        backgroundColor: AppTheme.bgDark,
        body: SafeArea(
          child: Padding(
            padding: const EdgeInsets.all(24),
            child: Column(
              children: [
                Align(
                  alignment: Alignment.centerRight,
                  child: TextButton.icon(
                    onPressed: () => setState(() => _focusMode = false),
                    icon: const Icon(Icons.fullscreen_exit, color: Colors.white70),
                    label: const Text('Exit Focus Mode', style: TextStyle(color: Colors.white70)),
                  ),
                ),
                const Spacer(),
                const Icon(Icons.park, size: 72, color: AppTheme.success),
                const SizedBox(height: 10),
                Text('$_treeType • $_treeStage', style: const TextStyle(color: AppTheme.success, fontSize: 15, fontWeight: FontWeight.w600)),
                const SizedBox(height: 24),
                Text('$mm:$ss', style: const TextStyle(fontSize: 72, fontWeight: FontWeight.bold, color: Colors.white)),
                const SizedBox(height: 28),
                Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    if (!_running)
                      ElevatedButton.icon(onPressed: _start, icon: const Icon(Icons.play_arrow), label: const Text('Start'))
                    else
                      ElevatedButton.icon(onPressed: _pause, icon: const Icon(Icons.pause), label: const Text('Pause')),
                    if (_running) ...[
                      const SizedBox(width: 12),
                      OutlinedButton.icon(
                        onPressed: () => setState(() => _distractions++),
                        icon: const Icon(Icons.warning_amber_rounded, color: AppTheme.warning),
                        label: Text('$_distractions', style: const TextStyle(color: Colors.white)),
                      ),
                    ],
                  ],
                ),
                const Spacer(),
                if (_activeSessionId != null)
                  TextButton(
                    onPressed: () => _complete(true),
                    child: const Text('Finish & Plant Tree Now', style: TextStyle(color: AppTheme.secondary)),
                  ),
              ],
            ),
          ),
        ),
      );
    }

    return Scaffold(
      appBar: AppBar(
        title: const Text('Focus & Pomodoro Garden'),
        actions: [
          IconButton(
            icon: const Icon(Icons.fullscreen),
            tooltip: 'Focus Mode',
            onPressed: () => setState(() => _focusMode = true),
          ),
        ],
      ),
      body: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              ChoiceChip(label: const Text('Focus'), selected: _mode == 'POMODORO', onSelected: (_) => _switchMode('POMODORO')),
              const SizedBox(width: 8),
              ChoiceChip(label: const Text('Short Break'), selected: _mode == 'SHORT_BREAK', onSelected: (_) => _switchMode('SHORT_BREAK')),
              const SizedBox(width: 8),
              ChoiceChip(label: const Text('Long Break'), selected: _mode == 'LONG_BREAK', onSelected: (_) => _switchMode('LONG_BREAK')),
            ],
          ),
          const SizedBox(height: 12),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(24),
              child: Column(
                children: [
                  const Icon(Icons.park, size: 56, color: AppTheme.success),
                  const SizedBox(height: 8),
                  Text('$_treeType • $_treeStage', style: const TextStyle(color: AppTheme.success, fontWeight: FontWeight.w600)),
                  const SizedBox(height: 16),
                  Text('$mm:$ss', style: const TextStyle(fontSize: 56, fontWeight: FontWeight.bold)),
                  if (_mode == 'POMODORO' && !_running) ...[
                    const SizedBox(height: 12),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        const Text('Duration: '),
                        DropdownButton<int>(
                          value: _plannedMinutes,
                          items: [15, 25, 45, 60, 90].map((m) => DropdownMenuItem(value: m, child: Text('$m min'))).toList(),
                          onChanged: (v) {
                            if (v != null) {
                              setState(() {
                                _plannedMinutes = v;
                                _secondsLeft = v * 60;
                              });
                            }
                          },
                        ),
                        const SizedBox(width: 16),
                        DropdownButton<String>(
                          value: unlocked.contains(_treeType) ? _treeType : 'OAK',
                          items: unlocked.map((t) => DropdownMenuItem(value: t, child: Text(t))).toList(),
                          onChanged: (v) {
                            if (v != null) setState(() => _treeType = v);
                          },
                        ),
                      ],
                    ),
                  ],
                  const SizedBox(height: 16),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      if (!_running)
                        ElevatedButton.icon(onPressed: _start, icon: const Icon(Icons.play_arrow), label: const Text('Start'))
                      else
                        ElevatedButton.icon(onPressed: _pause, icon: const Icon(Icons.pause), label: const Text('Pause')),
                      const SizedBox(width: 12),
                      OutlinedButton(
                        onPressed: () => _switchMode(_mode),
                        child: const Text('Reset'),
                      ),
                    ],
                  ),
                  const SizedBox(height: 8),
                  TextButton.icon(
                    onPressed: () => setState(() => _focusMode = true),
                    icon: const Icon(Icons.fullscreen),
                    label: const Text('Enter Focus Mode'),
                  ),
                  if (_activeSessionId != null)
                    TextButton(
                      onPressed: () => _complete(true),
                      child: const Text('Finish & Plant Tree Now'),
                    ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 20),
          const Text('Virtual Garden', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Row(
                mainAxisAlignment: MainAxisAlignment.spaceAround,
                children: [
                  Column(children: [Text('${_garden?['totalMinutes'] ?? 0}m', style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold)), const Text('Total Focus')]),
                  Column(children: [Text('${_garden?['completedTrees'] ?? 0}', style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold)), const Text('Trees Planted')]),
                ],
              ),
            ),
          ),
          if (sessions.isNotEmpty) ...[
            const SizedBox(height: 16),
            const Text('Recent Sessions', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
            const SizedBox(height: 8),
            ...sessions.take(5).map((s) => Card(
                  margin: const EdgeInsets.only(bottom: 6),
                  child: ListTile(
                    dense: true,
                    leading: const Icon(Icons.park_outlined, color: AppTheme.success),
                    title: Text('${s['treeType']} (${s['treeStage']})'),
                    trailing: Text('${s['actualMinutes']} min'),
                  ),
                )),
          ],
        ],
      ),
    );
  }
}
