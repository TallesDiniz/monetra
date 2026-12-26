import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import { Platform } from 'react-native';
import {
  ApiError,
  type ChangePasswordRequest,
  type LoginRequest,
  type RegisterRequest,
  type UpdateProfileRequest,
  type UserResponse,
} from '@financas/shared';
import { authApi, warmUpApi } from '../services/api';
import {
  clearSession,
  loadStoredUser,
  saveSession,
  updateStoredUser,
} from '../services/session-storage';

interface AuthContextValue {
  user: UserResponse | null;
  isHydrating: boolean;
  isAuthenticated: boolean;
  signIn: (payload: LoginRequest) => Promise<void>;
  signUp: (payload: RegisterRequest) => Promise<void>;
  updateProfile: (payload: UpdateProfileRequest) => Promise<UserResponse>;
  changePassword: (payload: ChangePasswordRequest) => Promise<void>;
  signOut: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserResponse | null>(null);
  const [isHydrating, setIsHydrating] = useState(true);

  useEffect(() => {
    let active = true;

    async function hydrate() {
      warmUpApi();
      const storedUser = await loadStoredUser();
      if (Platform.OS === 'web') {
        if (storedUser) {
          if (active) {
            setUser(storedUser);
            setIsHydrating(false);
          }
          try {
            const freshUser = await authApi.getProfile();
            if (active) {
              await updateStoredUser(freshUser);
              setUser(freshUser);
            }
          } catch (err) {
            if (err instanceof ApiError && (err.status === 401 || err.status === 403)) {
              await clearSession();
              if (active) {
                setUser(null);
              }
            }
          }
          return;
        }

        try {
          const freshUser = await authApi.getProfile();
          if (active) {
            await updateStoredUser(freshUser);
            setUser(freshUser);
            setIsHydrating(false);
          }
          return;
        } catch {
          await clearSession();
          if (active) {
            setUser(null);
            setIsHydrating(false);
          }
          return;
        }
      }

      if (active) {
        setUser(storedUser);
        setIsHydrating(false);
      }
    }

    void hydrate();

    return () => {
      active = false;
    };
  }, []);

  const signIn = useCallback(async (payload: LoginRequest) => {
    const response = await authApi.login(payload);
    await saveSession(response.accessToken, response.user);
    setUser(response.user);
  }, []);

  const signUp = useCallback(async (payload: RegisterRequest) => {
    const response = await authApi.register(payload);
    await saveSession(response.accessToken, response.user);
    setUser(response.user);
  }, []);

  const updateProfile = useCallback(async (payload: UpdateProfileRequest) => {
    const updated = await authApi.updateProfile(payload);
    await updateStoredUser(updated);
    setUser(updated);
    return updated;
  }, []);

  const changePassword = useCallback(async (payload: ChangePasswordRequest) => {
    const response = await authApi.changePassword(payload);
    await saveSession(response.accessToken, response.user);
    setUser(response.user);
  }, []);

  const signOut = useCallback(async () => {
    try {
      await authApi.logout();
    } catch {
      // Always clear local session even if API is unreachable
    }
    await clearSession();
    setUser(null);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isHydrating,
      isAuthenticated: user !== null,
      signIn,
      signUp,
      updateProfile,
      changePassword,
      signOut,
    }),
    [user, isHydrating, signIn, signUp, updateProfile, changePassword, signOut]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth deve ser utilizado dentro de um AuthProvider.');
  }
  return context;
}
