export type GoalType = 'FINANCIAL' | 'SHOPPING';
export type GoalPriority = 'ESSENTIAL' | 'OPTIONAL';

export interface GoalItemResponse {
  id: number;
  title: string;
  estimatedCostCents: number;
  purchased: boolean;
  purchasedAt: string | null;
  displayOrder: number;
}

export interface GoalResponse {
  id: number;
  title: string;
  description: string | null;
  type: GoalType;
  priority: GoalPriority;
  targetAmountCents: number;
  currentAmountCents: number;
  remainingAmountCents: number;
  progressPercent: number;
  completed: boolean;
  linkedAccountId: number | null;
  linkedAccountName: string | null;
  targetDate: string | null;
  archived: boolean;
  items: GoalItemResponse[];
  createdAt: string;
}

export interface CreateGoalRequest {
  title: string;
  description?: string | null;
  type: GoalType;
  priority?: GoalPriority;
  targetAmountCents?: number;
  currentAmountCents?: number;
  linkedAccountId?: number | null;
  targetDate?: string | null;
}

export interface UpdateGoalRequest {
  title: string;
  description?: string | null;
  priority?: GoalPriority;
  targetAmountCents?: number;
  currentAmountCents?: number;
  linkedAccountId?: number | null;
  targetDate?: string | null;
}

export interface ContributeGoalRequest {
  amountCents: number;
}

export interface CreateGoalItemRequest {
  title: string;
  estimatedCostCents?: number;
}

export interface UpdateGoalItemRequest {
  title?: string;
  estimatedCostCents?: number;
  purchased?: boolean;
}
