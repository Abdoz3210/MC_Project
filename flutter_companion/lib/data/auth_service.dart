import 'dart:async';
import 'dart:typed_data';

import 'package:cloud_firestore/cloud_firestore.dart';
import 'package:firebase_auth/firebase_auth.dart';
import 'package:google_sign_in/google_sign_in.dart';

/// Why signing in did not work, so the screen can say it plainly.
enum AuthProblem {
  emptyFields,
  badEmail,
  weakPassword,
  emailInUse,
  wrongDetails,
  googleNotSetUp,
  googleFailed,
  invalidNumber,
  notAllowed,
  tooMany,
  wrongCode,
  codeExpired,
  network,
  failed,
}

class AuthFailure implements Exception {
  const AuthFailure(this.problem, [this.detail]);
  final AuthProblem problem;

  /// Firebase's own code, shown in debug builds to tell set-up problems apart.
  final String? detail;
}

/// The same accounts as La Familia (one Firebase project): email and password, Google, or a
/// phone number. Also keeps the public profile in users/{uid} the way La Familia writes it,
/// so people who join here can be found by name in both apps.
class AuthService {
  AuthService({FirebaseAuth? auth, FirebaseFirestore? firestore})
      : _auth = auth ?? FirebaseAuth.instance,
        _db = firestore ?? FirebaseFirestore.instance;

  final FirebaseAuth _auth;
  final FirebaseFirestore _db;

  static const defaultStatus = 'Hey there! I am using La Familia';
  static bool _googleReady = false;

  /// A phone account has no name until the person gives one ("One last step").
  static bool needsName(User user) => (user.displayName ?? '').trim().isEmpty;

  Future<void> signInWithEmail(String email, String password) async {
    try {
      await _auth.signInWithEmailAndPassword(email: email, password: password);
    } on FirebaseAuthException catch (e) {
      throw AuthFailure(_fromCode(e.code, wrongDetails: true), e.code);
    }
    await _saveProfile();
  }

  /// Creates the account, sends the "verify your email" link, and writes the public profile.
  Future<void> register(String name, String email, String password) async {
    try {
      final result = await _auth.createUserWithEmailAndPassword(email: email, password: password);
      final user = result.user!;
      await user.updateDisplayName(name);
      unawaited(user.sendEmailVerification().catchError((_) {}));
    } on FirebaseAuthException catch (e) {
      throw AuthFailure(_fromCode(e.code), e.code);
    }
    await _saveProfile(status: defaultStatus);
  }

  /// Android's own "Choose an account" sheet, then Firebase. Null means the person closed it.
  Future<void> signInWithGoogle() async {
    final String? idToken;
    try {
      if (!_googleReady) {
        await GoogleSignIn.instance.initialize();
        _googleReady = true;
      }
      final account = await GoogleSignIn.instance.authenticate();
      idToken = account.authentication.idToken;
    } on GoogleSignInException catch (e) {
      switch (e.code) {
        case GoogleSignInExceptionCode.canceled:
        case GoogleSignInExceptionCode.interrupted:
          return;
        case GoogleSignInExceptionCode.clientConfigurationError:
        case GoogleSignInExceptionCode.providerConfigurationError:
          throw AuthFailure(AuthProblem.googleNotSetUp, e.code.name);
        default:
          throw AuthFailure(AuthProblem.googleFailed, e.code.name);
      }
    }
    if (idToken == null) throw const AuthFailure(AuthProblem.googleFailed, 'no id token');
    await _signInWith(GoogleAuthProvider.credential(idToken: idToken));
  }

  /// Sends the SMS code. [onSent] gets the id needed with the code; on many phones Android
  /// reads the SMS itself and [onAutoSignedIn] runs instead, already signed in.
  Future<void> sendCode({
    required String fullNumber,
    int? resendToken,
    required void Function(String verificationId, int? resendToken) onSent,
    required void Function() onAutoSignedIn,
    required void Function(AuthFailure failure) onFailed,
  }) {
    return _auth.verifyPhoneNumber(
      phoneNumber: fullNumber,
      timeout: const Duration(seconds: 60),
      forceResendingToken: resendToken,
      codeSent: onSent,
      codeAutoRetrievalTimeout: (_) {},
      verificationCompleted: (credential) async {
        try {
          await _signInWith(credential);
          onAutoSignedIn();
        } on AuthFailure catch (f) {
          onFailed(f);
        }
      },
      verificationFailed: (e) => onFailed(AuthFailure(_fromCode(e.code, sending: true), e.code)),
    );
  }

  Future<void> verifyCode(String verificationId, String code) =>
      _signInWith(PhoneAuthProvider.credential(verificationId: verificationId, smsCode: code));

  /// "One last step": the name (and status, and maybe a photo) of a new phone account.
  Future<void> finishProfile(String name, String status, Uint8List? photo) async {
    final user = _auth.currentUser;
    if (user == null) return;
    await user.updateDisplayName(name);
    await _saveProfile(status: status);
    if (photo != null) await setPhoto(photo);
    await user.reload();
  }

  /// The profile photo, stored like La Familia does it: the JPEG in avatars/{uid}, and
  /// users/{uid}.avatarAt so the other phones know to fetch it again.
  Future<void> setPhoto(Uint8List jpeg) async {
    final uid = _auth.currentUser?.uid;
    if (uid == null) return;
    final version = DateTime.now().millisecondsSinceEpoch;
    await _db.collection('avatars').doc(uid).set({'data': Blob(jpeg), 'updatedAt': version});
    await _db.collection('users').doc(uid).set({'avatarAt': version}, SetOptions(merge: true));
  }

  Future<void> _signInWith(AuthCredential credential) async {
    try {
      await _auth.signInWithCredential(credential);
    } on FirebaseAuthException catch (e) {
      throw AuthFailure(_fromCode(e.code), e.code);
    }
    final user = _auth.currentUser;
    if (user != null && !needsName(user)) await _saveProfile();
  }

  /// users/{uid}: name for search, and the yes/no verified flags (never the email or number).
  Future<void> _saveProfile({String? status}) async {
    final user = _auth.currentUser;
    if (user == null) return;
    final email = user.email ?? '';
    final name = (user.displayName ?? '').trim().isNotEmpty ? user.displayName!.trim() : email.split('@').first;
    final data = <String, Object>{
      'name': name,
      'nameLower': name.toLowerCase(),
      'username': email.split('@').first.toLowerCase(),
      'emailVerified': user.emailVerified && email.isNotEmpty,
      'phoneVerified': (user.phoneNumber ?? '').isNotEmpty,
    };
    if (status != null) data['status'] = status;
    try {
      await _db.collection('users').doc(user.uid).set(data, SetOptions(merge: true)).timeout(const Duration(seconds: 10));
    } catch (_) {
      // The account works without it; the next sign-in writes it again.
    }
  }

  static AuthProblem _fromCode(String code, {bool sending = false, bool wrongDetails = false}) {
    switch (code) {
      case 'invalid-email':
        return AuthProblem.badEmail;
      case 'weak-password':
        return AuthProblem.weakPassword;
      case 'email-already-in-use':
      case 'account-exists-with-different-credential':
      case 'credential-already-in-use':
        return AuthProblem.emailInUse;
      case 'user-not-found':
      case 'wrong-password':
      case 'invalid-credential':
      case 'user-disabled':
        return wrongDetails ? AuthProblem.wrongDetails : AuthProblem.failed;
      case 'invalid-phone-number':
        return AuthProblem.invalidNumber;
      case 'operation-not-allowed':
      case 'billing-not-enabled':
        return AuthProblem.notAllowed;
      case 'too-many-requests':
      case 'quota-exceeded':
        return AuthProblem.tooMany;
      case 'invalid-verification-code':
        return AuthProblem.wrongCode;
      case 'session-expired':
      case 'code-expired':
        return AuthProblem.codeExpired;
      case 'network-request-failed':
        return AuthProblem.network;
      case 'invalid-verification-id':
        return sending ? AuthProblem.invalidNumber : AuthProblem.codeExpired;
      default:
        return AuthProblem.failed;
    }
  }
}
