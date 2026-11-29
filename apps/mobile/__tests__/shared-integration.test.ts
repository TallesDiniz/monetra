import { formatCurrency, parseCurrencyToCents } from '@financas/shared';

describe('@financas/shared integration in mobile', () => {
  it('formats cents using shared formatCurrency', () => {
    expect(formatCurrency(123456)).toBe('R$ 1.234,56');
    expect(formatCurrency(-5000)).toBe('-R$ 50,00');
  });

  it('parses currency string back to integer cents', () => {
    expect(parseCurrencyToCents('R$ 1.234,56')).toBe(123456);
  });
});
