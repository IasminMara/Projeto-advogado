import 'package:flutter_test/flutter_test.dart';
import 'package:projetoadvogado_mobile/main.dart';

void main() {
  testWidgets('Renderiza tela inicial de login do Projeto Advogado', (WidgetTester tester) async {
    await tester.pumpWidget(const ProjetoAdvogadoApp());
    expect(find.text('Acessar Escritorio'), findsOneWidget);
    expect(find.text('Entrar'), findsOneWidget);
  });
}
