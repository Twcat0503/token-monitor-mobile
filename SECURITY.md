# Security Policy

## Supported versions

| Version | Supported |
| --- | --- |
| Latest commit on `main` (pre-release) | Yes |
| Anything older | No |

After the first stable release, only the latest minor release receives security fixes.

## Reporting a vulnerability

**Please do not open a public issue, discussion or pull request for a security problem.**

Report it privately through GitHub's private vulnerability reporting: open the repository's **Security** tab and choose **Report a vulnerability**. Include:

- the affected version or commit,
- the device, Android version and OEM system version,
- steps to reproduce and the impact you expect,
- logs or screenshots with real hub URLs, secrets, emails and device names removed.

This is a volunteer project. We aim to acknowledge reports within 7 days and to agree on a disclosure timeline with you before anything is made public.

## Scope

In scope:

- storage and handling of the hub secret,
- network and TLS behavior, including the cleartext-traffic policy,
- in-app updates: where they come from and what is checked before installing,
- leakage through logs, exported diagnostics, notifications, lock-screen surfaces or widgets,
- exported Android components, intents, deep links and pending intents.

Out of scope:

- vulnerabilities in the Token Monitor hub, desktop widget or agent — report them to the [upstream project](https://github.com/Javis603/token-monitor/security),
- attacks that require a rooted device or an already-compromised Android system,
- information the user chooses to show on the lock screen through system notification settings.
