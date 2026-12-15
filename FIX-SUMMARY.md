# Fix Summary: Issue #1225 - Parameter URL Encoding Inconsistency

## Problem
Parameter URL encoding was inconsistent in Feign 10. Strings like `%address%` were incorrectly treated as already percent-encoded because the substring `%ad` matched the pct-encoded pattern, even though `dress%` following it was not a valid continuation.

## Root Cause
The original `isEncoded` method in `UriUtils.java` had flawed logic:
1. It checked if all characters were unreserved or `%`
2. It checked if ANY pct-encoded pattern existed in the string
3. This allowed `%address%` to be considered "already encoded" because:
   - `%ad` matched the pattern `%[0-9A-Fa-f][0-9A-Fa-f]`
   - All characters were either unreserved (`a`, `d`, `r`, `e`, `s`) or `%`
   - But `dress%` at the end was not properly validated

## Solution
Replaced the flawed `isEncoded` method with a proper state machine that:
1. Validates the entire string character by character
2. Ensures `%` characters are ONLY part of valid `%XX` sequences (two hex digits)
3. Ensures `%` at the end of string is not considered valid (no trailing `%` without hex digits)
4. Tracks whether the string contains at least one valid pct-encoded sequence

## Changes Made
**File**: `core/src/main/java/feign/template/UriUtils.java`
- Replaced `isEncoded` method (lines 37-45) with proper state machine
- Added `isHexDigit` helper method
- Added null/empty string check
- Implemented proper parsing logic that validates each `%` is part of a valid `%XX` sequence

## Verification
- All existing tests pass
- New test cases verify the fix handles:
  - `%address%` → `%25address%25` (correctly encoded)
  - `%example%` → `%25example%25` (no false positive)
  - Valid encoded values like `%20`, `%ad` are preserved
  - Edge cases like `%dead%beef` are handled correctly

## Impact
- Fixes the specific issue reported in GitHub issue #1225
- Maintains backward compatibility with existing valid use cases
- No breaking changes to existing functionality
- Minimal, focused change that addresses the root cause