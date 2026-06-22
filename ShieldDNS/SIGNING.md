# Signing ShieldDNS for sideload release

ShieldDNS is distributed as a self-contained, sideloadable APK. There is **no
Play Store, no Play App Signing, and no Google account involved**. You sign the
APK with your own keystore and ship the resulting `shielddns-release.apk`.

> The keystore and `keystore.properties` are **gitignored**. Never commit them.
> Losing the keystore means you can no longer ship signed *updates* that install
> over an existing copy — keep an offline backup.

---

## 1. Generate a release keystore

Run once. Use a strong, unique password and store it in a password manager.

```bash
keytool -genkeypair \
  -alias shielddns \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -keystore keystore/shielddns-release.jks \
  -storetype JKS \
  -dname "CN=Holora Performance, OU=ShieldDNS, O=Holora Performance, L=, ST=, C="
```

`keytool` will prompt for the keystore password and (optionally) a separate key
password. `-validity 10000` is ~27 years, comfortably longer than the app's
expected lifetime.

Place the generated `.jks` under `keystore/` at the repo root (already
gitignored).

---

## 2. Create `keystore.properties`

Create `keystore.properties` in the **repo root** (next to `settings.gradle.kts`):

```properties
storeFile=keystore/shielddns-release.jks
storePassword=YOUR_KEYSTORE_PASSWORD
keyAlias=shielddns
keyPassword=YOUR_KEY_PASSWORD
```

`app/build.gradle.kts` reads this file. If it is **absent**, the release build
falls back to the debug signing config so the project still compiles on a clean
checkout — but such an APK is **not** suitable for distribution.

---

## 3. Build the release APK

```bash
./gradlew :app:assembleRelease
```

Output:

```
app/build/outputs/apk/release/app-release.apk
```

Rename to `shielddns-release.apk` for distribution.

---

## 4. Verify the signature

```bash
# Confirm the APK is signed (v1–v4) and report the signer certificate.
apksigner verify --verbose --print-certs \
  app/build/outputs/apk/release/app-release.apk
```

You should see `Verified using v2 scheme: true` (and v3/v4). Record the SHA-256
certificate digest printed here; the app performs a **self-signature check** at
startup against this value (see `util/SignatureVerifier.kt`). After your first
real signing, paste the digest into `BuildConfig`/the verifier's expected list.

---

## 5. Certificate pinning reminder

Before every release, re-verify the DoH/DoT SPKI pins in
`app/src/main/res/xml/network_security_config.xml`. Wrong or expired pins will
break DNS resolution for users. The regeneration command is documented at the
top of that file.

---

## 6. Reproducible-ish builds

For a deterministic release, build with a fixed `BUILD_TIMESTAMP` by exporting
it before the build:

```bash
export SOURCE_DATE_EPOCH=$(git log -1 --format=%ct)
./gradlew :app:assembleRelease
```

(You can wire `SOURCE_DATE_EPOCH` into the `BUILD_TIMESTAMP` buildConfigField if
byte-for-byte reproducibility is required.)
