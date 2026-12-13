import 'dart:convert';
import 'dart:io';
import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import '../core/api_client.dart';
import '../core/formatted_ai_text.dart';
import '../core/theme.dart';

class AiSuiteScreen extends StatefulWidget {
  const AiSuiteScreen({super.key});
  @override
  State<AiSuiteScreen> createState() => _AiSuiteScreenState();
}

class _AiSuiteScreenState extends State<AiSuiteScreen> with SingleTickerProviderStateMixin {
  late TabController _tabs;
  final _api = ApiClient();
  bool? _configured;
  String? _error;
  bool _loading = false;

  // Assistant
  final _assistantCtrl = TextEditingController();
  final List<Map<String, String>> _assistantMsgs = [];

  // Doubt Solver
  final _doubtCtrl = TextEditingController();
  String? _doubtImageBase64;
  String? _doubtImageName;
  String? _doubtSolution;

  // Quiz / Mock Generator
  final _topicCtrl = TextEditingController();
  String? _quizMsg;

  // Chat with PDF
  List _pdfDocs = [];
  int? _selectedPdfId;
  int? _conversationId;
  final _pdfQuestionCtrl = TextEditingController();
  final List<Map<String, String>> _pdfMessages = [];

  @override
  void initState() {
    super.initState();
    _tabs = TabController(length: 4, vsync: this);
    _api.dio.get('/ai/status').then((r) {
      if (mounted) setState(() => _configured = r.data['configured']);
    }).catchError((_) {});
    _loadPdfs();
  }

  Future<void> _loadPdfs() async {
    try {
      final res = await _api.dio.get('/files');
      final list = (res.data as List).where((d) => d['contentType'] == 'application/pdf').toList();
      if (mounted) {
        setState(() {
          _pdfDocs = list;
          if (_selectedPdfId == null && _pdfDocs.isNotEmpty) {
            _selectedPdfId = _pdfDocs.first['id'] as int;
          }
        });
      }
    } catch (_) {}
  }

  Future<void> _sendAssistant() async {
    final msg = _assistantCtrl.text.trim();
    if (msg.isEmpty) return;
    setState(() {
      _assistantMsgs.add({'role': 'user', 'text': msg});
      _assistantCtrl.clear();
      _loading = true;
      _error = null;
    });
    try {
      final res = await _api.dio.post('/ai/assistant', data: {'message': msg});
      setState(() => _assistantMsgs.add({'role': 'ai', 'text': res.data['reply']}));
    } catch (e) {
      setState(() => _error = ApiClient.parseError(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _pickDoubtImage() async {
    final result = await FilePicker.platform.pickFiles(type: FileType.image, withData: true);
    if (result == null || result.files.isEmpty) return;
    final file = result.files.first;
    final bytes = file.bytes ?? await File(file.path!).readAsBytes();
    setState(() {
      _doubtImageBase64 = base64Encode(bytes);
      _doubtImageName = file.name;
    });
  }

  Future<void> _solveDoubt() async {
    if (_doubtCtrl.text.trim().isEmpty && _doubtImageBase64 == null) return;
    setState(() { _loading = true; _error = null; _doubtSolution = null; });
    try {
      final res = await _api.dio.post('/ai/doubt-solver', data: {
        'question': _doubtCtrl.text.trim(),
        'imageBase64': _doubtImageBase64,
      });
      setState(() => _doubtSolution = res.data['solution']);
    } catch (e) {
      setState(() => _error = ApiClient.parseError(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _generateQuiz(bool isMock) async {
    if (_topicCtrl.text.trim().isEmpty) return;
    setState(() { _loading = true; _error = null; _quizMsg = null; });
    try {
      final res = await _api.dio.post(isMock ? '/ai/mock-test' : '/ai/quiz-generator', data: {
        'topic': _topicCtrl.text.trim(),
        'questionCount': isMock ? 10 : 5,
      });
      setState(() => _quizMsg = 'Generated "${res.data['quiz']['title']}" successfully!');
    } catch (e) {
      setState(() => _error = ApiClient.parseError(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _askPdf() async {
    final q = _pdfQuestionCtrl.text.trim();
    if (_selectedPdfId == null || q.isEmpty) return;
    setState(() {
      _pdfMessages.add({'role': 'USER', 'content': q});
      _pdfQuestionCtrl.clear();
      _loading = true;
      _error = null;
    });
    try {
      final res = await _api.dio.post('/ai/chat-pdf', data: {
        'documentId': _selectedPdfId,
        'conversationId': _conversationId,
        'question': q,
      });
      _conversationId = res.data['conversation']['id'];
      setState(() {
        _pdfMessages.add({'role': 'ASSISTANT', 'content': res.data['assistantMessage']['content']});
      });
    } catch (e) {
      setState(() => _error = ApiClient.parseError(e));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('StudySpark AI Suite'),
        bottom: TabBar(
          controller: _tabs,
          isScrollable: true,
          tabs: const [
            Tab(text: 'Assistant'),
            Tab(text: 'Doubt Solver'),
            Tab(text: 'Quiz / Mock'),
            Tab(text: 'Chat with PDF'),
          ],
        ),
      ),
      body: Column(
        children: [
          if (_configured == false)
            Container(
              width: double.infinity,
              color: Colors.amber.shade100,
              padding: const EdgeInsets.all(10),
              child: const Text('AI_API_KEY is not configured on backend.', style: TextStyle(fontSize: 12, color: Colors.black87)),
            ),
          if (_error != null)
            Padding(
              padding: const EdgeInsets.all(10),
              child: Text(_error!, style: const TextStyle(color: AppTheme.error, fontSize: 13)),
            ),
          Expanded(
            child: TabBarView(
              controller: _tabs,
              children: [
                // 1. Assistant
                Column(
                  children: [
                    Expanded(
                      child: ListView.builder(
                        padding: const EdgeInsets.all(16),
                        itemCount: _assistantMsgs.length,
                        itemBuilder: (_, i) {
                          final m = _assistantMsgs[i];
                          final isUser = m['role'] == 'user';
                          return Align(
                            alignment: isUser ? Alignment.centerRight : Alignment.centerLeft,
                            child: Container(
                              margin: const EdgeInsets.only(bottom: 8),
                              padding: const EdgeInsets.all(12),
                              decoration: BoxDecoration(
                                color: isUser ? AppTheme.primary : Theme.of(context).cardColor,
                                borderRadius: BorderRadius.circular(12),
                                border: isUser ? null : Border.all(color: Colors.grey.shade300),
                              ),
                              child: isUser
                                  ? Text(m['text']!, style: const TextStyle(color: Colors.white))
                                  : FormattedAiText(content: m['text']!),
                            ),
                          );
                        },
                      ),
                    ),
                    Padding(
                      padding: const EdgeInsets.all(12),
                      child: Row(
                        children: [
                          Expanded(child: TextField(controller: _assistantCtrl, decoration: const InputDecoration(hintText: 'Ask StudySpark AI...'))),
                          const SizedBox(width: 8),
                          IconButton.filled(onPressed: _loading ? null : _sendAssistant, icon: const Icon(Icons.send)),
                        ],
                      ),
                    ),
                  ],
                ),
                // 2. Doubt Solver
                ListView(
                  padding: const EdgeInsets.all(16),
                  children: [
                    TextField(controller: _doubtCtrl, maxLines: 4, decoration: const InputDecoration(labelText: 'Enter your academic doubt')),
                    const SizedBox(height: 10),
                    Row(
                      children: [
                        OutlinedButton.icon(
                          onPressed: _pickDoubtImage,
                          icon: const Icon(Icons.image_outlined),
                          label: Text(_doubtImageName ?? 'Attach Question Image'),
                        ),
                        if (_doubtImageBase64 != null)
                          IconButton(
                            icon: const Icon(Icons.close, color: Colors.red),
                            onPressed: () => setState(() { _doubtImageBase64 = null; _doubtImageName = null; }),
                          ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    ElevatedButton(onPressed: _loading ? null : _solveDoubt, child: Text(_loading ? 'Solving...' : 'Solve Doubt')),
                    if (_doubtSolution != null) ...[
                      const SizedBox(height: 16),
                      Card(child: Padding(padding: const EdgeInsets.all(16), child: FormattedAiText(content: _doubtSolution!))),
                    ],
                  ],
                ),
                // 3. Quiz & Mock Test
                ListView(
                  padding: const EdgeInsets.all(16),
                  children: [
                    TextField(controller: _topicCtrl, decoration: const InputDecoration(labelText: 'Topic / Subject')),
                    const SizedBox(height: 12),
                    ElevatedButton(onPressed: _loading ? null : () => _generateQuiz(false), child: const Text('Generate AI Quiz')),
                    const SizedBox(height: 8),
                    OutlinedButton(onPressed: _loading ? null : () => _generateQuiz(true), child: const Text('Generate AI Mock Test')),
                    if (_quizMsg != null) ...[
                      const SizedBox(height: 12),
                      Text(_quizMsg!, style: const TextStyle(color: AppTheme.success)),
                    ],
                  ],
                ),
                // 4. Chat with PDF
                Column(
                  children: [
                    Padding(
                      padding: const EdgeInsets.all(12),
                      child: _pdfDocs.isEmpty
                          ? const Card(
                              child: Padding(
                                padding: EdgeInsets.all(14),
                                child: Text('No PDFs uploaded yet. Upload a PDF in Study Hub → Document Library first.'),
                              ),
                            )
                          : DropdownButtonFormField<int>(
                              initialValue: _selectedPdfId,
                              decoration: const InputDecoration(labelText: 'Select PDF Document'),
                              items: _pdfDocs
                                  .map((d) => DropdownMenuItem<int>(
                                        value: d['id'] as int,
                                        child: Text('${d['originalName']} (${d['pageCount']}p)', overflow: TextOverflow.ellipsis),
                                      ))
                                  .toList(),
                              onChanged: (v) => setState(() {
                                _selectedPdfId = v;
                                _conversationId = null;
                                _pdfMessages.clear();
                              }),
                            ),
                    ),
                    Expanded(
                      child: ListView.builder(
                        padding: const EdgeInsets.symmetric(horizontal: 16),
                        itemCount: _pdfMessages.length,
                        itemBuilder: (_, i) {
                          final m = _pdfMessages[i];
                          final isUser = m['role'] == 'USER';
                          return Align(
                            alignment: isUser ? Alignment.centerRight : Alignment.centerLeft,
                            child: Container(
                              margin: const EdgeInsets.only(bottom: 8),
                              padding: const EdgeInsets.all(12),
                              decoration: BoxDecoration(
                                color: isUser ? AppTheme.primary : Theme.of(context).cardColor,
                                borderRadius: BorderRadius.circular(12),
                                border: isUser ? null : Border.all(color: Colors.grey.shade300),
                              ),
                              child: isUser
                                  ? Text(m['content']!, style: const TextStyle(color: Colors.white))
                                  : FormattedAiText(content: m['content']!),
                            ),
                          );
                        },
                      ),
                    ),
                    Padding(
                      padding: const EdgeInsets.all(12),
                      child: Row(
                        children: [
                          Expanded(child: TextField(controller: _pdfQuestionCtrl, decoration: const InputDecoration(hintText: 'Ask a question about this PDF...'))),
                          const SizedBox(width: 8),
                          IconButton.filled(onPressed: (_loading || _selectedPdfId == null) ? null : _askPdf, icon: const Icon(Icons.send)),
                        ],
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
