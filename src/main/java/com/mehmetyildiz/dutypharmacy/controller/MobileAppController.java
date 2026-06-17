package com.mehmetyildiz.dutypharmacy.controller;

import com.mehmetyildiz.dutypharmacy.config.MobileAppConfigurationProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Base64;
import java.security.SecureRandom;
import java.util.Set;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@RestController
@RequestMapping({"/MobileApp", "/mobileapp"})
public class MobileAppController {

    private final MobileAppConfigurationProperties configurationProperties;
    private final ObjectMapper objectMapper;
    private final ConcurrentMap<String, PendingAdminSession> pendingAdminSessions = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();
    private static final Duration ADMIN_SESSION_TTL = Duration.ofMinutes(5);

    private record PendingAdminSession(String challenge, Instant expiresAt) {
    }

    public MobileAppController(
            MobileAppConfigurationProperties configurationProperties,
            ObjectMapper objectMapper
    ) {
        this.configurationProperties = configurationProperties;
        this.objectMapper = objectMapper;
    }

    @GetMapping({"/CheckAds", "/checkads"})
    public ResponseEntity<MobileAppConfigurationProperties> checkAds() {
        return ResponseEntity.ok(configurationProperties);
    }

    @GetMapping(value = {"/Admin", "/admin"})
    public ResponseEntity<String> adminPanel(@RequestParam(defaultValue = "false") boolean saved) {
        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML)
                .body(renderMobileAppAdminPanel(saved));
    }

    private String renderMobileAppAdminPanel(boolean saved) {
        pruneExpiredAdminSessions();
        final String challenge = generateServerChallenge();
        final String adminSessionToken = UUID.randomUUID().toString();
        pendingAdminSessions.put(adminSessionToken, new PendingAdminSession(challenge, Instant.now().plus(ADMIN_SESSION_TTL)));

        final String checkedInterstital = configurationProperties.isInterstitialAdsEnabled() ? "checked" : "";
        final String checkedBanner = configurationProperties.isBannerAdsEnabled() ? "checked" : "";
        final String checkedCollector = configurationProperties.isCollectorEnabled() ? "checked" : "";
        final String checkedCollectorStartup = configurationProperties.isCollectorRunOnStartup() ? "checked" : "";
        final String checkedCollectorScraper = configurationProperties.isCollectorScraperApiEnabled() ? "checked" : "";
        final String checkedCollectorSleep = configurationProperties.isCollectorSleepEnabled() ? "checked" : "";

        final String html = """
            <!doctype html>
            <html lang=\"en\">
            <head>
              <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\" />
              <title>Nöbetçi Eczane Admin Panel</title>
              <style>
                :root {
                  --bg: #f5f7fb;
                  --card: #ffffff;
                  --text: #17233b;
                  --muted: #64748b;
                  --border: #e2e8f0;
                  --primary: #1e3a8a;
                  --danger: #b91c1c;
                }
                body {
                  margin: 0;
                  padding: 24px;
                  font-family: Arial, sans-serif;
                  background: var(--bg);
                  color: var(--text);
                }
                .container {
                  max-width: 720px;
                  margin: 0 auto;
                }
                .card {
                  background: var(--card);
                  border: 1px solid var(--border);
                  border-radius: 12px;
                  padding: 18px;
                }
                h1, h2 {
                  margin: 0 0 8px;
                }
                h1 {
                  font-size: 24px;
                }
                .muted {
                  color: var(--muted);
                  margin-bottom: 18px;
                }
                .row {
                  margin: 12px 0;
                  display: flex;
                  align-items: center;
                  gap: 12px;
                }
                .row label {
                  flex: 1;
                }
                input[type=\"text\"] {
                  width: 220px;
                  padding: 8px;
                }
                .btn {
                  border: 0;
                  background: var(--primary);
                  color: white;
                  padding: 10px 14px;
                  border-radius: 8px;
                  cursor: pointer;
                  font-size: 14px;
                }
                .secondary {
                  background: #e2e8f0;
                  color: #0f172a;
                }
                .notice {
                  padding: 10px 12px;
                  background: #ecfeff;
                  border: 1px solid #cffafe;
                  border-radius: 8px;
                  margin-bottom: 12px;
                  color: #0f172a;
                }
                .danger {
                  padding: 10px 12px;
                  background: #fef2f2;
                  border: 1px solid #fecaca;
                  border-radius: 8px;
                  color: #7f1d1d;
                  margin-top: 12px;
                }
                .hidden {
                  display: none;
                }
                .section {
                  border-top: 1px solid var(--border);
                  margin-top: 18px;
                  padding-top: 18px;
                }
              </style>
            </head>
            <body>
              <div class=\"container\">
                <div class=\"card\">
                  <h1>Admin Control Panel</h1>
                  <div class=\"muted\">Fingerprint protected. Use a device with platform biometric (Android fingerprint / iOS Face ID) to unlock.</div>
                  %s

                  <div id=\"lock\">
                    <p>Parmak izi ile kilidi açın ve ayar panelini görün.</p>
                    <button class=\"btn\" id=\"unlockBtn\">Parmak izi ile doğrula</button>
                    <div id=\"lockResult\" class=\"muted\"></div>
                  </div>

                  <form class=\"hidden\" id=\"adminForm\" method=\"post\" action=\"/MobileApp/Admin\">
                    <input type=\"hidden\" name=\"adminSessionToken\" value=\"%s\" />
                    <input type=\"hidden\" name=\"webauthnAssertion\" id=\"webauthnAssertion\" value=\"\" />

                    <div class=\"section\">
                      <h2>Reklam Ayarları</h2>
                      <div class=\"row\"><label><input type=\"checkbox\" name=\"interstitialAdsEnabled\" %s /> Interstitial reklam açık</label></div>
                      <div class=\"row\"><label><input type=\"checkbox\" name=\"bannerAdsEnabled\" %s /> Banner reklam açık</label></div>
                    </div>
                    <div class=\"section\">
                      <h2>Collector Ayarları</h2>
                      <div class=\"row\"><label><input type=\"checkbox\" name=\"collectorEnabled\" %s /> Collector çalışsın</label></div>
                      <div class=\"row\"><label><input type=\"checkbox\" name=\"collectorRunOnStartup\" %s /> Collector servis açılışta çalışsın</label></div>
                      <div class=\"row\"><label><input type=\"checkbox\" name=\"collectorScraperApiEnabled\" %s /> Scraper API kullanılsın</label></div>
                      <div class=\"row\"><label><input type=\"checkbox\" name=\"collectorSleepEnabled\" %s /> Collector uyku modu</label></div>
                      <div class=\"row\">
                        <label for=\"collectorSleepInterval\">Collector sleep interval</label>
                        <input
                          id=\"collectorSleepInterval\"
                          name=\"collectorSleepInterval\"
                          type=\"text\"
                          value=\"%s\"
                          placeholder=\"PT25S\"
                        />
                      </div>
                    </div>
                    <div class=\"section\">
                      <button class=\"btn\" id=\"adminSubmitBtn\" type=\"submit\" disabled>Kaydet</button>
                    </div>
                  </form>
                  <div id=\"credentialHint\" class=\"muted\" style=\"margin-top: 12px;\">Kimlik doğrulama sonrası bu cihazın WebAuthn kimliği görünecek.</div>
                </div>
              </div>

              <script>
                const submitButton = document.getElementById('adminSubmitBtn');
                const challenge = new TextEncoder().encode(atob('%s'.replace(/-/g,'+').replace(/_/g,'/')));
                const lockMessage = document.getElementById('lockResult');
                const unlockBtn = document.getElementById('unlockBtn');
                const lockPanel = document.getElementById('lock');
                const adminForm = document.getElementById('adminForm');
                const webAuthnAssertionField = document.getElementById('webauthnAssertion');
                const credentialHint = document.getElementById('credentialHint');

                function showMessage(message, danger) {
                  lockMessage.textContent = message;
                  lockMessage.className = danger ? 'danger' : 'muted';
                }

                function encodeBase64Url(buffer) {
                  const bytes = new Uint8Array(buffer);
                  let binary = '';
                  bytes.forEach((byte) => {
                    binary += String.fromCharCode(byte);
                  });
                  return btoa(binary).replace(/\\+/g, '-').replace(/\\//g, '_').replace(/=+$/g, '');
                }

                async function unlock() {
                  if (!window.PublicKeyCredential || !PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable) {
                    showMessage('Bu tarayıcı WebAuthn desteklemiyor. Lütfen Chrome iOS/Android ile deneyin.', true);
                    return;
                  }

                  const supported = await PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable();
                  if (!supported) {
                    showMessage('Cihaz parmak izi/Face ID doğrulamasını desteklemiyor.', true);
                    return;
                  }

                  try {
                    const assertion = await navigator.credentials.get({
                      publicKey: {
                        challenge: challenge,
                        timeout: 45000,
                        userVerification: 'required',
                      },
                    });

                    if (!assertion) {
                      throw new Error('Assertion empty');
                    }

                    const assertionPayload = {
                      id: assertion.id,
                      rawId: encodeBase64Url(assertion.rawId),
                      type: assertion.type,
                      response: {
                        clientDataJSON: encodeBase64Url(assertion.response.clientDataJSON),
                        authenticatorData: encodeBase64Url(assertion.response.authenticatorData),
                        signature: encodeBase64Url(assertion.response.signature),
                        userHandle: assertion.response.userHandle ? encodeBase64Url(assertion.response.userHandle) : null
                      },
                    };

                    webAuthnAssertionField.value = JSON.stringify(assertionPayload);
                    credentialHint.textContent = 'Bu cihazın WebAuthn kimliği (rawId): ' + assertionPayload.rawId;

                    lockPanel.style.display = 'none';
                    adminForm.classList.remove('hidden');
                    submitButton.disabled = false;
                    showMessage('Biometrik doğrulama tamamlandı. Kontrol paneli açıldı.');
                  } catch (error) {
                    showMessage('Biometrik doğrulama başarısız: ' + error.message, true);
                  }
                }

                unlockBtn.addEventListener('click', unlock);
              </script>
            </body>
            </html>
        """
                .formatted(
                        saved
                                ? "<div class=\"notice\">Ayarlar kaydedildi.</div>"
                                : "",
                        adminSessionToken,
                        checkedInterstital,
                        checkedBanner,
                        checkedCollector,
                        checkedCollectorStartup,
                        checkedCollectorScraper,
                        checkedCollectorSleep,
                        configurationProperties.getCollectorSleepInterval().toString(),
                        challenge
                );

        return html;
    }

    @PostMapping(value = {"/CheckAds", "/checkads"})
    public ResponseEntity<Void> saveAdminPanelLegacy(@RequestParam Map<String, String> body) {
        return saveAdminPanel(body);
    }

    @PostMapping(value = {"/Admin", "/admin"})
    public ResponseEntity<Void> saveAdminPanel(@RequestParam Map<String, String> body) {
        if (!isAdminSessionValid(body)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        applyConfigFromRequest(body);

        try {
            final String sleepInterval = body.get("collectorSleepInterval");
            if (sleepInterval != null && !sleepInterval.isBlank()) {
                configurationProperties.setCollectorSleepInterval(Duration.parse(sleepInterval));
            }
        } catch (Exception ignored) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Location", "/MobileApp/Admin?saved=true")
                .build();
    }

    private void applyConfigFromRequest(Map<String, String> body) {
        configurationProperties.setInterstitialAdsEnabled(parseBoolean(body, "interstitialAdsEnabled"));
        configurationProperties.setBannerAdsEnabled(parseBoolean(body, "bannerAdsEnabled"));
        configurationProperties.setCollectorEnabled(parseBoolean(body, "collectorEnabled"));
        configurationProperties.setCollectorRunOnStartup(parseBoolean(body, "collectorRunOnStartup"));
        configurationProperties.setCollectorScraperApiEnabled(parseBoolean(body, "collectorScraperApiEnabled"));
        configurationProperties.setCollectorSleepEnabled(parseBoolean(body, "collectorSleepEnabled"));
    }

    private boolean parseBoolean(Map<String, String> body, String key) {
        final String value = body.get(key);
        if (value == null) {
            return false;
        }

        if ("on".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value) || "1".equals(value)) {
            return true;
        }

        if ("off".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value) || "0".equals(value)) {
            return false;
        }

        return false;
    }

    private boolean isAdminSessionValid(Map<String, String> body) {
        final String sessionToken = body.get("adminSessionToken");
        if (sessionToken == null || sessionToken.isBlank()) {
            return false;
        }

        final PendingAdminSession pendingSession = pendingAdminSessions.remove(sessionToken);
        if (pendingSession == null || pendingSession.expiresAt().isBefore(Instant.now())) {
            return false;
        }

        final String webAuthnAssertion = body.get("webauthnAssertion");
        if (webAuthnAssertion == null || webAuthnAssertion.isBlank()) {
            return false;
        }

        return isWebAuthnAssertionValid(webAuthnAssertion, pendingSession.challenge());
    }

    private boolean isWebAuthnAssertionValid(String webAuthnAssertion, String expectedChallenge) {
        try {
            final JsonNode request = objectMapper.readTree(webAuthnAssertion);
            final String credentialType = request.path("type").asText();
            if (!"public-key".equals(credentialType)) {
                return false;
            }

            if (configurationProperties.isAdminDeviceBindingStrict() && !isAllowedCredential(request, resolveAllowedCredentialIds())) {
                return false;
            }

            final JsonNode response = request.get("response");
            if (response == null) {
                return false;
            }

            final String clientDataBase64 = response.path("clientDataJSON").asText();
            if (clientDataBase64.isBlank()) {
                return false;
            }

            final JsonNode clientData = objectMapper.readTree(decodeBase64Url(clientDataBase64));
            final String clientDataChallenge = clientData.path("challenge").asText();
            final String clientDataType = clientData.path("type").asText();
            final String clientOrigin = clientData.path("origin").asText();
            final boolean crossOrigin = clientData.path("crossOrigin").asBoolean();

            if (crossOrigin) {
                return false;
            }

            if (!isAllowedOrigin(clientOrigin, resolveAllowedOrigins())) {
                return false;
            }

            return "webauthn.get".equals(clientDataType) && expectedChallenge.equals(clientDataChallenge);
        } catch (IOException e) {
            return false;
        }
    }

    private boolean isAllowedCredential(JsonNode request, Set<String> allowedCredentialIds) {
        if (!configurationProperties.isAdminDeviceBindingStrict()) {
            return true;
        }

        if (allowedCredentialIds.isEmpty()) {
            return false;
        }

        final String rawId = request.path("rawId").asText().trim();
        final String id = request.path("id").asText().trim();

        return allowedCredentialIds.contains(rawId) || allowedCredentialIds.contains(id);
    }

    private boolean isAllowedOrigin(String origin, Set<String> allowedOrigins) {
        if (allowedOrigins.isEmpty()) {
            return true;
        }
        return allowedOrigins.contains(origin);
    }

    private Set<String> resolveAllowedCredentialIds() {
        final Set<String> configured = new HashSet<>();
        final List<String> configuredList = configurationProperties.getAdminAllowedCredentialIds();

        if (configuredList == null || configuredList.isEmpty()) {
            return configured;
        }

        for (final String rawValue : configuredList) {
            if (rawValue == null) {
                continue;
            }
            final String trimmed = rawValue.trim();
            if (!trimmed.isEmpty()) {
                configured.add(trimmed);
            }
        }
        return configured;
    }

    private Set<String> resolveAllowedOrigins() {
        final Set<String> result = new HashSet<>();
        final String rawOrigins = configurationProperties.getAdminAllowedOrigins();
        if (rawOrigins == null || rawOrigins.isBlank()) {
            return result;
        }

        final String[] origins = rawOrigins.split(",");
        for (final String raw : origins) {
            final String trimmed = raw.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private String generateServerChallenge() {
        final byte[] challengeBytes = new byte[32];
        secureRandom.nextBytes(challengeBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(challengeBytes);
    }

    private String decodeBase64Url(String value) {
        return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private void pruneExpiredAdminSessions() {
        final Instant now = Instant.now();
        pendingAdminSessions.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(now));
    }
}
