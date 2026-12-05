# Kribo public build

Public, reproducible build inputs for the experimental Kribo Android browser, based on Aerium open core and Chromium.

Upstream source: https://github.com/aerium-browser/aerium-browser-core at commit 7ee7928fb5126da1b9b9df63a9a437aa485e7088, tree a3d3556d11537f4c746ca0a060729088515a9a57. Chromium pin: 160.0.8195.6. The `overlay/` directory contains the Kribo-specific modifications. The workflow verifies the upstream tree, reconstructs the source and runs the patch preflight before compilation. GPL-3.0-only and upstream BSD notices apply; see LICENSE and NOTICE.

ARM64 test builds use disposable signing keys, not production signing. No private extension, private repository checkout, proprietary Aerium UI, credentials, or release-publishing workflow is included. APKs and checkpoints produced by this public repository are public build data. Do not use test binaries for sensitive accounts until validated. Use chess analysis only in permitted modes.

The first push starts one build stage on a standard public runner. Subsequent stages require manual dispatch with the preceding run ID and the same source revision. Checkpoint uploads depend on GitHub storage policy; a small upload probe checks whether artifacts work at all. No paid runner or external storage is configured. Disk capacity and checkpoint limits can still prevent the build. No automatic infinite restart.
