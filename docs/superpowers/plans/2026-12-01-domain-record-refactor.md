# Domain Packages and Record DTOs Implementation Plan

Goal: Apply the domain package structure and nested records approved in chat.

Constraints: Preserve URLs, JSON names, Validation and business behavior. Keep JPA entities as classes. No new features or unrelated fixes.

- [x] Establish existing Service test baseline.
- [x] Add record JSON/Validation/conversion contract tests.
- [x] Move existing files into domain/auth, user, post, comment, like, tag and global.
- [x] Replace DTOs with AuthRequest/Response, UserRequest/Response and PostRequest/Response nested records.
- [x] Update Controller, Service and tests to record constructors/accessors.
- [x] Run focused and full tests; report pre-existing failures.
- [x] Verify old package references are removed.

## Verification results
- Before refactor: 15 Service tests, 14 passed, 1 failed (existing update password hashing).
- After refactor: 19 total tests, 17 passed, 2 failed.
- All 3 new DTO contract tests passed: existing JSON fields, request validation and Entity conversion.
- All 6 PostService tests passed.
- Existing failures: UserServiceTest.updateAllowsOwnEmailAndHashesNewPassword; PostLlmServiceApplicationTests.contextLoads (postLike lacks an identifier).
- Main and test compilation passed; no legacy package references remain.
- Existing uncommitted PostService and postComments edits were retained.