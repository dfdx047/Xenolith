/**
 ******************************************************************************
 * Xenia : Xbox 360 Emulator Research Project                                 *
 ******************************************************************************
 * Copyright 2020 Ben Vanik. All rights reserved.                             *
 * Released under the BSD license - see LICENSE in the root for more details. *
 ******************************************************************************
 */

#include "xenia/base/string.h"

#include <string.h>

#include "xenia/base/platform.h"

#include <strings.h>

// https://github.com/nemtrif/utfcpp/issues/85
#if defined(_MSVC_LANG) && _MSVC_LANG > __cplusplus
#define UTF_CPP_CPLUSPLUS _MSVC_LANG
#endif
#include "third_party/utfcpp/source/utf8.h"

namespace utfcpp = utf8;

namespace xe {

int xe_strcasecmp(const char* string1, const char* string2) {
  return strcasecmp(string1, string2);
}

int xe_strncasecmp(const char* string1, const char* string2, size_t count) {
  return strncasecmp(string1, string2, count);
}

char* xe_strdup(const char* source) {
  return strdup(source);
}

std::string to_utf8(const std::u16string_view source) {
  return utfcpp::utf16to8(source);
}

std::string to_utf8_lossy(const std::u16string_view source) {
  std::u16string text(source);
  for (size_t i = 0; i < text.size(); ++i) {
    const bool high = text[i] >= 0xD800 && text[i] <= 0xDBFF;
    const bool low = text[i] >= 0xDC00 && text[i] <= 0xDFFF;
    if (high && i + 1 < text.size() && text[i + 1] >= 0xDC00 &&
        text[i + 1] <= 0xDFFF) {
      ++i;
    } else if (high || low) {
      text[i] = char16_t(0xFFFD);
    }
  }
  return utfcpp::utf16to8(text);
}

std::u16string to_utf16(const std::string_view source) {
  return utfcpp::utf8to16(source);
}

std::string utf8_to_win1252(const std::string_view source) {
  // TODO: Use iconv on POSIX.
  std::string output_str(source);
  return output_str;
}

std::string win1252_to_utf8(const std::string_view source) {
  // TODO: Use iconv on POSIX.
  std::string output_str(source);
  return output_str;
}

}  // namespace xe
