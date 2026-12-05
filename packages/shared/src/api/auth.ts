import { createApiClient } from './client';
import {
  AuthResponse,
  ChangePasswordRequest,
  LoginRequest,
  RegisterRequest,
} from '../types/auth';

export type ApiClient = ReturnType<typeof createApiClient>;

export function createAuthApi(client: ApiClient) {
  return {
    register: (payload: RegisterRequest) =>
      client.post<AuthResponse>('/api/v1/auth/register', payload),
    login: (payload: LoginRequest) =>
      client.post<AuthResponse>('/api/v1/auth/login', payload),
    changePassword: (payload: ChangePasswordRequest) =>
      client.post<AuthResponse>('/api/v1/auth/change-password', payload),
  };
}
