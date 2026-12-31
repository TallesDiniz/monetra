import {
  formatInvoiceStatusPtBr,
  toYearMonth,
  validateCreditCardForm,
  validateInvoicePaymentForm,
} from '../utils/card-validation';

describe('card-validation', () => {
  it('validates credit card form fields', () => {
    expect(
      validateCreditCardForm({
        name: 'Nubank',
        limitCents: 500000,
        closingDay: 10,
        dueDay: 17,
      })
    ).toEqual({});

    expect(
      validateCreditCardForm({
        name: '',
        limitCents: 0,
        closingDay: 32,
        dueDay: 0,
      })
    ).toEqual({
      name: 'O nome do cartão é obrigatório.',
      limitCents: 'Informe um limite maior que zero.',
      closingDay: 'O dia de fechamento deve estar entre 1 e 31.',
      dueDay: 'O dia de vencimento deve estar entre 1 e 31.',
    });
  });

  it('formats invoice statuses and year-month strings', () => {
    expect(formatInvoiceStatusPtBr('OPEN')).toBe('Aberta');
    expect(formatInvoiceStatusPtBr('PARTIAL')).toBe('Parcial');
    expect(formatInvoiceStatusPtBr('PAID')).toBe('Paga');
    expect(formatInvoiceStatusPtBr('OVERDUE')).toBe('Vencida');
    expect(toYearMonth(2027, 3)).toBe('2027-03');
    expect(toYearMonth(2027, 11)).toBe('2027-11');
  });

  it('validates invoice payment form for full, partial and invalid inputs', () => {
    // Full payment
    expect(
      validateInvoicePaymentForm({
        accountId: 1,
        amountCents: 10000,
        remainingAmountCents: 10000,
        paymentDate: '2027-05-05',
      })
    ).toEqual({});

    // Partial payment
    expect(
      validateInvoicePaymentForm({
        accountId: 1,
        amountCents: 3333,
        remainingAmountCents: 10000,
        paymentDate: '2027-05-05',
      })
    ).toEqual({});

    // Overpayment rejected (RN07)
    expect(
      validateInvoicePaymentForm({
        accountId: 1,
        amountCents: 10001,
        remainingAmountCents: 10000,
        paymentDate: '2027-05-05',
      })
    ).toEqual({
      amountCents: 'O valor não pode exceder o saldo restante da fatura.',
    });

    // Missing account, zero amount, invalid date
    expect(
      validateInvoicePaymentForm({
        accountId: null,
        amountCents: 0,
        remainingAmountCents: 10000,
        paymentDate: '2027-02-30',
      })
    ).toEqual({
      accountId: 'Selecione a conta de pagamento.',
      amountCents: 'Informe um valor maior que zero.',
      paymentDate: 'Informe uma data válida no formato AAAA-MM-DD.',
    });
  });
});
