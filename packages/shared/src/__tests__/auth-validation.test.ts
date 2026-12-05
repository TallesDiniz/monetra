import {
  validateLoginForm,
  validateRegisterForm,
} from '../utils/auth-validation';

describe('validateLoginForm', () => {
  it('returns empty errors for valid email and password', () => {
    expect(validateLoginForm('usuario@example.com', 'Senha123')).toEqual({});
  });

  it('returns pt-BR errors for missing or invalid fields', () => {
    expect(validateLoginForm('', '')).toEqual({
      email: 'O e-mail é obrigatório.',
      password: 'A senha é obrigatória.',
    });
    expect(validateLoginForm('invalido', 'Senha123')).toEqual({
      email: 'Informe um e-mail válido.',
    });
  });
});

describe('validateRegisterForm', () => {
  it('returns empty errors for valid registration fields', () => {
    expect(
      validateRegisterForm('Maria Silva', 'maria@example.com', 'SenhaForte123', 'SenhaForte123')
    ).toEqual({});
  });

  it('returns pt-BR errors for short password and mismatch', () => {
    expect(
      validateRegisterForm('', 'invalido', '123', '456')
    ).toEqual({
      name: 'O nome é obrigatório.',
      email: 'Informe um e-mail válido.',
      password: 'A senha deve ter entre 8 e 72 caracteres.',
      confirmPassword: 'As senhas não coincidem.',
    });
  });
});
