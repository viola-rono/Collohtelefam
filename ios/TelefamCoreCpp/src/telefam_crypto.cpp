#include "telefam_crypto.hpp"

#include <algorithm>
#include <cctype>
#include <cstring>

namespace telefam::core {
namespace {

constexpr uint32_t kSha256K[64] = {
    0x428a2f98u, 0x71374491u, 0xb5c0fbcfu, 0xe9b5dba5u, 0x3956c25bu, 0x59f111f1u,
    0x923f82a4u, 0xab1c5ed5u, 0xd807aa98u, 0x12835b01u, 0x243185beu, 0x550c7dc3u,
    0x72be5d74u, 0x80deb1feu, 0x9bdc06a7u, 0xc19bf174u, 0xe49b69c1u, 0xefbe4786u,
    0x0fc19dc6u, 0x240ca1ccu, 0x2de92c6fu, 0x4a7484aau, 0x5cb0a9dcu, 0x76f988dau,
    0x983e5152u, 0xa831c66du, 0xb00327c8u, 0xbf597fc7u, 0xc6e00bf3u, 0xd5a79147u,
    0x06ca6351u, 0x14292967u, 0x27b70a85u, 0x2e1b2138u, 0x4d2c6dfcu, 0x53380d13u,
    0x650a7354u, 0x766a0abbu, 0x81c2c92eu, 0x92722c85u, 0xa2bfe8a1u, 0xa81a664bu,
    0xc24b8b70u, 0xc76c51a3u, 0xd192e819u, 0xd6990624u, 0xf40e3585u, 0x106aa070u,
    0x19a4c116u, 0x1e376c08u, 0x2748774cu, 0x34b0bcb5u, 0x391c0cb3u, 0x4ed8aa4au,
    0x5b9cca4fu, 0x682e6ff3u, 0x748f82eeu, 0x78a5636fu, 0x84c87814u, 0x8cc70208u,
    0x90befffau, 0xa4506cebu, 0xbef9a3f7u, 0xc67178f2u};

inline uint32_t rotr(uint32_t x, uint32_t n) {
  return (x >> n) | (x << (32u - n));
}

inline uint32_t rotl(uint32_t x, uint32_t n) {
  return (x << n) | (x >> (32u - n));
}

inline uint32_t load_le32(const uint8_t* p) {
  return static_cast<uint32_t>(p[0]) |
         (static_cast<uint32_t>(p[1]) << 8) |
         (static_cast<uint32_t>(p[2]) << 16) |
         (static_cast<uint32_t>(p[3]) << 24);
}

inline void store_le32(uint8_t* p, uint32_t v) {
  p[0] = static_cast<uint8_t>(v & 0xffu);
  p[1] = static_cast<uint8_t>((v >> 8) & 0xffu);
  p[2] = static_cast<uint8_t>((v >> 16) & 0xffu);
  p[3] = static_cast<uint8_t>((v >> 24) & 0xffu);
}

void chacha20_quarter_round(uint32_t& a, uint32_t& b, uint32_t& c, uint32_t& d) {
  a += b; d = rotl(d ^ a, 16);
  c += d; b = rotl(b ^ c, 12);
  a += b; d = rotl(d ^ a, 8);
  c += d; b = rotl(b ^ c, 7);
}

void chacha20_block(
    const std::array<uint8_t, 32>& key,
    uint32_t counter,
    const std::array<uint8_t, 12>& nonce,
    uint8_t out[64]) {
  uint32_t state[16] = {
      0x61707865u, 0x3320646eu, 0x79622d32u, 0x6b206574u,
      load_le32(&key[0]),  load_le32(&key[4]),  load_le32(&key[8]),  load_le32(&key[12]),
      load_le32(&key[16]), load_le32(&key[20]), load_le32(&key[24]), load_le32(&key[28]),
      counter,
      load_le32(&nonce[0]), load_le32(&nonce[4]), load_le32(&nonce[8])};

  uint32_t working[16];
  std::memcpy(working, state, sizeof(state));

  for (int i = 0; i < 10; ++i) {
    chacha20_quarter_round(working[0], working[4], working[8], working[12]);
    chacha20_quarter_round(working[1], working[5], working[9], working[13]);
    chacha20_quarter_round(working[2], working[6], working[10], working[14]);
    chacha20_quarter_round(working[3], working[7], working[11], working[15]);
    chacha20_quarter_round(working[0], working[5], working[10], working[15]);
    chacha20_quarter_round(working[1], working[6], working[11], working[12]);
    chacha20_quarter_round(working[2], working[7], working[8], working[13]);
    chacha20_quarter_round(working[3], working[4], working[9], working[14]);
  }

  for (int i = 0; i < 16; ++i) {
    store_le32(&out[i * 4], working[i] + state[i]);
  }
}

std::vector<uint8_t> chacha20_xor(
    const std::array<uint8_t, 32>& key,
    const std::array<uint8_t, 12>& nonce,
    const std::vector<uint8_t>& input) {
  std::vector<uint8_t> output(input.size());
  uint8_t block[64];
  uint32_t counter = 1;
  size_t offset = 0;
  while (offset < input.size()) {
    chacha20_block(key, counter++, nonce, block);
    size_t chunk = std::min<size_t>(64, input.size() - offset);
    for (size_t i = 0; i < chunk; ++i) {
      output[offset + i] = input[offset + i] ^ block[i];
    }
    offset += chunk;
  }
  return output;
}

}  // namespace

std::array<uint8_t, 32> sha256(const std::vector<uint8_t>& data) {
  uint32_t h[8] = {
      0x6a09e667u, 0xbb67ae85u, 0x3c6ef372u, 0xa54ff53au,
      0x510e527fu, 0x9b05688cu, 0x1f83d9abu, 0x5be0cd19u};

  std::vector<uint8_t> padded = data;
  uint64_t bit_len = static_cast<uint64_t>(data.size()) * 8ULL;
  padded.push_back(0x80u);
  while ((padded.size() % 64) != 56) {
    padded.push_back(0x00u);
  }
  for (int i = 7; i >= 0; --i) {
    padded.push_back(static_cast<uint8_t>((bit_len >> (i * 8)) & 0xffu));
  }

  for (size_t chunk = 0; chunk < padded.size(); chunk += 64) {
    uint32_t w[64];
    for (int i = 0; i < 16; ++i) {
      size_t idx = chunk + static_cast<size_t>(i * 4);
      w[i] = (static_cast<uint32_t>(padded[idx]) << 24) |
             (static_cast<uint32_t>(padded[idx + 1]) << 16) |
             (static_cast<uint32_t>(padded[idx + 2]) << 8) |
             static_cast<uint32_t>(padded[idx + 3]);
    }
    for (int i = 16; i < 64; ++i) {
      uint32_t s0 = rotr(w[i - 15], 7) ^ rotr(w[i - 15], 18) ^ (w[i - 15] >> 3);
      uint32_t s1 = rotr(w[i - 2], 17) ^ rotr(w[i - 2], 19) ^ (w[i - 2] >> 10);
      w[i] = w[i - 16] + s0 + w[i - 7] + s1;
    }

    uint32_t a = h[0], b = h[1], c = h[2], d = h[3];
    uint32_t e = h[4], f = h[5], g = h[6], hh = h[7];

    for (int i = 0; i < 64; ++i) {
      uint32_t S1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25);
      uint32_t ch = (e & f) ^ ((~e) & g);
      uint32_t temp1 = hh + S1 + ch + kSha256K[i] + w[i];
      uint32_t S0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22);
      uint32_t maj = (a & b) ^ (a & c) ^ (b & c);
      uint32_t temp2 = S0 + maj;

      hh = g;
      g = f;
      f = e;
      e = d + temp1;
      d = c;
      c = b;
      b = a;
      a = temp1 + temp2;
    }

    h[0] += a; h[1] += b; h[2] += c; h[3] += d;
    h[4] += e; h[5] += f; h[6] += g; h[7] += hh;
  }

  std::array<uint8_t, 32> digest{};
  for (int i = 0; i < 8; ++i) {
    digest[i * 4] = static_cast<uint8_t>((h[i] >> 24) & 0xffu);
    digest[i * 4 + 1] = static_cast<uint8_t>((h[i] >> 16) & 0xffu);
    digest[i * 4 + 2] = static_cast<uint8_t>((h[i] >> 8) & 0xffu);
    digest[i * 4 + 3] = static_cast<uint8_t>(h[i] & 0xffu);
  }
  return digest;
}

std::array<uint8_t, 32> hmac_sha256(
    const std::vector<uint8_t>& key,
    const std::vector<uint8_t>& data) {
  std::array<uint8_t, 64> block_key{};
  if (key.size() > 64) {
    auto hashed = sha256(key);
    std::copy(hashed.begin(), hashed.end(), block_key.begin());
  } else {
    std::copy(key.begin(), key.end(), block_key.begin());
  }

  std::vector<uint8_t> inner;
  inner.reserve(64 + data.size());
  for (size_t i = 0; i < 64; ++i) inner.push_back(block_key[i] ^ 0x36u);
  inner.insert(inner.end(), data.begin(), data.end());
  auto inner_hash = sha256(inner);

  std::vector<uint8_t> outer;
  outer.reserve(64 + 32);
  for (size_t i = 0; i < 64; ++i) outer.push_back(block_key[i] ^ 0x5cu);
  outer.insert(outer.end(), inner_hash.begin(), inner_hash.end());
  return sha256(outer);
}

std::array<uint8_t, 32> hkdf_sha256_32(
    const std::vector<uint8_t>& ikm,
    const std::vector<uint8_t>& salt,
    const std::string& info) {
  std::vector<uint8_t> actual_salt = salt.empty() ? std::vector<uint8_t>(32, 0) : salt;
  auto prk = hmac_sha256(actual_salt, ikm);
  std::vector<uint8_t> prk_vec(prk.begin(), prk.end());
  std::vector<uint8_t> t_input(info.begin(), info.end());
  t_input.push_back(0x01u);
  return hmac_sha256(prk_vec, t_input);
}

bool constant_time_equals(
    const std::vector<uint8_t>& a,
    const std::vector<uint8_t>& b) {
  if (a.size() != b.size()) return false;
  uint8_t diff = 0;
  for (size_t i = 0; i < a.size(); ++i) {
    diff |= (a[i] ^ b[i]);
  }
  return diff == 0;
}

std::string to_hex(const uint8_t* data, size_t len) {
  static constexpr char kHex[] = "0123456789abcdef";
  std::string out;
  out.reserve(len * 2);
  for (size_t i = 0; i < len; ++i) {
    out.push_back(kHex[(data[i] >> 4) & 0x0f]);
    out.push_back(kHex[data[i] & 0x0f]);
  }
  return out;
}

std::string base64_encode(const std::vector<uint8_t>& input) {
  static constexpr char kB64[] =
      "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
  std::string out;
  out.reserve(((input.size() + 2) / 3) * 4);
  for (size_t i = 0; i < input.size(); i += 3) {
    uint32_t b = (static_cast<uint32_t>(input[i]) << 16) |
                 ((i + 1 < input.size()) ? (static_cast<uint32_t>(input[i + 1]) << 8) : 0u) |
                 ((i + 2 < input.size()) ? static_cast<uint32_t>(input[i + 2]) : 0u);
    out.push_back(kB64[(b >> 18) & 0x3fu]);
    out.push_back(kB64[(b >> 12) & 0x3fu]);
    out.push_back((i + 1 < input.size()) ? kB64[(b >> 6) & 0x3fu] : '=');
    out.push_back((i + 2 < input.size()) ? kB64[b & 0x3fu] : '=');
  }
  return out;
}

std::optional<std::vector<uint8_t>> base64_decode(const std::string& input) {
  if (input.size() % 4 != 0) return std::nullopt;
  auto decode_char = [](char c) -> int {
    if (c >= 'A' && c <= 'Z') return c - 'A';
    if (c >= 'a' && c <= 'z') return c - 'a' + 26;
    if (c >= '0' && c <= '9') return c - '0' + 52;
    if (c == '+') return 62;
    if (c == '/') return 63;
    if (c == '=') return -2;
    return -1;
  };
  std::vector<uint8_t> out;
  out.reserve((input.size() / 4) * 3);
  for (size_t i = 0; i < input.size(); i += 4) {
    int v0 = decode_char(input[i]);
    int v1 = decode_char(input[i + 1]);
    int v2 = decode_char(input[i + 2]);
    int v3 = decode_char(input[i + 3]);
    if (v0 < 0 || v1 < 0 || v2 == -1 || v3 == -1) return std::nullopt;
    uint32_t triple = (static_cast<uint32_t>(v0) << 18) |
                      (static_cast<uint32_t>(v1) << 12) |
                      ((v2 >= 0 ? static_cast<uint32_t>(v2) : 0u) << 6) |
                      (v3 >= 0 ? static_cast<uint32_t>(v3) : 0u);
    out.push_back(static_cast<uint8_t>((triple >> 16) & 0xffu));
    if (v2 >= 0) out.push_back(static_cast<uint8_t>((triple >> 8) & 0xffu));
    if (v3 >= 0) out.push_back(static_cast<uint8_t>(triple & 0xffu));
  }
  return out;
}

std::string normalize_e164(
    const std::string& dial_code,
    const std::string& national_number) {
  std::string dial_digits;
  for (char ch : dial_code) {
    if (std::isdigit(static_cast<unsigned char>(ch))) dial_digits.push_back(ch);
  }
  std::string nat_digits;
  for (char ch : national_number) {
    if (std::isdigit(static_cast<unsigned char>(ch))) nat_digits.push_back(ch);
  }
  while (!nat_digits.empty() && nat_digits.front() == '0') {
    nat_digits.erase(nat_digits.begin());
  }
  if (dial_digits.empty() || nat_digits.empty()) return "";
  return "+" + dial_digits + nat_digits;
}

std::string compute_device_fingerprint_hex(
    const std::string& canonical_signals,
    const std::string& app_salt) {
  std::vector<uint8_t> key(app_salt.begin(), app_salt.end());
  std::vector<uint8_t> msg(canonical_signals.begin(), canonical_signals.end());
  auto mac = hmac_sha256(key, msg);
  return to_hex(mac.data(), mac.size());
}

int64_t cooldown_seconds_for_attempt(int32_t send_attempt_count) {
  if (send_attempt_count <= 1) return 60;      // 1st send -> 60s
  if (send_attempt_count == 2) return 60;      // 2nd send -> 60s
  if (send_attempt_count == 3) return 120;     // 3rd send -> 2 minutes
  if (send_attempt_count == 4) return 3600;    // 4th send -> 1 hour
  return 86400;                                // 5th+ send -> 24 hours
}

EncryptedEnvelope encrypt_envelope(
    const std::vector<uint8_t>& psk_32,
    const std::vector<uint8_t>& nonce_12,
    const std::string& aad,
    const std::string& plaintext) {
  std::array<uint8_t, 12> nonce_arr{};
  std::copy_n(nonce_12.begin(), std::min<size_t>(12, nonce_12.size()), nonce_arr.begin());

  auto enc_key = hkdf_sha256_32(psk_32, nonce_12, "telefam-enc-v1");
  auto mac_key = hkdf_sha256_32(psk_32, nonce_12, "telefam-mac-v1");

  std::vector<uint8_t> pt_bytes(plaintext.begin(), plaintext.end());
  auto ciphertext = chacha20_xor(enc_key, nonce_arr, pt_bytes);

  std::vector<uint8_t> mac_input;
  mac_input.insert(mac_input.end(), aad.begin(), aad.end());
  mac_input.push_back(0x1fu);
  mac_input.insert(mac_input.end(), nonce_arr.begin(), nonce_arr.end());
  mac_input.insert(mac_input.end(), ciphertext.begin(), ciphertext.end());

  std::vector<uint8_t> mac_key_vec(mac_key.begin(), mac_key.end());
  auto tag = hmac_sha256(mac_key_vec, mac_input);

  return EncryptedEnvelope{
      .nonce_b64 = base64_encode(std::vector<uint8_t>(nonce_arr.begin(), nonce_arr.end())),
      .ciphertext_b64 = base64_encode(ciphertext),
      .tag_b64 = base64_encode(std::vector<uint8_t>(tag.begin(), tag.end()))};
}

std::optional<std::string> decrypt_envelope(
    const std::vector<uint8_t>& psk_32,
    const std::string& nonce_b64,
    const std::string& aad,
    const std::string& ciphertext_b64,
    const std::string& tag_b64) {
  auto nonce_opt = base64_decode(nonce_b64);
  auto ct_opt = base64_decode(ciphertext_b64);
  auto tag_opt = base64_decode(tag_b64);
  if (!nonce_opt || !ct_opt || !tag_opt || nonce_opt->size() != 12) {
    return std::nullopt;
  }

  std::array<uint8_t, 12> nonce_arr{};
  std::copy_n(nonce_opt->begin(), 12, nonce_arr.begin());

  auto enc_key = hkdf_sha256_32(psk_32, *nonce_opt, "telefam-enc-v1");
  auto mac_key = hkdf_sha256_32(psk_32, *nonce_opt, "telefam-mac-v1");

  std::vector<uint8_t> mac_input;
  mac_input.insert(mac_input.end(), aad.begin(), aad.end());
  mac_input.push_back(0x1fu);
  mac_input.insert(mac_input.end(), nonce_arr.begin(), nonce_arr.end());
  mac_input.insert(mac_input.end(), ct_opt->begin(), ct_opt->end());

  std::vector<uint8_t> mac_key_vec(mac_key.begin(), mac_key.end());
  auto expected_tag = hmac_sha256(mac_key_vec, mac_input);
  std::vector<uint8_t> expected_vec(expected_tag.begin(), expected_tag.end());

  if (!constant_time_equals(expected_vec, *tag_opt)) {
    return std::nullopt;
  }

  auto pt = chacha20_xor(enc_key, nonce_arr, *ct_opt);
  return std::string(pt.begin(), pt.end());
}

std::array<uint8_t, 32> derive_backup_wrapping_key(
    const std::string& secret,
    const std::vector<uint8_t>& salt,
    uint32_t iterations) {
  std::vector<uint8_t> key_bytes(secret.begin(), secret.end());
  uint32_t safe_iters = std::max<uint32_t>(1000u, iterations);
  std::vector<uint8_t> block_input = salt;
  block_input.push_back(0x00u);
  block_input.push_back(0x00u);
  block_input.push_back(0x00u);
  block_input.push_back(0x01u);

  auto u = hmac_sha256(key_bytes, block_input);
  std::array<uint8_t, 32> result = u;
  for (uint32_t iter = 1; iter < safe_iters; ++iter) {
    std::vector<uint8_t> prev(u.begin(), u.end());
    u = hmac_sha256(key_bytes, prev);
    for (size_t i = 0; i < 32; ++i) {
      result[i] ^= u[i];
    }
  }
  return result;
}

std::string format_safety_number_blocks(const std::string& digits60) {
  std::string clean;
  clean.reserve(60);
  for (char ch : digits60) {
    if (std::isdigit(static_cast<unsigned char>(ch))) {
      clean.push_back(ch);
    }
  }
  if (clean.empty()) return "";
  std::string out;
  out.reserve(clean.size() + 12);
  for (size_t i = 0; i < clean.size(); ++i) {
    if (i > 0 && (i % 5) == 0) {
      out.push_back(((i / 5) % 4 == 0) ? '\n' : ' ');
    }
    out.push_back(clean[i]);
  }
  return out;
}

std::string compute_sticker_cache_digest(
    const std::string& sticker_id,
    const std::string& media_url) {
  std::string joined = sticker_id + "|" + media_url;
  std::vector<uint8_t> bytes(joined.begin(), joined.end());
  auto hash = sha256(bytes);
  return to_hex(hash.data(), hash.size());
}

}  // namespace telefam::core
