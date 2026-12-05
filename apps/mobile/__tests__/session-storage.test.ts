import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';
import {
  clearSession,
  getStoredAccessToken,
  loadStoredUser,
  saveSession,
} from '../services/session-storage';

jest.mock('expo-secure-store', () => ({
  setItemAsync: jest.fn(),
  getItemAsync: jest.fn(),
  deleteItemAsync: jest.fn(),
}));

describe('session-storage', () => {
  const sampleUser = { id: 1, name: 'Maria', email: 'maria@example.com' };
  const originalOs = Platform.OS;

  beforeEach(() => {
    jest.clearAllMocks();
  });

  afterEach(() => {
    Object.defineProperty(Platform, 'OS', {
      value: originalOs,
      configurable: true,
    });
  });

  it('stores token and user in expo-secure-store on native platforms', async () => {
    Object.defineProperty(Platform, 'OS', {
      value: 'ios',
      configurable: true,
    });

    await saveSession('jwt-secret-token', sampleUser);

    expect(SecureStore.setItemAsync).toHaveBeenCalledWith(
      'financas_auth_token',
      'jwt-secret-token'
    );
    expect(SecureStore.setItemAsync).toHaveBeenCalledWith(
      'financas_auth_user',
      JSON.stringify(sampleUser)
    );

    (SecureStore.getItemAsync as jest.Mock).mockResolvedValueOnce('jwt-secret-token');
    expect(await getStoredAccessToken()).toBe('jwt-secret-token');

    await clearSession();
    expect(SecureStore.deleteItemAsync).toHaveBeenCalledWith('financas_auth_token');
    expect(SecureStore.deleteItemAsync).toHaveBeenCalledWith('financas_auth_user');
  });

  it('never stores JWT token in web storage and relies on HttpOnly cookie', async () => {
    Object.defineProperty(Platform, 'OS', {
      value: 'web',
      configurable: true,
    });

    const store = new Map<string, string>();
    Object.defineProperty(globalThis, 'sessionStorage', {
      value: {
        getItem: (key: string) => store.get(key) ?? null,
        setItem: (key: string, value: string) => store.set(key, value),
        removeItem: (key: string) => store.delete(key),
      },
      configurable: true,
    });

    await saveSession('jwt-secret-token', sampleUser);

    expect(SecureStore.setItemAsync).not.toHaveBeenCalled();
    expect(store.get('financas_auth_token')).toBeUndefined();
    expect(store.get('financas_auth_user')).toBe(JSON.stringify(sampleUser));
    expect(await getStoredAccessToken()).toBeNull();
    expect(await loadStoredUser()).toEqual(sampleUser);

    await clearSession();
    expect(await loadStoredUser()).toBeNull();
  });
});
