import 'dart:convert';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Contrato de persistencia segura da sessao autenticada (accessToken + refreshToken).
abstract class SessaoStorage {
  Future<void> salvar({
    required String accessToken,
    String? refreshToken,
    required Map<String, dynamic> session,
  });

  Future<String?> lerAccessToken();
  Future<String?> lerRefreshToken();
  Future<Map<String, dynamic>?> lerSession();
  Future<void> limpar();
}

/// Implementacao de producao usando flutter_secure_storage (Keychain/Keystore/Web/Windows).
class SecureSessaoStorage implements SessaoStorage {
  SecureSessaoStorage({FlutterSecureStorage? storage})
      : _storage = storage ?? const FlutterSecureStorage();

  static const _kAccessToken = 'pa_access_token';
  static const _kRefreshToken = 'pa_refresh_token';
  static const _kSessionJson = 'pa_session_json';

  final FlutterSecureStorage _storage;

  @override
  Future<void> salvar({
    required String accessToken,
    String? refreshToken,
    required Map<String, dynamic> session,
  }) async {
    await _storage.write(key: _kAccessToken, value: accessToken);
    if (refreshToken != null && refreshToken.isNotEmpty) {
      await _storage.write(key: _kRefreshToken, value: refreshToken);
    }
    await _storage.write(key: _kSessionJson, value: jsonEncode(session));
  }

  @override
  Future<String?> lerAccessToken() async {
    try {
      return await _storage.read(key: _kAccessToken);
    } catch (_) {
      return null;
    }
  }

  @override
  Future<String?> lerRefreshToken() async {
    try {
      return await _storage.read(key: _kRefreshToken);
    } catch (_) {
      return null;
    }
  }

  @override
  Future<Map<String, dynamic>?> lerSession() async {
    try {
      final raw = await _storage.read(key: _kSessionJson);
      if (raw == null || raw.isEmpty) return null;
      return jsonDecode(raw) as Map<String, dynamic>;
    } catch (_) {
      return null;
    }
  }

  @override
  Future<void> limpar() async {
    try {
      await _storage.delete(key: _kAccessToken);
      await _storage.delete(key: _kRefreshToken);
      await _storage.delete(key: _kSessionJson);
    } catch (_) {
      // Ignora em ambientes sem canal de plataforma (ex.: testes)
    }
  }
}

/// Implementacao em memoria para testes automatizados rapidos e deterministas.
class MemoriaSessaoStorage implements SessaoStorage {
  String? _accessToken;
  String? _refreshToken;
  Map<String, dynamic>? _session;

  @override
  Future<void> salvar({
    required String accessToken,
    String? refreshToken,
    required Map<String, dynamic> session,
  }) async {
    _accessToken = accessToken;
    if (refreshToken != null && refreshToken.isNotEmpty) {
      _refreshToken = refreshToken;
    }
    _session = Map<String, dynamic>.from(session);
  }

  @override
  Future<String?> lerAccessToken() async => _accessToken;

  @override
  Future<String?> lerRefreshToken() async => _refreshToken;

  @override
  Future<Map<String, dynamic>?> lerSession() async => _session;

  @override
  Future<void> limpar() async {
    _accessToken = null;
    _refreshToken = null;
    _session = null;
  }
}
