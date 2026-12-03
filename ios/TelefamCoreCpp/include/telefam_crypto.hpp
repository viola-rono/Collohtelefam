#ifndef TELEFAM_CRYPTO_HPP
#define TELEFAM_CRYPTO_HPP

#include <array>
#include <cstdint>
#include <optional>
#include <string>
#include <vector>

namespace telefam::core {

struct EncryptedEnvelope {
  std::string nonce_b64;
  std::string ciphertext_b64;
  std::string tag_b64;
};

std::array<uint8_t, 32> sha256(const std::vector<uint8_t>& data);
std::array<uint8_t, 32> hmac_sha256(
    const std::vector<uint8_t>& key,
    const std::vector<uint8_t>& data);

std::array<uint8_t, 32> hkdf_sha256_32(
    const std::vector<uint8_t>& ikm,
    const std::vector<uint8_t>& salt,
    const std::string& info);

bool constant_time_equals(
    const std::vector<uint8_t>& a,
    const std::vector<uint8_t>& b);

std::string to_hex(const uint8_t* data, size_t len);
std::string base64_encode(const std::vector<uint8_t>& input);
std::optional<std::vector<uint8_t>> base64_decode(const std::string& input);

std::string normalize_e164(
    const std::string& dial_code,
    const std::string& national_number);

std::string compute_device_fingerprint_hex(
    const std::string& canonical_signals,
    const std::string& app_salt);

int64_t cooldown_seconds_for_attempt(int32_t send_attempt_count);

EncryptedEnvelope encrypt_envelope(
    const std::vector<uint8_t>& psk_32,
    const std::vector<uint8_t>& nonce_12,
    const std::string& aad,
    const std::string& plaintext);

std::optional<std::string> decrypt_envelope(
    const std::vector<uint8_t>& psk_32,
    const std::string& nonce_b64,
    const std::string& aad,
    const std::string& ciphertext_b64,
    const std::string& tag_b64);

std::array<uint8_t, 32> derive_backup_wrapping_key(
    const std::string& secret,
    const std::vector<uint8_t>& salt,
    uint32_t iterations);

std::string format_safety_number_blocks(const std::string& digits60);

std::string compute_sticker_cache_digest(
    const std::string& sticker_id,
    const std::string& media_url);

}  // namespace telefam::core

#endif  // TELEFAM_CRYPTO_HPP
