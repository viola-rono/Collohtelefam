#ifndef TELEFAM_C_BRIDGE_H
#define TELEFAM_C_BRIDGE_H

#include <stdint.h>
#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct {
    char* nonce_b64;
    char* ciphertext_b64;
    char* tag_b64;
} TelefamCEnvelope;

char* telefam_normalize_e164(const char* dial_code, const char* national_number);

char* telefam_compute_device_fingerprint(const char* canonical_signals, const char* app_salt);

int64_t telefam_cooldown_seconds_for_attempt(int32_t send_attempt_count);

TelefamCEnvelope telefam_encrypt_envelope(
    const uint8_t* psk_32,
    size_t psk_len,
    const uint8_t* nonce_12,
    size_t nonce_len,
    const char* aad,
    const char* plaintext
);

char* telefam_decrypt_envelope(
    const uint8_t* psk_32,
    size_t psk_len,
    const char* nonce_b64,
    const char* aad,
    const char* ciphertext_b64,
    const char* tag_b64
);

void telefam_free_string(char* ptr);
void telefam_free_envelope(TelefamCEnvelope env);

int32_t telefam_derive_backup_wrapping_key(
    const char* secret,
    const uint8_t* salt,
    size_t salt_len,
    uint32_t iterations,
    uint8_t out_key_32[32]
);

char* telefam_format_safety_number_blocks(const char* digits60);

char* telefam_compute_sticker_cache_digest(const char* sticker_id, const char* media_url);

#ifdef __cplusplus
}
#endif

#endif  // TELEFAM_C_BRIDGE_H
