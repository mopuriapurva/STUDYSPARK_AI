import 'package:flutter/material.dart';
import '../core/api_client.dart';
import '../core/theme.dart';

class StudyGroupsScreen extends StatefulWidget {
  const StudyGroupsScreen({super.key});
  @override
  State<StudyGroupsScreen> createState() => _StudyGroupsScreenState();
}

class _StudyGroupsScreenState extends State<StudyGroupsScreen> {
  final _api = ApiClient();
  List _myGroups = [];
  List _discover = [];
  bool _loading = true;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final res = await _api.dio.get('/groups');
      if (!mounted) return;
      setState(() {
        _myGroups = res.data['myGroups'] ?? [];
        _discover = res.data['discover'] ?? [];
      });
    } catch (e) {
      if (mounted) setState(() => _error = ApiClient.parseError(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  void _showCreateDialog() {
    final nameCtrl = TextEditingController();
    final descCtrl = TextEditingController();
    bool isPublic = true;

    showDialog(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDlg) => AlertDialog(
          title: const Text('Create Study Group'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              TextField(controller: nameCtrl, decoration: const InputDecoration(labelText: 'Group Name')),
              const SizedBox(height: 10),
              TextField(controller: descCtrl, decoration: const InputDecoration(labelText: 'Description')),
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: const Text('Public Group'),
                value: isPublic,
                onChanged: (v) => setDlg(() => isPublic = v),
              ),
            ],
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
            ElevatedButton(
              onPressed: () async {
                if (nameCtrl.text.trim().isEmpty) return;
                await _api.dio.post('/groups', data: {
                  'name': nameCtrl.text.trim(),
                  'description': descCtrl.text.trim(),
                  'isPublic': isPublic,
                });
                if (ctx.mounted) Navigator.pop(ctx);
                _load();
              },
              child: const Text('Create'),
            ),
          ],
        ),
      ),
    );
  }

  void _showJoinByCodeDialog() {
    final codeCtrl = TextEditingController();
    String? err;
    showDialog(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDlg) => AlertDialog(
          title: const Text('Join by Invite Code'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              TextField(controller: codeCtrl, decoration: const InputDecoration(labelText: 'Invite Code')),
              if (err != null) ...[
                const SizedBox(height: 8),
                Text(err!, style: const TextStyle(color: AppTheme.error, fontSize: 12)),
              ],
            ],
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
            ElevatedButton(
              onPressed: () async {
                if (codeCtrl.text.trim().isEmpty) return;
                try {
                  await _api.dio.post('/groups/join', data: {'inviteCode': codeCtrl.text.trim()});
                  if (ctx.mounted) Navigator.pop(ctx);
                  _load();
                } catch (e) {
                  setDlg(() => err = ApiClient.parseError(e));
                }
              },
              child: const Text('Join'),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Study Groups'),
        actions: [
          IconButton(icon: const Icon(Icons.vpn_key_outlined), tooltip: 'Join by Code', onPressed: _showJoinByCodeDialog),
          IconButton(icon: const Icon(Icons.add), tooltip: 'Create Group', onPressed: _showCreateDialog),
        ],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: _load,
              child: ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  if (_error != null) Text(_error!, style: const TextStyle(color: AppTheme.error)),
                  const Text('My Study Groups', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  if (_myGroups.isEmpty)
                    const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('You have not joined any groups yet.')))
                  else
                    ..._myGroups.map((g) => Card(
                          margin: const EdgeInsets.only(bottom: 10),
                          child: ListTile(
                            leading: const CircleAvatar(child: Icon(Icons.groups)),
                            title: Text(g['name'], style: const TextStyle(fontWeight: FontWeight.w600)),
                            subtitle: Text('Code: ${g['inviteCode']}'),
                            trailing: const Icon(Icons.chevron_right),
                            onTap: () => Navigator.push(
                              context,
                              MaterialPageRoute(builder: (_) => GroupDetailScreen(groupId: g['id'])),
                            ),
                          ),
                        )),
                  const SizedBox(height: 20),
                  const Text('Discover Public Groups', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  if (_discover.isEmpty)
                    const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('No other public groups available.')))
                  else
                    ..._discover.map((g) => Card(
                          margin: const EdgeInsets.only(bottom: 10),
                          child: ListTile(
                            title: Text(g['name'], style: const TextStyle(fontWeight: FontWeight.w600)),
                            subtitle: Text(g['description'] ?? 'Public study group'),
                            trailing: ElevatedButton(
                              onPressed: () async {
                                await _api.dio.post('/groups/${g['id']}/join');
                                _load();
                              },
                              child: const Text('Join'),
                            ),
                          ),
                        )),
                ],
              ),
            ),
    );
  }
}

class GroupDetailScreen extends StatefulWidget {
  final int groupId;
  const GroupDetailScreen({super.key, required this.groupId});
  @override
  State<GroupDetailScreen> createState() => _GroupDetailScreenState();
}

class _GroupDetailScreenState extends State<GroupDetailScreen> {
  final _api = ApiClient();
  Map<String, dynamic>? _data;
  final _titleCtrl = TextEditingController();
  final _contentCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final res = await _api.dio.get('/groups/${widget.groupId}');
    if (mounted) setState(() => _data = Map<String, dynamic>.from(res.data));
  }

  Future<void> _postResource() async {
    if (_titleCtrl.text.trim().isEmpty || _contentCtrl.text.trim().isEmpty) return;
    await _api.dio.post('/groups/${widget.groupId}/resources', data: {
      'title': _titleCtrl.text.trim(),
      'content': _contentCtrl.text.trim(),
      'resourceType': 'FORUM_POST',
    });
    _titleCtrl.clear();
    _contentCtrl.clear();
    _load();
  }

  @override
  Widget build(BuildContext context) {
    final group = _data?['group'];
    final members = (_data?['members'] as List?) ?? [];
    final resources = (_data?['resources'] as List?) ?? [];

    return Scaffold(
      appBar: AppBar(title: Text(group?['name'] ?? 'Study Group')),
      body: _data == null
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
                        Text('Invite Code: ${group['inviteCode']}', style: const TextStyle(fontWeight: FontWeight.bold, color: AppTheme.primary)),
                        const SizedBox(height: 6),
                        Text('Members (${members.length})', style: const TextStyle(fontWeight: FontWeight.w600)),
                        const SizedBox(height: 6),
                        Wrap(
                          spacing: 6,
                          runSpacing: 6,
                          children: members
                              .map((m) => Chip(label: Text('${m['fullName']} (${m['xpPoints']} XP)', style: const TextStyle(fontSize: 11))))
                              .toList(),
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 16),
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(14),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        const Text('Share Note / Discussion', style: TextStyle(fontWeight: FontWeight.bold)),
                        const SizedBox(height: 8),
                        TextField(controller: _titleCtrl, decoration: const InputDecoration(labelText: 'Title')),
                        const SizedBox(height: 8),
                        TextField(controller: _contentCtrl, maxLines: 2, decoration: const InputDecoration(labelText: 'Message / Resource')),
                        const SizedBox(height: 10),
                        ElevatedButton(onPressed: _postResource, child: const Text('Post to Group')),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 16),
                const Text('Group Feed', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                const SizedBox(height: 8),
                ...resources.map((r) => Card(
                      margin: const EdgeInsets.only(bottom: 8),
                      child: ListTile(
                        title: Text(r['title'], style: const TextStyle(fontWeight: FontWeight.w600)),
                        subtitle: Text(r['content']),
                      ),
                    )),
              ],
            ),
    );
  }
}
