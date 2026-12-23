/// A country in the picker: its flag and calling code.
class Country {
  const Country(this.iso, this.flag, this.dialCode);
  final String iso, flag, dialCode;
}

/// Phone number and SMS code rules (the same as La Familia's PhoneRules.kt), kept free of
/// Flutter so they can be tested.
class PhoneRules {
  static const codeLength = 6;

  /// Seconds before "Resend code" can be tapped.
  static const resendSeconds = 60;

  /// Egypt first (the default), then nearby countries and the big ones abroad.
  static const countries = [
    Country('EG', '🇪🇬', '+20'),
    Country('SA', '🇸🇦', '+966'),
    Country('AE', '🇦🇪', '+971'),
    Country('KW', '🇰🇼', '+965'),
    Country('QA', '🇶🇦', '+974'),
    Country('JO', '🇯🇴', '+962'),
    Country('GB', '🇬🇧', '+44'),
    Country('DE', '🇩🇪', '+49'),
    Country('US', '🇺🇸', '+1'),
  ];

  static String _digits(String s) => s.replaceAll(RegExp(r'\D'), '');

  /// The full number Firebase wants ("+201000000001"), or null if it cannot be one.
  /// Spaces, dashes and the leading 0 people type at home ("0100 …") are dropped.
  static String? fullNumber(Country country, String typed) {
    var digits = _digits(typed);
    final code = country.dialCode.substring(1);
    if (digits.startsWith('00$code')) {
      digits = digits.substring(2 + code.length);
    } else if (digits.startsWith(code) && digits.length > 10) {
      digits = digits.substring(code.length);
    }
    digits = digits.replaceFirst(RegExp(r'^0+'), '');
    final ok = country.iso == 'EG'
        ? digits.length == 10 && digits.startsWith('1')
        : digits.length >= 6 && digits.length <= 12;
    return ok ? country.dialCode + digits : null;
  }

  /// "+20 100 000 0001": easier to read back than one long run of digits.
  static String pretty(String full) {
    final country = countries.where((c) => full.startsWith(c.dialCode)).firstOrNull;
    if (country == null) return full;
    final rest = full.substring(country.dialCode.length);
    final List<String> groups;
    if (rest.length == 10) {
      groups = [rest.substring(0, 3), rest.substring(3, 6), rest.substring(6)];
    } else {
      groups = [for (var i = 0; i < rest.length; i += 3) rest.substring(i, (i + 3).clamp(0, rest.length))];
    }
    return '${country.dialCode} ${groups.join(' ')}';
  }

  /// Only digits, at most six.
  static String cleanCode(String typed) {
    final d = _digits(typed);
    return d.length > codeLength ? d.substring(0, codeLength) : d;
  }

  static bool isCompleteCode(String code) => code.length == codeLength && _digits(code) == code;

  /// "0:45" for the resend timer.
  static String countdown(int seconds) {
    final s = seconds < 0 ? 0 : seconds;
    return '${s ~/ 60}:${(s % 60).toString().padLeft(2, '0')}';
  }
}
