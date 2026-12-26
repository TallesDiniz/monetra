import type { ApiClient } from './auth';
import type {
  CardPurchaseResponse,
  CreateCardPurchaseRequest,
  CreateCreditCardRequest,
  CreateInvoicePaymentRequest,
  CreditCardResponse,
  InvoiceDetailResponse,
  InvoicePaymentResponse,
  OpenInvoiceSummaryResponse,
  UpdateCardPurchaseRequest,
  UpdateCreditCardRequest,
  UpdateInvoicePaymentRequest,
  UpdateInvoiceRequest,
} from '../types/card';

export function createCreditCardsApi(client: ApiClient) {
  return {
    list: (includeArchived = false) =>
      client.get<CreditCardResponse[]>(
        `/api/v1/credit-cards?includeArchived=${includeArchived ? 'true' : 'false'}`
      ),
    findById: (cardId: number) =>
      client.get<CreditCardResponse>(`/api/v1/credit-cards/${cardId}`),
    create: (payload: CreateCreditCardRequest) =>
      client.post<CreditCardResponse>('/api/v1/credit-cards', payload),
    update: (cardId: number, payload: UpdateCreditCardRequest) =>
      client.put<CreditCardResponse>(`/api/v1/credit-cards/${cardId}`, payload),
    archive: (cardId: number) =>
      client.post<CreditCardResponse>(`/api/v1/credit-cards/${cardId}/archive`),
    delete: (cardId: number) =>
      client.delete<void>(`/api/v1/credit-cards/${cardId}`),
    getPurchase: (cardId: number, purchaseId: number) =>
      client.get<CardPurchaseResponse>(
        `/api/v1/credit-cards/${cardId}/purchases/${purchaseId}`
      ),
    createPurchase: (cardId: number, payload: CreateCardPurchaseRequest) =>
      client.post<CardPurchaseResponse>(`/api/v1/credit-cards/${cardId}/purchases`, payload),
    updatePurchase: (
      cardId: number,
      purchaseId: number,
      payload: UpdateCardPurchaseRequest
    ) =>
      client.put<CardPurchaseResponse>(
        `/api/v1/credit-cards/${cardId}/purchases/${purchaseId}`,
        payload
      ),
    deletePurchase: (cardId: number, purchaseId: number) =>
      client.delete<void>(`/api/v1/credit-cards/${cardId}/purchases/${purchaseId}`),
    deleteInstallment: (cardId: number, purchaseId: number, installmentId: number) =>
      client.delete<void>(
        `/api/v1/credit-cards/${cardId}/purchases/${purchaseId}/installments/${installmentId}`
      ),
    getInvoice: (cardId: number, yearMonth: string) =>
      client.get<InvoiceDetailResponse>(
        `/api/v1/credit-cards/${cardId}/invoices/${yearMonth}`
      ),
    updateInvoice: (
      cardId: number,
      yearMonth: string,
      payload: UpdateInvoiceRequest
    ) =>
      client.put<InvoiceDetailResponse>(
        `/api/v1/credit-cards/${cardId}/invoices/${yearMonth}`,
        payload
      ),
    listOpenInvoices: () =>
      client.get<OpenInvoiceSummaryResponse[]>('/api/v1/invoices/open'),
    payInvoice: (invoiceId: number, payload: CreateInvoicePaymentRequest) =>
      client.post<InvoicePaymentResponse>(
        `/api/v1/invoices/${invoiceId}/payments`,
        payload
      ),
    updateInvoicePayment: (
      invoiceId: number,
      paymentId: number,
      payload: UpdateInvoicePaymentRequest
    ) =>
      client.put<InvoicePaymentResponse>(
        `/api/v1/invoices/${invoiceId}/payments/${paymentId}`,
        payload
      ),
    deleteInvoicePayment: (invoiceId: number, paymentId: number) =>
      client.delete<void>(`/api/v1/invoices/${invoiceId}/payments/${paymentId}`),
    listInvoicePayments: (invoiceId: number) =>
      client.get<InvoicePaymentResponse[]>(
        `/api/v1/invoices/${invoiceId}/payments`
      ),
  };
}
