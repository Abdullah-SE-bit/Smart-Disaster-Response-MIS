export function getErrorMessage(error, fallbackMessage) {
  const responseData = error?.response?.data;

  if (!responseData) {
    return fallbackMessage;
  }

  if (typeof responseData === 'string' && responseData.trim()) {
    return responseData;
  }

  if (typeof responseData.error === 'string' && responseData.error.trim()) {
    return responseData.error;
  }

  if (typeof responseData === 'object') {
    const joinedMessage = Object.values(responseData)
      .filter((value) => typeof value === 'string' && value.trim())
      .join(' ');

    if (joinedMessage) {
      return joinedMessage;
    }
  }

  return fallbackMessage;
}
