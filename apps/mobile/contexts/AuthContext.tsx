import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import type {
  LoginRequest,
  RegisterRequest,
  UserResponse,
} from '@financas/shared';
import { authApi } from '../services/api';
import {
  clearSession,
  loadStoredUser,
  saveSession,
} from '../services/session-storage';

interface AuthContextValue {
  user: UserResponse | null;
  isHydrating: boolean;
  isAuthenticated: boolean;
  signIn: (payload: LoginRequest) => Promise<void>;
  signUp: (payload: RegisterRequest) => Promise<void>;
  signOut: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserResponse | null>(null);
  const [isHydrating, setIsHydrating] = useState(true);

  useEffect(() => {
    let active = true;

    async function hydrate() {
      const storedUser = await loadStoredUser();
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

  const signOut = useCallback(async () => {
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
      signOut,
    }),
    [user, isHydrating, signIn, signUp, signOut]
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
