import Foundation
import Security

/// Manages the local SQLCipher passphrase in iOS Keychain and the explicit
/// opt-in flag for unencrypted fallback until SQLCipher is linked on macOS.
enum KeychainHelper {
    private static let service = "com.example.app11.sqlcipher"
    private static let account = "database-key"
    private static let fallbackPrefKey = "app11_allow_unencrypted_fallback"

    /// Explicit opt-in flag stored in UserDefaults.
    /// Defaults to `true` only until SQLCipher/OpenSSL is linked on macOS;
    /// users can disable it to enforce fail-closed encryption verification.
    static var allowUnencryptedFallback: Bool {
        get {
            let defaults = UserDefaults.standard
            if defaults.object(forKey: fallbackPrefKey) == nil {
                return true
            }
            return defaults.bool(forKey: fallbackPrefKey)
        }
        set {
            UserDefaults.standard.set(newValue, forKey: fallbackPrefKey)
        }
    }

    static var hasStoredKey: Bool {
        loadKey() != nil
    }

    /// Returns the existing Keychain passphrase, or generates and stores a new 32-byte hex key.
    static func getOrCreateKey() -> String? {
        if let existing = loadKey() {
            return existing
        }
        var bytes = [UInt8](repeating: 0, count: 32)
        let status = SecRandomCopyBytes(kSecRandomDefault, bytes.count, &bytes)
        guard status == errSecSuccess else { return nil }
        let hex = bytes.map { String(format: "%02x", $0) }.joined()
        return saveKey(hex) ? hex : nil
    }

    static func loadKey() -> String? {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account,
            kSecReturnData as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var result: AnyObject?
        let status = SecItemCopyMatching(query as CFDictionary, &result)
        guard status == errSecSuccess, let data = result as? Data else {
            return nil
        }
        return String(data: data, encoding: .utf8)
    }

    @discardableResult
    static func saveKey(_ value: String) -> Bool {
        guard let data = value.data(using: .utf8) else { return false }
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account
        ]
        SecItemDelete(query as CFDictionary)
        var attrs = query
        attrs[kSecValueData as String] = data
        attrs[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        return SecItemAdd(attrs as CFDictionary, nil) == errSecSuccess
    }

    @discardableResult
    static func deleteKey() -> Bool {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: account
        ]
        let status = SecItemDelete(query as CFDictionary)
        return status == errSecSuccess || status == errSecItemNotFound
    }
}
