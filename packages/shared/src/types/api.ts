export interface FieldErrorResponse {
  field: string;
  message: string;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  fieldErrors: FieldErrorResponse[];
}

export interface HealthResponse {
  status: string;
  service: string;
  timezone: string;
  timestamp: string;
}
