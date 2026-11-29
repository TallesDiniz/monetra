import { formatCurrency } from '@financas/shared';
import { Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

export default function HomePlaceholderScreen() {
  const sampleBalanceCents = 245000;
  const sampleExpenseCents = -78550;

  return (
    <SafeAreaView className="flex-1 bg-brand-black" edges={['top']}>
      <View className="px-6 pt-4 pb-8">
        <Text className="font-poppins-semibold text-xl text-white">
          Finanças Pessoais
        </Text>
        <Text className="mt-1 font-poppins text-xs text-zinc-400">
          Ambiente mobile e web pronto para desenvolvimento
        </Text>

        <View className="mt-6 flex-row items-center justify-between">
          <View className="flex-1">
            <Text className="font-poppins text-xs text-zinc-400">
              Saldo total
            </Text>
            <Text className="mt-1 font-poppins-bold text-2xl text-white">
              {formatCurrency(sampleBalanceCents)}
            </Text>
          </View>

          <View className="mx-4 h-10 w-px bg-zinc-700" />

          <View className="flex-1">
            <Text className="font-poppins text-xs text-zinc-400">
              Despesas
            </Text>
            <Text className="mt-1 font-poppins-bold text-2xl text-white">
              {formatCurrency(sampleExpenseCents)}
            </Text>
          </View>
        </View>

        <View className="mt-5 h-3 w-full overflow-hidden rounded-full bg-zinc-800">
          <View className="h-full w-1/3 rounded-full bg-white" />
        </View>
      </View>

      <View className="flex-1 rounded-t-3xl bg-surface-light px-6 pt-6">
        <View className="rounded-2xl bg-surface-card p-5">
          <Text className="font-poppins-semibold text-base text-ink-primary">
            Setup inicial concluído
          </Text>
          <Text className="mt-2 font-poppins text-sm text-ink-secondary">
            Expo Router, NativeWind, fonte Poppins e o pacote compartilhado
            @financas/shared estão configurados e funcionando.
          </Text>
        </View>
      </View>
    </SafeAreaView>
  );
}
