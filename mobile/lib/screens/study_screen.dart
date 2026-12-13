import 'package:flutter/material.dart';
import '../core/api_client.dart';
import '../core/confirm_dialog.dart';
import '../core/theme.dart';
import 'ai_suite_screen.dart';
import 'library_goals_screens.dart';
import 'study_groups_screen.dart';

class StudyScreen extends StatelessWidget {
  const StudyScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Study Hub')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          _HubTile(
            title: 'AI Study Suite',
            subtitle: 'Doubt Solver, Quiz & Mock Test Generator, Chat with PDF, AI Assistant',
            icon: Icons.auto_awesome,
            color: AppTheme.primary,
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const AiSuiteScreen())),
          ),
          _HubTile(
            title: 'Notes & Knowledge Base',
            subtitle: 'Create, pin, search & organize study notes',
            icon: Icons.note_alt_outlined,
            color: Colors.indigo,
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const NotesScreen())),
          ),
          _HubTile(
            title: 'Subjects & Syllabus',
            subtitle: 'Manage subjects, chapters & syllabus topic completion',
            icon: Icons.menu_book_outlined,
            color: Colors.teal,
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const SubjectsScreen())),
          ),
          _HubTile(
            title: 'Weekly Timetable',
            subtitle: 'Add classes by day & time and view weekly schedule',
            icon: Icons.schedule,
            color: Colors.orange,
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const TimetableScreen())),
          ),
          _HubTile(
            title: 'Flashcards (Spaced Repetition)',
            subtitle: 'Create decks, add cards, flip & study with SM-2 intervals',
            icon: Icons.style_outlined,
            color: Colors.purple,
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const FlashcardsScreen())),
          ),
          _HubTile(
            title: 'Quizzes & Mock Tests',
            subtitle: 'Take timed quizzes and review incorrect answers',
            icon: Icons.quiz_outlined,
            color: Colors.pink,
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const QuizzesScreen())),
          ),
          _HubTile(
            title: 'Study Groups & Collaboration',
            subtitle: 'Create or join groups, share notes & discuss doubts',
            icon: Icons.groups_outlined,
            color: Colors.blue,
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const StudyGroupsScreen())),
          ),
          _HubTile(
            title: 'Document Library',
            subtitle: 'Upload PDFs and study files for Chat with PDF',
            icon: Icons.folder_open_outlined,
            color: Colors.deepOrange,
            onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const LibraryScreen())),
          ),
        ],
      ),
    );
  }
}

class _HubTile extends StatelessWidget {
  final String title;
  final String subtitle;
  final IconData icon;
  final Color color;
  final VoidCallback onTap;
  const _HubTile({required this.title, required this.subtitle, required this.icon, required this.color, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: 12),
      child: ListTile(
        contentPadding: const EdgeInsets.all(14),
        leading: CircleAvatar(backgroundColor: color.withValues(alpha: 0.12), child: Icon(icon, color: color)),
        title: Text(title, style: const TextStyle(fontWeight: FontWeight.w600)),
        subtitle: Text(subtitle, style: const TextStyle(fontSize: 12)),
        trailing: const Icon(Icons.chevron_right),
        onTap: onTap,
      ),
    );
  }
}

class NotesScreen extends StatefulWidget {
  const NotesScreen({super.key});
  @override
  State<NotesScreen> createState() => _NotesScreenState();
}

class _NotesScreenState extends State<NotesScreen> {
  final _api = ApiClient();
  List _notes = [];
  String _search = '';
  bool _pinnedOnly = false;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final params = <String, dynamic>{};
    if (_pinnedOnly) params['pinned'] = true;
    if (_search.trim().isNotEmpty) params['search'] = _search.trim();
    final res = await _api.dio.get('/notes', queryParameters: params);
    if (mounted) setState(() => _notes = res.data);
  }

  void _openEditor([Map? note]) {
    final titleCtrl = TextEditingController(text: note?['title'] ?? '');
    final contentCtrl = TextEditingController(text: note?['content'] ?? '');
    final tagsCtrl = TextEditingController(text: note?['tags'] ?? '');
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      builder: (_) => Padding(
        padding: EdgeInsets.fromLTRB(20, 20, 20, MediaQuery.of(context).viewInsets.bottom + 20),
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text(note == null ? 'New Note' : 'Edit Note', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
              const SizedBox(height: 12),
              TextField(controller: titleCtrl, decoration: const InputDecoration(labelText: 'Title')),
              const SizedBox(height: 10),
              TextField(controller: contentCtrl, maxLines: 5, decoration: const InputDecoration(labelText: 'Content')),
              const SizedBox(height: 10),
              TextField(controller: tagsCtrl, decoration: const InputDecoration(labelText: 'Tags (comma-separated)')),
              const SizedBox(height: 14),
              ElevatedButton(
                onPressed: () async {
                  if (titleCtrl.text.trim().isEmpty) return;
                  final data = {
                    'title': titleCtrl.text.trim(),
                    'content': contentCtrl.text,
                    'tags': tagsCtrl.text.trim(),
                    'isPinned': note?['isPinned'] == 1,
                  };
                  if (note == null) {
                    await _api.dio.post('/notes', data: data);
                  } else {
                    await _api.dio.put('/notes/${note['id']}', data: data);
                  }
                  if (mounted) Navigator.pop(context);
                  _load();
                },
                child: const Text('Save Note'),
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
      appBar: AppBar(title: const Text('Notes')),
      floatingActionButton: FloatingActionButton(onPressed: () => _openEditor(), child: const Icon(Icons.add)),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
            child: Row(
              children: [
                Expanded(
                  child: TextField(
                    decoration: const InputDecoration(
                      hintText: 'Search notes...',
                      prefixIcon: Icon(Icons.search),
                      isDense: true,
                    ),
                    onChanged: (v) {
                      _search = v;
                      _load();
                    },
                  ),
                ),
                const SizedBox(width: 8),
                FilterChip(
                  label: const Text('Pinned'),
                  selected: _pinnedOnly,
                  onSelected: (v) {
                    setState(() => _pinnedOnly = v);
                    _load();
                  },
                ),
              ],
            ),
          ),
          Expanded(
            child: ListView.builder(
              padding: const EdgeInsets.all(16),
              itemCount: _notes.length,
              itemBuilder: (_, i) {
                final n = _notes[i];
                return Card(
                  margin: const EdgeInsets.only(bottom: 10),
                  child: ListTile(
                    title: Text(n['title'], style: const TextStyle(fontWeight: FontWeight.w600)),
                    subtitle: Text(
                      '${n['content'] ?? ''}${n['tags'] != null && n['tags'].toString().isNotEmpty ? '\n#${n['tags']}' : ''}',
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                    ),
                    onTap: () => _openEditor(n),
                    trailing: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        IconButton(
                          icon: Icon(n['isPinned'] == 1 ? Icons.push_pin : Icons.push_pin_outlined, color: AppTheme.primary),
                          onPressed: () async {
                            await _api.dio.patch('/notes/${n['id']}/pin');
                            _load();
                          },
                        ),
                        IconButton(
                          icon: const Icon(Icons.delete_outline, color: Colors.red),
                          onPressed: () async {
                            if (!await confirmDelete(context, 'note')) return;
                            await _api.dio.delete('/notes/${n['id']}');
                            _load();
                          },
                        ),
                      ],
                    ),
                  ),
                );
              },
            ),
          ),
        ],
      ),
    );
  }
}

class SubjectsScreen extends StatefulWidget {
  const SubjectsScreen({super.key});
  @override
  State<SubjectsScreen> createState() => _SubjectsScreenState();
}

class _SubjectsScreenState extends State<SubjectsScreen> {
  final _api = ApiClient();
  List _subjects = [];
  final _nameCtrl = TextEditingController();
  final _codeCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await _api.dio.get('/subjects');
    if (mounted) setState(() => _subjects = res.data);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Subjects & Syllabus')),
      body: RefreshIndicator(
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
                    TextField(controller: _nameCtrl, decoration: const InputDecoration(labelText: 'Subject Name (e.g., Data Structures)')),
                    const SizedBox(height: 10),
                    TextField(controller: _codeCtrl, decoration: const InputDecoration(labelText: 'Course Code (optional)')),
                    const SizedBox(height: 12),
                    ElevatedButton(
                      onPressed: () async {
                        if (_nameCtrl.text.trim().isEmpty) return;
                        await _api.dio.post('/subjects', data: {
                          'name': _nameCtrl.text.trim(),
                          'code': _codeCtrl.text.trim(),
                        });
                        _nameCtrl.clear();
                        _codeCtrl.clear();
                        _load();
                      },
                      child: const Text('Add Subject'),
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 16),
            ..._subjects.map((s) => Card(
                  margin: const EdgeInsets.only(bottom: 10),
                  child: ListTile(
                    title: Text(s['name'], style: const TextStyle(fontWeight: FontWeight.w600)),
                    subtitle: Text('${s['code'] ?? 'No code'} • Chapters: ${s['totalChapters'] ?? 0} • Syllabus: ${s['syllabusProgress'] ?? 0}%'),
                    onTap: () async {
                      await Navigator.push(
                        context,
                        MaterialPageRoute(builder: (_) => SubjectDetailScreen(subjectId: s['id'])),
                      );
                      _load();
                    },
                    trailing: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        const Icon(Icons.chevron_right),
                        IconButton(
                          icon: const Icon(Icons.delete_outline, color: Colors.red),
                          onPressed: () async {
                            if (!await confirmDelete(context, 'subject')) return;
                            await _api.dio.delete('/subjects/${s['id']}');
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

class SubjectDetailScreen extends StatefulWidget {
  final int subjectId;
  const SubjectDetailScreen({super.key, required this.subjectId});
  @override
  State<SubjectDetailScreen> createState() => _SubjectDetailScreenState();
}

class _SubjectDetailScreenState extends State<SubjectDetailScreen> {
  final _api = ApiClient();
  Map<String, dynamic>? _subject;
  final _chapterCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await _api.dio.get('/subjects/${widget.subjectId}');
    if (mounted) setState(() => _subject = Map<String, dynamic>.from(res.data));
  }

  void _addTopicDialog(int chapterId) {
    final topicCtrl = TextEditingController();
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Add Syllabus Topic'),
        content: TextField(controller: topicCtrl, decoration: const InputDecoration(labelText: 'Topic Title')),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
          ElevatedButton(
            onPressed: () async {
              if (topicCtrl.text.trim().isEmpty) return;
              await _api.dio.post('/subjects/chapters/$chapterId/topics', data: {'title': topicCtrl.text.trim()});
              if (ctx.mounted) Navigator.pop(ctx);
              _load();
            },
            child: const Text('Add'),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final chapters = (_subject?['chapters'] as List?) ?? [];
    return Scaffold(
      appBar: AppBar(title: Text(_subject?['name'] ?? 'Subject Syllabus')),
      body: _subject == null
          ? const Center(child: CircularProgressIndicator())
          : ListView(
              padding: const EdgeInsets.all(16),
              children: [
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(14),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text('Syllabus Progress: ${_subject!['syllabusProgress']}%', style: const TextStyle(fontWeight: FontWeight.bold)),
                        const SizedBox(height: 8),
                        LinearProgressIndicator(value: ((_subject!['syllabusProgress'] ?? 0) as num).toDouble() / 100.0),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 12),
                Row(
                  children: [
                    Expanded(child: TextField(controller: _chapterCtrl, decoration: const InputDecoration(labelText: 'New Chapter Title'))),
                    const SizedBox(width: 8),
                    ElevatedButton(
                      onPressed: () async {
                        if (_chapterCtrl.text.trim().isEmpty) return;
                        await _api.dio.post('/subjects/${widget.subjectId}/chapters', data: {'title': _chapterCtrl.text.trim()});
                        _chapterCtrl.clear();
                        _load();
                      },
                      child: const Text('Add'),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                ...chapters.map((ch) {
                  final topics = (ch['topics'] as List?) ?? [];
                  final chDone = ch['isCompleted'] == true;
                  return Card(
                    margin: const EdgeInsets.only(bottom: 10),
                    child: ExpansionTile(
                      leading: IconButton(
                        icon: Icon(chDone ? Icons.check_circle : Icons.radio_button_unchecked, color: chDone ? AppTheme.success : AppTheme.primary),
                        onPressed: () async {
                          await _api.dio.patch('/subjects/chapters/${ch['id']}/toggle');
                          _load();
                        },
                      ),
                      title: Text(ch['title'], style: TextStyle(fontWeight: FontWeight.w600, decoration: chDone ? TextDecoration.lineThrough : null)),
                      subtitle: Text('${topics.length} topic(s)'),
                      trailing: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          IconButton(icon: const Icon(Icons.add_circle_outline), onPressed: () => _addTopicDialog(ch['id'])),
                          IconButton(
                            icon: const Icon(Icons.delete_outline, color: Colors.red),
                            onPressed: () async {
                              if (!await confirmDelete(context, 'chapter')) return;
                              await _api.dio.delete('/subjects/chapters/${ch['id']}');
                              _load();
                            },
                          ),
                        ],
                      ),
                      children: topics.map((tp) {
                        final tDone = tp['isCompleted'] == 1;
                        return ListTile(
                          dense: true,
                          leading: IconButton(
                            icon: Icon(tDone ? Icons.check_box : Icons.check_box_outline_blank, size: 20, color: tDone ? AppTheme.success : Colors.grey),
                            onPressed: () async {
                              await _api.dio.patch('/subjects/topics/${tp['id']}/toggle');
                              _load();
                            },
                          ),
                          title: Text(tp['title'], style: TextStyle(decoration: tDone ? TextDecoration.lineThrough : null)),
                          trailing: IconButton(
                            icon: const Icon(Icons.close, size: 18, color: Colors.red),
                            onPressed: () async {
                              if (!await confirmDelete(context, 'topic')) return;
                              await _api.dio.delete('/subjects/topics/${tp['id']}');
                              _load();
                            },
                          ),
                        );
                      }).toList(),
                    ),
                  );
                }),
              ],
            ),
    );
  }
}

class TimetableScreen extends StatefulWidget {
  const TimetableScreen({super.key});
  @override
  State<TimetableScreen> createState() => _TimetableScreenState();
}

class _TimetableScreenState extends State<TimetableScreen> {
  final _api = ApiClient();
  List _classes = [];
  static const _days = ['', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await _api.dio.get('/timetable');
    if (mounted) setState(() => _classes = res.data);
  }

  String _fmtTime(TimeOfDay t) => '${t.hour.toString().padLeft(2, '0')}:${t.minute.toString().padLeft(2, '0')}';

  void _openAddClass() {
    final titleCtrl = TextEditingController();
    final roomCtrl = TextEditingController();
    int day = 1;
    TimeOfDay start = const TimeOfDay(hour: 9, minute: 0);
    TimeOfDay end = const TimeOfDay(hour: 10, minute: 0);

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
              const Text('Add Class to Timetable', style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
              const SizedBox(height: 12),
              TextField(controller: titleCtrl, decoration: const InputDecoration(labelText: 'Class / Subject Title')),
              const SizedBox(height: 10),
              DropdownButtonFormField<int>(
                initialValue: day,
                decoration: const InputDecoration(labelText: 'Day of Week'),
                items: List.generate(7, (i) => DropdownMenuItem(value: i + 1, child: Text(_days[i + 1]))),
                onChanged: (v) => setSheet(() => day = v ?? 1),
              ),
              const SizedBox(height: 10),
              Row(
                children: [
                  Expanded(
                    child: OutlinedButton.icon(
                      icon: const Icon(Icons.access_time),
                      label: Text('Start: ${_fmtTime(start)}'),
                      onPressed: () async {
                        final picked = await showTimePicker(context: ctx, initialTime: start);
                        if (picked != null) setSheet(() => start = picked);
                      },
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: OutlinedButton.icon(
                      icon: const Icon(Icons.access_time),
                      label: Text('End: ${_fmtTime(end)}'),
                      onPressed: () async {
                        final picked = await showTimePicker(context: ctx, initialTime: end);
                        if (picked != null) setSheet(() => end = picked);
                      },
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 10),
              TextField(controller: roomCtrl, decoration: const InputDecoration(labelText: 'Room / Hall (optional)')),
              const SizedBox(height: 16),
              ElevatedButton(
                onPressed: () async {
                  if (titleCtrl.text.trim().isEmpty) return;
                  await _api.dio.post('/timetable', data: {
                    'title': titleCtrl.text.trim(),
                    'dayOfWeek': day,
                    'startTime': _fmtTime(start),
                    'endTime': _fmtTime(end),
                    'room': roomCtrl.text.trim(),
                  });
                  if (ctx.mounted) Navigator.pop(ctx);
                  _load();
                },
                child: const Text('Save Class'),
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
      appBar: AppBar(title: const Text('Weekly Timetable')),
      floatingActionButton: FloatingActionButton(
        onPressed: _openAddClass,
        backgroundColor: AppTheme.primary,
        foregroundColor: Colors.white,
        child: const Icon(Icons.add),
      ),
      body: RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: List.generate(7, (idx) {
            final d = idx + 1;
            final dayClasses = _classes.where((c) => c['dayOfWeek'] == d).toList();
            if (dayClasses.isEmpty) return const SizedBox.shrink();
            return Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Padding(
                  padding: const EdgeInsets.symmetric(vertical: 8),
                  child: Text(_days[d], style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: AppTheme.primary)),
                ),
                ...dayClasses.map((c) => Card(
                      margin: const EdgeInsets.only(bottom: 8),
                      child: ListTile(
                        title: Text(c['title'], style: const TextStyle(fontWeight: FontWeight.w600)),
                        subtitle: Text('${c['startTime']} - ${c['endTime']} ${c['room'] != null && c['room'].toString().isNotEmpty ? '• ${c['room']}' : ''}'),
                        trailing: IconButton(
                          icon: const Icon(Icons.delete_outline, color: Colors.red),
                          onPressed: () async {
                            if (!await confirmDelete(context, 'class')) return;
                            await _api.dio.delete('/timetable/${c['id']}');
                            _load();
                          },
                        ),
                      ),
                    )),
              ],
            );
          }),
        ),
      ),
    );
  }
}

class FlashcardsScreen extends StatefulWidget {
  const FlashcardsScreen({super.key});
  @override
  State<FlashcardsScreen> createState() => _FlashcardsScreenState();
}

class _FlashcardsScreenState extends State<FlashcardsScreen> {
  final _api = ApiClient();
  List _decks = [];
  final _deckCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await _api.dio.get('/flashcards/decks');
    if (mounted) setState(() => _decks = res.data);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Flashcard Decks')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Row(
            children: [
              Expanded(child: TextField(controller: _deckCtrl, decoration: const InputDecoration(labelText: 'New Deck Title'))),
              const SizedBox(width: 8),
              ElevatedButton(
                onPressed: () async {
                  if (_deckCtrl.text.trim().isEmpty) return;
                  await _api.dio.post('/flashcards/decks', data: {'title': _deckCtrl.text.trim()});
                  _deckCtrl.clear();
                  _load();
                },
                child: const Text('Create'),
              ),
            ],
          ),
          const SizedBox(height: 16),
          ..._decks.map((d) => Card(
                margin: const EdgeInsets.only(bottom: 8),
                child: ListTile(
                  title: Text(d['title'], style: const TextStyle(fontWeight: FontWeight.w600)),
                  subtitle: Text('${d['cardCount']} cards • Tap to study or add cards'),
                  trailing: const Icon(Icons.chevron_right),
                  onTap: () async {
                    await Navigator.push(
                      context,
                      MaterialPageRoute(builder: (_) => FlashcardDeckDetailScreen(deck: Map<String, dynamic>.from(d))),
                    );
                    _load();
                  },
                ),
              )),
        ],
      ),
    );
  }
}

class FlashcardDeckDetailScreen extends StatefulWidget {
  final Map<String, dynamic> deck;
  const FlashcardDeckDetailScreen({super.key, required this.deck});
  @override
  State<FlashcardDeckDetailScreen> createState() => _FlashcardDeckDetailScreenState();
}

class _FlashcardDeckDetailScreenState extends State<FlashcardDeckDetailScreen> {
  final _api = ApiClient();
  List _cards = [];
  int _idx = 0;
  bool _flipped = false;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await _api.dio.get('/flashcards/decks/${widget.deck['id']}/cards');
    if (mounted) {
      setState(() {
        _cards = res.data;
        if (_idx >= _cards.length) _idx = 0;
        _flipped = false;
      });
    }
  }

  void _openAddCard() {
    final frontCtrl = TextEditingController();
    final backCtrl = TextEditingController();
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Add Flashcard'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            TextField(controller: frontCtrl, decoration: const InputDecoration(labelText: 'Front (Question)')),
            const SizedBox(height: 10),
            TextField(controller: backCtrl, decoration: const InputDecoration(labelText: 'Back (Answer)')),
          ],
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
          ElevatedButton(
            onPressed: () async {
              if (frontCtrl.text.trim().isEmpty || backCtrl.text.trim().isEmpty) return;
              await _api.dio.post('/flashcards/decks/${widget.deck['id']}/cards', data: {
                'frontText': frontCtrl.text.trim(),
                'backText': backCtrl.text.trim(),
              });
              if (ctx.mounted) Navigator.pop(ctx);
              _load();
            },
            child: const Text('Save'),
          ),
        ],
      ),
    );
  }

  Future<void> _review(int quality) async {
    if (_cards.isEmpty) return;
    final card = _cards[_idx];
    await _api.dio.post('/flashcards/cards/${card['id']}/review', data: {'quality': quality});
    setState(() {
      _flipped = false;
      _idx = (_idx + 1) % _cards.length;
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text(widget.deck['title']),
        actions: [IconButton(icon: const Icon(Icons.add), onPressed: _openAddCard)],
      ),
      body: Padding(
        padding: const EdgeInsets.all(20),
        child: _cards.isEmpty
            ? Center(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    const Text('No flashcards in this deck yet.'),
                    const SizedBox(height: 12),
                    ElevatedButton.icon(onPressed: _openAddCard, icon: const Icon(Icons.add), label: const Text('Add First Card')),
                  ],
                ),
              )
            : Column(
                children: [
                  Text('Card ${_idx + 1} of ${_cards.length}', style: const TextStyle(color: Colors.grey)),
                  const SizedBox(height: 16),
                  Expanded(
                    child: GestureDetector(
                      onTap: () => setState(() => _flipped = !_flipped),
                      child: Card(
                        child: Container(
                          width: double.infinity,
                          padding: const EdgeInsets.all(24),
                          child: Column(
                            mainAxisAlignment: MainAxisAlignment.center,
                            children: [
                              Text(_flipped ? 'ANSWER' : 'QUESTION',
                                  style: const TextStyle(color: AppTheme.primary, fontWeight: FontWeight.bold, fontSize: 12)),
                              const SizedBox(height: 16),
                              Text(
                                _flipped ? _cards[_idx]['backText'] : _cards[_idx]['frontText'],
                                textAlign: TextAlign.center,
                                style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w600),
                              ),
                              const SizedBox(height: 20),
                              const Text('Tap card to flip', style: TextStyle(fontSize: 12, color: Colors.grey)),
                            ],
                          ),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 20),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                    children: [
                      OutlinedButton(onPressed: () => _review(1), child: const Text('Again', style: TextStyle(color: AppTheme.error))),
                      OutlinedButton(onPressed: () => _review(3), child: const Text('Good', style: TextStyle(color: AppTheme.warning))),
                      ElevatedButton(onPressed: () => _review(5), child: const Text('Easy')),
                    ],
                  ),
                ],
              ),
      ),
    );
  }
}

class QuizzesScreen extends StatefulWidget {
  const QuizzesScreen({super.key});
  @override
  State<QuizzesScreen> createState() => _QuizzesScreenState();
}

class _QuizzesScreenState extends State<QuizzesScreen> {
  final _api = ApiClient();
  List _quizzes = [];

  @override
  void initState() {
    super.initState();
    _api.dio.get('/quizzes').then((res) {
      if (mounted) setState(() => _quizzes = res.data);
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Quizzes & Mock Tests')),
      body: _quizzes.isEmpty
          ? const Center(child: Text('No quizzes yet. Generate one using AI Quiz Generator!'))
          : ListView.builder(
              padding: const EdgeInsets.all(16),
              itemCount: _quizzes.length,
              itemBuilder: (_, i) {
                final q = _quizzes[i];
                return Card(
                  margin: const EdgeInsets.only(bottom: 8),
                  child: ListTile(
                    title: Text(q['title'], style: const TextStyle(fontWeight: FontWeight.w600)),
                    subtitle: Text('${q['difficulty']} • ${q['questionCount']} questions'),
                    trailing: const Icon(Icons.play_arrow, color: AppTheme.primary),
                    onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => TakeQuizScreen(quizId: q['id']))),
                  ),
                );
              },
            ),
    );
  }
}

class TakeQuizScreen extends StatefulWidget {
  final int quizId;
  const TakeQuizScreen({super.key, required this.quizId});
  @override
  State<TakeQuizScreen> createState() => _TakeQuizScreenState();
}

class _TakeQuizScreenState extends State<TakeQuizScreen> {
  final _api = ApiClient();
  Map<String, dynamic>? _quizData;
  final Map<int, String> _answers = {};
  Map<String, dynamic>? _result;

  @override
  void initState() {
    super.initState();
    _api.dio.get('/quizzes/${widget.quizId}').then((res) {
      if (mounted) setState(() => _quizData = Map<String, dynamic>.from(res.data));
    });
  }

  Future<void> _submit() async {
    final payloadAnswers = _answers.map((k, v) => MapEntry(k.toString(), v));
    final res = await _api.dio.post('/quizzes/${widget.quizId}/submit', data: {
      'timeTakenSeconds': 60,
      'answers': payloadAnswers,
    });
    if (mounted) setState(() => _result = Map<String, dynamic>.from(res.data));
  }

  @override
  Widget build(BuildContext context) {
    final questions = (_quizData?['questions'] as List?) ?? [];
    return Scaffold(
      appBar: AppBar(title: Text(_quizData?['quiz']?['title'] ?? 'Quiz')),
      body: _quizData == null
          ? const Center(child: CircularProgressIndicator())
          : _result != null
              ? ListView(
                  padding: const EdgeInsets.all(16),
                  children: [
                    Card(
                      child: Padding(
                        padding: const EdgeInsets.all(16),
                        child: Text(
                          'Score: ${_result!['attempt']['score']} / ${_result!['attempt']['totalQuestions']} (${_result!['attempt']['percentage']}%)',
                          style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold, color: AppTheme.primary),
                        ),
                      ),
                    ),
                    const SizedBox(height: 12),
                    ...(_result!['review'] as List).map((r) => Card(
                          margin: const EdgeInsets.only(bottom: 8),
                          child: ListTile(
                            title: Text(r['questionText']),
                            subtitle: Text('Your answer: ${r['selectedOption'] ?? 'None'} • Correct: ${r['correctOption']}\n${r['explanation'] ?? ''}'),
                            trailing: Icon(r['isCorrect'] == true ? Icons.check_circle : Icons.cancel,
                                color: r['isCorrect'] == true ? AppTheme.success : AppTheme.error),
                          ),
                        )),
                  ],
                )
              : ListView(
                  padding: const EdgeInsets.all(16),
                  children: [
                    ...questions.asMap().entries.map((entry) {
                      final i = entry.key;
                      final q = entry.value;
                      final qId = q['id'] as int;
                      return Card(
                        margin: const EdgeInsets.only(bottom: 12),
                        child: Padding(
                          padding: const EdgeInsets.all(14),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text('${i + 1}. ${q['questionText']}', style: const TextStyle(fontWeight: FontWeight.w600)),
                              ...['A', 'B', 'C', 'D'].map((opt) => RadioListTile<String>(
                                    dense: true,
                                    value: opt,
                                    groupValue: _answers[qId],
                                    title: Text('$opt. ${q['option$opt']}'),
                                    onChanged: (v) => setState(() => _answers[qId] = v!),
                                  )),
                            ],
                          ),
                        ),
                      );
                    }),
                    ElevatedButton(onPressed: _submit, child: const Text('Submit Quiz')),
                  ],
                ),
    );
  }
}
