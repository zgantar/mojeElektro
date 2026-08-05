# OpenCode Agent Context & Quick Reference

## 🔌 Plugin Setup: `opencode-antigravity-auth`
*   **Installation**: Use `opencode-antigravity-auth@latest` (or `@beta` for bleeding-edge) in `~/.config/opencode/opencode.json` under the `plugin` array.
*   **Authentication**: Run `opencode auth login`.
*   **Model Definitions**: Must manually or automatically add the full Google provider configuration block from the plugin's README to `~/.config/opencode/opencode.json`.
*   **Core Command**: Use `opencode run "Prompt" --model=google/antigravity-claude-opus-4-6-thinking --variant=max` for configured models.

## ⚙️ Operational Gotchas & Quirks
*   **Config Path**: All configuration is in `~/.config/opencode/`.
*   **Typo Alert**: Plugin key is `plugin` (singular), not `plugins` (plural) in `opencode.json`.
*   **Model Routing**: Default is Antigravity-first; set `cli_first: true` to prioritize Gemini CLI quota.
*   **Multi-Account Strategy**:
    *   1 account: `"account_selection_strategy": "sticky"`
    *   2-5 accounts: Default (`"hybrid"`)
    *   5+ accounts: `"account_selection_strategy": "round-robin"`
*   **Concurrency**: Use `"pid_offset_enabled": true` in `antigravity.json` for parallel agent sessions.

## 🐞 Troubleshooting Quick Fixes
*   **Auth Issues**: Delete `~/.config/opencode/antigravity-accounts.json` and re-run `opencode auth login`.
*   **403 Permission Denied**: Ensure **Gemini for Google Cloud API** (`cloudaicompanion.googleapis.com`) is enabled in the correct GCP project and `projectId` is added to the accounts file.
*   **Safari OAuth**: Use Chrome/Firefox or temporarily disable Safari's "HTTPS-Only Mode".
*   **Port Conflicts**: Use `lsof -i :51121` (or Windows equivalent) to find and kill stale processes before running `opencode auth login`.

## 🤝 Plugin Interactions
*   **DCP Integration**: List `opencode-antigravity-auth` **BEFORE** `@tarquinen/opencode-dcp` in the `plugin` array.
*   **Oh-My-OpenCode**: Must set `"google_auth": false` in `oh-my-opencode.json` to prevent conflicts.

## ⚠️ Security/ToS Warning (Non-negotiable context)
*   Plugin usage may violate Google's Terms of Service. Assume all associated risk.