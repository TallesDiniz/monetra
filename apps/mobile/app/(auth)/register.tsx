import { useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  SafeAreaView,
  ScrollView,
  Text,
  TextInput,
  View,
} from 'react-native';
import { Link } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import {
  ApiError,
  validateRegisterForm,
  type RegisterFormErrors,
} from '@financas/shared';
import { useAuth } from '../../contexts/AuthContext';

export default function RegisterScreen() {
  const { signUp } = useAuth();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState<RegisterFormErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit() {
    setFormError(null);
    const errors = validateRegisterForm(name, email, password, confirmPassword);
    setFieldErrors(errors);

    if (Object.keys(errors).length > 0) {
      return;
    }

    setIsSubmitting(true);
    try {
      await signUp({
        name: name.trim(),
        email: email.trim(),
        password,
      });
    } catch (err) {
      if (err instanceof ApiError) {
        setFormError(err.message);
      } else {
        setFormError('Não foi possível conectar ao servidor. Verifique sua conexão.');
      }
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <SafeAreaView className="flex-1 bg-white">
      <StatusBar style="dark" />
      <KeyboardAvoidingView
        className="flex-1 bg-white"
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <View className="px-6 pt-10 pb-8 bg-white">
          <Text className="font-poppins-bold text-brand-black text-2xl">
            Criar conta
          </Text>
          <Text className="font-poppins text-brand-muted text-sm mt-1">
            Comece a organizar receitas, despesas e cartões gratuitamente
          </Text>
        </View>

        <View className="flex-1 bg-brand-surface rounded-t-[32px]">
          <ScrollView
            contentContainerClassName="px-6 pt-8 pb-10 flex-grow"
            keyboardShouldPersistTaps="handled"
          >
            <View className="w-full max-w-md self-center">
              {formError ? (
                <View className="mb-5 rounded-2xl bg-neutral-200 border border-neutral-400 px-4 py-3">
                  <Text className="font-poppins-medium text-brand-black text-xs">
                    {formError}
                  </Text>
                </View>
              ) : null}

              <View className="mb-4">
                <Text className="font-poppins-medium text-brand-black text-sm mb-2">
                  Nome
                </Text>
                <TextInput
                  value={name}
                  onChangeText={setName}
                  placeholder="Seu nome completo"
                  placeholderTextColor="#9CA3AF"
                  autoComplete="name"
                  editable={!isSubmitting}
                  className="bg-brand-card border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-sm"
                />
                {fieldErrors.name ? (
                  <Text className="font-poppins text-neutral-700 text-xs mt-1.5">
                    {fieldErrors.name}
                  </Text>
                ) : null}
              </View>

              <View className="mb-4">
                <Text className="font-poppins-medium text-brand-black text-sm mb-2">
                  E-mail
                </Text>
                <TextInput
                  value={email}
                  onChangeText={setEmail}
                  placeholder="seu@email.com"
                  placeholderTextColor="#9CA3AF"
                  keyboardType="email-address"
                  autoCapitalize="none"
                  autoComplete="email"
                  editable={!isSubmitting}
                  className="bg-brand-card border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-sm"
                />
                {fieldErrors.email ? (
                  <Text className="font-poppins text-neutral-700 text-xs mt-1.5">
                    {fieldErrors.email}
                  </Text>
                ) : null}
              </View>

              <View className="mb-4">
                <Text className="font-poppins-medium text-brand-black text-sm mb-2">
                  Senha
                </Text>
                <TextInput
                  value={password}
                  onChangeText={setPassword}
                  placeholder="Mínimo de 8 caracteres"
                  placeholderTextColor="#9CA3AF"
                  secureTextEntry
                  autoComplete="new-password"
                  editable={!isSubmitting}
                  className="bg-brand-card border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-sm"
                />
                {fieldErrors.password ? (
                  <Text className="font-poppins text-neutral-700 text-xs mt-1.5">
                    {fieldErrors.password}
                  </Text>
                ) : null}
              </View>

              <View className="mb-6">
                <Text className="font-poppins-medium text-brand-black text-sm mb-2">
                  Confirmar senha
                </Text>
                <TextInput
                  value={confirmPassword}
                  onChangeText={setConfirmPassword}
                  placeholder="Repita sua senha"
                  placeholderTextColor="#9CA3AF"
                  secureTextEntry
                  autoComplete="new-password"
                  editable={!isSubmitting}
                  onSubmitEditing={() => void handleSubmit()}
                  className="bg-brand-card border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-sm"
                />
                {fieldErrors.confirmPassword ? (
                  <Text className="font-poppins text-neutral-700 text-xs mt-1.5">
                    {fieldErrors.confirmPassword}
                  </Text>
                ) : null}
              </View>

              <Pressable
                onPress={() => void handleSubmit()}
                disabled={isSubmitting}
                className="bg-brand-black rounded-full py-4 items-center justify-center active:opacity-80"
              >
                {isSubmitting ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text className="font-poppins-semibold text-white text-base">
                    Criar conta
                  </Text>
                )}
              </Pressable>

              <View className="flex-row items-center justify-center mt-6">
                <Text className="font-poppins text-brand-muted text-sm">
                  Já possui uma conta?{' '}
                </Text>
                <Link href="/(auth)/login" asChild>
                  <Pressable disabled={isSubmitting}>
                    <Text className="font-poppins-semibold text-brand-black text-sm underline">
                      Entrar
                    </Text>
                  </Pressable>
                </Link>
              </View>
            </View>
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
