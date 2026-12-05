import {
  formatInvoiceStatusPtBr,
  toYearMonth,
  validateCreditCardForm,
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
    expect(toYearMonth(2027, 3)).toBe('2027-03');
    expect(toYearMonth(2027, 11)).toBe('2027-11');
  });
});
