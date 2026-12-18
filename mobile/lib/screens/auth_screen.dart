import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../utils/formatadores_br.dart';
import 'home_screen.dart';
import 'portal_cliente_screen.dart';

class AuthScreen extends StatefulWidget {
  const AuthScreen({super.key, required this.api, this.tentarRestaurarSessao = true});

  final ProjetoAdvogadoApiClient api;
  final bool tentarRestaurarSessao;

  @override
  State<AuthScreen> createState() => _AuthScreenState();
}

class _AuthScreenState extends State<AuthScreen> {
  bool _isRegister = false;
  bool _aceitouTermos = false;
  bool _loading = false;
  bool _restaurando = false;
  String? _error;

  final _razaoCtrl = TextEditingController();
  final _cnpjCtrl = TextEditingController();
  final _nomeCtrl = TextEditingController();
  final _emailCtrl = TextEditingController();
  final _senhaCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    if (widget.tentarRestaurarSessao) {
      _restaurarSessaoSalva();
    }
  }

  Widget _telaDestino(Map<String, dynamic> session) {
    final isCliente = session['tipoAcesso'] == 'CLIENTE' || session['clienteId'] != null;
    return isCliente
        ? PortalClienteScreen(api: widget.api, session: session)
        : HomeScreen(api: widget.api, session: session);
  }

  Future<void> _restaurarSessaoSalva() async {
    setState(() => _restaurando = true);
    try {
      final session = await widget.api.restaurarSessao();
      if (!mounted) return;
      if (session != null) {
        Navigator.of(context).pushReplacement(
          MaterialPageRoute(builder: (_) => _telaDestino(session)),
        );
        return;
      }
    } finally {
      if (mounted) setState(() => _restaurando = false);
    }
  }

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
    if (_isRegister && !_aceitouTermos) {
      setState(() => _error = 'Aceite os Termos de Uso e a Politica de Privacidade (LGPD) para cadastrar o escritorio.');
      return;
    }
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final session = _isRegister
          ? await widget.api.registerEscritorio(
              razaoSocial: _razaoCtrl.text.trim(),
              cnpj: FormatadoresBr.apenasDigitos(_cnpjCtrl.text),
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
          builder: (_) => _telaDestino(session),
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
    if (_restaurando) {
      return const Scaffold(
        body: Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              CircularProgressIndicator(),
              SizedBox(height: 12),
              Text('Restaurando sessao segura...'),
            ],
          ),
        ),
      );
    }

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
                  keyboardType: TextInputType.number,
                  inputFormatters: [CpfCnpjInputFormatter()],
                  decoration: const InputDecoration(labelText: 'CNPJ (00.000.000/0001-00)'),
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
              if (_isRegister) ...[
                const SizedBox(height: 8),
                CheckboxListTile(
                  value: _aceitouTermos,
                  contentPadding: EdgeInsets.zero,
                  controlAffinity: ListTileControlAffinity.leading,
                  title: const Text(
                    'Li e aceito os Termos de Uso e a Politica de Privacidade (LGPD)',
                    style: TextStyle(fontSize: 13),
                  ),
                  onChanged: _loading ? null : (v) => setState(() => _aceitouTermos = v == true),
                ),
              ],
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
              if (!_isRegister)
                TextButton(
                  onPressed: _loading ? null : _abrirRecuperacaoSenha,
                  child: const Text('Esqueci minha senha'),
                ),
              TextButton.icon(
                onPressed: _loading ? null : _abrirTermosEPrivacidade,
                icon: const Icon(Icons.privacy_tip_outlined, size: 18),
                label: const Text('Termos de Uso e Politica de Privacidade (LGPD)'),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Future<void> _abrirRecuperacaoSenha() async {
    final recEmailCtrl = TextEditingController(text: _emailCtrl.text.trim());
    final codigoCtrl = TextEditingController();
    final novaSenhaCtrl = TextEditingController();
    bool codigoEnviado = false;
    String? info;
    String? erro;

    await showDialog<void>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setD) => AlertDialog(
          title: const Text('Recuperar Senha'),
          content: SingleChildScrollView(
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                if (!codigoEnviado) ...[
                  const Text('Informe seu e-mail para receber o codigo temporario (valido por 30 min).'),
                  const SizedBox(height: 10),
                  TextField(
                    controller: recEmailCtrl,
                    keyboardType: TextInputType.emailAddress,
                    decoration: const InputDecoration(labelText: 'E-mail cadastrado'),
                  ),
                ] else ...[
                  if (info != null) Text(info!),
                  const SizedBox(height: 10),
                  TextField(
                    controller: codigoCtrl,
                    decoration: const InputDecoration(labelText: 'Codigo de 8 caracteres'),
                  ),
                  const SizedBox(height: 8),
                  TextField(
                    controller: novaSenhaCtrl,
                    obscureText: true,
                    decoration: const InputDecoration(labelText: 'Nova senha (min. 6 caracteres)'),
                  ),
                ],
                if (erro != null) ...[
                  const SizedBox(height: 10),
                  Text(erro!, style: TextStyle(color: Theme.of(ctx).colorScheme.error)),
                ],
              ],
            ),
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Fechar')),
            FilledButton(
              onPressed: () async {
                try {
                  if (!codigoEnviado) {
                    final msg = await widget.api.solicitarRecuperacaoSenha(email: recEmailCtrl.text.trim());
                    setD(() {
                      codigoEnviado = true;
                      info = msg;
                      erro = null;
                    });
                  } else {
                    await widget.api.redefinirSenhaComCodigo(
                      codigo: codigoCtrl.text.trim(),
                      novaSenha: novaSenhaCtrl.text,
                    );
                    if (!ctx.mounted) return;
                    Navigator.pop(ctx);
                    if (mounted) {
                      ScaffoldMessenger.of(context).showSnackBar(
                        const SnackBar(content: Text('Senha redefinida com sucesso! Faca login com a nova senha.')),
                      );
                    }
                  }
                } catch (e) {
                  setD(() => erro = e.toString().replaceFirst('Exception: ', ''));
                }
              },
              child: Text(codigoEnviado ? 'Redefinir Senha' : 'Enviar Codigo'),
            ),
          ],
        ),
      ),
    );
  }

  Future<void> _abrirTermosEPrivacidade() async {
    await showDialog<void>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Termos de Uso e Privacidade (LGPD)'),
        content: const SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              Text('1. Isolamento Multi-Tenant e Sigilo Profissional', style: TextStyle(fontWeight: FontWeight.bold)),
              SizedBox(height: 4),
              Text(
                'Cada escritorio opera em ambiente logicamente isolado (tenant unico), preservando o sigilo '
                'advocaticio de processos, contratos, clientes e documentos.',
              ),
              SizedBox(height: 10),
              Text('2. Direitos do Titular (LGPD — Lei 13.709/2018)', style: TextStyle(fontWeight: FontWeight.bold)),
              SizedBox(height: 4),
              Text(
                'Voce pode a qualquer momento exportar seus dados em formato JSON (Art. 18, V) ou solicitar a '
                'exclusao da sua conta diretamente pelo aplicativo (requisito LGPD, Google Play e App Store). '
                'Registros fiscais e de auditoria sao preservados apenas pelo prazo legal (Art. 16).',
              ),
              SizedBox(height: 10),
              Text('3. Seguranca e Auditoria', style: TextStyle(fontWeight: FontWeight.bold)),
              SizedBox(height: 4),
              Text(
                'Senhas sao armazenadas com hash criptografico BCrypt, tokens de sessao possuem rotacao com '
                'SHA-256, ha protecao contra forca bruta e trilha de auditoria com registro de autoria e IP.',
              ),
            ],
          ),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Fechar')),
          if (_isRegister)
            FilledButton(
              onPressed: () {
                setState(() => _aceitouTermos = true);
                Navigator.pop(ctx);
              },
              child: const Text('Li e Aceito'),
            ),
        ],
      ),
    );
  }
}
