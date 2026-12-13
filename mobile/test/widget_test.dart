import 'package:flutter_test/flutter_test.dart';
import 'package:provider/provider.dart';
import 'package:studyspark/main.dart';
import 'package:studyspark/providers/auth_provider.dart';

void main() {
  testWidgets('StudySparkApp renders splash screen', (WidgetTester tester) async {
    await tester.pumpWidget(
      ChangeNotifierProvider(
        create: (_) => AuthProvider(),
        child: const StudySparkApp(),
      ),
    );
    expect(find.text('StudySpark'), findsOneWidget);
  });
}
