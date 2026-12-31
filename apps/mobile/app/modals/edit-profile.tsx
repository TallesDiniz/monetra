import { useEffect, useRef, useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useRouter } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  validateProfileForm,
  type ProfileFormErrors,
} from '@financas/shared';
import { ModalRouteShell } from '../../components/ModalRouteShell';
import { useAuth } from '../../contexts/AuthContext';
import { authApi } from '../../services/api';

export default function EditProfileModalScreen() {
  const router = useRouter();
  const { user, updateProfile } = useAuth();
  const mountedRef = useRef(true);

  const [name, setName] = useState(user?.name ?? '');
  const [email, setEmail] = useState(user?.email ?? '');
  const [originalName, setOriginalName] = useState(user?.name ?? '');
  const [originalEmail, setOriginalEmail] = useState(user?.email ?? '');
  const [isLoading, setIsLoading] = useState(true);
  const [fieldErrors, setFieldErrors] = useState<ProfileFormErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    mountedRef.current = true;
    let active = true;

    async function loadProfile() {
      setIsLoading(true);
      try {
        const fresh = await authApi.getProfile();
        if (!active) {
          return;
        }
        setName(fresh.name);
        setEmail(fresh.email);
        setOriginalName(fresh.name);
        setOriginalEmail(fresh.email);
      } catch {
        // Fallback to cached user in AuthContext
      } finally {
        if (active) {
          setIsLoading(false);
        }
      }
    }

    void loadProfile();
    return () => {
      active = false;
      mountedRef.current = false;
    };
  }, []);

  async function handleSubmit() {
    setFormError(null);
    const trimmedName = name.trim();
    const trimmedEmail = email.trim();
    const errors = validateProfileForm(trimmedName, trimmedEmail);
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }

    // No changes: close cleanly without hanging spinner (B10)
    if (trimmedName === originalName.trim() && trimmedEmail === originalEmail.trim()) {
      router.back();
      return;
    }

    setIsSubmitting(true);
    try {
      await updateProfile({
        name: trimmedName,
        email: trimmedEmail,
      });
      if (mountedRef.current) {
        router.back();
      }
    } catch (err) {
      if (mountedRef.current) {
        setFormError(
          err instanceof ApiError
            ? err.message
            : 'Não foi possível atualizar o perfil.'
        );
      }
    } finally {
      if (mountedRef.current) {
        setIsSubmitting(false);
      }
    }
  }

  return (
    <ModalRouteShell>
      <KeyboardAvoidingView
        style={{ flex: 1, minHeight: 0 }}
        className="flex-1 min-h-0 bg-brand-black"
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <View className="px-6 pt-6 pb-6 bg-brand-black">
          <View className="flex-row items-center justify-between">
            <Pressable
              onPress={() => router.back()}
              className="w-10 h-10 rounded-full bg-neutral-900 border border-neutral-800 items-center justify-center active:opacity-80"
            >
              <Ionicons name="close" size={20} color="#FFFFFF" />
            </Pressable>
            <Text className="font-poppins-semibold text-white text-base">
              Editar perfil
            </Text>
            <View className="w-10" />
          </View>
        </View>

        <View
          style={{ flex: 1, minHeight: 0 }}
          className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden"
        >
          {isLoading ? (
            <View className="flex-1 items-center justify-center">
              <ActivityIndicator size="large" color="#0A0A0A" />
            </View>
          ) : (
            <ScrollView
              style={{ flex: 1, minHeight: 0 }}
              showsVerticalScrollIndicator={false}
              contentContainerStyle={{ paddingBottom: 48 }}
            >
              {formError ? (
                <View className="mb-4 rounded-2xl bg-red-50 border border-red-200 px-4 py-3">
                  <Text className="font-poppins-medium text-red-600 text-xs">
                    {formError}
                  </Text>
                </View>
              ) : null}

              <View className="mb-4">
                <Text className="font-poppins-medium text-brand-black text-xs mb-2">
                  Nome
                </Text>
                <TextInput
                  value={name}
                  onChangeText={(text) => {
                    setName(text);
                    setFieldErrors((prev) => ({ ...prev, name: undefined }));
                  }}
                  onSubmitEditing={() => void handleSubmit()}
                  returnKeyType="done"
                  placeholder="Seu nome"
                  placeholderTextColor="#737373"
                  className="bg-white border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-sm"
                />
                {fieldErrors.name ? (
                  <Text className="font-poppins text-red-600 text-xs mt-1.5">
                    {fieldErrors.name}
                  </Text>
                ) : null}
              </View>

              <View className="mb-6">
                <Text className="font-poppins-medium text-brand-black text-xs mb-2">
                  E-mail
                </Text>
                <TextInput
                  value={email}
                  onChangeText={(text) => {
                    setEmail(text);
                    setFieldErrors((prev) => ({ ...prev, email: undefined }));
                  }}
                  onSubmitEditing={() => void handleSubmit()}
                  returnKeyType="done"
                  placeholder="voce@exemplo.com"
                  placeholderTextColor="#737373"
                  autoCapitalize="none"
                  keyboardType="email-address"
                  className="bg-white border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-sm"
                />
                {fieldErrors.email ? (
                  <Text className="font-poppins text-red-600 text-xs mt-1.5">
                    {fieldErrors.email}
                  </Text>
                ) : null}
              </View>

              <Pressable
                disabled={isSubmitting}
                onPress={() => void handleSubmit()}
                className="bg-brand-black rounded-full py-4 items-center active:opacity-80 disabled:opacity-50"
              >
                {isSubmitting ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text className="font-poppins-semibold text-white text-sm">
                    Salvar alterações
                  </Text>
                )}
              </Pressable>
            </ScrollView>
          )}
        </View>
      </KeyboardAvoidingView>
    </ModalRouteShell>
  );
}
