import 'package:flutter/material.dart';
import '../core/api_client.dart';
import '../core/confirm_dialog.dart';
import '../core/theme.dart';

class TasksScreen extends StatefulWidget {
  const TasksScreen({super.key});
  @override
  State<TasksScreen> createState() => _TasksScreenState();
}

class _TasksScreenState extends State<TasksScreen> {
  final _api = ApiClient();
  List _tasks = [];
  String _filter = 'ALL';
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _loading = true);
    try {
      final params = <String, dynamic>{};
      if (_filter == 'TODO' || _filter == 'COMPLETED') params['status'] = _filter;
      if (_filter == 'OVERDUE') params['overdue'] = true;
      final res = await _api.dio.get('/tasks', queryParameters: params);
      setState(() => _tasks = res.data);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _toggle(Map task) async {
    final next = task['status'] == 'COMPLETED' ? 'TODO' : 'COMPLETED';
    await _api.dio.put('/tasks/${task['id']}', data: {
      'title': task['title'],
      'description': task['description'],
      'priority': task['priority'],
      'category': task['category'],
      'status': next,
      'dueDate': task['dueDate'],
    });
    _load();
  }

  void _openAddEdit([Map? task]) {
    final titleCtrl = TextEditingController(text: task?['title'] ?? '');
    final descCtrl = TextEditingController(text: task?['description'] ?? '');
    final dueDateCtrl = TextEditingController(text: task?['dueDate'] ?? '');
    String priority = task?['priority'] ?? 'MEDIUM';
    String category = task?['category'] ?? 'TASK';
    final formKey = GlobalKey<FormState>();

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheet) => Padding(
          padding: EdgeInsets.fromLTRB(20, 20, 20, MediaQuery.of(ctx).viewInsets.bottom + 20),
          child: SingleChildScrollView(
            child: Form(
              key: formKey,
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Text(task == null ? 'Add Task' : 'Edit Task', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 12),
                  TextFormField(
                    controller: titleCtrl,
                    decoration: const InputDecoration(labelText: 'Title'),
                    validator: (v) => (v == null || v.trim().isEmpty) ? 'Title is required' : null,
                  ),
                  const SizedBox(height: 10),
                  TextFormField(controller: descCtrl, decoration: const InputDecoration(labelText: 'Description')),
                  const SizedBox(height: 10),
                  DropdownButtonFormField<String>(
                    initialValue: priority,
                    items: ['LOW', 'MEDIUM', 'HIGH', 'URGENT'].map((p) => DropdownMenuItem(value: p, child: Text(p))).toList(),
                    onChanged: (v) => priority = v ?? 'MEDIUM',
                    decoration: const InputDecoration(labelText: 'Priority'),
                  ),
                  const SizedBox(height: 10),
                  DropdownButtonFormField<String>(
                    initialValue: category,
                    items: ['TASK', 'ASSIGNMENT', 'PROJECT', 'EXAM_PREP'].map((c) => DropdownMenuItem(value: c, child: Text(c))).toList(),
                    onChanged: (v) => category = v ?? 'TASK',
                    decoration: const InputDecoration(labelText: 'Category'),
                  ),
                  const SizedBox(height: 10),
                  TextFormField(
                    controller: dueDateCtrl,
                    decoration: InputDecoration(
                      labelText: 'Due Date (YYYY-MM-DD)',
                      suffixIcon: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          if (dueDateCtrl.text.isNotEmpty)
                            IconButton(
                              icon: const Icon(Icons.clear, size: 18),
                              onPressed: () => setSheet(() => dueDateCtrl.clear()),
                            ),
                          IconButton(
                            icon: const Icon(Icons.calendar_today),
                            tooltip: 'Pick Due Date',
                            onPressed: () async {
                              final initial = DateTime.tryParse(dueDateCtrl.text.trim()) ?? DateTime.now();
                              final picked = await showDatePicker(
                                context: ctx,
                                initialDate: initial,
                                firstDate: DateTime(2020),
                                lastDate: DateTime(2035),
                              );
                              if (picked != null) {
                                setSheet(() {
                                  dueDateCtrl.text = picked.toIso8601String().substring(0, 10);
                                });
                              }
                            },
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(height: 16),
                  ElevatedButton(
                    onPressed: () async {
                      if (!formKey.currentState!.validate()) return;
                      final due = dueDateCtrl.text.trim();
                      final payload = {
                        'title': titleCtrl.text.trim(),
                        'description': descCtrl.text.trim(),
                        'priority': priority,
                        'category': category,
                        'status': task?['status'] ?? 'TODO',
                        'dueDate': due.isEmpty ? null : due,
                      };
                      if (task == null) {
                        await _api.dio.post('/tasks', data: payload);
                      } else {
                        await _api.dio.put('/tasks/${task['id']}', data: payload);
                      }
                      if (ctx.mounted) Navigator.pop(ctx);
                      _load();
                    },
                    child: const Text('Save Task'),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Tasks & Assignments')),
      floatingActionButton: FloatingActionButton(
        onPressed: () => _openAddEdit(),
        backgroundColor: AppTheme.primary,
        foregroundColor: Colors.white,
        child: const Icon(Icons.add),
      ),
      body: Column(
        children: [
          SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
            child: Row(
              children: ['ALL', 'TODO', 'COMPLETED', 'OVERDUE'].map((f) => Padding(
                padding: const EdgeInsets.only(right: 8),
                child: ChoiceChip(
                  label: Text(f),
                  selected: _filter == f,
                  onSelected: (_) {
                    setState(() => _filter = f);
                    _load();
                  },
                ),
              )).toList(),
            ),
          ),
          Expanded(
            child: _loading
                ? const Center(child: CircularProgressIndicator())
                : RefreshIndicator(
                    onRefresh: _load,
                    child: ListView.builder(
                      padding: const EdgeInsets.all(16),
                      itemCount: _tasks.length,
                      itemBuilder: (_, i) {
                        final t = _tasks[i];
                        final done = t['status'] == 'COMPLETED';
                        return Card(
                          margin: const EdgeInsets.only(bottom: 10),
                          child: ListTile(
                            leading: IconButton(
                              icon: Icon(done ? Icons.check_circle : Icons.radio_button_unchecked,
                                  color: done ? AppTheme.success : AppTheme.primary),
                              onPressed: () => _toggle(t),
                            ),
                            title: Text(t['title'], style: TextStyle(decoration: done ? TextDecoration.lineThrough : null)),
                            subtitle: Text(
                              '${t['category']} • ${t['priority']}${t['dueDate'] != null && t['dueDate'].toString().isNotEmpty ? ' • Due ${t['dueDate']}' : ''}',
                            ),
                            onTap: () => _openAddEdit(t),
                            trailing: IconButton(
                              icon: const Icon(Icons.delete_outline, color: Colors.red),
                              onPressed: () async {
                                if (!await confirmDelete(context, 'task')) return;
                                await _api.dio.delete('/tasks/${t['id']}');
                                _load();
                              },
                            ),
                          ),
                        );
                      },
                    ),
                  ),
          ),
        ],
      ),
    );
  }
}
