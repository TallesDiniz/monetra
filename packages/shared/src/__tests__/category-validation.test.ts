import { validateCategoryName } from '../utils/category-validation';

describe('validateCategoryName', () => {
  it('accepts valid category names', () => {
    expect(validateCategoryName('Alimentação')).toBeNull();
    expect(validateCategoryName('  Pets  ')).toBeNull();
  });

  it('rejects blank and overly long names in pt-BR', () => {
    expect(validateCategoryName('')).toBe('O nome da categoria é obrigatório.');
    expect(validateCategoryName('   ')).toBe('O nome da categoria é obrigatório.');
    expect(validateCategoryName('a'.repeat(101))).toBe(
      'O nome da categoria deve ter no máximo 100 caracteres.'
    );
  });
});
