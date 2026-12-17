import 'package:flutter/material.dart';
import 'screens/auth_screen.dart';
import 'services/api_client.dart';

void main() {
  runApp(const ProjetoAdvogadoApp());
}

class ProjetoAdvogadoApp extends StatelessWidget {
  const ProjetoAdvogadoApp({super.key, this.api});

  final ProjetoAdvogadoApiClient? api;

  @override
  Widget build(BuildContext context) {
    final client = api ?? ProjetoAdvogadoApiClient();
    return MaterialApp(
      title: 'Projeto Advogado',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorSchemeSeed: const Color(0xFF1B365D),
        useMaterial3: true,
      ),
      home: AuthScreen(api: client),
    );
  }
}
