export function formatPlaceCountry(city?: string | null, country?: string | null) {
  const normalizedCity = city?.trim() ?? "";
  const normalizedCountry = country?.trim() ?? "";
  if (normalizedCity && normalizedCountry) return `${normalizedCity} / ${normalizedCountry}`;
  return normalizedCity || normalizedCountry;
}

export function parsePlaceCountry(value?: string | null) {
  const normalized = value?.trim() ?? "";
  if (!normalized) return { city: "", country: "" };

  const slashIndex = normalized.lastIndexOf("/");
  const commaIndex = normalized.lastIndexOf(",");
  const separatorIndex = slashIndex > 0 ? slashIndex : commaIndex;

  if (separatorIndex <= 0 || separatorIndex >= normalized.length - 1) {
    return { city: normalized, country: "" };
  }

  return {
    city: normalized.slice(0, separatorIndex).trim(),
    country: normalized.slice(separatorIndex + 1).trim(),
  };
}
