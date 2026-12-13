import 'package:dio/dio.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:shared_preferences/shared_preferences.dart';

class ApiClient {
  static final ApiClient _instance = ApiClient._internal();
  factory ApiClient() => _instance;

  late final Dio dio;
  final FlutterSecureStorage storage = const FlutterSecureStorage();
  static const String _prefKey = 'api_base_url';

  static String get defaultBaseUrl {
    const envUrl = String.fromEnvironment('API_BASE_URL');
    if (envUrl.isNotEmpty) return envUrl;
    if (kIsWeb) return 'http://localhost:8080/api';
    if (defaultTargetPlatform == TargetPlatform.android) {
      return 'http://localhost:8080/api';
    }
    return 'http://localhost:8080/api';
  }

  String get currentBaseUrl => dio.options.baseUrl;

  ApiClient._internal() {
    dio = Dio(BaseOptions(
      baseUrl: defaultBaseUrl,
      connectTimeout: const Duration(seconds: 15),
      receiveTimeout: const Duration(seconds: 30),
      headers: {'Content-Type': 'application/json'},
    ));

    dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) async {
        final token = await storage.read(key: 'studyspark_token');
        if (token != null && token.isNotEmpty) {
          options.headers['Authorization'] = 'Bearer $token';
        }
        return handler.next(options);
      },
    ));
  }

  Future<void> init() async {
    final prefs = await SharedPreferences.getInstance();
    final saved = prefs.getString(_prefKey);
    if (saved != null && saved.isNotEmpty) {
      dio.options.baseUrl = saved;
      return;
    }

    const envUrl = String.fromEnvironment('API_BASE_URL');
    if (envUrl.isNotEmpty) {
      dio.options.baseUrl = envUrl;
      return;
    }

    if (!kIsWeb && defaultTargetPlatform == TargetPlatform.android) {
      // Probe localhost (USB adb reverse) first, then 10.0.2.2 (Android Emulator)
      for (final candidate in ['http://localhost:8080/api', 'http://10.0.2.2:8080/api']) {
        if (await testConnection(candidate)) {
          dio.options.baseUrl = candidate;
          return;
        }
      }
    }
  }

  Future<void> setBaseUrl(String url) async {
    var normalized = url.trim();
    if (normalized.endsWith('/')) {
      normalized = normalized.substring(0, normalized.length - 1);
    }
    if (!normalized.endsWith('/api')) {
      normalized = '$normalized/api';
    }
    dio.options.baseUrl = normalized;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_prefKey, normalized);
  }

  Future<bool> testConnection(String baseUrl) async {
    try {
      var normalized = baseUrl.trim();
      if (normalized.endsWith('/')) {
        normalized = normalized.substring(0, normalized.length - 1);
      }
      if (!normalized.endsWith('/api')) {
        normalized = '$normalized/api';
      }
      final probe = Dio(BaseOptions(
        connectTimeout: const Duration(seconds: 2),
        receiveTimeout: const Duration(seconds: 2),
      ));
      final res = await probe.get('$normalized/health');
      return res.statusCode == 200;
    } catch (_) {
      return false;
    }
  }

  static String parseError(Object error) {
    if (error is DioException) {
      final data = error.response?.data;
      if (data is Map && data['message'] != null) {
        return data['message'].toString();
      }
      if (error.type == DioExceptionType.connectionTimeout ||
          error.type == DioExceptionType.connectionError) {
        return 'Cannot reach StudySpark server (${ApiClient().currentBaseUrl}). Tap "Server Settings" below to configure.';
      }
      return error.message ?? 'Network error';
    }
    return error.toString();
  }
}
