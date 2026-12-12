import { createApiClient } from './client';
import {
  AuthResponse,
  ChangePasswordRequest,
  LoginRequest,
  RegisterRequest,
  UpdateProfileRequest,
  UserResponse,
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
    logout: () => client.post<void>('/api/v1/auth/logout'),
    getProfile: () => client.get<UserResponse>('/api/v1/users/me'),
    updateProfile: (payload: UpdateProfileRequest) =>
      client.patch<UserResponse>('/api/v1/users/me', payload),
  };
}
