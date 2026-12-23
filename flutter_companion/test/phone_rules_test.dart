import 'package:flutter_test/flutter_test.dart';
import 'package:la_familia_flutter/data/phone_rules.dart';

void main() {
  const egypt = Country('EG', '🇪🇬', '+20');
  const uk = Country('GB', '🇬🇧', '+44');

  test('an Egyptian number typed the home way loses its first 0', () {
    expect(PhoneRules.fullNumber(egypt, '0100 000 0001'), '+201000000001');
    expect(PhoneRules.fullNumber(egypt, '100-000-0001'), '+201000000001');
  });

  test('the country code typed again is dropped', () {
    expect(PhoneRules.fullNumber(egypt, '201000000001'), '+201000000001');
    expect(PhoneRules.fullNumber(egypt, '00201000000001'), '+201000000001');
  });

  test('Egyptian mobiles have 10 digits starting with 1', () {
    expect(PhoneRules.fullNumber(egypt, '22345678'), isNull);
    expect(PhoneRules.fullNumber(egypt, '100000000'), isNull);
  });

  test('other countries allow 6 to 12 digits', () {
    expect(PhoneRules.fullNumber(uk, '07700 900123'), '+447700900123');
    expect(PhoneRules.fullNumber(uk, '12345'), isNull);
  });

  test('pretty groups an Egyptian number as 3 3 4', () {
    expect(PhoneRules.pretty('+201000000001'), '+20 100 000 0001');
  });

  test('code is digits only, at most six, and complete at six', () {
    expect(PhoneRules.cleanCode('12a34 5678'), '123456');
    expect(PhoneRules.isCompleteCode('123456'), isTrue);
    expect(PhoneRules.isCompleteCode('12345'), isFalse);
  });

  test('countdown shows minutes and seconds', () {
    expect(PhoneRules.countdown(60), '1:00');
    expect(PhoneRules.countdown(5), '0:05');
    expect(PhoneRules.countdown(-3), '0:00');
  });
}
