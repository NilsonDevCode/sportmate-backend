# SportMate — F15: deployment and production runbook

## Scope and cost

This runbook deploys the existing Java 25 JAR to a Cloud Run service, PostgreSQL 17 to Neon, and a one-shot Cloud Run Job for maintenance. No new public maintenance routes or admin API. Firebase Cloud Messaging remains off until the Android client is integrated. CLI remains local and non-web. The deployment is a portfolio/demo, not a production security certification.

Use a dedicated Google Cloud project with billing enabled. Check free allowances on the actual billing account (other projects, including Monumentos, may share them). Create budget alerts before provisioning, inspect Artifact Registry image storage and network egress, and configure Neon usage alerts. Budgets are not guaranteed spending limits. A zero-euro bill is a goal, not a guarantee.

The configured maintenance schedule is hourly and currently paused during development. When enabled, background push delivery and physical expiry cleanup may be delayed by approximately one hour or longer during failures or backlog. The authenticated inbox remains available immediately after the event transaction. Expired reconfirmations are rejected by the registration API regardless of cleanup.

The job executes one bounded batch of up to 20 push notifications and 100 due events. Cloud Run Jobs have a minimum billable execution duration of one minute. At one vCPU and 1 GiB, 24 daily executions over 30 days would consume approximately 43,200 vCPU-seconds and 43,200 GiB-seconds at that minimum duration, before additional usage.

Neon compute consumption, network traffic, image storage and secret access must be monitored independently. Keep the schedule paused when not needed. Never assume a fixed monthly bill.

Official references (verify before provisioning):

- https://cloud.google.com/run/pricing
- https://cloud.google.com/scheduler/pricing
- https://cloud.google.com/secret-manager/pricing
- https://cloud.google.com/run/docs/execute/jobs-on-schedule
- https://cloud.google.com/run/docs/configuring/services/secrets
- https://neon.com/pricing
- https://jdbc.postgresql.org/documentation/use/

## 1. Local verification (no cloud resources created)

From the repository root, use the reviewed release source or create a feature branch for future deployment changes, then:

```powershell
 git diff --check
 .\mvnw.cmd clean verify
 docker build --platform linux/amd64 -t sportmate-backend:local .
```

Validated F15 suite: 279 tests passed, zero failures/errors/skips. Validate the real output; do not merge on a failed build. Docker Desktop must be using Linux containers. The Docker context contains only the Dockerfile and the executable JAR. Keep `.env`, PKCS12, Firebase credentials and production files outside the image and Git. Inspect `docker image inspect sportmate-backend:local --format '{{.Config.User}}'` (expected `10001:10001`). The build does not use a production DB. Java/OS updates require rebuilding the image; use an image digest for reproducible deployments after initial validation.

Optional local one-shot smoke test, with the **local** PostgreSQL and ignored local `.env`, without production profile (never point it at production for a local test):

```powershell
java -jar target\sportmate-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=maintenance --spring.main.web-application-type=none --sportmate.push.enabled=false
$LASTEXITCODE
```

Expected: `Scheduled maintenance batch completed`, exit 0, no HTTP server. The job performs real cleanup in the selected database; use only your local development database here. It reuses existing transactional services. Production REST and operator profiles do not start scheduled loops. Normal local REST keeps existing schedules.

## 2. Provision Neon and Google Cloud

Create a separate Neon project, PostgreSQL 17, in London, matching the deployed Cloud Run region. Use a new database (for example `sportmate`) and dedicated database role; do not reuse Monumentos, the local data, or test credentials. Copy the **direct** endpoint, database name and role from Neon Connect. Do not select the pooler. Store the database password only in a password manager and Secret Manager. The application assembles the JDBC URL itself using `sslmode=verify-full` and the JDK trust store. Do not weaken TLS if the connection fails. Migrations V1–V18 will seed the database; no manual SQL import needed. Use synthetic demo data only.

Create/select the dedicated Google Cloud project, link billing, set budget alerts. Install Google Cloud CLI if not already present and log in. Run the following in a fresh PowerShell session, substituting **nonsecret** values. Stop on any failed native command; PowerShell 5.1 does not stop automatically on a nonzero native exit code.

```powershell
$Project = 'YOUR_SPORTMATE_GCP_PROJECT_ID'
$Region = 'europe-west2'
$Repository = 'sportmate'
$Service = 'sportmate-api'
$Job = 'sportmate-maintenance'
$Schedule = 'sportmate-maintenance-trigger'
$RuntimeSa = "sportmate-runtime@$Project.iam.gserviceaccount.com"
$SchedulerSa = "sportmate-scheduler@$Project.iam.gserviceaccount.com"
$NeonHost = 'YOUR_DIRECT_NEON_HOST'
$NeonDb = 'sportmate'
$NeonUser = 'YOUR_NEON_ROLE'
gcloud auth login
gcloud config set project $Project
gcloud services enable run.googleapis.com artifactregistry.googleapis.com secretmanager.googleapis.com cloudscheduler.googleapis.com iam.googleapis.com --project $Project
gcloud artifacts repositories create $Repository --repository-format=docker --location=$Region --project=$Project
gcloud iam service-accounts create sportmate-runtime --display-name='SportMate runtime' --project=$Project
gcloud iam service-accounts create sportmate-scheduler --display-name='SportMate scheduler' --project=$Project
```

These are first-time resource creation commands. If a resource already exists, inspect it instead of deleting/recreating it. The deploying principal needs appropriate Cloud Run/Artifact Registry/Secret Manager permissions and `iam.serviceAccounts.actAs` on the selected identities. Do not grant the runtime project Owner/Editor. Cloud Scheduler's Google-managed service agent needs its normal service-agent role. Use the same region for Artifact Registry and Cloud Run. Confirm location availability before proceeding. No paid load balancer, custom domain, fixed VM or VPC connector is required.

## 3. Fresh production secrets

Inspect actual configuration names, **not the values of `.env`**:

```powershell
Select-String -Path src\main\resources\application.properties,.env.example -Pattern 'KEYSTORE|key-store|alias|MFA_ENCRYPTION_KEY'
```

Confirm the existing RSA configuration consumes `SPORTMATE_JWT_KEYSTORE_PATH`, `SPORTMATE_JWT_KEYSTORE_PASSWORD`, and alias `sportmate-jwt` (or use the actual configured alias). The MFA key variable is `SPORTMATE_MFA_ENCRYPTION_KEY`. If a different property name appears, adapt the secret mapping before deploying. Production database variables are newly defined in `application-production.properties`: `SPORTMATE_DATABASE_HOST`, `SPORTMATE_DATABASE_NAME`, `SPORTMATE_DATABASE_USER`, `SPORTMATE_DATABASE_PASSWORD`.

Generate fresh keys outside Git and keep them backed up securely. The following commands refuse to overwrite existing files; protect the directory with OS permissions and use only a private terminal. Do not run during a screen recording, transcript or shared session. Never send any key or password to ChatGPT or include them in logs. The keytool password prompt is interactive; use a strong unique password stored in a password manager.

```powershell
$PrivateDir = Join-Path $env:LOCALAPPDATA 'SportMate\production-security'
New-Item -ItemType Directory -Force $PrivateDir | Out-Null
$KeyStore = Join-Path $PrivateDir 'sportmate-jwt.p12'
$MfaFile = Join-Path $PrivateDir 'mfa-key.txt'
if ((Test-Path $KeyStore) -or (Test-Path $MfaFile)) { throw 'Existing production key material; do not overwrite.' }
keytool -genkeypair -alias sportmate-jwt -keyalg RSA -keysize 3072 -storetype PKCS12 -keystore $KeyStore -validity 3650 -dname 'CN=SportMate production'
if ($LASTEXITCODE -ne 0) { throw 'Key generation failed.' }
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try {
    $rng.GetBytes($bytes)
    [System.IO.File]::WriteAllText($MfaFile, [Convert]::ToBase64String($bytes), (New-Object System.Text.UTF8Encoding($false)))
} finally { [Array]::Clear($bytes, 0, $bytes.Length); $rng.Dispose() }
```

In Google Cloud Secret Manager, create `sportmate-db-password` and `sportmate-jwt-password` with the Neon password and the PKCS12 password respectively, through the private console UI (no trailing line breaks). Use automatic replication unless you have another location requirement. Create the binary PKCS12 and AES key secrets from the files without displaying their content:

```powershell
gcloud secrets create sportmate-jwt-keystore --replication-policy=automatic --data-file=$KeyStore --project=$Project
gcloud secrets create sportmate-mfa-key --replication-policy=automatic --data-file=$MfaFile --project=$Project
$SecretNames = @('sportmate-db-password','sportmate-jwt-password','sportmate-jwt-keystore','sportmate-mfa-key')
foreach ($Secret in $SecretNames) {
    gcloud secrets add-iam-policy-binding $Secret --member="serviceAccount:$RuntimeSa" --role=roles/secretmanager.secretAccessor --project=$Project
    if ($LASTEXITCODE -ne 0) { throw "Unable to configure access for $Secret" }
}
```

Pin the verified secret versions below (the examples use version 1 for freshly created secrets). Never regenerate the MFA encryption key while encrypted secrets exist; losing it requires administrator MFA resets. Back up the keystore and key securely. Rotate via an intentional migration/rollout; do not silently replace cryptographic material. Do not commit the files or download them into the repository. No Firebase service account JSON key is needed on Cloud Run: later use the runtime service account and Application Default Credentials.

## 4. Build and push the verified image

After local tests and image build, commit the reviewed F15 changes on the feature branch or use a clean, reproducible commit for the release image. Tag it by commit. Do not push an image containing untracked changes or secret material. If the F15 feature commit is not yet merged, it is a candidate release; merge only after the required verification. Run all native commands from the same configured PowerShell session:

```powershell
$Commit = git rev-parse --short HEAD
$Image = "${Region}-docker.pkg.dev/$Project/$Repository/sportmate-backend:$Commit"
gcloud auth configure-docker "${Region}-docker.pkg.dev"
docker tag sportmate-backend:local $Image
docker push $Image
```

Check that the tag corresponds to the tested source; use the resulting image digest for redeployments. Docker/Artifact Registry storage can incur charges; keep only needed images and configure retention after release.

## 5. First deploy maintenance job (runs migrations, no public HTTP)

`production` provides TLS database settings and disables in-process schedules. `maintenance` selects the non-web one-shot runner. Cloud Run mounts the binary keystore and injects three secret environment values. Only the job may later enable push. The `^@^` syntax tells gcloud to use `@` as a separator because the profile value contains a comma.

```powershell
$SecretMap = 'SPORTMATE_DATABASE_PASSWORD=sportmate-db-password:1,SPORTMATE_JWT_KEYSTORE_PASSWORD=sportmate-jwt-password:1,SPORTMATE_MFA_ENCRYPTION_KEY=sportmate-mfa-key:1,/var/run/sportmate/jwt.p12=sportmate-jwt-keystore:1'
$CommonEnv = "SPORTMATE_DATABASE_HOST=$NeonHost@SPORTMATE_DATABASE_NAME=$NeonDb@SPORTMATE_DATABASE_USER=$NeonUser@SPORTMATE_JWT_KEYSTORE_PATH=/var/run/sportmate/jwt.p12@SPORTMATE_PUSH_ENABLED=false"
$JobEnv = "^@^SPRING_PROFILES_ACTIVE=production,maintenance@$CommonEnv"
gcloud run jobs deploy $Job --project=$Project --region=$Region --image=$Image --service-account=$RuntimeSa --cpu=1 --memory=1Gi --tasks=1 --parallelism=1 --max-retries=0 --task-timeout=600s --set-env-vars=$JobEnv --set-secrets=$SecretMap
gcloud run jobs execute $Job --project=$Project --region=$Region --wait
```

Confirm all 18 migrations succeeded in logs, the maintenance batch completed, and execution succeeded. First initialization may take longer than subsequent runs. Do not print secret values. If it fails, stop and inspect logs privately; don't delete or repair Flyway history blindly. Re-run the job only after diagnosing. The API service uses the same database and migration checks.

## 6. Deploy API privately first

For the direct `run.app` frontend only, enable the resolver for the final X-Forwarded-For address. The resolver ignores caller-supplied prefixes and never resolves DNS; missing/malformed final addresses share a conservative rate-limit bucket. `server.forward-headers-strategy=none` avoids implicit header trust. This topology assumption must be verified on the live service before opening it publicly. Do not enable this setting for an arbitrary proxy chain or local Docker port.

```powershell
$ApiEnv = "^@^SPRING_PROFILES_ACTIVE=production@$CommonEnv@SPORTMATE_SECURITY_TRUST_CLOUD_RUN_PROXY=true"
gcloud run deploy $Service --project=$Project --region=$Region --image=$Image --service-account=$RuntimeSa --cpu=1 --memory=1Gi --min-instances=0 --max-instances=1 --concurrency=8 --timeout=60s --cpu-throttling --ingress=all --no-allow-unauthenticated --set-env-vars=$ApiEnv --set-secrets=$SecretMap
$BaseUrl = gcloud run services describe $Service --project=$Project --region=$Region --format='value(status.url)'
$BaseUrl
```

Cloud Run terminates HTTPS. Initial private verification uses Google IAM as an extra gate. Obtain a Google identity token in a variable, never print it; use `X-Serverless-Authorization` for Cloud Run and reserve the `Authorization` header for SportMate JWT:

```powershell
$IdentityToken = gcloud auth print-identity-token
$CloudHeaders = @{'X-Serverless-Authorization' = "Bearer $IdentityToken"}
Invoke-RestMethod -Uri "$BaseUrl/api/v1/geography/countries" -Headers $CloudHeaders
try { Invoke-WebRequest -UseBasicParsing -Uri "$BaseUrl/api/v1/sports" -Headers $CloudHeaders } catch { $_.Exception.Response.StatusCode.value__ }
```

Expected: geography returns a list; sports without SportMate JWT returns 401. Inspect the error response (not just the status) to distinguish application security from Cloud Run IAM. If the private request is denied by IAM, grant your own authorized Google identity `roles/run.invoker` on this service, not to everyone yet. Never send Cloud or SportMate tokens to another host.

Before enabling public access, test the proxy trust assumption with the same client and synthetic invalid login requests carrying distinct spoofed prefix addresses (`X-Forwarded-For: 192.0.2.1`, `192.0.2.2`). Use a private Neon SQL session to compare only the `ip:` hash counters in `credential_attempts` before/after, with no other test traffic. Both should increment the same address bucket, not create distinct attacker-controlled buckets; a second independent network should use a different bucket. Check the real effective address and fallback case; if all clients use the same bucket or spoofing changes it, keep private and adjust the deployment topology/resolver. Do not log full authentication requests, addresses or secrets. Never test against real accounts. Also check malformed payload handling and log redaction; the current code does not establish a general JSON body-size limit.

When the private verification and security checks pass, permit the public API ingress (Spring Security still enforces the existing JWT/MFA allowlist):

```powershell
gcloud run services update $Service --project=$Project --region=$Region --no-invoker-iam-check
```

Only open the demo when you are ready; this does not create an admin HTTP route. Public access means public citizen registration and traffic may incur costs. For private demo only, leave IAM enabled and do not distribute client credentials to bypass IAM. If organization policy blocks public access, do not weaken that policy without understanding its impact. Restore the IAM invocation check with --invoker-iam-check when private access is required. Keep API authentication and TLS enabled. Repeat smoke checks against the actual URL without the Google header after opening. Do not publish real municipal accounts or claim this is an official municipal service.

## 7. Schedule maintenance independently of API scaling

After the manual job is successful and cost limits are reviewed:

```powershell
gcloud run jobs add-iam-policy-binding $Job --project=$Project --region=$Region --member="serviceAccount:$SchedulerSa" --role=roles/run.invoker
$JobUri = "https://run.googleapis.com/v2/projects/$Project/locations/$Region/jobs/${Job}:run"
gcloud scheduler jobs create http $Schedule --project=$Project --location=$Region --schedule='0 * * * *' --time-zone=Etc/UTC --uri=$JobUri --http-method=POST --oauth-service-account-email=$SchedulerSa --oauth-token-scope='https://www.googleapis.com/auth/cloud-platform' --headers='Content-Type=application/json' --message-body='{}' --max-retry-attempts=0
gcloud scheduler jobs run $Schedule --project=$Project --location=$Region
```

Confirm a new Cloud Run Job execution completes even with API scaled to zero. Scheduler HTTP success alone does not prove that the asynchronous job execution succeeded. Monitor executions and errors. Pause when not demonstrating:

```powershell
gcloud scheduler jobs pause $Schedule --project=$Project --location=$Region
```

Resume with `gcloud scheduler jobs resume ...` when needed. Cloud Scheduler must be ENABLED before requesting a manual invocation through Scheduler. After testing, pause the schedule again and verify the corresponding Cloud Run execution completed successfully. Manual job executions work independently. Do not assume that a paused schedule pauses all Cloud Run or Neon billing. No recurring jobs are created by the F15 file-installation script.

## 8. Local private operator CLI against production

Use only an authorized local OS account and a private terminal. The operator requires privileged DB access because it runs existing business logic directly; do not distribute that JAR together with credentials to ordinary users. Grant Secret Manager access only to the authorized operator identity; the runtime service account is not a human login. Keep production credentials and private keys outside the repository. Prefer a dedicated operator database role with necessary privileges after validating migration and DML permissions; this MVP may initially use the dedicated SportMate database role, not a Neon project-wide shared owner. This is a demo deployment, not database privilege separation certification.

The local production operator must receive the same RSA/AES keys as the service. In a separate private PowerShell window, populate environment variables without printing their values (retain the secure local keystore path, or retrieve the same pinned binary version from Secret Manager to an ACL-protected file). Use the tested local JAR:

```powershell
$env:SPORTMATE_DATABASE_HOST = $NeonHost
$env:SPORTMATE_DATABASE_NAME = $NeonDb
$env:SPORTMATE_DATABASE_USER = $NeonUser
$env:SPORTMATE_JWT_KEYSTORE_PATH = $KeyStore
$env:SPORTMATE_DATABASE_PASSWORD = (gcloud secrets versions access 1 --secret=sportmate-db-password --project=$Project)
$env:SPORTMATE_JWT_KEYSTORE_PASSWORD = (gcloud secrets versions access 1 --secret=sportmate-jwt-password --project=$Project)
$env:SPORTMATE_MFA_ENCRYPTION_KEY = (gcloud secrets versions access 1 --secret=sportmate-mfa-key --project=$Project)
try {
    java -jar target\sportmate-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=production,operator --spring.main.web-application-type=none --sportmate.push.enabled=false
} finally {
    Remove-Item Env:SPORTMATE_DATABASE_PASSWORD,Env:SPORTMATE_JWT_KEYSTORE_PASSWORD,Env:SPORTMATE_MFA_ENCRYPTION_KEY,Env:SPORTMATE_DATABASE_HOST,Env:SPORTMATE_DATABASE_NAME,Env:SPORTMATE_DATABASE_USER,Env:SPORTMATE_JWT_KEYSTORE_PATH -ErrorAction SilentlyContinue
}
```

Use options 2, 13, 14 and 0, check that 69 sports and the expected institution counts are displayed, then confirm audit. These reads record audit entries. Check the destination database before any mutations. Use synthetic users/institutions only. Close the private terminal after use. Never capture temporary passwords in screenshots.

## 9. Firebase (activate only when Android is ready)

Use the SportMate Google Cloud project for Firebase or explicitly authorize the runtime identity in the Firebase project. Add the Android app when package/application ID is decided. Enable the FCM HTTP v1 API and grant the runtime identity the required FCM send permission (Firebase Cloud Messaging API Admin, `roles/firebasecloudmessaging.admin`, on the Firebase project). No downloaded service-account JSON in Git or Docker. The existing transport uses ADC and FID-based message delivery; validate actual SDK compatibility, binding, logout/session revocation, retries and delivery. Keep the REST service push disabled; enable only the one-shot job:

```powershell
gcloud services enable fcm.googleapis.com --project=$Project
gcloud projects add-iam-policy-binding $Project --member="serviceAccount:$RuntimeSa" --role=roles/firebasecloudmessaging.admin
gcloud run jobs update $Job --project=$Project --region=$Region --update-env-vars="SPORTMATE_PUSH_ENABLED=true,SPORTMATE_PUSH_PROJECT_ID=$Project"
gcloud run jobs execute $Job --project=$Project --region=$Region --wait
```

These are future activation commands, not required for initial deployment. The inbox and reconfirmation work without Firebase. A job that has no configured devices does not demonstrate FCM delivery. Use an actual Android installation, a synthetic event and participant to verify. Pause or disable push if it fails or costs are excessive.

## 10. Validated deployment status

Production deployment completed on 16 December 2026.

| Component | Result |
|---|---|
| Application release commit | a1d2501 |
| Automated tests | 279 passed, zero failures/errors/skips |
| Container user | 10001:10001 |
| Cloud Run region | europe-west2 |
| PostgreSQL | Neon PostgreSQL 17.12, London |
| Database transport | TLS verify-full |
| Flyway | V1-V18 successfully applied |
| Sports catalogue | 69 sports |
| REST API | Public HTTPS ingress, Spring Security enforced |
| Citizen authentication | Validated |
| JWT rotation and revocation | Validated |
| Municipal password change | Validated |
| TOTP enrollment and verification | Validated |
| Municipal context | MUNICIPALITY scope validated |
| UTF-8 responses | Validated |
| Operator CLI and audit | Validated |
| Maintenance job | Successfully executed |
| Cloud Scheduler invocation | Successfully executed |
| Scheduler state | PAUSED |
| Firebase push | Disabled pending Android integration |

The deployed Docker image is tagged with the F15 source commit a1d2501, which was merged into main using a fast-forward merge.

Synthetic citizen and municipal accounts were used during production smoke tests. Final operator statistics confirmed zero active accounts, active town halls and active sessions. Historical audit and deactivation records may remain intentionally.

The repository history was scanned with Gitleaks. A narrowly scoped exception covers the verified public RFC 6238 test vector.

## 11. Outstanding checks and operational limitations

- Verify client IP resolution from a second independent network.
- Extend live territorial isolation tests across municipalities and localities.
- Extend production event lifecycle and concurrent capacity smoke tests.
- Validate malformed payload handling and request-size limits.
- Validate notification delivery using a real Android installation.
- Validate maintenance backlog and expiry processing with synthetic data.
- Review database privileges and introduce a dedicated operator role if needed.
- Monitor actual Cloud Run, Neon, Artifact Registry and Secret Manager consumption.
- Perform load testing and additional security hardening before real municipal adoption.

Cloud Scheduler remains paused during development. Firebase Cloud Messaging remains disabled until Android integration.

The existing smoke tests are not a comprehensive security audit or production readiness certification.

Keep production credentials, private keys and infrastructure access outside the repository. Never delete or rewrite applied Flyway migrations as a rollback strategy.

Production connection details are deliberately omitted from public-facing documentation. Authorized operators can obtain the actual service URL and database settings from their infrastructure consoles.
