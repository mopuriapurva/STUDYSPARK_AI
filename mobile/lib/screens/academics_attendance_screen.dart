import 'package:flutter/material.dart';
import '../core/api_client.dart';
import '../core/confirm_dialog.dart';
import '../core/theme.dart';

class AttendanceTrackerScreen extends StatefulWidget {
  const AttendanceTrackerScreen({super.key});
  @override
  State<AttendanceTrackerScreen> createState() => _AttendanceTrackerScreenState();
}

class _AttendanceTrackerScreenState extends State<AttendanceTrackerScreen> {
  final _api = ApiClient();
  List _summary = [];
  List _records = [];
  List _subjects = [];
  int? _selectedSubjectId;
  String _status = 'PRESENT';
  final _dateCtrl = TextEditingController(text: DateTime.now().toIso8601String().substring(0, 10));
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final res = await Future.wait([
        _api.dio.get('/attendance/summary'),
        _api.dio.get('/attendance'),
        _api.dio.get('/subjects'),
      ]);
      if (!mounted) return;
      setState(() {
        _summary = res[0].data;
        _records = res[1].data;
        _subjects = res[2].data;
        if (_selectedSubjectId == null && _subjects.isNotEmpty) {
          _selectedSubjectId = _subjects.first['id'] as int;
        }
      });
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _pickDate() async {
    final initial = DateTime.tryParse(_dateCtrl.text.trim()) ?? DateTime.now();
    final picked = await showDatePicker(
      context: context,
      initialDate: initial,
      firstDate: DateTime(2020),
      lastDate: DateTime(2035),
    );
    if (picked != null) {
      setState(() => _dateCtrl.text = picked.toIso8601String().substring(0, 10));
    }
  }

  Future<void> _addAttendance() async {
    if (_selectedSubjectId == null) return;
    await _api.dio.post('/attendance', data: {
      'subjectId': _selectedSubjectId,
      'recordDate': _dateCtrl.text.trim(),
      'status': _status,
    });
    _load();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Attendance Tracker')),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: _load,
              child: ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  Card(
                    child: Padding(
                      padding: const EdgeInsets.all(14),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const Text('Mark Attendance', style: TextStyle(fontWeight: FontWeight.bold)),
                          const SizedBox(height: 10),
                          if (_subjects.isEmpty)
                            const Text('Add subjects in Study Hub first.', style: TextStyle(color: Colors.grey, fontSize: 12))
                          else ...[
                            DropdownButtonFormField<int>(
                              initialValue: _selectedSubjectId,
                              decoration: const InputDecoration(labelText: 'Subject'),
                              items: _subjects
                                  .map((s) => DropdownMenuItem<int>(value: s['id'] as int, child: Text(s['name'])))
                                  .toList(),
                              onChanged: (v) => setState(() => _selectedSubjectId = v),
                            ),
                            const SizedBox(height: 10),
                            Row(
                              children: [
                                Expanded(
                                  child: TextField(
                                    controller: _dateCtrl,
                                    decoration: InputDecoration(
                                      labelText: 'Date',
                                      suffixIcon: IconButton(icon: const Icon(Icons.calendar_today, size: 18), onPressed: _pickDate),
                                    ),
                                  ),
                                ),
                                const SizedBox(width: 10),
                                Expanded(
                                  child: DropdownButtonFormField<String>(
                                    initialValue: _status,
                                    decoration: const InputDecoration(labelText: 'Status'),
                                    items: ['PRESENT', 'ABSENT', 'LATE', 'EXCUSED']
                                        .map((st) => DropdownMenuItem(value: st, child: Text(st)))
                                        .toList(),
                                    onChanged: (v) => setState(() => _status = v ?? 'PRESENT'),
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 12),
                            ElevatedButton(onPressed: _addAttendance, child: const Text('Save Attendance')),
                          ],
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(height: 16),
                  const Text('Subject Attendance Summary', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  if (_summary.isEmpty)
                    const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('No attendance summary yet.')))
                  else
                    ..._summary.map((s) {
                      final pct = (s['percentage'] as num).toDouble();
                      return Card(
                        margin: const EdgeInsets.only(bottom: 8),
                        child: ListTile(
                          title: Text(s['subjectName'], style: const TextStyle(fontWeight: FontWeight.w600)),
                          subtitle: Text('Present: ${s['present']} / ${s['total']}'),
                          trailing: Text(
                            '$pct%',
                            style: TextStyle(
                              fontWeight: FontWeight.bold,
                              color: pct < 75 ? AppTheme.error : AppTheme.success,
                            ),
                          ),
                        ),
                      );
                    }),
                  if (_records.isNotEmpty) ...[
                    const SizedBox(height: 16),
                    const Text('Recent Records', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                    const SizedBox(height: 8),
                    ..._records.take(15).map((r) => Card(
                          margin: const EdgeInsets.only(bottom: 6),
                          child: ListTile(
                            dense: true,
                            title: Text('${r['status']} • ${r['recordDate']}'),
                            trailing: IconButton(
                              icon: const Icon(Icons.delete_outline, color: Colors.red),
                              onPressed: () async {
                                if (!await confirmDelete(context, 'attendance record')) return;
                                await _api.dio.delete('/attendance/${r['id']}');
                                _load();
                              },
                            ),
                          ),
                        )),
                  ],
                ],
              ),
            ),
    );
  }
}

class AcademicMarksScreen extends StatefulWidget {
  const AcademicMarksScreen({super.key});
  @override
  State<AcademicMarksScreen> createState() => _AcademicMarksScreenState();
}

class _AcademicMarksScreenState extends State<AcademicMarksScreen> {
  final _api = ApiClient();
  List _records = [];
  final _titleCtrl = TextEditingController();
  final _scoreCtrl = TextEditingController();
  final _maxCtrl = TextEditingController(text: '100');
  String _type = 'EXAM';
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final res = await _api.dio.get('/academics/records');
      if (mounted) setState(() => _records = res.data);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _addRecord() async {
    final title = _titleCtrl.text.trim();
    final score = double.tryParse(_scoreCtrl.text.trim());
    final maxScore = double.tryParse(_maxCtrl.text.trim()) ?? 100.0;
    if (title.isEmpty || score == null) return;
    await _api.dio.post('/academics/records', data: {
      'title': title,
      'assessmentType': _type,
      'score': score,
      'maxScore': maxScore,
    });
    _titleCtrl.clear();
    _scoreCtrl.clear();
    _load();
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Academic Marks Tracker')),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: _load,
              child: ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  Card(
                    child: Padding(
                      padding: const EdgeInsets.all(14),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          const Text('Add Assessment Marks', style: TextStyle(fontWeight: FontWeight.bold)),
                          const SizedBox(height: 10),
                          TextField(controller: _titleCtrl, decoration: const InputDecoration(labelText: 'Assessment Title (e.g., Physics Midterm)')),
                          const SizedBox(height: 10),
                          DropdownButtonFormField<String>(
                            initialValue: _type,
                            decoration: const InputDecoration(labelText: 'Type'),
                            items: ['EXAM', 'QUIZ', 'ASSIGNMENT', 'PROJECT']
                                .map((t) => DropdownMenuItem(value: t, child: Text(t)))
                                .toList(),
                            onChanged: (v) => setState(() => _type = v ?? 'EXAM'),
                          ),
                          const SizedBox(height: 10),
                          Row(
                            children: [
                              Expanded(
                                child: TextField(
                                  controller: _scoreCtrl,
                                  keyboardType: const TextInputType.numberWithOptions(decimal: true),
                                  decoration: const InputDecoration(labelText: 'Score'),
                                ),
                              ),
                              const SizedBox(width: 10),
                              Expanded(
                                child: TextField(
                                  controller: _maxCtrl,
                                  keyboardType: const TextInputType.numberWithOptions(decimal: true),
                                  decoration: const InputDecoration(labelText: 'Max Score'),
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 12),
                          ElevatedButton(onPressed: _addRecord, child: const Text('Save Marks')),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(height: 16),
                  const Text('Recorded Marks', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  if (_records.isEmpty)
                    const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('No academic records yet.')))
                  else
                    ..._records.map((r) => Card(
                          margin: const EdgeInsets.only(bottom: 8),
                          child: ListTile(
                            title: Text(r['title'], style: const TextStyle(fontWeight: FontWeight.w600)),
                            subtitle: Text('${r['assessmentType']} • ${r['recordedDate']}'),
                            trailing: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Text(
                                  '${r['score']}/${r['maxScore']} (${r['percentage']}%)',
                                  style: const TextStyle(fontWeight: FontWeight.bold, color: AppTheme.primary),
                                ),
                                IconButton(
                                  icon: const Icon(Icons.delete_outline, color: Colors.red),
                                  onPressed: () async {
                                    if (!await confirmDelete(context, 'academic record')) return;
                                    await _api.dio.delete('/academics/records/${r['id']}');
                                    _load();
                                  },
                                ),
                              ],
                            ),
                          ),
                        )),
                ],
              ),
            ),
    );
  }
}
