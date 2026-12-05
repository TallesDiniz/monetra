import {
  formatMonthYearPtBr,
  formatShortPtBrDate,
} from '../utils/date-format';

describe('date-format', () => {
  it('formats ISO dates to short pt-BR display', () => {
    expect(formatShortPtBrDate('2027-03-09')).toBe('09 mar 2027');
    expect(formatShortPtBrDate('2027-12-25')).toBe('25 dez 2027');
  });

  it('formats year and month to full pt-BR label', () => {
    expect(formatMonthYearPtBr(2027, 3)).toBe('Março 2027');
    expect(formatMonthYearPtBr(2027, 1)).toBe('Janeiro 2027');
  });
});
