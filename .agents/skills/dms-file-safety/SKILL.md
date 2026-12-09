---
name: dms-file-safety
description: Implement or review Growth Path's external DMS API integration and safe media selection, upload, download and deletion.
---
# Growth Path — document and media safety

Adapted from the supplied `dms-file-safety` skill. Read `security-audit`, `concurrency-review`, `test-quality` and `api-contract-review` before changing media behavior.

- DMS owns file bytes and storage metadata; Growth Path stores references, not uploaded binary data in its own database. Inspect the actual DMS contract and supported operations before integration; do not assume owner keys, credentials, deletion semantics or paths.
- Call DMS from the backend using the authorized API. Never expose DMS credentials or private storage paths to the browser. Serve published media only after authorization appropriate to the content and file.
- Validate file size, content type/signature and allowlisted formats at the appropriate server boundary; do not trust extensions or submitted filenames as storage paths. Reject path traversal and unsafe content. Enforce access controls for file identifiers; protect drafts/private files.
- Where supported, handle video streaming and HTTP Range requests correctly. Use bounded streaming instead of buffering large video files in memory. Treat uploads and metadata updates across services as separate operations: handle failed references, retries and cleanup explicitly.
- Distinguish removing a content reference from deleting a shared file; verify reuse and permissions before deletion. Honor real DMS deletion and recovery contracts.
- Add tests for invalid files, oversized requests, unauthorized access, missing files, upstream failures and safe previews; do not invent test results. No DMS integration is implied by demo media.
