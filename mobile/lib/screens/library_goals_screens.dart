import 'package:dio/dio.dart';
import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import '../core/api_client.dart';
import '../core/confirm_dialog.dart';
import '../core/theme.dart';

class LibraryScreen extends StatefulWidget {
  const LibraryScreen({super.key});
  @override
  State<LibraryScreen> createState() => _LibraryScreenState();
}

class _LibraryScreenState extends State<LibraryScreen> {
  final _api = ApiClient();
  List _docs = [];
  bool _loading = true;
  bool _uploading = false;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() { _loading = true; _error = null; });
    try {
      final res = await _api.dio.get('/files');
      if (mounted) setState(() => _docs = res.data);
    } catch (e) {
      if (mounted) setState(() => _error = ApiClient.parseError(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _upload() async {
    final result = await FilePicker.platform.pickFiles(
      type: FileType.custom,
      allowedExtensions: ['pdf', 'png', 'jpg', 'jpeg', 'txt'],
      withData: true,
    );
    if (result == null || result.files.isEmpty) return;
    final file = result.files.first;
    setState(() { _uploading = true; _error = null; });
    try {
      final multipart = file.bytes != null
          ? MultipartFile.fromBytes(file.bytes!, filename: file.name)
          : await MultipartFile.fromFile(file.path!, filename: file.name);
      final formData = FormData.fromMap({'file': multipart});
      await _api.dio.post('/files/upload', data: formData);
      await _load();
    } catch (e) {
      if (mounted) setState(() => _error = ApiClient.parseError(e));
    } finally {
      if (mounted) setState(() => _uploading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Document Library'),
        actions: [
          IconButton(
            icon: _uploading ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2)) : const Icon(Icons.upload_file),
            tooltip: 'Upload File',
            onPressed: _uploading ? null : _upload,
          ),
        ],
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _uploading ? null : _upload,
        backgroundColor: AppTheme.primary,
        foregroundColor: Colors.white,
        icon: const Icon(Icons.upload_file),
        label: Text(_uploading ? 'Uploading...' : 'Upload PDF / File'),
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: _load,
              child: ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  if (_error != null) ...[
                    Text(_error!, style: const TextStyle(color: AppTheme.error)),
                    const SizedBox(height: 10),
                  ],
                  if (_docs.isEmpty)
                    const Card(child: Padding(padding: EdgeInsets.all(20), child: Text('No documents uploaded yet. Tap Upload to add a PDF or study file.')))
                  else
                    ..._docs.map((doc) => Card(
                          margin: const EdgeInsets.only(bottom: 10),
                          child: ListTile(
                            leading: Icon(
                              doc['contentType'] == 'application/pdf' ? Icons.picture_as_pdf : Icons.insert_drive_file_outlined,
                              color: AppTheme.primary,
                            ),
                            title: Text(doc['originalName'], style: const TextStyle(fontWeight: FontWeight.w600)),
                            subtitle: Text(
                              doc['pageCount'] != null && doc['pageCount'] > 0
                                  ? '${doc['pageCount']} pages'
                                  : '${((doc['fileSize'] ?? 0) / 1024).round()} KB',
                            ),
                            trailing: IconButton(
                              icon: const Icon(Icons.delete_outline, color: Colors.red),
                              onPressed: () async {
                                if (!await confirmDelete(context, 'document')) return;
                                await _api.dio.delete('/files/${doc['id']}');
                                _load();
                              },
                            ),
                          ),
                        )),
                ],
              ),
            ),
    );
  }
}

class GoalsScreen extends StatefulWidget {
  const GoalsScreen({super.key});
  @override
  State<GoalsScreen> createState() => _GoalsScreenState();
}

class _GoalsScreenState extends State<GoalsScreen> {
  final _api = ApiClient();
  List _goals = [];
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final res = await _api.dio.get('/goals');
      if (mounted) setState(() => _goals = res.data);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  void _openAddGoal() {
    final titleCtrl = TextEditingController();
    final targetCtrl = TextEditingController(text: '5');
    String goalType = 'DAILY';
    String unit = 'TASKS';

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheet) => Padding(
          padding: EdgeInsets.fromLTRB(20, 20, 20, MediaQuery.of(ctx).viewInsets.bottom + 20),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              const Text('Add Study Goal', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
              const SizedBox(height: 12),
              TextField(controller: titleCtrl, decoration: const InputDecoration(labelText: 'Goal Title')),
              const SizedBox(height: 10),
              DropdownButtonFormField<String>(
                initialValue: goalType,
                decoration: const InputDecoration(labelText: 'Frequency'),
                items: ['DAILY', 'WEEKLY', 'MONTHLY'].map((t) => DropdownMenuItem(value: t, child: Text(t))).toList(),
                onChanged: (v) => setSheet(() => goalType = v ?? 'DAILY'),
              ),
              const SizedBox(height: 10),
              Row(
                children: [
                  Expanded(
                    child: TextField(
                      controller: targetCtrl,
                      keyboardType: TextInputType.number,
                      decoration: const InputDecoration(labelText: 'Target'),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: DropdownButtonFormField<String>(
                      initialValue: unit,
                      decoration: const InputDecoration(labelText: 'Unit'),
                      items: ['TASKS', 'MINUTES', 'PAGES'].map((u) => DropdownMenuItem(value: u, child: Text(u))).toList(),
                      onChanged: (v) => setSheet(() => unit = v ?? 'TASKS'),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 16),
              ElevatedButton(
                onPressed: () async {
                  if (titleCtrl.text.trim().isEmpty) return;
                  await _api.dio.post('/goals', data: {
                    'title': titleCtrl.text.trim(),
                    'goalType': goalType,
                    'targetValue': int.tryParse(targetCtrl.text.trim()) ?? 5,
                    'unit': unit,
                  });
                  if (ctx.mounted) Navigator.pop(ctx);
                  _load();
                },
                child: const Text('Save Goal'),
              ),
            ],
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Study Goals')),
      floatingActionButton: FloatingActionButton(
        onPressed: _openAddGoal,
        backgroundColor: AppTheme.primary,
        foregroundColor: Colors.white,
        child: const Icon(Icons.add),
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: _load,
              child: _goals.isEmpty
                  ? const Center(child: Text('No study goals yet. Tap + to create one!'))
                  : ListView.builder(
                      padding: const EdgeInsets.all(16),
                      itemCount: _goals.length,
                      itemBuilder: (_, i) {
                        final g = _goals[i];
                        final curr = (g['currentValue'] ?? 0) as int;
                        final target = ((g['targetValue'] ?? 1) as int).clamp(1, 100000);
                        final pct = (curr / target).clamp(0.0, 1.0);
                        return Card(
                          margin: const EdgeInsets.only(bottom: 10),
                          child: Padding(
                            padding: const EdgeInsets.all(14),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Row(
                                  children: [
                                    Expanded(child: Text(g['title'], style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15))),
                                    IconButton(
                                      icon: const Icon(Icons.delete_outline, color: Colors.red, size: 20),
                                      onPressed: () async {
                                        if (!await confirmDelete(context, 'goal')) return;
                                        await _api.dio.delete('/goals/${g['id']}');
                                        _load();
                                      },
                                    ),
                                  ],
                                ),
                                Text('${g['goalType']} • $curr / $target ${g['unit']}', style: const TextStyle(fontSize: 12, color: Colors.grey)),
                                const SizedBox(height: 8),
                                LinearProgressIndicator(value: pct),
                                const SizedBox(height: 8),
                                Row(
                                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                  children: [
                                    Text('${(pct * 100).round()}%', style: const TextStyle(color: AppTheme.primary, fontWeight: FontWeight.bold, fontSize: 12)),
                                    OutlinedButton(
                                      onPressed: () async {
                                        await _api.dio.patch('/goals/${g['id']}/progress', data: {'delta': 1});
                                        _load();
                                      },
                                      child: const Text('+1 Progress'),
                                    ),
                                  ],
                                ),
                              ],
                            ),
                          ),
                        );
                      },
                    ),
            ),
    );
  }
}

class AchievementsScreen extends StatefulWidget {
  const AchievementsScreen({super.key});
  @override
  State<AchievementsScreen> createState() => _AchievementsScreenState();
}

class _AchievementsScreenState extends State<AchievementsScreen> {
  final _api = ApiClient();
  List _items = [];
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _api.dio.get('/users/achievements').then((res) {
      if (mounted) setState(() { _items = res.data; _loading = false; });
    }).catchError((_) {
      if (mounted) setState(() => _loading = false);
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Achievement Badges')),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : ListView.builder(
              padding: const EdgeInsets.all(16),
              itemCount: _items.length,
              itemBuilder: (_, i) {
                final a = _items[i];
                final unlocked = a['unlocked'] == true;
                return Card(
                  margin: const EdgeInsets.only(bottom: 10),
                  child: ListTile(
                    leading: CircleAvatar(
                      backgroundColor: unlocked ? AppTheme.primary.withValues(alpha: 0.15) : Colors.grey.shade200,
                      child: Icon(unlocked ? Icons.emoji_events : Icons.lock_outline, color: unlocked ? AppTheme.primary : Colors.grey),
                    ),
                    title: Text('${a['title']} (+${a['xpReward']} XP)', style: TextStyle(fontWeight: FontWeight.w600, color: unlocked ? null : Colors.grey)),
                    subtitle: Text(a['description'], style: const TextStyle(fontSize: 12)),
                    trailing: unlocked ? const Icon(Icons.check_circle, color: AppTheme.success) : null,
                  ),
                );
              },
            ),
    );
  }
}
