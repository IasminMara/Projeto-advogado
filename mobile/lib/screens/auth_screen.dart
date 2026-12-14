import 'package:flutter/material.dart';
import '../services/api_client.dart';
import 'home_screen.dart';

class AuthScreen extends StatefulWidget {
  const AuthScreen({super.key, required this.api});

  final ProjetoAdvogadoApiClient api;

  @override
  State<AuthScreen> createState() => _AuthScreenState();
}

class _AuthScreenState extends State<AuthScreen> {
  bool _isRegister = false;
  bool _loading = false;
  String? _error;

  final _razaoCtrl = TextEditingController();
  final _cnpjCtrl = TextEditingController();
  final _nomeCtrl = TextEditingController();
  final _emailCtrl = TextEditingController();
  final _senhaCtrl = TextEditingController();

  @override
  void dispose() {
    _razaoCtrl.dispose();
    _cnpjCtrl.dispose();
    _nomeCtrl.dispose();
    _emailCtrl.dispose();
    _senhaCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final session = _isRegister
          ? await widget.api.registerEscritorio(
              razaoSocial: _razaoCtrl.text.trim(),
              cnpj: _cnpjCtrl.text.trim(),
              adminNome: _nomeCtrl.text.trim(),
              adminEmail: _emailCtrl.text.trim(),
              adminSenha: _senhaCtrl.text,
            )
          : await widget.api.login(
              email: _emailCtrl.text.trim(),
              senha: _senhaCtrl.text,
            );

      if (!mounted) return;
      Navigator.of(context).pushReplacement(
        MaterialPageRoute(
          builder: (_) => HomeScreen(api: widget.api, session: session),
        ),
      );
    } catch (e) {
      setState(() => _error = e.toString().replaceFirst('Exception: ', ''));
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: Text(_isRegister ? 'Novo Escritorio (SaaS)' : 'Projeto Advogado — Entrar')),
      body: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 440),
          child: ListView(
            padding: const EdgeInsets.all(24),
            shrinkWrap: true,
            children: [
              const Icon(Icons.balance, size: 56),
              const SizedBox(height: 12),
              Text(
                _isRegister ? 'Cadastrar Escritorio' : 'Acessar Escritorio',
                textAlign: TextAlign.center,
                style: Theme.of(context).textTheme.headlineSmall,
              ),
              const SizedBox(height: 8),
              Text(
                'API: ${widget.api.baseUrl}',
                textAlign: TextAlign.center,
                style: Theme.of(context).textTheme.bodySmall,
              ),
              const SizedBox(height: 20),
              if (_isRegister) ...[
                TextField(
                  controller: _razaoCtrl,
                  decoration: const InputDecoration(labelText: 'Razao Social do Escritorio'),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller: _cnpjCtrl,
                  decoration: const InputDecoration(labelText: 'CNPJ (14 digitos)'),
                ),
                const SizedBox(height: 12),
                TextField(
                  controller: _nomeCtrl,
                  decoration: const InputDecoration(labelText: 'Nome do Socio Administrador'),
                ),
                const SizedBox(height: 12),
              ],
              TextField(
                controller: _emailCtrl,
                keyboardType: TextInputType.emailAddress,
                decoration: const InputDecoration(labelText: 'E-mail'),
              ),
              const SizedBox(height: 12),
              TextField(
                controller: _senhaCtrl,
                obscureText: true,
                decoration: const InputDecoration(labelText: 'Senha'),
              ),
              if (_error != null) ...[
                const SizedBox(height: 14),
                Text(_error!, style: TextStyle(color: Theme.of(context).colorScheme.error)),
              ],
              const SizedBox(height: 20),
              FilledButton(
                onPressed: _loading ? null : _submit,
                child: _loading
                    ? const SizedBox(
                        height: 20,
                        width: 20,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      )
                    : Text(_isRegister ? 'Criar Escritorio e Entrar' : 'Entrar'),
              ),
              const SizedBox(height: 12),
              TextButton(
                onPressed: _loading
                    ? null
                    : () => setState(() {
                          _isRegister = !_isRegister;
                          _error = null;
                        }),
                child: Text(
                  _isRegister
                      ? 'Ja tem conta? Fazer login'
                      : 'Primeiro acesso? Cadastrar escritorio',
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
