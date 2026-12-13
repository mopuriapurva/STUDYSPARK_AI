class AppStrings {
  static const Map<String, Map<String, String>> _values = {
    'en': {
      'appName': 'StudySpark',
      'tagline': 'Plan Smart. Study Better. Achieve More.',
      'home': 'Home',
      'tasks': 'Tasks',
      'study': 'Study',
      'focus': 'Focus',
      'progress': 'Progress',
      'login': 'Login',
      'signup': 'Sign Up',
      'logout': 'Logout',
    },
    'te': {
      'appName': 'స్టడీస్పార్క్',
      'tagline': 'తెలివిగా ప్లాన్ చేయండి. బాగా చదవండి.',
      'home': 'హోమ్',
      'tasks': 'పనులు',
      'study': 'అధ్యయనం',
      'focus': 'ఫోకస్',
      'progress': 'పురోగతి',
      'login': 'లాగిన్',
      'signup': 'సైన్ అప్',
      'logout': 'లాగ్ అవుట్',
    },
    'hi': {
      'appName': 'स्टडीस्पार्क',
      'tagline': 'स्मार्ट योजना बनाएं। बेहतर पढ़ें।',
      'home': 'होम',
      'tasks': 'कार्य',
      'study': 'अध्ययन',
      'focus': 'फोकस',
      'progress': 'प्रगति',
      'login': 'लॉगिन',
      'signup': 'साइन अप',
      'logout': 'लॉग आउट',
    },
  };

  static String t(String lang, String key) {
    return _values[lang]?[key] ?? _values['en']![key] ?? key;
  }
}
