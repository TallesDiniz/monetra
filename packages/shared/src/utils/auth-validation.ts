const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export interface LoginFormErrors {
  email?: string;
  password?: string;
}

export interface RegisterFormErrors {
  name?: string;
  email?: string;
  password?: string;
  confirmPassword?: string;
}

export function validateLoginForm(email: string, password: string): LoginFormErrors {
  const errors: LoginFormErrors = {};
  const trimmedEmail = email.trim();

  if (!trimmedEmail) {
    errors.email = 'O e-mail é obrigatório.';
  } else if (!EMAIL_REGEX.test(trimmedEmail)) {
    errors.email = 'Informe um e-mail válido.';
  }

  if (!password) {
    errors.password = 'A senha é obrigatória.';
  }

  return errors;
}

export function validateRegisterForm(
  name: string,
  email: string,
  password: string,
  confirmPassword: string
): RegisterFormErrors {
  const errors: RegisterFormErrors = {};
  const trimmedName = name.trim();
  const trimmedEmail = email.trim();

  if (!trimmedName) {
    errors.name = 'O nome é obrigatório.';
  } else if (trimmedName.length > 120) {
    errors.name = 'O nome deve ter no máximo 120 caracteres.';
  }

  if (!trimmedEmail) {
    errors.email = 'O e-mail é obrigatório.';
  } else if (!EMAIL_REGEX.test(trimmedEmail)) {
    errors.email = 'Informe um e-mail válido.';
  }

  if (!password) {
    errors.password = 'A senha é obrigatória.';
  } else if (password.length < 8 || password.length > 72) {
    errors.password = 'A senha deve ter entre 8 e 72 caracteres.';
  }

  if (!confirmPassword) {
    errors.confirmPassword = 'Confirme sua senha.';
  } else if (password !== confirmPassword) {
    errors.confirmPassword = 'As senhas não coincidem.';
  }

  return errors;
}

export interface ProfileFormErrors {
  name?: string;
  email?: string;
}

export function validateProfileForm(
  name: string,
  email: string
): ProfileFormErrors {
  const errors: ProfileFormErrors = {};
  const trimmedName = name.trim();
  const trimmedEmail = email.trim();

  if (!trimmedName) {
    errors.name = 'O nome é obrigatório.';
  } else if (trimmedName.length > 120) {
    errors.name = 'O nome deve ter no máximo 120 caracteres.';
  }

  if (!trimmedEmail) {
    errors.email = 'O e-mail é obrigatório.';
  } else if (!EMAIL_REGEX.test(trimmedEmail)) {
    errors.email = 'Informe um e-mail válido.';
  }

  return errors;
}

export interface ChangePasswordFormErrors {
  currentPassword?: string;
  newPassword?: string;
  confirmNewPassword?: string;
}

export function validateChangePasswordForm(
  currentPassword: string,
  newPassword: string,
  confirmNewPassword: string
): ChangePasswordFormErrors {
  const errors: ChangePasswordFormErrors = {};

  if (!currentPassword) {
    errors.currentPassword = 'Informe sua senha atual.';
  }

  if (!newPassword) {
    errors.newPassword = 'Informe a nova senha.';
  } else if (newPassword.length < 8 || newPassword.length > 72) {
    errors.newPassword = 'A nova senha deve ter entre 8 e 72 caracteres.';
  } else if (currentPassword && newPassword === currentPassword) {
    errors.newPassword = 'A nova senha deve ser diferente da senha atual.';
  }

  if (!confirmNewPassword) {
    errors.confirmNewPassword = 'Confirme a nova senha.';
  } else if (newPassword !== confirmNewPassword) {
    errors.confirmNewPassword = 'As senhas não coincidem.';
  }

  return errors;
}
