export interface AccountResponse {
  id: number;
  name: string;
  initialBalanceCents: number;
  currentBalanceCents: number;
  archived: boolean;
  archivedAt: string | null;
  createdAt: string;
}

export interface CreateAccountRequest {
  name: string;
  initialBalanceCents?: number;
}

export interface UpdateAccountRequest {
  name: string;
}
