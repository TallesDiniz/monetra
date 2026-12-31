import {
  formatCurrency,
  formatPercentPtBr,
  formatRatePtBr,
  parseCurrencyToCents,
} from '../utils/currency';

describe('formatCurrency', () => {
  it('formats positive values in cents to BRL', () => {
    expect(formatCurrency(123456)).toBe('R$ 1.234,56');
    expect(formatCurrency(100000000)).toBe('R$ 1.000.000,00');
    expect(formatCurrency(5)).toBe('R$ 0,05');
  });

  it('formats zero cents to R$ 0,00', () => {
    expect(formatCurrency(0)).toBe('R$ 0,00');
  });

  it('formats negative values with leading minus sign', () => {
    expect(formatCurrency(-123456)).toBe('-R$ 1.234,56');
    expect(formatCurrency(-99)).toBe('-R$ 0,99');
  });

  it('throws on non-finite values', () => {
    expect(() => formatCurrency(Number.NaN)).toThrow('Valor em centavos inválido.');
  });
});

describe('parseCurrencyToCents', () => {
  it('parses formatted BRL strings to exact integer cents', () => {
    expect(parseCurrencyToCents('R$ 1.234,56')).toBe(123456);
    expect(parseCurrencyToCents('1234,56')).toBe(123456);
    expect(parseCurrencyToCents('0,05')).toBe(5);
    expect(parseCurrencyToCents('100')).toBe(10000);
  });

  it('parses negative values accurately', () => {
    expect(parseCurrencyToCents('-R$ 50,00')).toBe(-5000);
    expect(parseCurrencyToCents('-1.000,01')).toBe(-100001);
  });

  it('returns zero for empty or zero inputs', () => {
    expect(parseCurrencyToCents('')).toBe(0);
    expect(parseCurrencyToCents('R$ 0,00')).toBe(0);
  });
});

describe('formatPercentPtBr and formatRatePtBr', () => {
  it('formats signed and unsigned percentages with pt-BR comma', () => {
    expect(formatPercentPtBr(3.55, { signed: true, decimals: 2 })).toBe('+3,55%');
    expect(formatPercentPtBr(-3.5, { signed: true, decimals: 2 })).toBe('-3,50%');
    expect(formatPercentPtBr(0, { signed: true, decimals: 2 })).toBe('0,00%');
    expect(formatPercentPtBr(10, { signed: false, decimals: 2 })).toBe('10,00%');
  });

  it('formats BCB SGS rate strings in pt-BR', () => {
    expect(formatRatePtBr('13.75')).toBe('13,75');
    expect(formatRatePtBr('13.65')).toBe('13,65');
    expect(formatRatePtBr('10')).toBe('10,00');
  });
});
