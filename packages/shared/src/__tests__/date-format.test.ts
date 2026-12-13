import {
  brDateToIso,
  formatMonthYearPtBr,
  formatShortPtBrDate,
  isoToBrDate,
  maskBrDateInput,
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

  it('converts between ISO and dd-mm-aaaa with masking and validation', () => {
    expect(isoToBrDate('2026-12-13')).toBe('13-12-2026');
    expect(maskBrDateInput('13122026')).toBe('13-12-2026');
    expect(maskBrDateInput('1312')).toBe('13-12');
    expect(brDateToIso('13-12-2026')).toBe('2026-12-13');
    expect(brDateToIso('13/12/2026')).toBe('2026-12-13');
    expect(brDateToIso('31-02-2026')).toBeNull();
    expect(brDateToIso('2026-12-13')).toBeNull();
  });
});
