import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../core/api_client.dart';

class AuthProvider extends ChangeNotifier {
  final ApiClient _api = ApiClient();

  Map<String, dynamic>? _user;
  String? _token;
  bool _initialized = false;
  bool _loading = false;
  ThemeMode _themeMode = ThemeMode.light;
  String _language = 'en';

  Map<String, dynamic>? get user => _user;
  String? get token => _token;
  bool get isAuthenticated => _token != null && _token!.isNotEmpty;
  bool get initialized => _initialized;
  bool get loading => _loading;
  ThemeMode get themeMode => _themeMode;
  String get language => _language;

  Future<void> init() async {
    await _api.init();
    final prefs = await SharedPreferences.getInstance();
    _themeMode = prefs.getString('theme') == 'dark' ? ThemeMode.dark : ThemeMode.light;
    _language = prefs.getString('language') ?? 'en';
    _token = await _api.storage.read(key: 'studyspark_token');
    if (_token != null && _token!.isNotEmpty) {
      try {
        await refreshProfile();
      } catch (_) {
        await logout();
      }
    }
    _initialized = true;
    notifyListeners();
  }

  Future<void> login(String email, String password) async {
    _loading = true;
    notifyListeners();
    try {
      final res = await _api.dio.post('/auth/login', data: {'email': email, 'password': password});
      _token = res.data['token'];
      _user = Map<String, dynamic>.from(res.data['user']);
      await _api.storage.write(key: 'studyspark_token', value: _token);
      notifyListeners();
    } finally {
      _loading = false;
      notifyListeners();
    }
  }

  Future<void> signup(String fullName, String email, String password) async {
    _loading = true;
    notifyListeners();
    try {
      final res = await _api.dio.post('/auth/signup', data: {
        'fullName': fullName,
        'email': email,
        'password': password,
      });
      _token = res.data['token'];
      _user = Map<String, dynamic>.from(res.data['user']);
      await _api.storage.write(key: 'studyspark_token', value: _token);
      notifyListeners();
    } finally {
      _loading = false;
      notifyListeners();
    }
  }

  Future<void> refreshProfile() async {
    final res = await _api.dio.get('/users/me');
    _user = Map<String, dynamic>.from(res.data);
    notifyListeners();
  }

  Future<void> toggleTheme() async {
    _themeMode = _themeMode == ThemeMode.light ? ThemeMode.dark : ThemeMode.light;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('theme', _themeMode == ThemeMode.dark ? 'dark' : 'light');
    if (isAuthenticated) {
      await _api.dio.put('/users/me', data: {
        'themeMode': _themeMode == ThemeMode.dark ? 'dark' : 'light',
      }).catchError((_) => throw Exception());
    }
    notifyListeners();
  }

  Future<void> setLanguage(String lang) async {
    _language = lang;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('language', lang);
    if (isAuthenticated) {
      await _api.dio.put('/users/me', data: {'language': lang}).catchError((_) => throw Exception());
    }
    notifyListeners();
  }

  Future<void> logout() async {
    _token = null;
    _user = null;
    await _api.storage.delete(key: 'studyspark_token');
    notifyListeners();
  }
}
