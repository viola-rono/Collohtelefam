#include <jni.h>
#include <string>
#include <vector>

#include "telefam_crypto.hpp"

namespace {

std::string jstring_to_std(JNIEnv* env, jstring jstr) {
  if (!jstr) return "";
  const char* chars = env->GetStringUTFChars(jstr, nullptr);
  if (!chars) return "";
  std::string result(chars);
  env->ReleaseStringUTFChars(jstr, chars);
  return result;
}

std::vector<uint8_t> jbytearray_to_vec(JNIEnv* env, jbyteArray arr) {
  if (!arr) return {};
  jsize len = env->GetArrayLength(arr);
  std::vector<uint8_t> out(static_cast<size_t>(len));
  env->GetByteArrayRegion(arr, 0, len, reinterpret_cast<jbyte*>(out.data()));
  return out;
}

}  // namespace

extern "C" JNIEXPORT jstring JNICALL
Java_com_telefam_tele_app_core_TelefamNativeCore_nativeNormalizeE164(
    JNIEnv* env,
    jobject /* thiz */,
    jstring dial_code,
    jstring national_number) {
  auto result = telefam::core::normalize_e164(
      jstring_to_std(env, dial_code),
      jstring_to_std(env, national_number));
  return env->NewStringUTF(result.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_telefam_tele_app_core_TelefamNativeCore_nativeComputeDeviceFingerprint(
    JNIEnv* env,
    jobject /* thiz */,
    jstring canonical_signals,
    jstring app_salt) {
  auto fp = telefam::core::compute_device_fingerprint_hex(
      jstring_to_std(env, canonical_signals),
      jstring_to_std(env, app_salt));
  return env->NewStringUTF(fp.c_str());
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_telefam_tele_app_core_TelefamNativeCore_nativeCooldownSecondsForAttempt(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jint attempt_count) {
  return static_cast<jlong>(telefam::core::cooldown_seconds_for_attempt(attempt_count));
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_telefam_tele_app_core_TelefamNativeCore_nativeEncryptEnvelope(
    JNIEnv* env,
    jobject /* thiz */,
    jbyteArray psk_bytes,
    jbyteArray nonce_bytes,
    jstring aad,
    jstring plaintext) {
  auto psk = jbytearray_to_vec(env, psk_bytes);
  auto nonce = jbytearray_to_vec(env, nonce_bytes);
  auto env_out = telefam::core::encrypt_envelope(
      psk,
      nonce,
      jstring_to_std(env, aad),
      jstring_to_std(env, plaintext));
  std::string packed = env_out.nonce_b64 + "|" + env_out.ciphertext_b64 + "|" + env_out.tag_b64;
  return env->NewStringUTF(packed.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_telefam_tele_app_core_TelefamNativeCore_nativeDecryptEnvelope(
    JNIEnv* env,
    jobject /* thiz */,
    jbyteArray psk_bytes,
    jstring nonce_b64,
    jstring aad,
    jstring ciphertext_b64,
    jstring tag_b64) {
  auto psk = jbytearray_to_vec(env, psk_bytes);
  auto pt = telefam::core::decrypt_envelope(
      psk,
      jstring_to_std(env, nonce_b64),
      jstring_to_std(env, aad),
      jstring_to_std(env, ciphertext_b64),
      jstring_to_std(env, tag_b64));
  if (!pt.has_value()) return nullptr;
  return env->NewStringUTF(pt->c_str());
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_telefam_tele_app_core_TelefamNativeCore_nativeDeriveBackupWrappingKey(
    JNIEnv* env,
    jobject /* thiz */,
    jstring secret,
    jbyteArray salt_bytes,
    jint iterations) {
  auto salt = jbytearray_to_vec(env, salt_bytes);
  auto key = telefam::core::derive_backup_wrapping_key(
      jstring_to_std(env, secret),
      salt,
      static_cast<uint32_t>(iterations > 0 ? iterations : 10000));
  jbyteArray out = env->NewByteArray(static_cast<jsize>(key.size()));
  env->SetByteArrayRegion(out, 0, static_cast<jsize>(key.size()), reinterpret_cast<const jbyte*>(key.data()));
  return out;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_telefam_tele_app_core_TelefamNativeCore_nativeFormatSafetyNumberBlocks(
    JNIEnv* env,
    jobject /* thiz */,
    jstring digits60) {
  auto formatted = telefam::core::format_safety_number_blocks(jstring_to_std(env, digits60));
  return env->NewStringUTF(formatted.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_telefam_tele_app_core_TelefamNativeCore_nativeComputeStickerCacheDigest(
    JNIEnv* env,
    jobject /* thiz */,
    jstring sticker_id,
    jstring media_url) {
  auto digest = telefam::core::compute_sticker_cache_digest(
      jstring_to_std(env, sticker_id),
      jstring_to_std(env, media_url));
  return env->NewStringUTF(digest.c_str());
}
