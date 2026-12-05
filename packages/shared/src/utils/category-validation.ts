export function validateCategoryName(name: string): string | null {
  const trimmed = name.trim();
  if (!trimmed) {
    return 'O nome da categoria é obrigatório.';
  }
  if (trimmed.length > 100) {
    return 'O nome da categoria deve ter no máximo 100 caracteres.';
  }
  return null;
}
