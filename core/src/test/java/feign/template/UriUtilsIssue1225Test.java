/*
 * Copyright © 2012 The Feign Authors (feign@commonhaus.dev)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package feign.template;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Tests for issue #1225: Parameter URL encoding is inconsistent with Feign 10.
 *
 * <p>The issue was that strings like "%address%" were incorrectly treated as already
 * percent-encoded because the substring "%ad" matched the pct-encoded pattern.
 */
class UriUtilsIssue1225Test {

  @Test
  void percentAddressValueIsEncodedCorrectly() {
    // The %ad in "address" should NOT be treated as a valid pct-encoded sequence
    // because the % is not followed by two hex digits in proper context
    String value = "%address%";
    String encoded = UriUtils.encode(value, UTF_8);
    // Both % characters should be encoded to %25
    assertThat(encoded).isEqualTo("%25address%25");
  }

  @Test
  void percentExampleValueIsEncodedCorrectly() {
    // "%example%" - "x" is not a hex digit, so no false positive
    String value = "%example%";
    String encoded = UriUtils.encode(value, UTF_8);
    // Both % characters should be encoded to %25
    assertThat(encoded).isEqualTo("%25example%25");
  }

  @Test
  void alreadyEncodedValuesArePreserved() {
    // Valid already-encoded values should still be preserved
    assertThat(UriUtils.encode("%20", UTF_8)).isEqualTo("%20");
    assertThat(UriUtils.encode("foo%20bar", UTF_8)).isEqualTo("foo%20bar");
    assertThat(UriUtils.encode("%2520", UTF_8)).isEqualTo("%2520"); // double-encoded
  }

  @Test
  void mixedEncodingIsHandledCorrectly() {
    // Already encoded portions preserved, unencoded reserved chars encoded
    assertThat(UriUtils.encode("a%20b", UTF_8)).isEqualTo("a%20b");
    assertThat(UriUtils.encode("a&b=c%20d", UTF_8)).isEqualTo("a%26b%3Dc%20d");
  }

  @Test
  void valueEndingWithPercentIsEncoded() {
    // A lone % at the end should be encoded
    assertThat(UriUtils.encode("test%", UTF_8)).isEqualTo("test%25");
    assertThat(UriUtils.encode("%test", UTF_8)).isEqualTo("%25test");
  }

  @Test
  void percentFollowedByNonHexIsEncoded() {
    // % followed by non-hex chars should have % encoded
    assertThat(UriUtils.encode("%xyz", UTF_8)).isEqualTo("%25xyz");
    assertThat(UriUtils.encode("%gg", UTF_8)).isEqualTo("%25gg");
  }

  @Test
  void validHexSequencesArePreserved() {
    // Valid pct-encoded sequences with proper hex digits
    assertThat(UriUtils.encode("%ad", UTF_8)).isEqualTo("%ad"); // valid hex sequence
    assertThat(UriUtils.encode("%AD", UTF_8)).isEqualTo("%AD"); // valid hex sequence (uppercase)
    assertThat(UriUtils.encode("%00", UTF_8)).isEqualTo("%00"); // null byte encoding
    assertThat(UriUtils.encode("%ff", UTF_8)).isEqualTo("%ff"); // 255 encoding
    assertThat(UriUtils.encode("%FF", UTF_8)).isEqualTo("%FF"); // 255 encoding (uppercase)
  }

  @Test
  void simpleValuesAreEncoded() {
    assertThat(UriUtils.encode("foo", UTF_8)).isEqualTo("foo");
    assertThat(UriUtils.encode("foo bar", UTF_8)).isEqualTo("foo%20bar");
    assertThat(UriUtils.encode("hello%20world", UTF_8)).isEqualTo("hello%20world");
  }

  @Test
  void complexMixedCases() {
    // Multiple pct-encoded sequences
    assertThat(UriUtils.encode("%20%2F", UTF_8)).isEqualTo("%20%2F");

    // Mix of encoded and unencoded
    assertThat(UriUtils.encode("%20 hello", UTF_8)).isEqualTo("%20%20hello");

    // Reserved chars in an encoded context
    assertThat(UriUtils.encode("a%20b&c", UTF_8)).isEqualTo("a%20b%26c");
  }

  @Test
  void percentInMiddleOfHexStringIsHandled() {
    // %dead%beef can be parsed as pct-encoded sequences: %de, ad, %be, ef
    // This is technically valid encoding (mixed with unreserved chars)
    assertThat(UriUtils.encode("%dead%beef", UTF_8)).isEqualTo("%dead%beef");
  }

  @Test
  void consecutivePercentCharacters() {
    // Multiple % characters in a row
    assertThat(UriUtils.encode("%%test", UTF_8)).isEqualTo("%25%25test");
    assertThat(UriUtils.encode("test%%", UTF_8)).isEqualTo("test%25%25");
  }
}