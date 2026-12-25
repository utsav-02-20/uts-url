const ALIAS_PATTERN = /^[A-Za-z0-9](?:[A-Za-z0-9_-]*[A-Za-z0-9])?$/;

export function validateShortenForm({ originalUrl, customAlias, expiresAt }) {
  const errors = {};
  const trimmedUrl = originalUrl.trim();

  if (!trimmedUrl) {
    errors.originalUrl = 'Please enter a URL to shorten';
  } else if (trimmedUrl.length > 2048) {
    errors.originalUrl = 'URL must not exceed 2048 characters';
  } else {
    try {
      const parsed = new URL(trimmedUrl);
      if (parsed.protocol !== 'http:' && parsed.protocol !== 'https:') {
        errors.originalUrl = 'Only HTTP and HTTPS URLs are allowed';
      } else if (!parsed.hostname) {
        errors.originalUrl = 'Please enter a valid URL including a hostname';
      }
    } catch {
      errors.originalUrl = 'Please enter a valid URL (e.g. https://example.com)';
    }
  }

  const trimmedAlias = customAlias.trim();
  if (trimmedAlias) {
    if (trimmedAlias.length < 3 || trimmedAlias.length > 32) {
      errors.customAlias = 'Custom alias must be between 3 and 32 characters';
    } else if (!ALIAS_PATTERN.test(trimmedAlias)) {
      errors.customAlias =
        'Use only letters, digits, hyphens, and underscores (must start and end with a letter or digit)';
    }
  }

  if (expiresAt) {
    const expiryDate = new Date(expiresAt);
    if (Number.isNaN(expiryDate.getTime())) {
      errors.expiresAt = 'Enter a valid expiration date and time';
    } else if (expiryDate.getTime() <= Date.now()) {
      errors.expiresAt = 'Expiration date must be in the future';
    }
  }

  return errors;
}

export function toIsoExpiration(localDateTime) {
  if (!localDateTime) {
    return null;
  }
  const date = new Date(localDateTime);
  if (Number.isNaN(date.getTime())) {
    return null;
  }
  return date.toISOString();
}

export function isSafeHttpUrl(value) {
  if (!value) {
    return false;
  }
  try {
    const parsed = new URL(value);
    return parsed.protocol === 'http:' || parsed.protocol === 'https:';
  } catch {
    return false;
  }
}
