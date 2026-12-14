import 'package:flutter_test/flutter_test.dart';
import 'package:lexflow_mobile/main.dart';

void main() {
  testWidgets('Renderiza tela inicial de login do LexFlow', (WidgetTester tester) async {
    await tester.pumpWidget(const LexFlowApp());
    expect(find.text('Acessar Escritorio'), findsOneWidget);
    expect(find.text('Entrar'), findsOneWidget);
  });
}
