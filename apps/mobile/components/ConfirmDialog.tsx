import { ActivityIndicator, Modal, Pressable, Text, View } from 'react-native';

export interface ConfirmDialogProps {
  visible: boolean;
  title: string;
  message: string;
  confirmLabel?: string;
  cancelLabel?: string;
  isLoading?: boolean;
  errorMessage?: string | null;
  onConfirm: () => void;
  onCancel: () => void;
}

export function ConfirmDialog({
  visible,
  title,
  message,
  confirmLabel = 'Confirmar',
  cancelLabel = 'Cancelar',
  isLoading = false,
  errorMessage = null,
  onConfirm,
  onCancel,
}: ConfirmDialogProps) {
  return (
    <Modal
      visible={visible}
      transparent
      animationType="fade"
      onRequestClose={() => {
        if (!isLoading) {
          onCancel();
        }
      }}
    >
      <View className="flex-1 bg-black/60 items-center justify-center px-6">
        <View className="w-full max-w-md bg-white rounded-3xl p-6">
          <Text className="font-poppins-bold text-brand-black text-lg">
            {title}
          </Text>
          <Text className="font-poppins text-brand-muted text-xs mt-2 leading-5">
            {message}
          </Text>

          {errorMessage ? (
            <View className="mt-3 rounded-xl bg-red-50 border border-red-200 px-3 py-2">
              <Text className="font-poppins-medium text-red-600 text-xs">
                {errorMessage}
              </Text>
            </View>
          ) : null}

          <View className="flex-row gap-3 mt-5">
            <Pressable
              disabled={isLoading}
              onPress={onCancel}
              className="flex-1 bg-brand-surface border border-brand-border rounded-full py-3.5 items-center active:opacity-80"
            >
              <Text className="font-poppins-semibold text-brand-black text-xs">
                {cancelLabel}
              </Text>
            </Pressable>
            <Pressable
              disabled={isLoading}
              onPress={onConfirm}
              className="flex-1 bg-brand-black rounded-full py-3.5 items-center active:opacity-80 disabled:opacity-50"
            >
              {isLoading ? (
                <ActivityIndicator color="#FFFFFF" />
              ) : (
                <Text className="font-poppins-semibold text-white text-xs">
                  {confirmLabel}
                </Text>
              )}
            </Pressable>
          </View>
        </View>
      </View>
    </Modal>
  );
}
