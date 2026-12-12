import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';
import type { UserResponse } from '@financas/shared';

const TOKEN_KEY = 'financas_auth_token';
const USER_KEY = 'financas_auth_user';

function isWebPlatform(): boolean {
  return Platform.OS === 'web';
}

function getWebStorage(): Storage | null {
  if (typeof globalThis !== 'undefined' && 'sessionStorage' in globalThis) {
    return globalThis.sessionStorage;
  }
  return null;
}

export async function saveSession(accessToken: string, user: UserResponse): Promise<void> {
  const serializedUser = JSON.stringify(user);

  if (isWebPlatform()) {
    // On web, authentication uses the HttpOnly cookie issued by the API.
    // Only non-sensitive display metadata is kept in sessionStorage.
    getWebStorage()?.setItem(USER_KEY, serializedUser);
    return;
  }

  await SecureStore.setItemAsync(TOKEN_KEY, accessToken);
  await SecureStore.setItemAsync(USER_KEY, serializedUser);
}

export async function updateStoredUser(user: UserResponse): Promise<void> {
  const serializedUser = JSON.stringify(user);
  if (isWebPlatform()) {
    getWebStorage()?.setItem(USER_KEY, serializedUser);
    return;
  }
  await SecureStore.setItemAsync(USER_KEY, serializedUser);
}

export async function getStoredAccessToken(): Promise<string | null> {
  if (isWebPlatform()) {
    return null;
  }
  return SecureStore.getItemAsync(TOKEN_KEY);
}

export async function loadStoredUser(): Promise<UserResponse | null> {
  try {
    if (isWebPlatform()) {
      const rawUser = getWebStorage()?.getItem(USER_KEY);
      return rawUser ? (JSON.parse(rawUser) as UserResponse) : null;
    }

    const token = await SecureStore.getItemAsync(TOKEN_KEY);
    const rawUser = await SecureStore.getItemAsync(USER_KEY);
    if (!token || !rawUser) {
      return null;
    }
    return JSON.parse(rawUser) as UserResponse;
  } catch {
    return null;
  }
}

export async function clearSession(): Promise<void> {
  if (isWebPlatform()) {
    getWebStorage()?.removeItem(USER_KEY);
    return;
  }

  await SecureStore.deleteItemAsync(TOKEN_KEY);
  await SecureStore.deleteItemAsync(USER_KEY);
}
