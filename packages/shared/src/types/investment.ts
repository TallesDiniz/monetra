export type InvestmentClass =
  | 'FIXED_INCOME'
  | 'STOCKS'
  | 'REAL_ESTATE'
  | 'CRYPTO'
  | 'RESERVE'
  | 'OTHER';

export type InvestmentMovementType = 'CONTRIBUTION' | 'REDEMPTION';

export interface InvestmentClassOption {
  value: InvestmentClass;
  label: string;
}

export const INVESTMENT_CLASSES: InvestmentClassOption[] = [
  { value: 'FIXED_INCOME', label: 'Renda Fixa' },
  { value: 'RESERVE', label: 'Reserva' },
  { value: 'STOCKS', label: 'Ações' },
  { value: 'REAL_ESTATE', label: 'FIIs' },
  { value: 'CRYPTO', label: 'Cripto' },
  { value: 'OTHER', label: 'Outros' },
];

export interface InvestmentResponse {
  id: number;
  name: string;
  ticker: string | null;
  assetClass: InvestmentClass;
  assetClassLabel: string;
  institution: string | null;
  investedAmountCents: number;
  currentValueCents: number;
  profitLossCents: number;
  profitLossPercent: number | null;
  cdiPercentage: number | null;
  movementCount: number;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AssetAllocationItemResponse {
  assetClass: InvestmentClass;
  label: string;
  totalValueCents: number;
  percentage: number;
}

export interface MarketRatesResponse {
  selicAnnualPercent: string | null;
  cdiAnnualPercent: string | null;
  referenceDate: string | null;
  source: string;
}

export interface InvestmentPortfolioSummaryResponse {
  totalInvestedCents: number;
  totalCurrentValueCents: number;
  totalProfitLossCents: number;
  totalProfitLossPercent: number | null;
  allocation: AssetAllocationItemResponse[];
  rates: MarketRatesResponse | null;
  investments: InvestmentResponse[];
}

export interface CreateInvestmentRequest {
  name: string;
  ticker?: string | null;
  assetClass: InvestmentClass;
  institution?: string | null;
  investedAmountCents: number;
  currentValueCents?: number;
  cdiPercentage?: number | null;
  notes?: string | null;
}

export interface UpdateInvestmentRequest {
  name: string;
  ticker?: string | null;
  assetClass: InvestmentClass;
  institution?: string | null;
  investedAmountCents: number;
  currentValueCents: number;
  cdiPercentage?: number | null;
  notes?: string | null;
}

export interface CreateInvestmentMovementRequest {
  type: InvestmentMovementType;
  amountCents: number;
  movementDate: string;
  note?: string | null;
}

export interface InvestmentMovementResponse {
  id: number;
  type: InvestmentMovementType;
  amountCents: number;
  movementDate: string;
  note: string | null;
  createdAt: string;
}
