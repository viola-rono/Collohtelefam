#include "telefam_c_bridge.h"
#include "telefam_crypto.hpp"

#include <cstdlib>
#include <cstring>
#include <string>
#include <vector>

namespace {

char* dup_cstr(const std::string& s) {
    char* out = static_cast<char*>(std::malloc(s.size() + 1));
    if (!out) return nullptr;
    std::memcpy(out, s.c_str(), s.size() + 1);
    return out;
}

}  // namespace

extern "C" {

char* telefam_normalize_e164(const char* dial_code, const char* national_number) {
    auto res = telefam::core::normalize_e164(
        dial_code ? dial_code : "",
        national_number ? national_number : ""
    );
    return dup_cstr(res);
}

char* telefam_compute_device_fingerprint(const char* canonical_signals, const char* app_salt) {
    auto res = telefam::core::compute_device_fingerprint_hex(
        canonical_signals ? canonical_signals : "",
        app_salt ? app_salt : ""
    );
    return dup_cstr(res);
}

int64_t telefam_cooldown_seconds_for_attempt(int32_t send_attempt_count) {
    return telefam::core::cooldown_seconds_for_attempt(send_attempt_count);
}

TelefamCEnvelope telefam_encrypt_envelope(
    const uint8_t* psk_32,
    size_t psk_len,
    const uint8_t* nonce_12,
    size_t nonce_len,
    const char* aad,
    const char* plaintext
) {
    std::vector<uint8_t> psk(psk_32 ? psk_32 : nullptr, psk_32 ? psk_32 + psk_len : nullptr);
    std::vector<uint8_t> nonce(nonce_12 ? nonce_12 : nullptr, nonce_12 ? nonce_12 + nonce_len : nullptr);
    auto env = telefam::core::encrypt_envelope(
        psk,
        nonce,
        aad ? aad : "",
        plaintext ? plaintext : ""
    );
    return TelefamCEnvelope{
        dup_cstr(env.nonce_b64),
        dup_cstr(env.ciphertext_b64),
        dup_cstr(env.tag_b64)
    };
}

char* telefam_decrypt_envelope(
    const uint8_t* psk_32,
    size_t psk_len,
    const char* nonce_b64,
    const char* aad,
    const char* ciphertext_b64,
    const char* tag_b64
) {
    std::vector<uint8_t> psk(psk_32 ? psk_32 : nullptr, psk_32 ? psk_32 + psk_len : nullptr);
    auto pt = telefam::core::decrypt_envelope(
        psk,
        nonce_b64 ? nonce_b64 : "",
        aad ? aad : "",
        ciphertext_b64 ? ciphertext_b64 : "",
        tag_b64 ? tag_b64 : ""
    );
    if (!pt.has_value()) return nullptr;
    return dup_cstr(*pt);
}

void telefam_free_string(char* ptr) {
    std::free(ptr);
}

void telefam_free_envelope(TelefamCEnvelope env) {
    std::free(env.nonce_b64);
    std::free(env.ciphertext_b64);
    std::free(env.tag_b64);
}

int32_t telefam_derive_backup_wrapping_key(
    const char* secret,
    const uint8_t* salt,
    size_t salt_len,
    uint32_t iterations,
    uint8_t out_key_32[32]
) {
    if (!out_key_32) return 0;
    std::vector<uint8_t> salt_vec(salt ? salt : nullptr, salt ? salt + salt_len : nullptr);
    auto key = telefam::core::derive_backup_wrapping_key(
        secret ? secret : "",
        salt_vec,
        iterations
    );
    std::memcpy(out_key_32, key.data(), 32);
    return 1;
}

char* telefam_format_safety_number_blocks(const char* digits60) {
    auto formatted = telefam::core::format_safety_number_blocks(digits60 ? digits60 : "");
    return dup_cstr(formatted);
}

char* telefam_compute_sticker_cache_digest(const char* sticker_id, const char* media_url) {
    auto digest = telefam::core::compute_sticker_cache_digest(
        sticker_id ? sticker_id : "",
        media_url ? media_url : ""
    );
    return dup_cstr(digest);
}

}
