package com.mehmetyildiz.dutypharmacy.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PrivacyPolicyController {

    private static final String LAST_UPDATED = "2026-06-15";

    private static final String PRIVACY_POLICY_HTML = """
            <!doctype html>
            <html lang="en">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>En Yakin Nobetci Eczaneler Privacy Policy</title>
              <style>
                body { font-family: Arial, sans-serif; line-height: 1.6; max-width: 920px; margin: 32px auto; padding: 0 16px; color: #202124; }
                h1, h2 { color: #1f1f1f; }
                ul { padding-left: 24px; }
                a { color: #0b57d0; }
              </style>
            </head>
            <body>
              <h1>En Yakin Nobetci Eczaneler Privacy Policy</h1>
              <p>Last updated: %s</p>

              <h2>Information We Collect and Use</h2>
              <p>En Yakin Nobetci Eczaneler shows public on-duty pharmacy information in Turkey. The app does not create user accounts and does not ask for your name, email address, payment information, or health information.</p>
              <ul>
                <li><strong>Location:</strong> If you grant location permission and use the nearest pharmacy feature, the app uses your approximate or precise device location to find nearby on-duty pharmacies and to open map/navigation features. Location permission is optional. The developer does not store your device location on its servers.</li>
                <li><strong>App activity, diagnostics, device identifiers, and advertising ID:</strong> The app may use Google Play services, Google Mobile Ads, and related Google SDKs for ads, analytics, diagnostics, security, fraud prevention, and app functionality.</li>
                <li><strong>Public pharmacy data:</strong> The backend stores public on-duty pharmacy records such as pharmacy name, district, address, phone number, duty date, and coordinates where available. This is not user personal data.</li>
              </ul>

              <h2>How We Share Data</h2>
              <p>Location and app usage data may be processed by Google services, mapping/navigation apps, and advertising/analytics providers when required for app functionality, ads, analytics, diagnostics, security, and fraud prevention. Pharmacy records returned by the backend are public duty pharmacy data.</p>

              <h2>Data Retention</h2>
              <p>The app does not store user accounts or user location history on the developer's servers. If server or hosting logs contain technical request data such as IP address, timestamp, user agent, endpoint, or error details, those logs are retained only as needed for security, diagnostics, abuse prevention, and service operation, and are normally deleted or rotated within 30 days unless longer retention is required to investigate abuse, security incidents, or legal obligations.</p>
              <p>Public pharmacy duty records are retained as needed to provide current and historical service operation, troubleshoot collector accuracy, and replace outdated records. Third-party services such as Google Mobile Ads and Google Play services retain data according to their own privacy policies and retention settings.</p>

              <h2>Data Deletion</h2>
              <p>Because the app does not create accounts and the developer does not store user location history, there is no in-app account deletion process. You can revoke location permission, clear the app's local storage, reset your advertising ID, or uninstall the app at any time from your Android device settings.</p>
              <p>If you want to request deletion of any personal data that may exist in support messages or server logs, email <a href="mailto:myrevolver13@gmail.com">myrevolver13@gmail.com</a> with the app name and enough detail to identify the request, such as the approximate request time. We will review and delete eligible personal data within 30 days unless retention is required for security, fraud prevention, legal compliance, or legitimate operational reasons.</p>

              <h2>Data Security</h2>
              <p>Communication between the app and backend is protected with HTTPS where supported. Reasonable technical and administrative safeguards are used to protect service data.</p>

              <h2>Children</h2>
              <p>The app is not directed to children. The app is intended for users aged 18 and over.</p>

              <h2>Contact</h2>
              <p>For privacy questions or deletion requests, contact: <a href="mailto:myrevolver13@gmail.com">myrevolver13@gmail.com</a></p>
            </body>
            </html>
            """.formatted(LAST_UPDATED);

    @GetMapping(value = {"/privacy", "/privacy-policy", "/Home/privacy", "/privacy-2026-06-15"},
            produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> privacyPolicy() {
        return ResponseEntity.ok(PRIVACY_POLICY_HTML);
    }
}
