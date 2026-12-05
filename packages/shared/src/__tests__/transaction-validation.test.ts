import {
  extractDigitsToCents,
  isValidIsoDate,
  validateTransactionForm,
} from '../utils/transaction-validation';

describe('extractDigitsToCents', () => {
  it('extracts numeric digits directly into integer cents', () => {
    expect(extractDigitsToCents('R$ 125,90')).toBe(12590);
    expect(extractDigitsToCents('0005')).toBe(5);
    expect(extractDigitsToCents('')).toBe(0);
  });
});

describe('isValidIsoDate', () => {
  it('validates real calendar dates in YYYY-MM-DD', () => {
    expect(isValidIsoDate('2027-03-10')).toBe(true);
    expect(isValidIsoDate('2027-02-29')).toBe(false);
    expect(isValidIsoDate('2028-02-29')).toBe(true);
    expect(isValidIsoDate('10/03/2027')).toBe(false);
  });
});

describe('validateTransactionForm', () => {
  it('returns empty errors for valid transaction payload', () => {
    expect(
      validateTransactionForm({
        amountCents: 10000,
        description: 'Supermercado',
        date: '2027-03-10',
        accountId: 1,
        categoryId: 2,
      })
    ).toEqual({});
  });

  it('returns pt-BR errors for invalid fields', () => {
    expect(
      validateTransactionForm({
        amountCents: 0,
        description: '   ',
        date: '2027-13-40',
        accountId: null,
        categoryId: null,
      })
    ).toEqual({
      amountCents: 'Informe um valor maior que zero.',
      description: 'A descrição é obrigatória.',
      date: 'Informe uma data válida no formato AAAA-MM-DD.',
      accountId: 'Selecione uma conta.',
      categoryId: 'Selecione uma categoria.',
    });
  });
});
