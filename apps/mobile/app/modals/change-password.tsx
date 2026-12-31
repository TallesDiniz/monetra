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
import { useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { Ionicons } from '@expo/vector-icons';
import {
  ApiError,
  validateChangePasswordForm,
  type ChangePasswordFormErrors,
} from '@financas/shared';
import { ModalRouteShell } from '../../components/ModalRouteShell';
import { useAuth } from '../../contexts/AuthContext';

export default function ChangePasswordModalScreen() {
  const router = useRouter();
  const { changePassword } = useAuth();

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmNewPassword, setConfirmNewPassword] = useState('');

  const [fieldErrors, setFieldErrors] = useState<ChangePasswordFormErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit() {
    setFormError(null);
    setSuccessMessage(null);

    const errors = validateChangePasswordForm(
      currentPassword,
      newPassword,
      confirmNewPassword
    );
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }

    setIsSubmitting(true);
    try {
      await changePassword({
        currentPassword,
        newPassword,
      });
      setCurrentPassword('');
      setNewPassword('');
      setConfirmNewPassword('');
      setSuccessMessage(
        'Senha alterada com sucesso. Todas as sessões anteriores foram encerradas.'
      );
    } catch (err) {
      setFormError(
        err instanceof ApiError
          ? err.message
          : 'Não foi possível alterar sua senha.'
      );
    } finally {
      setIsSubmitting(false);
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
              Segurança e senha
            </Text>
            <View className="w-10" />
          </View>

          <Text className="font-poppins text-neutral-400 text-xs mt-4">
            Ao alterar sua senha, todos os outros dispositivos conectados serão
            desconectados automaticamente.
          </Text>
        </View>

        <View
          style={{ flex: 1, minHeight: 0 }}
          className="flex-1 min-h-0 bg-brand-surface rounded-t-[32px] px-6 pt-6 overflow-hidden"
        >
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

            {successMessage ? (
              <View className="mb-4 rounded-2xl bg-white border border-brand-black px-4 py-3">
                <Text className="font-poppins-medium text-brand-black text-xs">
                  {successMessage}
                </Text>
              </View>
            ) : null}

            <View className="mb-4">
              <Text className="font-poppins-medium text-brand-black text-xs mb-2">
                Senha atual
              </Text>
              <TextInput
                value={currentPassword}
                onChangeText={(text) => {
                  setCurrentPassword(text);
                  setFieldErrors((prev) => ({
                    ...prev,
                    currentPassword: undefined,
                  }));
                }}
                secureTextEntry
                placeholder="Digite sua senha atual"
                placeholderTextColor="#737373"
                className="bg-white border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-sm"
              />
              {fieldErrors.currentPassword ? (
                <Text className="font-poppins text-red-600 text-xs mt-1.5">
                  {fieldErrors.currentPassword}
                </Text>
              ) : null}
            </View>

            <View className="mb-4">
              <Text className="font-poppins-medium text-brand-black text-xs mb-2">
                Nova senha
              </Text>
              <TextInput
                value={newPassword}
                onChangeText={(text) => {
                  setNewPassword(text);
                  setFieldErrors((prev) => ({
                    ...prev,
                    newPassword: undefined,
                  }));
                }}
                secureTextEntry
                placeholder="Mínimo de 8 caracteres"
                placeholderTextColor="#737373"
                className="bg-white border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-sm"
              />
              {fieldErrors.newPassword ? (
                <Text className="font-poppins text-red-600 text-xs mt-1.5">
                  {fieldErrors.newPassword}
                </Text>
              ) : null}
            </View>

            <View className="mb-6">
              <Text className="font-poppins-medium text-brand-black text-xs mb-2">
                Confirmar nova senha
              </Text>
              <TextInput
                value={confirmNewPassword}
                onChangeText={(text) => {
                  setConfirmNewPassword(text);
                  setFieldErrors((prev) => ({
                    ...prev,
                    confirmNewPassword: undefined,
                  }));
                }}
                onSubmitEditing={() => void handleSubmit()}
                returnKeyType="done"
                secureTextEntry
                placeholder="Repita a nova senha"
                placeholderTextColor="#737373"
                className="bg-white border border-brand-border rounded-2xl px-4 py-3.5 font-poppins text-brand-black text-sm"
              />
              {fieldErrors.confirmNewPassword ? (
                <Text className="font-poppins text-red-600 text-xs mt-1.5">
                  {fieldErrors.confirmNewPassword}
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
                  Alterar senha
                </Text>
              )}
            </Pressable>
          </ScrollView>
        </View>
      </KeyboardAvoidingView>
    </ModalRouteShell>
  );
}
