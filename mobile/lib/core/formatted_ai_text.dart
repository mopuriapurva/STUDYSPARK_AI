import 'package:flutter/material.dart';
import 'theme.dart';

class FormattedAiText extends StatelessWidget {
  final String content;
  const FormattedAiText({super.key, required this.content});

  List<TextSpan> _parseInline(String text, TextStyle baseStyle) {
    final spans = <TextSpan>[];
    final reg = RegExp(r'(\*\*[^*]+\*\*|`[^`]+`)');
    int last = 0;
    for (final match in reg.allMatches(text)) {
      if (match.start > last) {
        spans.add(TextSpan(text: text.substring(last, match.start), style: baseStyle));
      }
      final token = match.group(0)!;
      if (token.startsWith('**') && token.endsWith('**') && token.length > 4) {
        spans.add(TextSpan(
          text: token.substring(2, token.length - 2),
          style: baseStyle.copyWith(fontWeight: FontWeight.bold),
        ));
      } else if (token.startsWith('`') && token.endsWith('`') && token.length > 2) {
        spans.add(TextSpan(
          text: token.substring(1, token.length - 1),
          style: baseStyle.copyWith(fontFamily: 'monospace', backgroundColor: Colors.grey.withValues(alpha: 0.2)),
        ));
      }
      last = match.end;
    }
    if (last < text.length) {
      spans.add(TextSpan(text: text.substring(last), style: baseStyle));
    }
    return spans;
  }

  @override
  Widget build(BuildContext context) {
    final baseStyle = Theme.of(context).textTheme.bodyMedium?.copyWith(height: 1.45) ?? const TextStyle(fontSize: 14, height: 1.45);
    final lines = content.split(RegExp(r'\r?\n'));
    final widgets = <Widget>[];

    for (final raw in lines) {
      final line = raw.trim();
      if (line.isEmpty) {
        widgets.add(const SizedBox(height: 6));
        continue;
      }
      if (line.startsWith('### ')) {
        widgets.add(Padding(
          padding: const EdgeInsets.only(top: 8, bottom: 4),
          child: Text(
            line.substring(4).replaceAll('**', ''),
            style: baseStyle.copyWith(fontWeight: FontWeight.bold, color: AppTheme.primary, fontSize: 15),
          ),
        ));
      } else if (line.startsWith('## ') || line.startsWith('# ')) {
        widgets.add(Padding(
          padding: const EdgeInsets.only(top: 8, bottom: 4),
          child: Text(
            line.replaceFirst(RegExp(r'^#+\s+'), '').replaceAll('**', ''),
            style: baseStyle.copyWith(fontWeight: FontWeight.bold, fontSize: 16),
          ),
        ));
      } else if (RegExp(r'^\d+\.\s+').hasMatch(line)) {
        final match = RegExp(r'^(\d+\.)\s+(.*)$').firstMatch(line)!;
        widgets.add(Padding(
          padding: const EdgeInsets.only(left: 4, top: 3, bottom: 3),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('${match.group(1)} ', style: baseStyle.copyWith(fontWeight: FontWeight.bold, color: AppTheme.primary)),
              Expanded(child: RichText(text: TextSpan(children: _parseInline(match.group(2)!, baseStyle)))),
            ],
          ),
        ));
      } else if (RegExp(r'^[-*•]\s+').hasMatch(line)) {
        final text = line.replaceFirst(RegExp(r'^[-*•]\s+'), '');
        widgets.add(Padding(
          padding: const EdgeInsets.only(left: 6, top: 3, bottom: 3),
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('• ', style: baseStyle.copyWith(fontWeight: FontWeight.bold, color: AppTheme.primary)),
              Expanded(child: RichText(text: TextSpan(children: _parseInline(text, baseStyle)))),
            ],
          ),
        ));
      } else {
        widgets.add(Padding(
          padding: const EdgeInsets.symmetric(vertical: 2),
          child: RichText(text: TextSpan(children: _parseInline(line, baseStyle))),
        ));
      }
    }

    return Column(crossAxisAlignment: CrossAxisAlignment.start, children: widgets);
  }
}
